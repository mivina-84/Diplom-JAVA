package com.example.demo.controller;

import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Контроллер аутентификации: страницы входа и регистрации, обработка регистрации нового пользователя.
 */
@Controller
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    /** GET /auth/login — отображает форму входа. */
    @GetMapping("/login")
    public String showLoginForm() {
        return "auth/login";
    }

    /** GET /auth/register — отображает форму регистрации. */
    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("userForm", new UserRegistrationForm());
        return "auth/register";
    }

    /** POST /auth/register — создаёт нового пользователя; при ошибке возвращает форму с сообщением. */
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("userForm") UserRegistrationForm form,
                          BindingResult bindingResult, Model model) {
        // Проверка совпадения паролей
        if (form.getPassword() != null && form.getConfirmPassword() != null 
            && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "error.userForm", "Пароли не совпадают");
        }
        
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        
        try {
            userService.registerUser(
                form.getEmail(),
                form.getPassword(),
                form.getFirstName(),
                form.getLastName(),
                form.getPhone()
            );
            return "redirect:/auth/login?registered=true";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("userForm", form);
            return "auth/register";
        }
    }

    /** DTO формы регистрации: email, пароль, подтверждение пароля, имя, фамилия, телефон. */
    public static class UserRegistrationForm {
        @NotBlank(message = "Email не может быть пустым")
        @Email(message = "Некорректный email")
        private String email;
        
        @NotBlank(message = "Пароль не может быть пустым")
        @Size(min = 6, message = "Пароль должен содержать минимум 6 символов")
        private String password;
        
        @NotBlank(message = "Подтверждение пароля не может быть пустым")
        private String confirmPassword;
        
        @NotBlank(message = "Имя не может быть пустым")
        @Size(min = 2, max = 50, message = "Имя должно содержать от 2 до 50 символов")
        private String firstName;
        
        @NotBlank(message = "Фамилия не может быть пустой")
        @Size(min = 2, max = 50, message = "Фамилия должна содержать от 2 до 50 символов")
        private String lastName;
        
        private String phone;
        
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        
        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
        
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
    }
}

