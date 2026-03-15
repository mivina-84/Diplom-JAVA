package com.example.demo.service;

import com.example.demo.entity.Booking;
import com.example.demo.entity.Hotel;
import com.example.demo.entity.User;
import com.example.demo.repository.BookingRepository;
import com.example.demo.repository.HotelRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Сервис бронирований: создание бронирования, проверка конфликтов по датам, расчёт цены и выборки по пользователю/отелю.
 */
@Service
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private HotelRepository hotelRepository;

    /**
     * Создаёт бронирование: проверяет активность отеля, отсутствие конфликтующих бронирований и считает итоговую цену.
     * @return сохранённое бронирование
     */
    @Transactional
    public Booking createBooking(User user, Long hotelId, 
                                  LocalDate checkInDate, LocalDate checkOutDate,
                                  Integer adults, Integer children) {
        Hotel hotel = hotelRepository.findById(hotelId)
            .orElseThrow(() -> new RuntimeException("Отель не найден"));
        
        // Проверка доступности отеля
        if (!hotel.isActive()) {
            throw new RuntimeException("Отель недоступен для бронирования");
        }
        
        // Проверка конфликтующих бронирований
        List<Booking> conflictingBookings = bookingRepository.findConflictingBookings(
            hotelId, checkInDate, checkOutDate);
        if (!conflictingBookings.isEmpty()) {
            throw new RuntimeException("Отель уже забронирован на выбранные даты");
        }
        
        // Расчет цены на основе цены отеля
        long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
        if (nights <= 0) {
            throw new RuntimeException("Дата выезда должна быть позже даты заезда");
        }
        
        BigDecimal totalPrice;
        if (hotel.getPrice() != null) {
            totalPrice = hotel.getPrice().multiply(BigDecimal.valueOf(nights));
        } else {
            throw new RuntimeException("Цена отеля не установлена");
        }
        
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setHotel(hotel);
        booking.setCheckInDate(checkInDate);
        booking.setCheckOutDate(checkOutDate);

        int safeAdults = adults != null ? adults : 0;
        int safeChildren = children != null ? children : 0;
        int totalGuests = safeAdults + safeChildren;

        // Если по каким‑то причинам всё равно получилось 0 — считаем, что как минимум 1 взрослый
        if (totalGuests == 0) {
            safeAdults = 1;
            totalGuests = 1;
        }

        booking.setAdults(safeAdults);
        booking.setChildren(safeChildren);
        booking.setGuests(totalGuests);
        booking.setTotalPrice(totalPrice);
        
        return bookingRepository.save(booking);
    }

    /** Бронирования пользователя по дате заезда (новые сверху). */
    public List<Booking> getUserBookings(Long userId) {
        // Явный запрос по user.id, чтобы точно получать все бронирования текущего пользователя
        return bookingRepository.findUserBookingsOrderedByDate(userId);
    }

    /** Бронирования по отелю, отсортированные по дате заезда. */
    public List<Booking> getHotelBookings(Long hotelId) {
        return bookingRepository.findHotelBookingsOrderedByDate(hotelId);
    }

    /**
     * Список всех бронирований для администратора (упорядочен по дате заезда).
     */
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll(
                org.springframework.data.domain.Sort.by("checkInDate").descending()
        );
    }

    /** Подтверждение бронирования (заглушка: только загрузка по id). */
    @Transactional
    public void confirmBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
    }

    /** Отмена бронирования пользователем: проверка прав и удаление записи из БД. */
    @Transactional
    public void cancelBooking(Long bookingId, Long userId, String cancelReason) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
        
        // Проверка прав
        if (!booking.getUser().getId().equals(userId)) {
            throw new RuntimeException("Нет прав на отмену бронирования");
        }

        // Удаляем бронирование из БД
        bookingRepository.delete(booking);
    }

    /** Возвращает бронирование по id. Выбрасывает RuntimeException, если не найдено. */
    public Booking getBookingById(Long bookingId) {
        return bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
    }

    /**
     * Получение активного бронирования пользователя для конкретного отеля.
     * Возвращает первое активное бронирование (где дата выезда еще не наступила) или null.
     */
    @Transactional(readOnly = true)
    public Booking getActiveUserBookingForHotel(Long userId, Long hotelId) {
        LocalDate today = LocalDate.now();
        List<Booking> activeBookings = bookingRepository.findActiveUserBookingsForHotel(userId, hotelId, today);
        return activeBookings.isEmpty() ? null : activeBookings.get(0);
    }
    
    /**
     * Удаление бронирования администратором (полное удаление из БД).
     */
    @Transactional
    public void deleteBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
        
        // Удаляем бронирование из БД
        bookingRepository.delete(booking);
    }
}

