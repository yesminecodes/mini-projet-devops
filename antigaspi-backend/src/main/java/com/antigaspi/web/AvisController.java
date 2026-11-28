package com.antigaspi.web;

import com.antigaspi.config.AuthUser;
import com.antigaspi.service.AvisService;
import com.antigaspi.web.Dtos.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/commerces/{commerceId}/avis")
public class AvisController {
    private final AvisService service;

    public AvisController(AvisService service) {
        this.service = service;
    }

    @GetMapping
    public List<AvisView> list(@PathVariable Long commerceId) {
        return service.list(commerceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AvisView publier(@AuthenticationPrincipal AuthUser user, @PathVariable Long commerceId, @RequestBody AvisRequest req) {
        return service.publier(user.id(), commerceId, req);
    }
}
