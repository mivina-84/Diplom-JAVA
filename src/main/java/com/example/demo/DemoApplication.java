package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestTemplate;

/**
 * Главный класс приложения — точка входа и конфигурация Spring Boot.
 * Включает автоконфигурацию, сканирование компонентов и планировщик задач.
 */
@SpringBootApplication
@EnableScheduling
public class DemoApplication {

    /**
     * Запуск приложения Spring Boot.
     * @param args аргументы командной строки (не используются)
     */
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
