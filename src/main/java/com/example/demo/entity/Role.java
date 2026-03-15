package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;

/**
 * Роль пользователя: USER, ADMIN или MANAGER. Связывается с пользователями через таблицу user_roles.
 */
@Entity
@Table(name = "roles")
@Data
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(unique = true, nullable = false)
    private RoleName name;

    /** Имена ролей в системе. */
    public enum RoleName {
        ROLE_USER,
        ROLE_ADMIN,
        ROLE_MANAGER
    }
}
