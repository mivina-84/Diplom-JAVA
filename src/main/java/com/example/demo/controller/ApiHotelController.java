package com.example.demo.controller;

import com.example.demo.dto.response.HotelResponse;
import com.example.demo.service.HotelService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST-контроллер для отелей: поиск с фильтрами и получение отеля по id (для внешних клиентов и SPA).
 */
@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
public class ApiHotelController {

    private final HotelService hotelService;

    /**
     * GET /api/hotels — поиск отелей с пагинацией и фильтрами (город, гости, удобства, сортировка).
     */
    @GetMapping
    public Page<HotelResponse> getHotels(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer guests,
            @RequestParam(required = false) Boolean petsAllowed,
            @RequestParam(required = false) Boolean parking,
            @RequestParam(required = false) Boolean spa,
            @RequestParam(required = false) Boolean freeCancellation,
            @RequestParam(required = false) Integer minYearBuilt,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        return hotelService.searchHotels(
                null,              // query
                city,
                null,              // country
                null,              // minRating
                null, null,        // minPrice, maxPrice
                null, null,        // checkIn, checkOut
                guests,
                petsAllowed,
                parking,
                spa,
                freeCancellation,
                minYearBuilt,
                pageable
        );
    }

    /** GET /api/hotels/{id} — возвращает один отель по id. */
    @GetMapping("/{id}")
    public HotelResponse getHotel(@PathVariable Long id) {
        return hotelService.getHotelById(id);
    }
}


