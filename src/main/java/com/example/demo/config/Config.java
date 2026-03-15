package com.example.demo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javafaker.Faker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.util.Locale;

/**
 * Общая конфигурация приложения: бины RestTemplate (с разными таймаутами), ObjectMapper и Faker для тестовых данных.
 */
@Configuration
public class Config {

    /** RestTemplate с короткими таймаутами (3 сек) для быстрых внешних вызовов. */
    @Bean(name = "restTemplateShort")
    public RestTemplate getRestTemplateShort() {
        System.out.println("getRestTemplateShort");
        RestTemplate restTemplate = new RestTemplate();
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(3 * 1000);
        requestFactory.setReadTimeout(3 * 1000);
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    /** RestTemplate с более длинными таймаутами (10 сек) для медленных внешних API. */
    @Bean(name = "restTemplateLong")
    public RestTemplate getRestTemplateLong() {
        System.out.println("getRestTemplateLong");
        RestTemplate restTemplate = new RestTemplate();
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10 * 1000);
        requestFactory.setReadTimeout(10 * 1000);
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    /** RestTemplate по умолчанию: connect 10 сек, read 30 сек. */
    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10 * 1000);
        requestFactory.setReadTimeout(30 * 1000);
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    /** Jackson ObjectMapper для сериализации/десериализации JSON. */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    /** Faker с локалью ru_RU для генерации русских имён, городов и адресов (например, в DataInitializer или тестах). */
    @Bean
    public Faker faker() {
        return new Faker(new Locale("ru", "RU"));
    }
}
