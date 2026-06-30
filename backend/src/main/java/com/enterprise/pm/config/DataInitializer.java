package com.enterprise.pm.config;

import com.enterprise.pm.core.domain.Role;
import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            log.info("Base de données vide. Initialisation des utilisateurs par défaut...");

            // 1. Compte Administrateur
            User admin = User.builder()
                    .email("admin@enterprise.com")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .firstName("Super")
                    .lastName("Admin")
                    .role(Role.ADMIN)
                    .active(true)
                    .build();
            userRepository.save(admin);
            log.info("Compte Administrateur créé : admin@enterprise.com / admin123");

            // 2. Compte Employé
            User employee = User.builder()
                    .email("employee@enterprise.com")
                    .passwordHash(passwordEncoder.encode("employee123"))
                    .firstName("Jean")
                    .lastName("Employe")
                    .role(Role.EMPLOYEE)
                    .active(true)
                    .build();
            userRepository.save(employee);
            log.info("Compte Employé créé : employee@enterprise.com / employee123");

            // 3. Compte Chef de Projet
            User pm = User.builder()
                    .email("pm@enterprise.com")
                    .passwordHash(passwordEncoder.encode("pm123"))
                    .firstName("Marie")
                    .lastName("Manager")
                    .role(Role.PROJECT_MANAGER)
                    .active(true)
                    .build();
            userRepository.save(pm);
            log.info("Compte Chef de Projet créé : pm@enterprise.com / pm123");
        } else {
            log.info("La base de données contient déjà des utilisateurs. Initialisation ignorée.");
        }
    }
}
