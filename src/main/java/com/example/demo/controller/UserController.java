package com.example.demo.controller;

import com.example.demo.entity.Booking;
import com.example.demo.entity.User;
import com.example.demo.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/**
 * Контроллер личного кабинета пользователя: бронирования, создание/отмена бронирования, профиль.
 */
@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private BookingService bookingService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private AuthService authService;

    /** Возвращает id текущего аутентифицированного пользователя или null. */
    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")) {
            User user = authService.getUserByEmail(auth.getName());
            return user.getId();
        }
        return null;
    }

    /** GET /user/bookings — список бронирований текущего пользователя. */
    @GetMapping("/bookings")
    public String getUserBookings(Model model) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        
        List<Booking> bookings = bookingService.getUserBookings(userId);
        model.addAttribute("bookings", bookings);
        return "user/bookings";
    }

    /** GET /user/bookings/{id}/cancel-form — форма отмены бронирования (только своё). */
    @GetMapping("/bookings/{id}/cancel-form")
    public String showCancelForm(@PathVariable Long id, Model model) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }

        Booking booking = bookingService.getBookingById(id);
        if (!booking.getUser().getId().equals(userId)) {
            return "redirect:/user/bookings";
        }

        model.addAttribute("booking", booking);
        return "user/cancel-booking";
    }

    /** POST /user/bookings/create — создаёт бронирование (hotelId, даты, гости). */
    @PostMapping("/bookings/create")
    public String createBooking(@RequestParam Long hotelId,
                                @RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                                @RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
                                @RequestParam(required = false, defaultValue = "1") Integer adults,
                                @RequestParam(required = false, defaultValue = "0") Integer children,
                                RedirectAttributes redirectAttributes) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }

        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        // Если даты не переданы или переданы некорректно — ставим диапазон по умолчанию (1 ночь)
        if (checkIn == null) {
            checkIn = LocalDate.now();
        }
        if (checkOut == null || !checkOut.isAfter(checkIn)) {
            checkOut = checkIn.plusDays(1);
        }

        int safeAdults = adults != null && adults > 0 ? adults : 1;
        int safeChildren = children != null && children >= 0 ? children : 0;

        try {
            bookingService.createBooking(user, hotelId, checkIn, checkOut, safeAdults, safeChildren);
            redirectAttributes.addFlashAttribute("successMessage", "Бронирование успешно создано.");
            return "redirect:/user/bookings";
        } catch (Exception e) {
            // Логируем причину, чтобы было проще диагностировать проблему
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Не удалось создать бронирование: " + e.getMessage());
            // Возвращаем пользователя обратно на страницу отеля, а не в пустой список бронирований
            return "redirect:/home/hotels/" + hotelId;
        }
    }

    /** POST /user/bookings/{id}/cancel — отменяет бронирование пользователем. */
    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id,
                                @RequestParam(required = false, name = "reason") String reason,
                                @RequestParam(required = false) Long redirectToHotel,
                                RedirectAttributes redirectAttributes) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        
        try {
            bookingService.cancelBooking(id, userId, reason);
            redirectAttributes.addFlashAttribute("successMessage", "Бронирование успешно отменено.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        // Если указан redirectToHotel, возвращаемся на страницу отеля, иначе - на страницу бронирований
        if (redirectToHotel != null) {
            return "redirect:/home/hotels/" + redirectToHotel;
        }
        return "redirect:/user/bookings";
    }

    /** POST /user/bookings/{id}/pay — подтверждение оплаты бронирования (заглушка). */
    @PostMapping("/bookings/{id}/pay")
    public String payBooking(@PathVariable Long id) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }

        try {
            bookingService.confirmBooking(id);
        } catch (Exception e) {
            // Обработка ошибки
        }

        return "redirect:/user/bookings";
    }

    /** GET /user/profile — страница профиля текущего пользователя. */
    @GetMapping("/profile")
    public String showProfile(Model model) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        
        User user = userService.findById(userId)
            .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        
        model.addAttribute("user", user);
        return "user/profile";
    }

    /** POST /user/profile/update — обновление имени, фамилии и телефона. */
    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam String firstName,
                               @RequestParam String lastName,
                               @RequestParam String phone) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "redirect:/auth/login";
        }
        
        try {
            userService.updateUser(userId, firstName, lastName, phone);
        } catch (Exception e) {
            // Обработка ошибки
        }
        
        return "redirect:/user/profile";
    }
}

