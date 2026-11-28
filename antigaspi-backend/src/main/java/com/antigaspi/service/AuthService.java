package com.antigaspi.service;

import com.antigaspi.config.JwtService;
import com.antigaspi.domain.*;
import com.antigaspi.repository.CommerceRepository;
import com.antigaspi.repository.UserRepository;
import com.antigaspi.config.AppProperties;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final double CENTER_LAT = 36.4513;
    private static final double CENTER_LNG = 10.7357;

    private final UserRepository users;
    private final CommerceRepository commerces;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final ViewMapper mapper;
    private final AppProperties props;

    public AuthService(UserRepository users, CommerceRepository commerces, PasswordEncoder encoder, JwtService jwt,
                       ViewMapper mapper, AppProperties props) {
        this.users = users;
        this.commerces = commerces;
        this.encoder = encoder;
        this.jwt = jwt;
        this.mapper = mapper;
        this.props = props;
    }

    @Transactional
    public void register(RegisterRequest req) {
        String nom = clean(req.nom());
        String prenom = clean(req.prenom());
        String email = clean(req.email()).toLowerCase();
        if (nom.isEmpty()) throw ApiException.badRequest("Saisissez votre nom.");
        if (prenom.isEmpty()) throw ApiException.badRequest("Saisissez votre prénom.");
        if (!EMAIL.matcher(email).matches()) throw ApiException.badRequest("Cette adresse email semble incomplète, par exemple nom@exemple.com.");
        String pw = req.motDePasse() == null ? "" : req.motDePasse();
        if (pw.length() < 8 || !pw.matches(".*[A-Za-z].*") || !pw.matches(".*\\d.*")) {
            throw ApiException.badRequest("Le mot de passe doit contenir au moins 8 caractères, avec au moins une lettre et un chiffre.");
        }
        String phone = clean(req.telephone());
        if (!phone.isEmpty() && !phone.replaceAll("\\s", "").matches("\\d{8}")) {
            throw ApiException.badRequest("Saisissez 8 chiffres pour le téléphone, par exemple 22 123 456.");
        }
        Role role = "COMMERCANT".equals(req.role()) ? Role.COMMERCANT : Role.CLIENT;
        CommerceInput ci = req.commerce();
        if (role == Role.COMMERCANT && (ci == null || clean(ci.nom()).isEmpty() || clean(ci.adresse()).isEmpty())) {
            throw ApiException.badRequest("Indiquez le nom et l'adresse du commerce.");
        }
        if (users.existsByEmail(email)) throw ApiException.conflict("Un compte existe déjà avec cette adresse email.");

        User u = new User();
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setTelephone(phone);
        u.setEmail(email);
        u.setMotDePasse(encoder.encode(pw));
        u.setRole(role);
        users.save(u);

        if (role == Role.COMMERCANT) {
            Commerce c = new Commerce();
            c.setNom(clean(ci.nom()));
            c.setAdresse(clean(ci.adresse()));
            c.setHoraires(clean(ci.horaires()));
            c.setLat(ci.lat() != null ? ci.lat() : CENTER_LAT + (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.04);
            c.setLng(ci.lng() != null ? ci.lng() : CENTER_LNG + (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.04);
            c.setStatut(props.commerceAutoValidation() ? CommerceStatut.VALIDE : CommerceStatut.EN_ATTENTE);
            c.setCommercant(u);
            commerces.save(c);
        }
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        String email = clean(req.email()).toLowerCase();
        User u = users.findByEmail(email).orElse(null);
        if (u == null || req.motDePasse() == null || !encoder.matches(req.motDePasse(), u.getMotDePasse())) {
            throw ApiException.unauthorized("Email ou mot de passe incorrect.");
        }
        if (!u.isActif()) throw ApiException.forbidden("Ce compte est suspendu. Contactez le support.");
        return new LoginResponse(jwt.generate(u), mapper.utilisateur(u));
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
    @Transactional(readOnly = true)
    public Object me(Long id) {
        User u = users.findById(id)
                .orElseThrow(() -> ApiException.unauthorized("Connectez-vous pour continuer."));
        if (!u.isActif()) throw ApiException.forbidden("Ce compte est suspendu. Contactez le support.");
        return mapper.utilisateur(u);   // same mapping as login
    }
}
