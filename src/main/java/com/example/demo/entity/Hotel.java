package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.ToString;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Сущность отеля: название, адрес, город, цены, номера, удобства, владелец и флаги (парковка, животные, SPA и т.д.).
 * Соответствует таблице hotels в БД.
 */
@Entity
@Table(name = "hotels")
@Data
@ToString(exclude = {"owner", "photos"})
public class Hotel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Column
    private String country;

    @Column(name = "star_rating")
    private Integer starRating;

    @Column(name = "rooms")
    private Integer roomsCount;

    // Базовая цена отеля (в БД столбец price объявлен NOT NULL)
    @Column(name = "price", precision = 38, scale = 2)
    private BigDecimal price;

    // Год постройки отеля
    @Column(name = "year_built")
    private Integer yearBuilt;

    // Можно с животными
    @Column(name = "pets_allowed")
    private Boolean petsAllowed = false;

    // Наличие парковки
    @Column(name = "parking_available")
    private Boolean parkingAvailable = false;

    // Наличие SPA
    @Column(name = "has_spa")
    private Boolean hasSpa = false;

    // Бесплатная отмена бронирования
    @Column(name = "free_cancellation")
    private Boolean freeCancellation = false;

    // Количество номеров по категориям (1‑местные, 2‑местные, 3‑местные, люкс)
    @Column(name = "rooms_type_1")
    private Integer roomsType1;

    @Column(name = "rooms_type_2")
    private Integer roomsType2;

    @Column(name = "rooms_type_3")
    private Integer roomsType3;

    @Column(name = "rooms_lux")
    private Integer roomsLux;

    @Transient
    private List<String> amenities = new ArrayList<>();

    @Column(name = "contact_email")
    private String contactEmail;

    @Column(name = "contact_phone")
    private String contactPhone;


    @Column(name = "phone")
    private String phone;

    @Column(name = "main_image_url")
    private String mainImageUrl;

    @OneToMany(mappedBy = "hotel", cascade = CascadeType.ALL,
            fetch = FetchType.LAZY, orphanRemoval = true)
    private List<HotelPhoto> photos = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @Column(name = "is_active")
    private boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Перед сохранением новой записи: заполняет даты, phone из contactPhone, roomsCount из типов номеров и price по умолчанию. */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (phone == null || phone.isEmpty()) {
            phone = contactPhone != null ? contactPhone : "";
        }
        // Если агрегированное поле roomsCount не заполнено — считаем его из roomsType*
        if (roomsCount == null) {
            int sumTypes = 0;
            if (roomsType1 != null) sumTypes += roomsType1;
            if (roomsType2 != null) sumTypes += roomsType2;
            if (roomsType3 != null) sumTypes += roomsType3;
            if (roomsLux  != null) sumTypes += roomsLux;
            roomsCount = sumTypes;
        }
        if (price == null) {
            price = BigDecimal.ZERO;
        }
    }

    /** Перед обновлением записи: обновляет updatedAt и пересчитывает phone, roomsCount, price при необходимости. */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        if (phone == null || phone.isEmpty()) {
            phone = contactPhone != null ? contactPhone : "";
        }
        if (roomsCount == null) {
            int sumTypes = 0;
            if (roomsType1 != null) sumTypes += roomsType1;
            if (roomsType2 != null) sumTypes += roomsType2;
            if (roomsType3 != null) sumTypes += roomsType3;
            if (roomsLux  != null) sumTypes += roomsLux;
            roomsCount = sumTypes;
        }
        if (price == null) {
            price = BigDecimal.ZERO;
        }
    }
}