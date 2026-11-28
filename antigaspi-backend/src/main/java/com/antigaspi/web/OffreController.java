package com.antigaspi.web;

import com.antigaspi.service.OffreService;
import com.antigaspi.web.Dtos.OffreView;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/offres")
public class OffreController {
    private final OffreService offres;

    public OffreController(OffreService offres) {
        this.offres = offres;
    }

    @GetMapping
    public List<OffreView> list() {
        return offres.listPubliques();
    }

    @GetMapping("/{id}")
    public OffreView get(@PathVariable Long id) {
        return offres.get(id);
    }
}
