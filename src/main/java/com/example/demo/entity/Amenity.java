package com.example.demo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

/**
 * Удобство отеля (Wi‑Fi, парковка, SPA и т.д.). Таблица amenities.
 */
@Entity
@Table(name = "amenities")
public class Amenity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank
    @Column(nullable = false, length = 100)
    private String name;
    
    @Column(length = 200)
    private String description;
    
    /** Конструктор по умолчанию. */
    public Amenity() {}

    /** Конструктор с названием удобства. */
    public Amenity(String name) {
        this.name = name;
    }

    /** Возвращает идентификатор. */
    public Long getId() {
        return id;
    }
    
    /** Устанавливает идентификатор. */
    public void setId(Long id) {
        this.id = id;
    }

    /** Возвращает название удобства. */
    public String getName() {
        return name;
    }

    /** Устанавливает название. */
    public void setName(String name) {
        this.name = name;
    }

    /** Возвращает описание удобства. */
    public String getDescription() {
        return description;
    }

    /** Устанавливает описание. */
    public void setDescription(String description) {
        this.description = description;
    }
}

