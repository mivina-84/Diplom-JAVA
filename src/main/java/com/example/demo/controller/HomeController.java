package com.example.demo.controller;

import com.example.demo.dto.response.HotelResponse;
import com.example.demo.entity.Booking;
import com.example.demo.entity.Hotel;
import com.example.demo.entity.Person;
import com.example.demo.entity.User;
import com.example.demo.service.AuthService;
import com.example.demo.service.BookingService;
import com.example.demo.service.HotelService;
import com.example.demo.service.PersonService;
import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Главный контроллер: главная страница с поиском отелей, страница отеля, бронирование и личный кабинет гостя.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final HotelService hotelService;
    private final BookingService bookingService;
    private final AuthService authService;
    private final PersonService personService;
    private final UserService userService;
    private final com.example.demo.repository.HotelPhotoRepository hotelPhotoRepository;

    /** Возвращает id текущего аутентифицированного пользователя или null. */
    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")) {
            User user = authService.getUserByEmail(auth.getName());
            return user != null ? user.getId() : null;
        }
        return null;
    }

    /** GET /, /home — главная страница: список отелей с фильтрами (город, даты, гости, удобства) и пагинацией. */
    @GetMapping({"/", "/home", "/home/"})
    public String home(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) LocalDate checkIn,
            @RequestParam(required = false) LocalDate checkOut,
            @RequestParam(required = false) Integer guests,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) Boolean petsAllowed,
            @RequestParam(required = false) Boolean parking,
            @RequestParam(required = false) Boolean spa,
            @RequestParam(required = false) Boolean freeCancellation,
            @RequestParam(required = false) Integer minYearBuilt,
            Model model) {

        String selectedCityDisplay = null;
        try {
            org.springframework.data.domain.Sort sort = sortDir.equalsIgnoreCase("desc")
                    ? org.springframework.data.domain.Sort.by(sortBy).descending()
                    : org.springframework.data.domain.Sort.by(sortBy).ascending();
            Pageable pageable = PageRequest.of(page, size, sort);
            Page<HotelResponse> hotelsPage;
            if (city != null && city.trim().isEmpty()) {
                city = null;
            }
            if (city != null && "Все направления".equals(city.trim())) {
                city = null;
                selectedCityDisplay = "Все направления";
            }

            // Поиск: если нет вообще параметров (город и фильтры пустые) — показываем все отели
            boolean hasSearchParams =
                    (city != null && !city.isEmpty()) ||
                    Boolean.TRUE.equals(petsAllowed) ||
                    Boolean.TRUE.equals(parking) ||
                    Boolean.TRUE.equals(spa) ||
                    Boolean.TRUE.equals(freeCancellation) ||
                    (minYearBuilt != null);
            
            if (hasSearchParams) {
                hotelsPage = hotelService.searchHotels(
                        null,                // query
                        city,                // city
                        null,                // country
                        null,                // minRating
                        null, null,          // minPrice, maxPrice
                        null, null,          // checkIn, checkOut
                        guests,              // guests
                        petsAllowed,         // petsAllowed
                        parking,             // parking
                        spa,                 // spa
                        freeCancellation,    // freeCancellation
                        minYearBuilt,        // minYearBuilt
                        pageable
                );
                if (city != null && !city.isEmpty()) {
                    selectedCityDisplay = city;
                }
            } else {
                hotelsPage = hotelService.getAllHotels(pageable);
            }

            // Список городов для главной не загружаем — поле «Город» с автодополнением из JSON
            model.addAttribute("hotels", hotelsPage.getContent());
            model.addAttribute("isAuthenticated", getCurrentUserId() != null);
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", hotelsPage.getTotalPages());
            model.addAttribute("totalItems", hotelsPage.getTotalElements());
            
            if (checkIn != null) {
                model.addAttribute("checkIn", checkIn);
            }
            if (checkOut != null) {
                model.addAttribute("checkOut", checkOut);
            }
            if (guests != null && guests > 0) {
                model.addAttribute("guests", guests);
            }

            model.addAttribute("selectedCity", selectedCityDisplay != null ? selectedCityDisplay : city);
            model.addAttribute("sortBy", sortBy);
            model.addAttribute("sortDir", sortDir);
            model.addAttribute("petsAllowed", petsAllowed);
            model.addAttribute("parking", parking);
            model.addAttribute("spa", spa);
            model.addAttribute("freeCancellation", freeCancellation);
            model.addAttribute("minYearBuilt", minYearBuilt);

            return "home";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("hotels", new ArrayList<>());
            model.addAttribute("currentPage", 0);
            model.addAttribute("totalPages", 0);
            model.addAttribute("totalItems", 0);
            model.addAttribute("selectedCity", selectedCityDisplay != null ? selectedCityDisplay : city);
            model.addAttribute("sortBy", sortBy);
            model.addAttribute("sortDir", sortDir);
            model.addAttribute("petsAllowed", petsAllowed);
            model.addAttribute("parking", parking);
            model.addAttribute("spa", spa);
            model.addAttribute("freeCancellation", freeCancellation);
            model.addAttribute("minYearBuilt", minYearBuilt);
            model.addAttribute("error", "Ошибка при загрузке отелей: " + e.getMessage());
            return "home";
        }
    }

    @GetMapping("/home/hotels")
    public String homeHotels(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size,
            @RequestParam(required = false) String city,
            Model model) {
        // Переиспользуем главную страницу со значениями по умолчанию
        return home(
                page,
                size,
                city,
                null,   // checkIn
                null,   // checkOut
                null,   // guests
                "name",
                "asc",
                null,   // petsAllowed
                null,   // parking
                null,   // spa
                null,   // freeCancellation
                null,   // minYearBuilt
                model
        );
    }

    @GetMapping("/home/hotels/{id}")
    public String getHotelDetails(
            @PathVariable Long id,
            @RequestParam(required = false) LocalDate checkIn,
            @RequestParam(required = false) LocalDate checkOut,
            @RequestParam(required = false) Integer guests,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "price_per_night") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            HotelResponse hotelResponse = hotelService.getHotelById(id);
            Hotel hotel = hotelService.getHotelEntityById(id);

            // Получаем бронирования отеля
            List<Booking> bookings = new ArrayList<>();
            try {
                bookings = bookingService.getHotelBookings(id);
            } catch (Exception e) {
                System.err.println("Ошибка при загрузке бронирований отеля: " + e.getMessage());
                e.printStackTrace();
            }

            java.util.Map<String, Object> hotelMap = new java.util.HashMap<>();
            hotelMap.put("id", hotelResponse.getId());
            hotelMap.put("name", hotelResponse.getName());
            hotelMap.put("description", hotelResponse.getDescription());
            hotelMap.put("address", hotelResponse.getAddress());
            hotelMap.put("city", hotelResponse.getCity());
            hotelMap.put("country", hotelResponse.getCountry());
            hotelMap.put("starRating", hotelResponse.getStarRating());
            hotelMap.put("amenities", hotelResponse.getAmenities());
            hotelMap.put("contactEmail", hotelResponse.getContactEmail());
            hotelMap.put("contactPhone", hotelResponse.getContactPhone());
            hotelMap.put("mainImageUrl", hotelResponse.getMainImageUrl());
            hotelMap.put("active", hotelResponse.isActive());
            hotelMap.put("createdAt", hotelResponse.getCreatedAt());
            hotelMap.put("totalRooms", hotelResponse.getTotalRooms());
            hotelMap.put("yearBuilt", hotel.getYearBuilt());
            hotelMap.put("petsAllowed", hotel.getPetsAllowed());
            hotelMap.put("parkingAvailable", hotel.getParkingAvailable());
            hotelMap.put("hasSpa", hotel.getHasSpa());
            hotelMap.put("freeCancellation", hotel.getFreeCancellation());
            hotelMap.put("phone", hotelResponse.getContactPhone()); 
            
            hotelMap.put("price", hotel.getPrice());
            hotelMap.put("rooms", hotel.getRoomsCount() != null ? hotel.getRoomsCount() : 0);

            // Загружаем фотографии отеля через репозиторий
            List<com.example.demo.entity.HotelPhoto> hotelPhotos;
            try {
                hotelPhotos = hotelPhotoRepository.findByHotelIdOrderByDisplayOrderAsc(id);
                System.out.println("DEBUG: Загружено фотографий отеля " + id + ": " + (hotelPhotos != null ? hotelPhotos.size() : 0));
                if (hotelPhotos != null && !hotelPhotos.isEmpty()) {
                    System.out.println("DEBUG: Первая фотография URL: " + hotelPhotos.get(0).getUrl());
                }
            } catch (Exception e) {
                System.err.println("DEBUG: Ошибка при загрузке фотографий отеля: " + e.getMessage());
                e.printStackTrace();
                hotelPhotos = new ArrayList<>();
            }
            if (hotelPhotos == null) {
                hotelPhotos = new ArrayList<>();
            }
            // Сортируем: сначала primary, потом по display_order
            hotelPhotos = hotelPhotos.stream()
                    .sorted((p1, p2) -> {
                        if (p1.getIsPrimary() != null && p1.getIsPrimary()) return -1;
                        if (p2.getIsPrimary() != null && p2.getIsPrimary()) return 1;
                        int order1 = p1.getDisplayOrder() != null ? p1.getDisplayOrder() : 0;
                        int order2 = p2.getDisplayOrder() != null ? p2.getDisplayOrder() : 0;
                        return Integer.compare(order1, order2);
                    })
                    .collect(java.util.stream.Collectors.toList());

            model.addAttribute("hotel", hotelMap);
            model.addAttribute("hotelEntity", hotel);
            model.addAttribute("hotelPhotos", hotelPhotos);
            model.addAttribute("bookings", bookings);
            
            Long currentUserId = getCurrentUserId();
            model.addAttribute("isAuthenticated", currentUserId != null);
            
            // Проверяем, есть ли активное бронирование пользователя для этого отеля
            Booking activeUserBooking = null;
            if (currentUserId != null) {
                try {
                    activeUserBooking = bookingService.getActiveUserBookingForHotel(currentUserId, id);
                } catch (Exception e) {
                    System.err.println("Ошибка при проверке бронирования пользователя: " + e.getMessage());
                }
            }
            model.addAttribute("activeUserBooking", activeUserBooking);

            LocalDate defaultCheckIn = checkIn != null ? checkIn : LocalDate.now();
            LocalDate defaultCheckOut = checkOut != null ? checkOut : LocalDate.now().plusDays(1);
            
            model.addAttribute("checkIn", defaultCheckIn);
            model.addAttribute("checkOut", defaultCheckOut);
            
            if (guests != null) {
                model.addAttribute("guests", guests);
            }

            return "hotel-details";
        } catch (com.example.demo.exception.ResourceNotFoundException e) {
            System.err.println("Отель не найден: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", "Отель с ID " + id + " не найден.");
            return "redirect:/home";
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке деталей отеля: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при загрузке информации об отеле: " + e.getMessage());
            return "redirect:/home";
        }
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "error/access-denied";
    }
    //запросы для бронирования
    @PostMapping("/home/hotels/{id}/book")
    public String bookHotel(
            @PathVariable Long id,
            @RequestParam(required = false) LocalDate checkIn,
            @RequestParam(required = false) LocalDate checkOut,
            @RequestParam(required = false, defaultValue = "1") Integer adults,
            @RequestParam(required = false, defaultValue = "0") Integer children,
            RedirectAttributes redirectAttributes) {
        
        Long userId = getCurrentUserId();
        if (userId == null) {
            redirectAttributes.addFlashAttribute("error", "Необходимо войти в систему для бронирования");
            // Сохраняем параметры бронирования для возврата после логина
            String redirectUrl = "/home/hotels/" + id + "?checkIn=" + 
                (checkIn != null ? checkIn.toString() : "") + 
                "&checkOut=" + (checkOut != null ? checkOut.toString() : "") +
                "&adults=" + adults + "&children=" + children;
            return "redirect:/auth/login?redirect=" + 
                java.net.URLEncoder.encode(redirectUrl, java.nio.charset.StandardCharsets.UTF_8);
        }
        
        if (checkIn == null || checkOut == null) {
            redirectAttributes.addFlashAttribute("error", "Необходимо указать даты заезда и выезда");
            return "redirect:/home/hotels/" + id;
        }
        
        try {
            User user = authService.getUserByEmail(
                SecurityContextHolder.getContext().getAuthentication().getName());
            bookingService.createBooking(user, id, checkIn, checkOut, adults, children);
            redirectAttributes.addFlashAttribute("success", "Отель успешно забронирован!");
            return "redirect:/user/bookings";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при бронировании: " + e.getMessage());
            return "redirect:/home/hotels/" + id;
        }
    }

    @GetMapping("/home/hotels/create")
    public String showCreateHotelForm(Model model) {
        model.addAttribute("hotel", new Hotel());
        return "create";
    }

    @PostMapping("/home/hotels/create")
    public String processCreateHotel(
            @ModelAttribute Hotel hotel,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            return "create";
        }

        try {
            hotel.setActive(true);
            hotelService.createHotel(hotel, null, null, null);
            redirectAttributes.addFlashAttribute("successMessage", "Отель успешно создан!");
            return "redirect:/admin/hotels";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при создании отеля: " + e.getMessage());
            return "redirect:/home/hotels/create";
        }
    }

    @GetMapping("/home/hotels/{id}/edit")
    public String showEditHotelForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Hotel hotel = hotelService.getHotelEntityById(id);
            model.addAttribute("hotel", hotel);
            return "edit-hotel";
        } catch (com.example.demo.exception.ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("error", "Отель не найден.");
            return "redirect:/home/hotels";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при загрузке отеля: " + e.getMessage());
            return "redirect:/home/hotels";
        }
    }

    @PostMapping("/home/hotels/{id}/update")
    public String processUpdateHotel(
            @PathVariable Long id,
            @ModelAttribute Hotel hotel,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        
        if (bindingResult.hasErrors()) {
            return "edit-hotel";
        }

        try {
            hotelService.updateHotel(id, hotel, null);
            redirectAttributes.addFlashAttribute("success", "Отель успешно обновлен!");
            return "redirect:/home/hotels/" + id;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при обновлении отеля: " + e.getMessage());
            return "redirect:/home/hotels/" + id + "/edit";
        }
    }

    @PostMapping("/home/hotels/{id}/delete")
    public String deleteHotel(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            hotelService.deleteHotel(id);
            redirectAttributes.addFlashAttribute("success", "Отель успешно удален!");
            return "redirect:/home/hotels";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении отеля: " + e.getMessage());
            return "redirect:/home/hotels/" + id;
        }
    }

    @GetMapping("/home/people")
    public String getPeople(Model model) {
        // Получаем всех пользователей
        List<User> users = userService.findAllUsers();
        
        model.addAttribute("users", users);
        
        return "people";
    }

    @PostMapping("/home/people/{id}/delete")
    public String deleteUser(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            userService.deleteUser(id);
            redirectAttributes.addFlashAttribute("success", "Пользователь успешно удален!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении пользователя: " + e.getMessage());
        }
        return "redirect:/home/people";
    }

}