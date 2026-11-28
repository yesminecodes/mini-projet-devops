package com.antigaspi;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Parcours complet de l'API : inscription, offre, réservation, stock, annulation, retrait, avis, rôles. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    // ----- Utilitaires -----
    String call(MockHttpServletRequestBuilder req, String token, Object body, int expected) throws Exception {
        if (token != null) req.cookie(new Cookie("token", token));
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    String login(String email) throws Exception {
        var response = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "motDePasse", "Secret123"))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();
        return response.getCookie("token").getValue();
    }

    String email(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@test.tn";
    }

    String register(String email, String role, Map<String, Object> commerce) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "nom", "Test", "prenom", "Utilisateur", "email", email, "motDePasse", "Secret123", "role", role));
        if (commerce != null) body.put("commerce", commerce);
        call(post("/api/auth/register"), null, body, 201);
        return login(email);
    }

    String client() throws Exception {
        return register(email("client"), "CLIENT", null);
    }

    String merchant() throws Exception {
        return register(email("shop"), "COMMERCANT", Map.of("nom", "Boulangerie Test", "adresse", "1 rue du Test"));
    }

    long publish(String token, int quantite) throws Exception {
        Map<String, Object> o = Map.of("titre", "Pain du soir", "description", "Du pain", "categorie", "Boulangerie",
                "regime", List.of("Végétarien"), "prixInitial", 10, "prixReduit", 4, "quantite", quantite,
                "debut", "18:00", "fin", "19:00");
        String res = call(post("/api/commercant/offres"), token, o, 201);
        return ((Number) JsonPath.read(res, "$.id")).longValue();
    }

    Map<String, Object> reserve(long offreId, int quantite, String mode) {
        return Map.of("offreId", offreId, "quantite", quantite, "modePaiement", mode);
    }

    int publicCount(long offreId) throws Exception {
        String res = call(get("/api/offres"), null, null, 200);
        return ((List<?>) JsonPath.read(res, "$[?(@.id==" + offreId + ")]")).size();
    }

    // ----- Tests -----
    @Test
    void parcoursComplet() throws Exception {
        String shop = merchant();
        String amel = client();
        long offre = publish(shop, 3);
        assertEquals(1, publicCount(offre), "l'offre est visible sans connexion");

        // Réservation payée en ligne
        String r1 = call(post("/api/reservations"), amel, reserve(offre, 2, "EN_LIGNE"), 201);
        assertEquals("PAYE", JsonPath.read(r1, "$.statutPaiement"));
        assertTrue(((String) JsonPath.read(r1, "$.codeRetrait")).matches("AG-[A-Z0-9]{6}"));
        long id1 = ((Number) JsonPath.read(r1, "$.id")).longValue();

        // Stock : il ne reste qu'un panier
        String msg = call(post("/api/reservations"), amel, reserve(offre, 2, "SUR_PLACE"), 409);
        assertEquals("Il ne reste que 1 panier pour cette offre.", JsonPath.read(msg, "$.message"));

        // Annulation dans le délai de grâce : remboursée et remise en stock
        String annulee = call(put("/api/reservations/" + id1 + "/annulation"), amel, null, 200);
        assertEquals("ANNULEE", JsonPath.read(annulee, "$.statut"));
        assertEquals("REMBOURSE", JsonPath.read(annulee, "$.statutPaiement"));
        assertEquals(3, (int) JsonPath.read(call(get("/api/offres/" + offre), null, null, 200), "$.restant"));
        call(put("/api/reservations/" + id1 + "/annulation"), amel, null, 409); // déjà annulée

        // Tout réserver : l'offre devient épuisée et disparaît de la liste publique
        String r2 = call(post("/api/reservations"), amel, reserve(offre, 3, "SUR_PLACE"), 201);
        String code = JsonPath.read(r2, "$.codeRetrait");
        assertEquals("EPUISEE", JsonPath.read(call(get("/api/offres/" + offre), null, null, 200), "$.statut"));
        assertEquals(0, publicCount(offre));
        call(post("/api/reservations"), amel, reserve(offre, 1, "SUR_PLACE"), 409);

        // Avis impossible avant le retrait
        call(post("/api/commerces/" + JsonPath.read(r2, "$.commerceId") + "/avis"), amel, Map.of("note", 5), 403);

        // Retrait par le commerçant (code saisi en minuscules)
        String retrait = call(post("/api/commercant/retrait"), shop, Map.of("code", code.toLowerCase()), 200);
        assertEquals("RETIREE", JsonPath.read(retrait, "$.statut"));
        assertEquals("PAYE", JsonPath.read(retrait, "$.statutPaiement"));
        assertEquals("Ce code a déjà été utilisé.", JsonPath.read(call(post("/api/commercant/retrait"), shop, Map.of("code", code), 409), "$.message"));
        call(post("/api/commercant/retrait"), shop, Map.of("code", "AG-ZZZZZZ"), 404);

        // Avis après retrait : un seul avis par client, le nouveau remplace l'ancien
        Object commerceId = JsonPath.read(r2, "$.commerceId");
        call(post("/api/commerces/" + commerceId + "/avis"), amel, Map.of("note", 3, "commentaire", "Bien"), 201);
        call(post("/api/commerces/" + commerceId + "/avis"), amel, Map.of("note", 5, "commentaire", "Super"), 201);
        String avis = call(get("/api/commerces/" + commerceId + "/avis"), null, null, 200);
        assertEquals(1, ((List<?>) JsonPath.read(avis, "$")).size());
        assertEquals(5, (int) JsonPath.read(avis, "$[0].note"));
        call(post("/api/commerces/" + commerceId + "/avis"), amel, Map.of("note", 9), 400);

        // Statistiques commerçant : 3 paniers retirés à 4 DT
        String stats = call(get("/api/commercant/stats"), shop, null, 200);
        assertEquals(3, (int) JsonPath.read(stats, "$.paniersVendus"));
        assertEquals(12.0, ((Number) JsonPath.read(stats, "$.revenus")).doubleValue(), 0.001);

        // Historique client
        String mes = call(get("/api/reservations/me"), amel, null, 200);
        assertEquals(2, ((List<?>) JsonPath.read(mes, "$")).size());
    }

    @Test
    void annulationDOffreRembourseLesReservations() throws Exception {
        String shop = merchant();
        String amel = client();
        long offre = publish(shop, 5);
        String r = call(post("/api/reservations"), amel, reserve(offre, 2, "EN_LIGNE"), 201);
        long rid = ((Number) JsonPath.read(r, "$.id")).longValue();

        String res = call(put("/api/commercant/offres/" + offre + "/annulation"), shop, null, 200);
        assertEquals("ANNULEE", JsonPath.read(res, "$.statut"));
        assertEquals(1, (int) JsonPath.read(res, "$.reservationsAnnulees"));
        String apres = call(get("/api/reservations/" + rid), amel, null, 200);
        assertEquals("ANNULEE", JsonPath.read(apres, "$.statut"));
        assertEquals("REMBOURSE", JsonPath.read(apres, "$.statutPaiement"));
        assertEquals(0, publicCount(offre));
    }

    @Test
    void modificationDOffreRespecteLesPaniersDejaReserves() throws Exception {
        String shop = merchant();
        String amel = client();
        long offre = publish(shop, 5);
        call(post("/api/reservations"), amel, reserve(offre, 3, "SUR_PLACE"), 201);
        Map<String, Object> trop = Map.of("titre", "Pain", "categorie", "Boulangerie", "prixInitial", 10, "prixReduit", 4,
                "quantite", 2, "debut", "18:00", "fin", "19:00");
        call(put("/api/commercant/offres/" + offre), shop, trop, 409);
        Map<String, Object> ok = Map.of("titre", "Pain", "categorie", "Boulangerie", "prixInitial", 10, "prixReduit", 4,
                "quantite", 4, "debut", "18:00", "fin", "19:00");
        String res = call(put("/api/commercant/offres/" + offre), shop, ok, 200);
        assertEquals(1, (int) JsonPath.read(res, "$.restant"));
    }

    @Test
    void validationsDeLOffre() throws Exception {
        String shop = merchant();
        Map<String, Object> base = Map.of("titre", "Pain", "categorie", "Boulangerie", "prixInitial", 10, "prixReduit", 4,
                "quantite", 2, "debut", "18:00", "fin", "19:00");
        Object[][] invalides = {{"titre", ""}, {"categorie", "Autre"}, {"prixReduit", 12}, {"quantite", 0}, {"fin", "17:00"}, {"debut", "abc"}};
        for (Object[] bad : invalides) {
            Map<String, Object> o = new java.util.HashMap<>(base);
            o.put((String) bad[0], bad[1]);
            call(post("/api/commercant/offres"), shop, o, 400);
        }
    }

    @Test
    void rolesEtAuthentification() throws Exception {
        String shop = merchant();
        String amel = client();
        call(get("/api/reservations/me"), null, null, 401);
        call(get("/api/commercant/offres"), amel, null, 403);
        call(post("/api/reservations"), shop, reserve(1, 1, "SUR_PLACE"), 403);
        call(get("/api/admin/stats"), amel, null, 403);
        call(get("/api/offres"), "jeton-invalide", null, 200); // route publique : un mauvais jeton est ignoré
        call(get("/api/reservations/me"), "jeton-invalide", null, 401);

        // On ne peut pas s'inscrire en administrateur
        String mail = email("pirate");
        call(post("/api/auth/register"), null, Map.of("nom", "A", "prenom", "B", "email", mail, "motDePasse", "Secret123", "role", "ADMIN"), 201);
        String login = call(post("/api/auth/login"), null, Map.of("email", mail, "motDePasse", "Secret123"), 200);
        assertEquals("CLIENT", JsonPath.read(login, "$.utilisateur.role"));
    }

    @Test
    void inscriptionEtConnexion() throws Exception {
        String mail = email("dup");
        Map<String, Object> body = Map.of("nom", "A", "prenom", "B", "email", mail, "motDePasse", "Secret123");
        call(post("/api/auth/register"), null, body, 201);
        call(post("/api/auth/register"), null, body, 409);
        call(post("/api/auth/register"), null, Map.of("nom", "A", "prenom", "B", "email", email("x"), "motDePasse", "court"), 400);
        call(post("/api/auth/register"), null, Map.of("nom", "A", "prenom", "B", "email", "pas-un-email", "motDePasse", "Secret123"), 400);
        call(post("/api/auth/register"), null, Map.of("nom", "A", "prenom", "B", "email", email("shop"), "motDePasse", "Secret123", "role", "COMMERCANT"), 400);
        call(post("/api/auth/login"), null, Map.of("email", mail, "motDePasse", "mauvais1"), 401);
        call(post("/api/auth/login"), null, Map.of("email", "inconnu@test.tn", "motDePasse", "Secret123"), 401);
    }

    @Test
    void favoris() throws Exception {
        String shop = merchant();
        String amel = client();
        long offre = publish(shop, 2);
        Object commerceId = JsonPath.read(call(get("/api/offres/" + offre), null, null, 200), "$.commerce.id");
        call(post("/api/favoris/" + commerceId), amel, null, 201);
        call(post("/api/favoris/" + commerceId), amel, null, 201); // idempotent
        String list = call(get("/api/favoris"), amel, null, 200);
        assertEquals(1, ((List<?>) JsonPath.read(list, "$")).size());
        assertEquals(1, ((List<?>) JsonPath.read(list, "$[0].offres")).size());
        call(delete("/api/favoris/" + commerceId), amel, null, 204);
        assertEquals(0, ((List<?>) JsonPath.read(call(get("/api/favoris"), amel, null, 200), "$")).size());
    }

    @Test
    void photos() throws Exception {
        String shop = merchant();
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1};
        String res = mvc.perform(multipart("/api/commercant/photos")
                        .file(new MockMultipartFile("fichier", "p.jpg", "image/jpeg", jpeg))
                        .cookie(new Cookie("token", shop)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(res, "$.url");
        assertTrue(url.contains("/api/photos/"));
        String path = url.substring(url.indexOf("/api/photos/"));
        mvc.perform(get(path)).andExpect(status().isOk());

        // Un fichier qui n'est pas une image est refusé, même avec une extension .jpg
        mvc.perform(multipart("/api/commercant/photos")
                        .file(new MockMultipartFile("fichier", "x.jpg", "image/jpeg", "pas une image".getBytes()))
                        .cookie(new Cookie("token", shop)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/photos/..%2Fsecret.jpg")).andExpect(status().is4xxClientError());
    }
}
