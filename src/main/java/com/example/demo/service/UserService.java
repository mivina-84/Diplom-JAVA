package com.example.demo.service;

import com.example.demo.entity.Role;
import com.example.demo.entity.User;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Сервис пользователей: регистрация, обновление профиля и получение пользователя по id.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    /** Email единственного администратора системы — регистрация под ним запрещена. */
    private static final String ADMIN_EMAIL = "admin@hotelbooking.com";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Регистрация нового пользователя из формы регистрации.
     * Нельзя зарегистрироваться с email администратора.
     */
    @Transactional
    public void registerUser(String email,
                             String rawPassword,
                             String firstName,
                             String lastName,
                             String phone) {

        if (email != null && email.trim().equalsIgnoreCase(ADMIN_EMAIL)) {
            throw new IllegalArgumentException("Этот email зарезервирован для системы. Выберите другой.");
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Пользователь с таким email уже существует");
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPhone(phone);

        Role userRole = roleRepository.findByName(Role.RoleName.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("Роль ROLE_USER не найдена"));

        user.setRoles(Collections.singletonList(userRole));
        userRepository.save(user);
    }

    /** Возвращает пользователя по id (если есть). */
    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    /**
     * Обновление профиля пользователя (имя, фамилия, телефон).
     */
    @Transactional
    public void updateUser(Long id,
                           String firstName,
                           String lastName,
                           String phone) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPhone(phone);

        userRepository.save(user);
    }

    /**
     * Получение всех пользователей (для админки).
     */
    @Transactional(readOnly = true)
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Удаление пользователя по ID.
     */
    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }
}