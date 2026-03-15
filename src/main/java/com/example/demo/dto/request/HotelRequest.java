package com.example.demo.dto.request;

import lombok.Data;

import java.util.List;

/**
 * DTO для запроса на создание или обновление отеля (тело POST/PUT запроса).
 * Содержит поля, которые клиент может передать при добавлении или редактировании отеля.
 */
@Data
public class HotelRequest {

    /** Название отеля */
    private String name;
    /** Описание */
    private String description;
    /** Адрес */
    private String address;
    /** Город */
    private String city;
    /** Страна */
    private String country;
    /** Звёздность (1–5) */
    private Integer starRating;
    /** Список идентификаторов или названий удобств */
    private List<String> amenities;
    /** Контактный email */
    private String contactEmail;
    /** Контактный телефон */
    private String contactPhone;
}
