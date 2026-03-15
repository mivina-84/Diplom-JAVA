package com.example.demo.service;

import com.example.demo.entity.Hotel;
import com.example.demo.entity.Person;
import com.example.demo.repository.HotelRepository;
import com.example.demo.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Сервис персон (гостей): пагинация списка, бронирование номера в отеле с выбором свободного номера и отмена.
 */
@Service
@RequiredArgsConstructor
public class PersonService {

    private final PersonRepository personRepository;
    private final HotelRepository hotelRepository;

    /** Возвращает страницу персон с сортировкой. */
    @Transactional(readOnly = true)
    public Page<Person> getAllPeople(int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return personRepository.findAll(pageable);
    }

    /** Все персоны (бронирования) по отелю по дате заезда. */
    @Transactional(readOnly = true)
    public List<Person> getBookingsForHotel(Long hotelId) {
        return personRepository.findAllBookingsForHotel(hotelId);
    }

    /** Создаёт бронирование персоны в отеле; если номер не указан, выбирается первый свободный. */
    @Transactional
    public Person createBooking(Person person, Long hotelId, LocalDate checkInDate, LocalDate checkOutDate, Integer roomNumber) {
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new RuntimeException("Отель не найден"));

        person.setHotel(hotel);
        person.setCheckInDate(checkInDate);
        person.setCheckOutDate(checkOutDate);
        
        // Если номер комнаты не указан, выбираем первый доступный
        if (roomNumber == null || roomNumber == 0) {
            List<Integer> bookedRooms = personRepository.findBookedRoomNumbersInDateRange(
                    hotelId, checkInDate, checkOutDate);
            
            // Находим первый свободный номер от 1 до количества номеров в отеле
            int totalRooms = hotel.getRoomsCount() != null ? hotel.getRoomsCount() : 10; // По умолчанию 10, если нет комнат
            
            for (int i = 1; i <= totalRooms; i++) {
                if (!bookedRooms.contains(i)) {
                    roomNumber = i;
                    break;
                }
            }
            
            // Если все номера заняты, используем следующий доступный
            if (roomNumber == null || roomNumber == 0) {
                roomNumber = totalRooms + 1;
            }
        }
        
        person.setRoomNumber(roomNumber);
        return personRepository.save(person);
    }

    /** Отменяет бронирование: обнуляет отель, даты и номер комнаты. */
    @Transactional
    public void cancelBooking(Long personId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
        person.setHotel(null);
        person.setCheckInDate(null);
        person.setCheckOutDate(null);
        person.setRoomNumber(null);
        personRepository.save(person);
    }

    /** Удаляет персону из БД по id. */
    @Transactional
    public void deletePerson(Long personId) {
        personRepository.deleteById(personId);
    }

    /** Возвращает персону по id. Выбрасывает RuntimeException, если не найдена. */
    @Transactional(readOnly = true)
    public Person getPersonById(Long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Человек не найден"));
    }

    /** Список номеров комнат отеля, свободных в указанный период. */
    @Transactional(readOnly = true)
    public List<Integer> getAvailableRoomNumbers(Long hotelId, LocalDate checkInDate, LocalDate checkOutDate) {
        List<Integer> bookedRooms = personRepository.findBookedRoomNumbersInDateRange(
                hotelId, checkInDate, checkOutDate);
        
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new RuntimeException("Отель не найден"));
        
        int totalRooms = hotel.getRoomsCount() != null ? hotel.getRoomsCount() : 10;
        List<Integer> availableRooms = new java.util.ArrayList<>();
        
        for (int i = 1; i <= totalRooms; i++) {
            if (!bookedRooms.contains(i)) {
                availableRooms.add(i);
            }
        }
        
        return availableRooms;
    }
}

