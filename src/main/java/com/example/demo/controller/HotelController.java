package com.example.demo.controller;


import com.example.demo.dto.response.HotelResponse;
import com.example.demo.service.HotelService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Контроллер страниц отелей: карточка отеля и поиск отелей по городу (для маршрута /hotels).
 */
@Controller
@RequestMapping("/hotels")
@RequiredArgsConstructor
public class HotelController {

    private final HotelService hotelService;

    /** GET /hotels/{id} — страница с деталями отеля. */
    @GetMapping("/{id}")
    public String getHotelDetails(
            @PathVariable Long id,
            Model model) {

        HotelResponse hotel = hotelService.getHotelById(id);
        model.addAttribute("hotel", hotel);

        return "hotel/details";
    }

    /** GET /hotels/search — поиск отелей по городу с пагинацией и сортировкой. */
    @GetMapping("/search")
    public String searchHotels(
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            Model model) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<HotelResponse> hotelsPage;
        if (city != null && !city.isEmpty()) {
            hotelsPage = hotelService.searchHotels(
                    null, city, null, null,
                    null, null, null, null, null,
                    null, null, null, null, null,
                    pageable
            );
        } else {
            hotelsPage = hotelService.getAllHotels(pageable);
        }

        List<String> cities = hotelService.getAllCities();

        model.addAttribute("hotels", hotelsPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", hotelsPage.getTotalPages());
        model.addAttribute("totalItems", hotelsPage.getTotalElements());
        model.addAttribute("size", size);
        model.addAttribute("cities", cities);

        // Сохраняем параметры поиска
        model.addAttribute("selectedCity", city);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);

        return "hotel/search-results";
    }
}