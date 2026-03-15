package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.ToString;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Бронирование: связь пользователя и отеля, даты заезда/выезда, количество гостей и итоговая цена.
 * Соответствует таблице bookings.
 */
@Entity
@Table(name = "bookings")
@Data
@ToString(exclude = {"user", "hotel"})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Ссылка на отель (колонка hotel_id в таблице bookings, NOT NULL)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    // Взрослые гости (отдельная колонка в БД, NOT NULL)
    @Column(name = "adults", nullable = false)
    private Integer adults;

    // Дети (может быть NULL, если в схеме не запрещено)
    @Column(name = "children")
    private Integer children;

    @Column(nullable = false)
    private Integer guests;

    @Column(name = "guests_count", nullable = false)
    private Integer guestsCount;

    @Column(name = "total_price", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "special_requests", length = 1000)
    private String specialRequests;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Перед сохранением выставляет createdAt, updatedAt и guestsCount из guests при необходимости. */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        // Синхронизируем guests_count, чтобы не нарушать NOT NULL
        if (guestsCount == null) {
            guestsCount = (guests != null) ? guests : 1;
        }
    }

    /** Перед обновлением обновляет updatedAt и синхронизирует guestsCount. */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        if (guestsCount == null) {
            guestsCount = (guests != null) ? guests : 1;
        }
    }
}

