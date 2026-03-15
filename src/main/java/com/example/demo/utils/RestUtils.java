package com.example.demo.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Утилита для REST-вызовов: доступ к окружению и RestTemplate с длинным таймаутом.
 */
@Component
public class RestUtils {

    private final Environment env;

    @Autowired
    public RestUtils(Environment env) {
        this.env = env;
    }

    @Autowired
    @Qualifier("restTemplateLong")
    private RestTemplate restTemplate;

    /** Заглушка для тестов или будущего использования. */
    private void test() {
    }
}
