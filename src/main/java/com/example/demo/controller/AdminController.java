package com.example.demo.controller;

import com.example.demo.entity.Hotel;
import com.example.demo.entity.Booking;
import com.example.demo.entity.User;
import com.example.demo.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Контроллер админ-панели: бронирования, отели (список, создание, редактирование, удаление), пользователи и статистика.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private HotelService hotelService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private BookingService bookingService;
    
    /**
     * Просмотр всех бронирований (режим администратора).
     */
    @GetMapping("/bookings")
    public String getAllBookings(Model model) {
        List<Booking> bookings = bookingService.getAllBookings();
        model.addAttribute("bookings", bookings);
        return "admin/bookings";
    }

    /** GET /admin/hotels — список отелей с пагинацией и фильтрами (имя, город, адрес, активность, сортировка). */
    @GetMapping("/hotels")
    public String getAllHotels(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String address,
            @RequestParam(required = false, name = "activeStatus") String activeStatus,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Model model) {

        // Преобразуем "active" в реальное имя поля сущности ("isActive")
        String sortProperty;
        switch (sortBy) {
            case "name", "city", "address" -> sortProperty = sortBy;
            case "active" -> sortProperty = "isActive";
            default -> sortProperty = "id";
        }

        org.springframework.data.domain.Sort sort = sortDir.equalsIgnoreCase("desc")
                ? org.springframework.data.domain.Sort.by(sortProperty).descending()
                : org.springframework.data.domain.Sort.by(sortProperty).ascending();

        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.domain.PageRequest.of(page, size, sort);

        Boolean activeFilter = null;
        if ("ACTIVE".equalsIgnoreCase(activeStatus)) {
            activeFilter = Boolean.TRUE;
        } else if ("INACTIVE".equalsIgnoreCase(activeStatus)) {
            activeFilter = Boolean.FALSE;
        }

        org.springframework.data.domain.Page<Hotel> hotelsPage =
                hotelService.searchHotelsForAdmin(name, city, address, activeFilter, pageable);

        model.addAttribute("hotels", hotelsPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", hotelsPage.getTotalPages());
        model.addAttribute("totalItems", hotelsPage.getTotalElements());
        model.addAttribute("size", size);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("nameFilter", name);
        model.addAttribute("cityFilter", city);
        model.addAttribute("addressFilter", address);
        model.addAttribute("activeStatus", activeStatus);
        model.addAttribute("totalInDatabase", hotelService.countAllHotels());
        return "admin/hotels";
    }

    /**
     * Обработчик кнопки "Изменить выбранный отель" в админ‑списке.
     * Перенаправляет на страницу редактирования конкретного отеля.
     */
    @PostMapping("/hotels/edit")
    public String editSelectedHotel(@RequestParam Long hotelId) {
        return "redirect:/home/hotels/" + hotelId + "/edit";
    }

    @PostMapping("/hotels/generate")
    public String generateHotels(@RequestParam(defaultValue = "5") int count) {
        if (count < 1) {
            count = 1;
        }
        if (count > 100) {
            count = 100; // защита от слишком больших значений
        }
        hotelService.generateSampleHotels(count);
        return "redirect:/admin/hotels";
    }
    
    @PostMapping("/hotels/{id}/activate")
    public String activateHotel(@PathVariable Long id) {
        try {
            hotelService.activateHotel(id);
        } catch (Exception e) {
            // Обработка ошибки
        }
        return "redirect:/admin/hotels";
    }
    
    @PostMapping("/hotels/{id}/deactivate")
    public String deactivateHotel(@PathVariable Long id) {
        try {
            hotelService.deactivateHotel(id);
        } catch (Exception e) {
            // Обработка ошибки
        }
        return "redirect:/admin/hotels";
    }
    
    /**
     * Удаление отеля администратором (мягкое удаление - установка isActive = false).
     */
    @PostMapping("/hotels/{id}/delete")
    public String deleteHotel(@PathVariable Long id,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(required = false) String name,
                             @RequestParam(required = false) String city,
                             @RequestParam(required = false) String address,
                             @RequestParam(required = false, name = "activeStatus") String activeStatus,
                             @RequestParam(defaultValue = "id") String sortBy,
                             @RequestParam(defaultValue = "desc") String sortDir,
                             RedirectAttributes redirectAttributes) {
        try {
            hotelService.deleteHotel(id);
            redirectAttributes.addFlashAttribute("successMessage", "Отель успешно удалён (деактивирован).");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении отеля: " + e.getMessage());
        }
        // Возвращаемся на ту же страницу с теми же фильтрами
        // После удаления автоматически показываем только активные отели, чтобы удаленный не отображался
        StringBuilder redirect = new StringBuilder("/admin/hotels?page=").append(page)
                .append("&size=").append(size)
                .append("&sortBy=").append(sortBy)
                .append("&sortDir=").append(sortDir)
                .append("&activeStatus=ACTIVE"); // Показываем только активные после удаления
        if (name != null && !name.isEmpty()) {
            redirect.append("&name=").append(java.net.URLEncoder.encode(name, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (city != null && !city.isEmpty()) {
            redirect.append("&city=").append(java.net.URLEncoder.encode(city, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (address != null && !address.isEmpty()) {
            redirect.append("&address=").append(java.net.URLEncoder.encode(address, java.nio.charset.StandardCharsets.UTF_8));
        }
        return "redirect:" + redirect.toString();
    }

    /**
     * Массовое удаление отелей администратором.
     */
    @PostMapping("/hotels/delete-selected")
    public String deleteSelectedHotels(
                             @RequestParam("hotelIds") List<Long> hotelIds,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(required = false) String name,
                             @RequestParam(required = false) String city,
                             @RequestParam(required = false) String address,
                             @RequestParam(required = false, name = "activeStatus") String activeStatus,
                             @RequestParam(defaultValue = "id") String sortBy,
                             @RequestParam(defaultValue = "desc") String sortDir,
                             RedirectAttributes redirectAttributes) {
        if (hotelIds == null || hotelIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Не выбрано ни одного отеля для удаления.");
        } else {
            try {
                int deletedCount = 0;
                for (Long id : hotelIds) {
                    try {
                        hotelService.deleteHotel(id);
                        deletedCount++;
                    } catch (Exception e) {
                        // Продолжаем удаление остальных, даже если один не удался
                    }
                }
                redirectAttributes.addFlashAttribute("successMessage", 
                    "Успешно удалено отелей: " + deletedCount + " из " + hotelIds.size() + ".");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при массовом удалении отелей: " + e.getMessage());
            }
        }
        
        // Возвращаемся на ту же страницу с теми же фильтрами
        StringBuilder redirect = new StringBuilder("/admin/hotels?page=").append(page)
                .append("&size=").append(size)
                .append("&sortBy=").append(sortBy)
                .append("&sortDir=").append(sortDir)
                .append("&activeStatus=ACTIVE");
        if (name != null && !name.isEmpty()) {
            redirect.append("&name=").append(java.net.URLEncoder.encode(name, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (city != null && !city.isEmpty()) {
            redirect.append("&city=").append(java.net.URLEncoder.encode(city, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (address != null && !address.isEmpty()) {
            redirect.append("&address=").append(java.net.URLEncoder.encode(address, java.nio.charset.StandardCharsets.UTF_8));
        }
        return "redirect:" + redirect.toString();
    }
    
    /**
     * Удаление бронирования администратором (полное удаление из БД).
     */
    @PostMapping("/bookings/{id}/delete")
    public String deleteBooking(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            bookingService.deleteBooking(id);
            redirectAttributes.addFlashAttribute("successMessage", "Бронирование успешно удалено.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении бронирования: " + e.getMessage());
        }
        return "redirect:/admin/bookings";
    }
    
    @GetMapping("/users")
    public String getAllUsers(Model model) {
        List<User> users = userService.findAllUsers();
        model.addAttribute("users", users);
        return "admin/users";
    }
    
    @GetMapping("/statistics")
    public String getStatistics(Model model) {
        // Упрощенная статистика
        List<Hotel> hotels = hotelService.getAllActiveHotels();
        long totalHotels = hotels.size();
        long activeHotels = hotels.stream()
            .filter(Hotel::isActive)
            .count();
        
        model.addAttribute("totalHotels", totalHotels);
        model.addAttribute("activeHotels", activeHotels);
        
        return "admin/statistics";
    }
}

