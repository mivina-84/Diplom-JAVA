package com.example.demo.repository;

import com.example.demo.entity.HotelPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Репозиторий фотографий отелей.
 */
@Repository
public interface HotelPhotoRepository extends JpaRepository<HotelPhoto, Long> {

    /** Все фото отеля. */
    List<HotelPhoto> findByHotelId(Long hotelId);

    /** Фото отеля, отсортированные по порядку отображения. */
    List<HotelPhoto> findByHotelIdOrderByDisplayOrderAsc(Long hotelId);
}

