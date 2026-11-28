export const REGIMES = [
  "Végétarien",
  "Végan",
  "Halal",
  "Sans gluten",
  "Sans lactose",
];

export const SHOWCASE = [
  {
    id: 1,
    titre: "Pain du soir",
    categorie: "Boulangerie",
    regime: ["Végétarien"],
    prixInitial: 10,
    prixReduit: 4,
    restant: 3,
    debut: "18:00",
    fin: "19:00",
    commerce: { nom: "Boulangerie Test", adresse: "1 rue du Test" },
  },
  {
    id: 2,
    titre: "Panier surprise",
    categorie: "Épicerie",
    regime: [],
    prixInitial: 20,
    prixReduit: 10,
    restant: 2,
    debut: "19:00",
    fin: "20:00",
    commerce: { nom: "Café Test", adresse: "2 rue du Test" },
  },
];