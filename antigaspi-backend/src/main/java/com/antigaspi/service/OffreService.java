package com.antigaspi.service;

import com.antigaspi.domain.Offre;
import com.antigaspi.repository.OffreRepository;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.OffreView;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OffreService {
    private final OffreRepository offres;
    private final ViewMapper mapper;

    public OffreService(OffreRepository offres, ViewMapper mapper) {
        this.offres = offres;
        this.mapper = mapper;
    }

    public List<OffreView> listPubliques() {
        var ratings = mapper.ratings();
        return offres.findPubliques().stream().map(o -> mapper.offre(o, ratings)).toList();
    }

    public OffreView get(Long id) {
        Offre o = offres.findWithCommerce(id).orElseThrow(() -> ApiException.notFound("Cette offre n'existe pas."));
        Map<Long, ViewMapper.Rating> ratings = mapper.ratingOf(o.getCommerce().getId());
        return mapper.offre(o, ratings);
    }
}
