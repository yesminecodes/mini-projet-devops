package com.antigaspi.service;

import com.antigaspi.config.AppProperties;
import com.antigaspi.domain.*;
import com.antigaspi.repository.*;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    static final String PASSWORD = "Demo1234";

    private final AppProperties props;
    private final UserRepository users;
    private final CommerceRepository commerces;
    private final OffreRepository offres;
    private final AvisRepository avis;
    private final PasswordEncoder encoder;
    private final PromotionRepository promotions;

    public DataSeeder(PromotionRepository promotions, AppProperties props, UserRepository users, CommerceRepository commerces, OffreRepository offres,
                      AvisRepository avis, PasswordEncoder encoder) {
        this.promotions = promotions;
        this.props = props;
        this.users = users;
        this.commerces = commerces;
        this.offres = offres;
        this.avis = avis;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.seedDemo() || commerces.count() > 0) return;

        User client = user("Ben Salah", "Amel", "22 123 456", "client@demo.tn", Role.CLIENT);
        user("Admin", "Site", "", "admin@demo.tn", Role.ADMIN);
        User m1 = user("Trabelsi", "Karim", "98 765 432", "commercant@demo.tn", Role.COMMERCANT);
        User[] others = new User[5];
        for (int i = 0; i < 5; i++) others[i] = user("Commerçant", "Démo " + (i + 3), "", "commercant" + (i + 3) + "@demo.tn", Role.COMMERCANT);

        Commerce c1 = commerce(m1, "Boulangerie Saveurs du Matin", "Avenue Habib Bourguiba, Nabeul", "6h - 20h", 36.4547, 10.7378);
        Commerce c2 = commerce(others[0], "Pâtisserie Dar Sucré", "Rue Farhat Hached, Nabeul", "7h - 21h", 36.4488, 10.7421);
        Commerce c3 = commerce(others[1], "Restaurant Le Jasmin", "Avenue Taieb Mhiri, Nabeul", "11h - 23h", 36.4602, 10.7299);
        Commerce c4 = commerce(others[2], "Café Mosaïque", "Place du 7 Novembre, Nabeul", "7h - 22h", 36.4439, 10.7352);
        Commerce c5 = commerce(others[3], "Boulangerie Le Fournil d'Or", "Route de Hammamet, Nabeul", "6h - 21h", 36.4381, 10.7569);
        Commerce c6 = commerce(others[4], "Traiteur Dar Zitouna", "Rue Hedi Chaker, Nabeul", "10h - 23h", 36.4697, 10.7461);

        offre(c1, "Sac de pains et viennoiseries", "Un assortiment de pains, croissants et viennoiseries du jour, préparé par le boulanger avec les invendus de la journée.", "Boulangerie", 10, 4, 8, 5, "18:30", "19:30", "Végétarien");
        offre(c2, "Assortiment de 6 pâtisseries", "Six pâtisseries variées (baklawa, makroud, gâteaux à la crème) mises de côté en fin de journée.", "Pâtisserie", 18, 8, 5, 3, "19:00", "20:00", "Végétarien");
        offre(c3, "Plat du jour et dessert", "Le plat du jour du restaurant et un dessert, à emporter dans une boîte.", "Restaurant", 16, 7, 6, 4, "21:00", "22:00", "Halal");
        offre(c4, "Croissants et boisson chaude", "Deux croissants et une boisson chaude au choix (café, thé ou chocolat).", "Café", 9, 4, 8, 6, "17:30", "18:30", "Végétarien");
        offre(c5, "Pizzas et mini-quiches du soir", "Part de pizza et mini-quiches de la journée, encore savoureuses réchauffées.", "Boulangerie", 14, 6, 4, 2, "20:00", "21:00", "Halal");
        offre(c6, "Couscous du jour (2 parts)", "Deux parts de couscous du jour avec légumes et viande.", "Restaurant", 20, 8, 5, 3, "21:30", "22:30", "Halal");
        offre(c1, "Panier sans gluten", "Cookies et cakes sans gluten préparés dans la journée.", "Pâtisserie", 12, 5, 4, 4, "19:30", "20:30", "Végétarien", "Sans gluten");

        User sami = user("Ben Ali", "Sami", "", "sami@demo.tn", Role.CLIENT);
        User ines = user("Karoui", "Ines", "", "ines@demo.tn", Role.CLIENT);
        User leila = user("Mansour", "Leila", "", "leila@demo.tn", Role.CLIENT);
        review(c1, sami, 5, "Très bon rapport qualité-prix, le boulanger est adorable.");
        review(c1, ines, 4, "Panier bien rempli, retrait rapide.");
        review(c2, sami, 5, "Pâtisseries délicieuses et fraîches.");
        review(c3, leila, 4, "Copieux, on a eu de quoi dîner à deux.");

        Promotion bienvenue = new Promotion();
        bienvenue.setCode("BIENVENUE10");
        bienvenue.setPourcentage(10);
        promotions.save(bienvenue);

        log.info("Données de démonstration créées (client {}).", client.getEmail());
    }

    private User user(String nom, String prenom, String tel, String email, Role role) {
        User u = new User();
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setTelephone(tel);
        u.setEmail(email);
        u.setMotDePasse(encoder.encode(PASSWORD));
        u.setRole(role);
        return users.save(u);
    }

    private Commerce commerce(User owner, String nom, String adresse, String horaires, double lat, double lng) {
        Commerce c = new Commerce();
        c.setNom(nom);
        c.setAdresse(adresse);
        c.setHoraires(horaires);
        c.setLat(lat);
        c.setLng(lng);
        c.setStatut(CommerceStatut.VALIDE);
        c.setCommercant(owner);
        return commerces.save(c);
    }

    private void offre(Commerce c, String titre, String desc, String cat, int initial, int reduit, int qte, int restant,
                       String debut, String fin, String... regime) {
        Offre o = new Offre();
        o.setCommerce(c);
        o.setTitre(titre);
        o.setDescription(desc);
        o.setCategorie(cat);
        o.setRegime(new java.util.ArrayList<>(List.of(regime)));
        o.setPrixInitial(BigDecimal.valueOf(initial).setScale(2));
        o.setPrixReduit(BigDecimal.valueOf(reduit).setScale(2));
        o.setQuantite(qte);
        o.setRestant(restant);
        o.setDebut(LocalTime.parse(debut));
        o.setFin(LocalTime.parse(fin));
        o.setStatut(OffreStatut.DISPONIBLE);
        offres.save(o);
    }

    private void review(Commerce c, User u, int note, String texte) {
        Avis a = new Avis();
        a.setCommerce(c);
        a.setClient(u);
        a.setNote(note);
        a.setCommentaire(texte);
        avis.save(a);
    }
}
