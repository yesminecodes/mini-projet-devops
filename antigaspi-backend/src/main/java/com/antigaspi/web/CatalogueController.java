package com.antigaspi.web;

import com.antigaspi.repository.CategorieRepository;
import com.antigaspi.service.PromotionService;
import com.antigaspi.web.Dtos.CategorieView;
import com.antigaspi.web.Dtos.PromoCheckView;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CatalogueController {
    private final CategorieRepository categories;
    private final PromotionService promotions;

    public CatalogueController(CategorieRepository categories, PromotionService promotions) {
        this.categories = categories;
        this.promotions = promotions;
    }

    @GetMapping("/categories")
    public List<CategorieView> categories() {
        return categories.findByActifTrueOrderByIdAsc().stream().map(c -> new CategorieView(c.getId(), c.getNom(), c.isActif())).toList();
    }

    @GetMapping("/promotions/{code}")
    public PromoCheckView promotion(@PathVariable String code) {
        var p = promotions.check(code);
        return new PromoCheckView(p.getCode(), p.getPourcentage());
    }
}
