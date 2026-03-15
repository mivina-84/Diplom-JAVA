package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * Настройка системы: ключ-значение с опциональным описанием. Таблица settings (например, для конфигурации сайта).
 */
@Entity
@Table(name = "settings")
@Data
public class Settings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "setting_key")
    private String key;

    @Column(name = "setting_value")
    private String value;

    private String description;
}
