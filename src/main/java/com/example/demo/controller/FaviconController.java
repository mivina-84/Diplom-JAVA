package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Обработчик запросов к /favicon.ico: возвращает 204 No Content, чтобы браузер не получал 404.
 */
@RestController
public class FaviconController {

    /** GET /favicon.ico — пустой ответ без редиректа. */
    @GetMapping("/favicon.ico")
    public ResponseEntity<Void> favicon() {
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}

