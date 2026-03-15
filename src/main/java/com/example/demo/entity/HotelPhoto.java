package com.example.demo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

/**
 * Фото отеля: URL изображения, альтернативный текст, признак главного фото и порядок отображения.
 * Таблица hotel_photos, связь ManyToOne с Hotel.
 */
@Entity
@Table(name = "hotel_photos")
public class HotelPhoto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;
    
    @NotBlank
    @Column(nullable = false, length = 500)
    private String url;
    
    @Column(length = 200)
    private String alt;
    
    @Column(name = "is_primary")
    private Boolean isPrimary = false;
    
    @Column(name = "display_order")
    private Integer displayOrder = 0;
    
    /** Конструктор по умолчанию. */
    public HotelPhoto() {}

    /** Конструктор с отелем и URL фото. */
    public HotelPhoto(Hotel hotel, String url) {
        this.hotel = hotel;
        this.url = url;
    }

    /** Возвращает идентификатор. */
    public Long getId() {
        return id;
    }
    
    /** Устанавливает идентификатор. */
    public void setId(Long id) {
        this.id = id;
    }

    /** Возвращает отель, которому принадлежит фото. */
    public Hotel getHotel() {
        return hotel;
    }

    /** Устанавливает отель. */
    public void setHotel(Hotel hotel) {
        this.hotel = hotel;
    }

    /** Возвращает URL изображения. */
    public String getUrl() {
        return url;
    }

    /** Устанавливает URL. */
    public void setUrl(String url) {
        this.url = url;
    }

    /** Возвращает альтернативный текст для изображения. */
    public String getAlt() {
        return alt;
    }

    /** Устанавливает alt. */
    public void setAlt(String alt) {
        this.alt = alt;
    }

    /** Возвращает признак главного фото. */
    public Boolean getIsPrimary() {
        return isPrimary;
    }

    /** Устанавливает признак главного фото. */
    public void setIsPrimary(Boolean isPrimary) {
        this.isPrimary = isPrimary;
    }

    /** Возвращает порядок отображения в галерее. */
    public Integer getDisplayOrder() {
        return displayOrder;
    }

    /** Устанавливает порядок отображения. */
    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}

