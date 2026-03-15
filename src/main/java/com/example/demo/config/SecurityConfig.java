package com.example.demo.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * Конфигурация безопасности: правила доступа к URL, форма входа/выхода, JWT-фильтр и кодировщик паролей.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    /** Фильтр для проверки JWT в заголовке Authorization */
    private final JwtAuthenticationFilter jwtAuthFilter;
    /** Сервис загрузки пользователя по логину (email) для проверки пароля и ролей */
    private final UserDetailsService userDetailsService;

    /**
     * Настраивает цепочку фильтров безопасности: какие пути доступны без входа, какие по ролям, страница логина и т.д.
     * @param http объект конфигурации HTTP-безопасности
     * @return сконфигурированная цепочка фильтров
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/auth/**",
                                "/api/**",
                                "/hotels/**",
                                "/home/**",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/img/**",
                                "/webjars/**",
                                "/favicon.ico"
                        ).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/user/**").hasAnyRole("USER", "ADMIN")
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form
                        .loginPage("/auth/login")
                        .loginProcessingUrl("/auth/login")
                        // Разные страницы после входа для пользователя и администратора
                        .successHandler(roleBasedAuthenticationSuccessHandler())
                        .failureUrl("/auth/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessUrl("/?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(exception -> exception
                        .accessDeniedPage("/access-denied")
                        // Не редиректим на логин автоматически - пользователь может просматривать страницы
                        .authenticationEntryPoint((request, response, authException) -> {
                            // Если запрос к защищенному ресурсу - редиректим на логин
                            String requestPath = request.getRequestURI();
                            if (requestPath.startsWith("/admin/") || 
                                requestPath.startsWith("/user/") ||
                                requestPath.contains("/book")) {
                                response.sendRedirect("/auth/login?redirect=" + 
                                    java.net.URLEncoder.encode(requestPath, "UTF-8"));
                            } else {
                                // Для остальных страниц просто разрешаем доступ
                                response.sendRedirect("/");
                            }
                        })
                );

        return http.build();
    }

    /**
     * Обработчик успешного входа: редирект по роли (админ — в админку, пользователь — в личный кабинет) или на URL из параметра redirect.
     * @return бин-обработчик для form login
     */
    @Bean
    public AuthenticationSuccessHandler roleBasedAuthenticationSuccessHandler() {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request,
                                                HttpServletResponse response,
                                                Authentication authentication) throws IOException, ServletException {
                // Проверяем, есть ли параметр redirect
                String redirectUrl = request.getParameter("redirect");
                if (redirectUrl != null && !redirectUrl.isEmpty()) {
                    response.sendRedirect(redirectUrl);
                    return;
                }
                
                boolean isAdmin = authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .anyMatch(role -> role.equals("ROLE_ADMIN"));

                if (isAdmin) {
                    response.sendRedirect("/admin/bookings");
                } else {
                    response.sendRedirect("/user/bookings");
                }
            }
        };
    }

    /**
     * Провайдер аутентификации: проверка логина/пароля через UserDetailsService и BCrypt.
     * @return провайдер для DaoAuthenticationProvider
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    /**
     * Менеджер аутентификации для использования в контроллерах (например, при генерации JWT).
     * @param config конфигурация аутентификации Spring
     * @return AuthenticationManager
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Кодировщик паролей (BCrypt) для хеширования при регистрации и проверки при входе.
     * @return бин PasswordEncoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}