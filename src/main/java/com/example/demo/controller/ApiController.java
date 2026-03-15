package com.example.demo.controller;

import com.example.demo.entity.Hotel;
import com.example.demo.repository.HotelRepository;
import com.example.demo.service.RussiaCitiesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * REST-контроллер API: автодополнение городов (из JSON russia-cities) и отели по категориям (beach, ski, city и т.д.).
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private RussiaCitiesService russiaCitiesService;

    // Словарь категорий отдыха: ключ — slug категории, значение — список городов для этой категории
    private static final Map<String, List<String>> CATEGORY_CITIES = Map.of(
        "beach", Arrays.asList("Сочи", "Анапа", "Геленджик", "Ялта", "Дубай", "Бангкок", "Пхукет"),
        "ski", Arrays.asList("Красная Поляна", "Домбай", "Шерегеш", "Кировск", "Альпы"),
        "city", Arrays.asList("Москва", "Санкт-Петербург", "Казань", "Екатеринбург", "Париж", "Лондон", "Берлин"),
        "business", Arrays.asList("Москва", "Санкт-Петербург", "Дубай", "Сингапур", "Токио"),
        "family", Arrays.asList("Сочи", "Анапа", "Крым", "Турция", "Египет")
    );

    /** GET /api/cities/autocomplete?q=... — подсказки городов из JSON russia-cities (загрузка на сервере, без CORS). */
    @GetMapping("/cities/autocomplete")
    public ResponseEntity<List<Map<String, String>>> autocompleteCities(
            @RequestParam(required = false, defaultValue = "") String q) {
        List<Map<String, String>> suggestions = russiaCitiesService.getSuggestions(q);
        return ResponseEntity.ok(suggestions);
    }

    // GET /api/categories/{category} — список отелей по категории (beach, ski, city, business, family)
    @GetMapping("/categories/{category}")
    // category — имя категории из URL (например "beach")
    public ResponseEntity<List<Hotel>> getHotelsByCategory(@PathVariable String category) {
        // Получаем список городов для этой категории (по ключу в нижнем регистре)
        List<String> categoryCities = CATEGORY_CITIES.get(category.toLowerCase());

        // Если категория неизвестна — возвращаем пустой список отелей
        if (categoryCities == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }

        // Загружаем все отели, оставляем только активные и те, чей город совпадает с одним из городов категории
        List<Hotel> hotels = hotelRepository.findAll().stream()
            .filter(Hotel::isActive)
            .filter(hotel -> {
                String hotelCity = hotel.getCity();
                if (hotelCity == null) return false;
                // Город отеля подходит, если он содержится в списке категории или наоборот (без учёта регистра)
                return categoryCities.stream()
                    .anyMatch(city -> hotelCity.toLowerCase().contains(city.toLowerCase()) ||
                                    city.toLowerCase().contains(hotelCity.toLowerCase()));
            })
            .limit(20)
            .collect(Collectors.toList());

        // Возвращаем список отелей в JSON с кодом 200 OK
        return ResponseEntity.ok(hotels);
    }
}
