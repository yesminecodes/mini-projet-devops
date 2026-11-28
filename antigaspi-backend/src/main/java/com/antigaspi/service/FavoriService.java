package com.antigaspi.service;

import com.antigaspi.domain.Commerce;
import com.antigaspi.domain.Favori;
import com.antigaspi.repository.CommerceRepository;
import com.antigaspi.repository.FavoriRepository;
import com.antigaspi.repository.OffreRepository;
import com.antigaspi.repository.UserRepository;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.CommerceView;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FavoriService {
    private final FavoriRepository favoris;
    private final CommerceRepository commerces;
    private final OffreRepository offres;
    private final UserRepository users;
    private final ViewMapper mapper;

    public FavoriService(FavoriRepository favoris, CommerceRepository commerces, OffreRepository offres,
                         UserRepository users, ViewMapper mapper) {
        this.favoris = favoris;
        this.commerces = commerces;
        this.offres = offres;
        this.users = users;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<CommerceView> list(Long clientId) {
        var ratings = mapper.ratings();
        return favoris.findByClientIdOrderByIdDesc(clientId).stream().map(f -> {
            Commerce c = f.getCommerce();
            var disponibles = offres.findDisponiblesByCommerce(c.getId()).stream().map(o -> mapper.offre(o, ratings)).toList();
            return mapper.commerce(c, ratings, disponibles);
        }).toList();
    }

    @Transactional
    public void add(Long clientId, Long commerceId) {
        Commerce c = commerces.findById(commerceId).orElseThrow(() -> ApiException.notFound("Ce commerce n'existe pas."));
        if (favoris.existsByClientIdAndCommerceId(clientId, commerceId)) return;
        Favori f = new Favori();
        f.setClient(users.getReferenceById(clientId));
        f.setCommerce(c);
        favoris.save(f);
    }

    @Transactional
    public void remove(Long clientId, Long commerceId) {
        favoris.deleteByClientIdAndCommerceId(clientId, commerceId);
    }
}
