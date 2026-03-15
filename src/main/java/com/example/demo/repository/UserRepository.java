package com.example.demo.repository;

import com.example.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий пользователей: поиск по email, по роли и подсчёт активных/админов.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Возвращает пользователя по email (уникальному). */
    Optional<User> findByEmail(String email);

    /** Проверяет, существует ли пользователь с таким email. */
    boolean existsByEmail(String email);

    /** Возвращает всех пользователей с указанной ролью. */
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findByRole(@Param("roleName") String roleName);

    /** Возвращает количество активных пользователей. */
    @Query("SELECT COUNT(u) FROM User u WHERE u.isActive = true")
    long countActiveUsers();

    /** Возвращает количество пользователей с ролью ADMIN (для проверки «единственный админ»). */
    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE r.name = 'ROLE_ADMIN'")
    long countUsersWithAdminRole();
}

