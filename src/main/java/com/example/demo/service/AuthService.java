package com.example.demo.service;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

/**
 * Сервис аутентификации: загрузка пользователя по email для Spring Security (логин/пароль и роли).
 */
@Service
public class AuthService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    /**
     * Загружает пользователя по email и преобразует его в UserDetails (логин, пароль, роли). Вызывается при входе в систему.
     * @param email логин (email пользователя)
     * @return UserDetails для Spring Security
     * @throws UsernameNotFoundException если пользователь не найден или неактивен
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + email));
        
        if (!user.isActive()) {
            throw new UsernameNotFoundException("Пользователь неактивен: " + email);
        }
        
        return org.springframework.security.core.userdetails.User.builder()
            .username(user.getEmail())
            .password(user.getPassword())
            .authorities(user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName().name()))
                .collect(Collectors.toList()))
            .build();
    }

    /**
     * Возвращает сущность User по email. Используется, когда нужен именно User, а не UserDetails.
     * @param email email пользователя
     * @return пользователь
     * @throws UsernameNotFoundException если не найден
     */
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + email));
    }
}

