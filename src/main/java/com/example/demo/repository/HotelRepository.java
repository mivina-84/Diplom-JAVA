package com.example.demo.repository;

import com.example.demo.entity.Hotel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Репозиторий для работы с отелями: поиск по городу, стране, активным отелям и текстовый поиск по имени/городу.
 */
@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long>,
        JpaSpecificationExecutor<Hotel> {

    /** Возвращает все отели в заданном городе. */
    List<Hotel> findByCity(String city);

    /** Возвращает все отели в заданной стране. */
    List<Hotel> findByCountry(String country);

    /** Возвращает активные отели с пагинацией. */
    Page<Hotel> findByIsActiveTrue(Pageable pageable);

    /** Возвращает все активные отели без пагинации (для админки и API). */
    List<Hotel> findByIsActiveTrue();

    /** Возвращает отели по флагу активности. */
    List<Hotel> findByIsActive(boolean isActive);

    /** Возвращает список уникальных городов среди активных отелей. */
    @Query("SELECT DISTINCT h.city FROM Hotel h WHERE h.isActive = true")
    List<String> findAllCities();

    /** Возвращает список уникальных стран среди активных отелей. */
    @Query("SELECT DISTINCT h.country FROM Hotel h WHERE h.isActive = true")
    List<String> findAllCountries();

    /** Поиск активных отелей по имени или городу (подстрока без учёта регистра) с пагинацией. */
    @Query("SELECT h FROM Hotel h WHERE h.isActive = true AND " +
            "(LOWER(h.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(h.city) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Hotel> searchHotels(@Param("query") String query, Pageable pageable);
}










