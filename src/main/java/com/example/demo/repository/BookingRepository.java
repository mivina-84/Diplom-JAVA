package com.example.demo.repository;

import com.example.demo.entity.Booking;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

/**
 * Репозиторий бронирований: по пользователю, по отелю, проверка пересечений дат и расчёт выручки.
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Все бронирования пользователя. */
    List<Booking> findByUserId(Long userId);

    /** Бронирования пользователя с пагинацией. */
    Page<Booking> findByUserId(Long userId, Pageable pageable);

    /** Бронирования по отелю с пагинацией. */
    @Query("SELECT b FROM Booking b WHERE b.hotel.id = :hotelId")
    Page<Booking> findByHotelId(@Param("hotelId") Long hotelId, Pageable pageable);

    /** Бронирования отеля, пересекающиеся с указанным периодом заезда/выезда (для проверки доступности номеров). */
    @Query("SELECT b FROM Booking b WHERE " +
            "b.hotel.id = :hotelId AND " +
            "((b.checkInDate <= :checkOut AND b.checkOutDate >= :checkIn))")
    List<Booking> findConflictingBookings(
            @Param("hotelId") Long hotelId,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut);

    /** Сумма totalPrice всех бронирований, созданных в указанном периоде (для отчёта выручки). */
    @Query("SELECT SUM(b.totalPrice) FROM Booking b WHERE " +
            "b.createdAt BETWEEN :startDate AND :endDate")
    BigDecimal calculateRevenueForPeriod(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    /** Бронирования пользователя, отсортированные по дате заезда по убыванию. */
    @Query("SELECT b FROM Booking b WHERE b.user.id = :userId ORDER BY b.checkInDate DESC")
    List<Booking> findUserBookingsOrderedByDate(@Param("userId") Long userId);

    /** Бронирования отеля, отсортированные по дате заезда по убыванию. */
    @Query("SELECT b FROM Booking b WHERE b.hotel.id = :hotelId ORDER BY b.checkInDate DESC")
    List<Booking> findHotelBookingsOrderedByDate(@Param("hotelId") Long hotelId);

    /** Активные бронирования пользователя по отелю (дата выезда не раньше today), по убыванию даты заезда. */
    @Query("SELECT b FROM Booking b WHERE b.user.id = :userId AND b.hotel.id = :hotelId AND b.checkOutDate >= :today ORDER BY b.checkInDate DESC")
    List<Booking> findActiveUserBookingsForHotel(@Param("userId") Long userId, @Param("hotelId") Long hotelId, @Param("today") LocalDate today);

    /** Удаление всех бронирований по отелю (для физического удаления отеля из БД). */
    @Modifying
    @Query("DELETE FROM Booking b WHERE b.hotel.id = :hotelId")
    void deleteByHotelId(@Param("hotelId") Long hotelId);
}

