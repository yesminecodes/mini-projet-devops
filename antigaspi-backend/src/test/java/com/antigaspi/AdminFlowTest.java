package com.antigaspi;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Module administrateur, codes promo, commission, remboursements, reversements, suspension, avis signalés. */
@SpringBootTest
@AutoConfigureMockMvc
class AdminFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    String call(MockHttpServletRequestBuilder req, String token, Object body, int expected) throws Exception {
        if (token != null) req.cookie(new Cookie("token", token));
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
    }

    String login(String email, String pw) throws Exception {
        var response = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "motDePasse", pw))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();
        return response.getCookie("token").getValue();
    }

    String admin() throws Exception {
        return login("admin@test.tn", "AdminPass123");
    }

    String register(String prefix, String role, Map<String, Object> commerce) throws Exception {
        String email = prefix + "-" + UUID.randomUUID() + "@test.tn";
        Map<String, Object> body = new HashMap<>(Map.of("nom", "Test", "prenom", "Utilisateur", "email", email, "motDePasse", "Secret123", "role", role));
        if (commerce != null) body.put("commerce", commerce);
        call(post("/api/auth/register"), null, body, 201);
        return email;
    }

    static long firstId(String body, String path) {
        List<Number> ids = JsonPath.read(body, path);
        return ids.get(0).longValue();
    }

    /** Publie une offre à 20 DT barrés, 10 DT réduits. */
    long publish(String shop, int quantite) throws Exception {
        Map<String, Object> o = Map.of("titre", "Pain du soir", "categorie", "Boulangerie", "prixInitial", 20, "prixReduit", 10,
                "quantite", quantite, "debut", "18:00", "fin", "19:00");
        return ((Number) JsonPath.read(call(post("/api/commercant/offres"), shop, o, 201), "$.id")).longValue();
    }

    @Test
    void reglesDAcces() throws Exception {
        String client = login(register("c", "CLIENT", null), "Secret123");
        call(get("/api/admin/stats"), null, null, 401);
        call(get("/api/admin/stats"), client, null, 403);
        call(get("/api/admin/stats"), admin(), null, 200);
        call(get("/api/categories"), null, null, 200); // publique
        call(get("/api/promotions/NIMPORTE"), null, null, 401);
    }

    @Test
    void promoRemboursementEtReversement() throws Exception {
        String adm = admin();
        String code = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        call(post("/api/admin/promotions"), adm, Map.of("code", code, "pourcentage", 25, "dateFin", "", "maxUtilisations", "1"), 201);
        call(post("/api/admin/promotions"), adm, Map.of("code", code, "pourcentage", 25), 409);
        call(post("/api/admin/promotions"), adm, Map.of("code", "a b", "pourcentage", 25), 400);

        String shopMail = register("shop", "COMMERCANT", Map.of("nom", "Boulangerie Admin", "adresse", "1 rue du Test"));
        String shop = login(shopMail, "Secret123");
        String client = login(register("client", "CLIENT", null), "Secret123");
        String client2 = login(register("client", "CLIENT", null), "Secret123");
        long offre = publish(shop, 5);

        // Commission 10 % puis code promo 25 % : 2 paniers à 10 DT = 20 DT, réduction 5 DT, total 15 DT
        call(put("/api/admin/parametres"), adm, Map.of("commissionPct", 10), 200);
        call(get("/api/promotions/" + code.toLowerCase()), client, null, 200);
        call(get("/api/promotions/INCONNU"), client, null, 404);
        String r = call(post("/api/reservations"), client, Map.of("offreId", offre, "quantite", 2, "modePaiement", "EN_LIGNE", "codePromo", code.toLowerCase()), 201);
        assertEquals(15.0, ((Number) JsonPath.read(r, "$.total")).doubleValue(), 0.001);
        assertEquals(5.0, ((Number) JsonPath.read(r, "$.reduction")).doubleValue(), 0.001);
        long id = ((Number) JsonPath.read(r, "$.id")).longValue();
        String codeRetrait = JsonPath.read(r, "$.codeRetrait");

        // Limite d'utilisation atteinte (1), puis libérée par l'annulation
        call(post("/api/reservations"), client2, Map.of("offreId", offre, "quantite", 1, "modePaiement", "SUR_PLACE", "codePromo", code), 409);
        String r2 = call(post("/api/reservations"), client2, Map.of("offreId", offre, "quantite", 1, "modePaiement", "SUR_PLACE"), 201);
        call(put("/api/reservations/" + ((Number) JsonPath.read(r2, "$.id")).longValue() + "/annulation"), client2, null, 200);

        // Changer la commission ne touche pas la commande déjà passée
        call(put("/api/admin/parametres"), adm, Map.of("commissionPct", 20), 200);
        call(put("/api/admin/parametres"), adm, Map.of("commissionPct", 80), 400);

        // Remboursement impossible avant le retrait ; possible après
        call(post("/api/reservations/" + id + "/remboursement"), client, Map.of("motif", "Panier abîmé"), 409);
        call(post("/api/commercant/retrait"), shop, Map.of("code", codeRetrait), 200);
        call(post("/api/reservations/" + id + "/remboursement"), client, Map.of("motif", "x"), 400);
        String demande = call(post("/api/reservations/" + id + "/remboursement"), client, Map.of("motif", "Panier abîmé"), 200);
        assertEquals("EN_ATTENTE", JsonPath.read(demande, "$.demandeRemboursement"));
        call(post("/api/reservations/" + id + "/remboursement"), client, Map.of("motif", "Panier abîmé"), 409);

        // Demande en attente : rien à reverser au commerçant
        String rev0 = call(get("/api/commercant/reversements"), shop, null, 200);
        assertEquals(0, (int) JsonPath.read(rev0, "$.aReverser.nbCommandes"));

        // Refus : la commande redevient payable. Commission figée à 10 % : 20 - 2 = 18 DT à reverser
        call(put("/api/admin/remboursements/" + id), adm, Map.of("decision", "REFUSEE"), 200);
        call(put("/api/admin/remboursements/" + id), adm, Map.of("decision", "ACCEPTEE"), 409); // déjà traitée
        String rev1 = call(get("/api/commercant/reversements"), shop, null, 200);
        assertEquals(1, (int) JsonPath.read(rev1, "$.aReverser.nbCommandes"));
        assertEquals(20.0, ((Number) JsonPath.read(rev1, "$.aReverser.brut")).doubleValue(), 0.001);
        assertEquals(18.0, ((Number) JsonPath.read(rev1, "$.aReverser.net")).doubleValue(), 0.001);

        Object commerceId = JsonPath.read(call(get("/api/commercant/commerce"), shop, null, 200), "$.id");
        String v = call(post("/api/admin/reversements"), adm, Map.of("commerceId", commerceId), 201);
        assertEquals(18.0, ((Number) JsonPath.read(v, "$.montant")).doubleValue(), 0.001);
        call(post("/api/admin/reversements"), adm, Map.of("commerceId", commerceId), 409); // jamais deux fois
        String rev2 = call(get("/api/commercant/reversements"), shop, null, 200);
        assertEquals(0, (int) JsonPath.read(rev2, "$.aReverser.nbCommandes"));
        assertEquals(1, ((List<?>) JsonPath.read(rev2, "$.historique")).size());
        call(post("/api/admin/reversements"), adm, Map.of("commerceId", 999999), 404);
    }

    @Test
    void remboursementAccepte() throws Exception {
        String adm = admin();
        String shop = login(register("shop", "COMMERCANT", Map.of("nom", "Café Admin", "adresse", "2 rue du Test")), "Secret123");
        String client = login(register("client", "CLIENT", null), "Secret123");
        long offre = publish(shop, 3);
        String r = call(post("/api/reservations"), client, Map.of("offreId", offre, "quantite", 1, "modePaiement", "SUR_PLACE"), 201);
        long id = ((Number) JsonPath.read(r, "$.id")).longValue();
        call(post("/api/commercant/retrait"), shop, Map.of("code", JsonPath.read(r, "$.codeRetrait")), 200);
        call(post("/api/reservations/" + id + "/remboursement"), client, Map.of("motif", "Pas conforme"), 200);
        assertTrue(((List<?>) JsonPath.read(call(get("/api/admin/remboursements?statut=EN_ATTENTE"), adm, null, 200), "$[?(@.id==" + id + ")]")).size() == 1);
        String ok = call(put("/api/admin/remboursements/" + id), adm, Map.of("decision", "ACCEPTEE"), 200);
        assertEquals("REMBOURSE", JsonPath.read(ok, "$.statutPaiement"));
        assertEquals(0, (int) JsonPath.read(call(get("/api/commercant/reversements"), shop, null, 200), "$.aReverser.nbCommandes"));
    }

    @Test
    void suspensionEtValidationDesCommerces() throws Exception {
        String adm = admin();
        String mail = register("shop", "COMMERCANT", Map.of("nom", "Traiteur Admin", "adresse", "3 rue du Test"));
        String shop = login(mail, "Secret123");
        long offre = publish(shop, 2);
        long commerceId = ((Number) JsonPath.read(call(get("/api/commercant/commerce"), shop, null, 200), "$.id")).longValue();
        long userId = firstId(call(get("/api/admin/utilisateurs"), adm, null, 200), "$[?(@.email=='" + mail + "')].id");

        // Suspension du compte : connexion refusée, jeton existant refusé, commerce masqué
        call(put("/api/admin/utilisateurs/" + userId + "/statut"), adm, Map.of("actif", false), 200);
        call(post("/api/auth/login"), null, Map.of("email", mail, "motDePasse", "Secret123"), 403);
        call(get("/api/commercant/offres"), shop, null, 401);
        call(post("/api/reservations"), shop, Map.of("offreId", offre, "quantite", 1, "modePaiement", "SUR_PLACE"), 401);
        assertEquals(0, ((List<?>) JsonPath.read(call(get("/api/offres"), null, null, 200), "$[?(@.id==" + offre + ")]")).size());

        // Réactivation : le commerce revient en ligne
        call(put("/api/admin/utilisateurs/" + userId + "/statut"), adm, Map.of("actif", true), 200);
        assertEquals(1, ((List<?>) JsonPath.read(call(get("/api/offres"), null, null, 200), "$[?(@.id==" + offre + ")]")).size());

        // Suspension / validation d'un commerce
        call(put("/api/admin/commerces/" + commerceId + "/statut"), adm, Map.of("statut", "SUSPENDU"), 200);
        assertEquals(0, ((List<?>) JsonPath.read(call(get("/api/offres"), null, null, 200), "$[?(@.id==" + offre + ")]")).size());
        call(put("/api/admin/commerces/" + commerceId + "/statut"), adm, Map.of("statut", "VALIDE"), 200);
        call(put("/api/admin/commerces/" + commerceId + "/statut"), adm, Map.of("statut", "NIMPORTE"), 400);

        // L'administrateur ne peut pas être suspendu
        long adminId = firstId(call(get("/api/admin/utilisateurs"), adm, null, 200), "$[?(@.role=='ADMIN')].id");
        call(put("/api/admin/utilisateurs/" + adminId + "/statut"), adm, Map.of("actif", false), 409);
    }

    @Test
    void avisSignalesCategoriesEtStats() throws Exception {
        String adm = admin();
        String shop = login(register("shop", "COMMERCANT", Map.of("nom", "Pâtisserie Admin", "adresse", "4 rue du Test")), "Secret123");
        String client = login(register("client", "CLIENT", null), "Secret123");
        long offre = publish(shop, 2);
        String r = call(post("/api/reservations"), client, Map.of("offreId", offre, "quantite", 1, "modePaiement", "EN_LIGNE"), 201);
        call(post("/api/commercant/retrait"), shop, Map.of("code", JsonPath.read(r, "$.codeRetrait")), 200);
        Object commerceId = JsonPath.read(r, "$.commerceId");
        long avisId = ((Number) JsonPath.read(call(post("/api/commerces/" + commerceId + "/avis"), client, Map.of("note", 1, "commentaire", "Nul"), 201), "$.id")).longValue();

        // Le commerçant signale, l'administrateur conserve puis supprime
        call(post("/api/commercant/avis/" + avisId + "/signalement"), shop, null, 200);
        assertTrue((boolean) JsonPath.read(call(get("/api/commercant/avis"), shop, null, 200), "$[0].signale"));
        assertEquals(1, ((List<?>) JsonPath.read(call(get("/api/admin/avis?signale=true"), adm, null, 200), "$[?(@.id==" + avisId + ")]")).size());
        call(put("/api/admin/avis/" + avisId + "/ignorer"), adm, null, 200);
        assertEquals(0, ((List<?>) JsonPath.read(call(get("/api/admin/avis?signale=true"), adm, null, 200), "$[?(@.id==" + avisId + ")]")).size());
        call(delete("/api/admin/avis/" + avisId), adm, null, 204);
        call(delete("/api/admin/avis/" + avisId), adm, null, 404);

        // Catégories : une catégorie désactivée n'est plus proposée ni acceptée
        String nom = "Cat" + UUID.randomUUID().toString().substring(0, 6);
        long catId = ((Number) JsonPath.read(call(post("/api/admin/categories"), adm, Map.of("nom", nom), 201), "$.id")).longValue();
        call(post("/api/admin/categories"), adm, Map.of("nom", nom.toUpperCase()), 409);
        assertTrue(call(get("/api/categories"), null, null, 200).contains(nom));
        call(put("/api/admin/categories/" + catId), adm, Map.of("actif", false), 200);
        assertFalse(call(get("/api/categories"), null, null, 200).contains(nom));
        Map<String, Object> o = Map.of("titre", "X", "categorie", nom, "prixInitial", 10, "prixReduit", 4, "quantite", 1, "debut", "18:00", "fin", "19:00");
        call(post("/api/commercant/offres"), shop, o, 400);

        // Statistiques globales
        String stats = call(get("/api/admin/stats"), adm, null, 200);
        assertTrue((int) JsonPath.read(stats, "$.repasSauves") >= 1);
        assertTrue(((Number) JsonPath.read(stats, "$.co2Evite")).doubleValue() >= 2.5);
    }
}
