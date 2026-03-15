package com.example.demo.repository;

import com.example.demo.entity.Role;
import com.example.demo.entity.Role.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Репозиторий ролей. Используется при создании пользователей и проверке прав.
 */
@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    /** Возвращает роль по имени (ROLE_USER, ROLE_ADMIN, ROLE_MANAGER). */
    Optional<Role> findByName(RoleName name);
}

