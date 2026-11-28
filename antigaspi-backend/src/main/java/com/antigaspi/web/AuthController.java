package com.antigaspi.web;

import com.antigaspi.config.AuthUser;
import com.antigaspi.service.AuthService;
import com.antigaspi.web.Dtos.*;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final boolean cookieSecure;
    private final Duration cookieMaxAge;

    public AuthController(AuthService auth,
                          @Value("${app.cookie.secure}") boolean cookieSecure,
                          @Value("${app.jwt.expiration}") Duration cookieMaxAge) {
        this.auth = auth;
        this.cookieSecure = cookieSecure;
        this.cookieMaxAge = cookieMaxAge;
    }

    @PostMapping("/register")
    public ResponseEntity<MessageView> register(@RequestBody RegisterRequest req) {
        auth.register(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(new MessageView("Compte créé."));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest req) {
        LoginResponse res = auth.login(req);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(res.token(), cookieMaxAge).toString())   // ADAPT: token accessor
                .body(Map.of("utilisateur", res.utilisateur()));                                // ADAPT: user accessor
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        var principal = (AuthUser) authentication.getPrincipal();   // ADAPT: the type returned by jwt.parse(...)
        return Map.of("utilisateur", auth.me(principal.id()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from("token", value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }
}