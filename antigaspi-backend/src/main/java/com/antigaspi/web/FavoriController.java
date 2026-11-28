package com.antigaspi.web;

import com.antigaspi.config.AuthUser;
import com.antigaspi.service.FavoriService;
import com.antigaspi.web.Dtos.CommerceView;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/favoris")
public class FavoriController {
    private final FavoriService service;

    public FavoriController(FavoriService service) {
        this.service = service;
    }

    @GetMapping
    public List<CommerceView> list(@AuthenticationPrincipal AuthUser user) {
        return service.list(user.id());
    }

    @PostMapping("/{commerceId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> add(@AuthenticationPrincipal AuthUser user, @PathVariable Long commerceId) {
        service.add(user.id(), commerceId);
        return Map.of("commerceId", commerceId);
    }

    @DeleteMapping("/{commerceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal AuthUser user, @PathVariable Long commerceId) {
        service.remove(user.id(), commerceId);
    }
}
