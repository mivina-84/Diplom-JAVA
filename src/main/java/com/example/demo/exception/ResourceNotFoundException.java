package com.example.demo.exception;

/**
 * Исключение, выбрасываемое при обращении к ресурсу (сущности), который не найден в базе данных.
 * Используется, например, при поиске отеля или бронирования по несуществующему id.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Создаёт исключение с заданным сообщением для пользователя или лога.
     * @param message текст ошибки (например, "Отель с id 5 не найден")
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
