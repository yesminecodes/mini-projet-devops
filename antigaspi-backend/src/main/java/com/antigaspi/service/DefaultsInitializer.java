package com.antigaspi.service;

import com.antigaspi.domain.*;
import com.antigaspi.repository.CategorieRepository;
import com.antigaspi.repository.ParametreRepository;
import com.antigaspi.repository.UserRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(0)
public class DefaultsInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DefaultsInitializer.class);

    private final CategorieRepository categories;
    private final ParametreRepository parametres;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;

    public DefaultsInitializer(CategorieRepository categories, ParametreRepository parametres, UserRepository users,
                               PasswordEncoder encoder, @Value("${app.admin.email:}") String adminEmail,
                               @Value("${app.admin.password:}") String adminPassword) {
        this.categories = categories;
        this.parametres = parametres;
        this.users = users;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categories.count() == 0) {
            List.of("Boulangerie", "Pâtisserie", "Restaurant", "Café").forEach(n -> categories.save(new Categorie(n)));
        }
        if (!parametres.existsById(Parametre.COMMISSION_PCT)) {
            parametres.save(new Parametre(Parametre.COMMISSION_PCT, ParametreService.DEFAULT_COMMISSION.toPlainString()));
        }
        if (!adminEmail.isBlank() && adminPassword.length() >= 8 && !users.existsByEmail(adminEmail.toLowerCase())) {
            User u = new User();
            u.setNom("Admin");
            u.setPrenom("Site");
            u.setEmail(adminEmail.trim().toLowerCase());
            u.setMotDePasse(encoder.encode(adminPassword));
            u.setRole(Role.ADMIN);
            users.save(u);
            log.info("Compte administrateur créé : {}", u.getEmail());
        }
    }
}
