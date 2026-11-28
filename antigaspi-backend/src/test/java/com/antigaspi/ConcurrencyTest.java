package com.antigaspi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Besoin non fonctionnel « stock à jour » : 8 clients réservent en même temps le dernier panier. */
@SpringBootTest
@AutoConfigureMockMvc
class ConcurrencyTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String send(String url, String token, Object body) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) req.cookie(new Cookie("token", token));
        var res = mvc.perform(req).andReturn().getResponse();
        return res.getStatus() + "|" + res.getContentAsString();
    }

    private String token(String role, Map<String, Object> commerce) throws Exception {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        Map<String, Object> body = new java.util.HashMap<>(Map.of("nom", "T", "prenom", "U", "email", email, "motDePasse", "Secret123", "role", role));
        if (commerce != null) body.put("commerce", commerce);
        send("/api/auth/register", null, body);
        return mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "motDePasse", "Secret123"))))
                .andReturn()
                .getResponse()
                .getCookie("token")
                .getValue();
    }

    @Test
    void unSeulClientObtientLeDernierPanier() throws Exception {
        String shop = token("COMMERCANT", Map.of("nom", "Shop", "adresse", "Rue"));
        String res = send("/api/commercant/offres", shop, Map.of("titre", "Dernier", "categorie", "Café", "prixInitial", 9,
                "prixReduit", 4, "quantite", 1, "debut", "18:00", "fin", "19:00"));
        long offre = ((Number) JsonPath.read(res.substring(res.indexOf('|') + 1), "$.id")).longValue();

        int n = 8;
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < n; i++) tokens.add(token("CLIENT", null));

        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (String t : tokens) {
            futures.add(pool.submit(() -> {
                go.await();
                String r = send("/api/reservations", t, Map.of("offreId", offre, "quantite", 1, "modePaiement", "SUR_PLACE"));
                if (r.startsWith("201")) ok.incrementAndGet();
                else if (r.startsWith("409")) refused.incrementAndGet();
                return null;
            }));
        }
        go.countDown();
        for (Future<?> f : futures) f.get(60, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, ok.get(), "un seul client obtient le panier");
        assertEquals(n - 1, refused.get(), "les autres reçoivent un refus 409");
    }
}
