package com.example.demo.entity;


import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;


/**
 * Персона (гость): имя, фамилия, email, телефон, привязка к отелю и даты заезда/выезда, номер комнаты.
 * Таблица persons в БД.
 */
@Entity
@Table(name = "persons")
public class Person {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Имя не может быть пустым")
    @Size(min = 2, max = 50, message = "Имя должно содержать от 2 до 50 символов")
    private String name;
    
    @NotBlank(message = "Фамилия не может быть пустой")
    @Size(min = 2, max = 50, message = "Фамилия должна содержать от 2 до 50 символов")
    private String surname;
    
    @NotBlank(message = "Email не может быть пустым")
    @Email(message = "Некорректный email")
    private String email;
    
    @NotBlank(message = "Телефон не может быть пустым")
    @Column(name = "phone", length = 50, nullable = true)
    @ColumnDefault("''")
    private String phone;
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "hotel_id", nullable = true)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Hotel hotel;
    
    @NotNull(message = "Дата заезда не может быть пустой")
    @Column(name = "check_in_date", nullable = true)
    @ColumnDefault("GETDATE()")
    private LocalDate checkInDate;
    
    @NotNull(message = "Дата выезда не может быть пустой")
    @Column(name = "check_out_date", nullable = true)
    @ColumnDefault("GETDATE()")
    private LocalDate checkOutDate;
    
    @NotNull(message = "Номер комнаты не может быть пустым")
    @Min(value = 1, message = "Номер комнаты должен быть больше 0")
    @Column(name = "room_number", nullable = false)
    @ColumnDefault("1")
    private Integer roomNumber;

    /** Возвращает email персоны. */
    public String getEmail() {
        return email;
    }

    /** Устанавливает email персоны. */
    public void setEmail(String email) {
        this.email = email;
    }

    /** Строковое представление: id, имя, фамилия, email. */
    @Override
    public String toString() {
        return "Person info :  " + id + " " + name + " " + surname + " " + email;
    }

    /** Возвращает имя. */
    public String getName() {
        return name;
    }

    /** Устанавливает имя. */
    public void setName(String name) {
        this.name = name;
    }

    /** Возвращает фамилию. */
    public String getSurname() {
        return surname;
    }

    /** Устанавливает фамилию. */
    public void setSurname(String surname) {
        this.surname = surname;
    }

    /** Конструктор без привязки к отелю. */
    public Person(String name, String surname, String email, String phone) {
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.phone = phone;
    }
    
    /** Конструктор с привязкой к отелю. */
    public Person(String name, String surname, String email, String phone, Hotel hotel) {
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.phone = phone;
        this.hotel = hotel;
    }

    /** Конструктор только с id, именем и фамилией. */
    public Person(Long id, String name, String surname) {
        this.id = id;
        this.name = name;
        this.surname = surname;
    }

    /** Конструктор по умолчанию. */
    public Person() {
    }

    /** Возвращает идентификатор персоны. */
    public Long getId() {
        return id;
    }

    /** Устанавливает идентификатор. */
    public void setId(Long id) {
        this.id = id;
    }

    /** Возвращает телефон. */
    public String getPhone() {
        return phone;
    }

    /** Устанавливает телефон. */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /** Возвращает отель, к которому привязана персона. */
    public Hotel getHotel() {
        return hotel;
    }

    /** Устанавливает отель. */
    public void setHotel(Hotel hotel) {
        this.hotel = hotel;
    }

    /** Возвращает дату заезда. */
    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    /** Устанавливает дату заезда. */
    public void setCheckInDate(LocalDate checkInDate) {
        this.checkInDate = checkInDate;
    }

    /** Возвращает дату выезда. */
    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    /** Устанавливает дату выезда. */
    public void setCheckOutDate(LocalDate checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    /** Возвращает номер комнаты. */
    public Integer getRoomNumber() {
        return roomNumber;
    }

    /** Устанавливает номер комнаты. */
    public void setRoomNumber(Integer roomNumber) {
        this.roomNumber = roomNumber;
    }
}