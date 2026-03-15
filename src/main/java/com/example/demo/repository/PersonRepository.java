package com.example.demo.repository;

import com.example.demo.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;


/**
 * Репозиторий персон (гостей): выборки по отелю и периоду дат для проверки занятости номеров.
 */
@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {

    /** Количество персон в отеле с пересекающимся периодом заезда/выезда. */
    @Query("SELECT COUNT(p) FROM Person p WHERE p.hotel.id = :hotelId " +
           "AND ((p.checkInDate < :checkOutDate AND p.checkOutDate > :checkInDate))")
    long countBookingsForHotelInDateRange(
        @Param("hotelId") Long hotelId,
        @Param("checkInDate") LocalDate checkInDate,
        @Param("checkOutDate") LocalDate checkOutDate
    );

    /** Персоны в отеле с пересекающимся периодом. */
    @Query("SELECT p FROM Person p WHERE p.hotel.id = :hotelId " +
           "AND ((p.checkInDate < :checkOutDate AND p.checkOutDate > :checkInDate))")
    List<Person> findBookingsForHotelInDateRange(
        @Param("hotelId") Long hotelId,
        @Param("checkInDate") LocalDate checkInDate,
        @Param("checkOutDate") LocalDate checkOutDate
    );

    /** Номера комнат, занятые в указанном периоде в данном отеле. */
    @Query("SELECT p.roomNumber FROM Person p WHERE p.hotel.id = :hotelId " +
           "AND p.roomNumber IS NOT NULL " +
           "AND ((p.checkInDate < :checkOutDate AND p.checkOutDate > :checkInDate))")
    List<Integer> findBookedRoomNumbersInDateRange(
        @Param("hotelId") Long hotelId,
        @Param("checkInDate") LocalDate checkInDate,
        @Param("checkOutDate") LocalDate checkOutDate
    );

    /** Все персоны по отелю, отсортированные по дате заезда. */
    @Query("SELECT p FROM Person p WHERE p.hotel.id = :hotelId ORDER BY p.checkInDate ASC")
    List<Person> findAllBookingsForHotel(@Param("hotelId") Long hotelId);
}










