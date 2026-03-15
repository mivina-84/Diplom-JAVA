package com.example.demo.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO для ответа API: данные об отеле в формате, удобном для клиента (REST/JSON).
 * Содержит основные поля отеля и список удобств.
 */
@Data
public class HotelResponse {

    /** Уникальный идентификатор отеля */
    private Long id;
    /** Название отеля */
    private String name;
    /** Описание отеля */
    private String description;
    /** Адрес */
    private String address;
    /** Город */
    private String city;
    /** Страна */
    private String country;
    /** Звёздность (1–5) */
    private Integer starRating;
    /** Список названий удобств (Wi‑Fi, парковка и т.д.) */
    private List<String> amenities;
    /** Контактный email */
    private String contactEmail;
    /** Контактный телефон */
    private String contactPhone;
    /** URL главного изображения */
    private String mainImageUrl;
    /** Отель активен и показывается в каталоге */
    private boolean active;
    /** Дата и время создания записи */
    private LocalDateTime createdAt;
    /** Общее количество номеров */
    private long totalRooms;
    /** Цена за ночь */
    private BigDecimal price;
}
