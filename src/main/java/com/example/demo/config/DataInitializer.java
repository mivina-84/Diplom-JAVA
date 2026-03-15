package com.example.demo.config;


import com.example.demo.entity.Role;
import com.example.demo.entity.User;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Создание ролей
        if (roleRepository.count() == 0) {
            Role adminRole = new Role();
            adminRole.setName(Role.RoleName.ROLE_ADMIN);

            Role userRole = new Role();
            userRole.setName(Role.RoleName.ROLE_USER);

            Role managerRole = new Role();
            managerRole.setName(Role.RoleName.ROLE_MANAGER);

            roleRepository.saveAll(Arrays.asList(adminRole, userRole, managerRole));
        }

        // Создание единственного администратора по умолчанию (только если в системе ещё нет ни одного админа)
        String adminEmail = "admin@hotelbooking.com";
        long adminCount = userRepository.countUsersWithAdminRole();
        if (adminCount == 0 && !userRepository.existsByEmail(adminEmail)) {
            User admin = new User();
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setFirstName("Admin");
            admin.setLastName("System");
            admin.setActive(true);

            Role adminRole = roleRepository.findByName(Role.RoleName.ROLE_ADMIN)
                    .orElseThrow(() -> new RuntimeException("Роль ADMIN не найдена"));
            admin.setRoles(Arrays.asList(adminRole));

            userRepository.save(admin);
            System.out.println("Администратор создан: admin@hotelbooking.com / admin123");
        }
    }
}