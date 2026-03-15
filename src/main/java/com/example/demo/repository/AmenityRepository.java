package com.example.demo.repository;

import com.example.demo.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Репозиторий удобств отелей (Wi‑Fi, парковка и т.д.).
 */
@Repository
public interface AmenityRepository extends JpaRepository<Amenity, Long> {

    /** Возвращает удобство по названию. */
    Optional<Amenity> findByName(String name);
}

