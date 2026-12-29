// Page « Payer » : quatre écrans, dans l'ordre du use case « Confirmer paiement ».

const DESCRIPTIONS = {
  CARTE: ["Réponse immédiate de la banque", "gRPC"],
  VIREMENT: ["Vérification en quelques secondes", "Kafka"],
  ESPECES: ["À la caisse, 3 000 TND au plus", "REST"],
};

// Comptes fictifs connus des systèmes de vérification simulés.
const carte = (numeroCarte) => ({ numeroCarte, titulaire: "Client Test", expiration: "12/2030", cvv: "123" });
const EXEMPLES = {
  CARTE: {
    "Carte acceptée": () => carte("4242424242424242"),
    "Solde insuffisant": () => carte("4000000000009995"),
    "Carte bloquée": () => carte("4000000000000002"),
    "Numéro mal formé": () => carte("4242424242424241"),
  },
  VIREMENT: {
    "Virement accepté": () => ({ iban: "TN5910006035183598478831", titulaire: "Client Test" }),
    "Solde insuffisant": () => ({ iban: "TN1408006000671012345678", titulaire: "Client Test" }),
    "Mauvais titulaire": () => ({ iban: "TN5910006035183598478831", titulaire: "Autre Personne" }),
  },
  ESPECES: {
    "Montant suffisant": () => ({ nomPayeur: "Client Test", montantRemis: Math.ceil(paiement.montant / 50 + 0.01) * 50 }),
    "Montant insuffisant": () => ({ nomPayeur: "Client Test", montantRemis: paiement.montant / 2 }),
  },
};

let paiement = null;
let saisie = null; // gardée en mémoire seulement, pour pouvoir confirmer à nouveau après une panne
let suivi = null;

const nombre = (texte) => texte.trim().replace(/\s/g, "").replace(",", ".");

function montrer(ecran) {
  for (const e of document.querySelectorAll(".scene .ecran")) e.hidden = e.id !== ecran;
}

function definir(p) {
  paiement = p;
  dessinerTicket($("ticket"), p);
  history.replaceState(null, "", p ? "#" + p.id : location.pathname);
}

/** Exécute une action en bloquant les boutons, pour éviter les doubles clics. */
async function agir(action) {
  const boutons = [...document.querySelectorAll(".scene button")].filter((b) => !b.disabled);
  boutons.forEach((b) => (b.disabled = true));
  afficherErreur(null);
  try {
    await action();
  } catch (e) {
    if (!(e instanceof ErreurApi)) console.error(e);
    afficherErreur(e instanceof ErreurApi ? e.message : "Une erreur inattendue s'est produite. Rechargez la page.");
  } finally {
    boutons.forEach((b) => (b.disabled = false));
  }
}

// ---- Ecran 1 : la commande

function nouvelleCommande() {
  clearTimeout(suivi);
  saisie = null;
  definir(null);
  afficherErreur(null);
  $("ecran-commande").elements.commandeId.value = "CMD-" + Date.now().toString(36).toUpperCase();
  montrer("ecran-commande");
}

$("ecran-commande").addEventListener("submit", (evenement) => {
  evenement.preventDefault();
  const f = evenement.target.elements;
  agir(async () => {
    const valeur = nombre(f.montant.value);
    if (!/^\d+(\.\d+)?$/.test(valeur)) throw new ErreurApi("Le montant doit être un nombre, par exemple 120 ou 49,900.", 400);
    try {
      definir(await appeler("POST", "", {
        commandeId: f.commandeId.value.trim(), clientId: f.clientId.value.trim(), montant: valeur, devise: "TND",
      }));
    } catch (e) {
      if (e.code === 409) throw new ErreurApi("Cette commande a déjà un paiement. Retrouvez-le dans « Suivre une commande ».", 409);
      throw e;
    }
    await ecranType();
  });
});

// ---- Ecran 2 : le type de paiement

async function ecranType() {
  const types = await appeler("GET", "/types");
  $("types").replaceChildren(...types.map(({ type, libelle }) => {
    const [texte, protocole] = DESCRIPTIONS[type] ?? ["", ""];
    const bouton = el("button", { type: "button", className: "type" },
      el("strong", { textContent: libelle }),
      el("span", { textContent: texte }),
      el("small", { textContent: protocole }));
    bouton.addEventListener("click", () => agir(async () => {
      definir(await appeler("PUT", `/${paiement.id}/type`, { type }));
      saisie = null;
      await ecranInfos();
    }));
    return bouton;
  }));
  montrer("ecran-type");
}

// ---- Ecran 3 : les informations. Le formulaire est construit avec les champs demandés par le service.

async function ecranInfos() {
  const champs = await appeler("GET", `/${paiement.id}/champs`);
  $("titre-infos").textContent = TYPES[paiement.type];
  $("champs").replaceChildren(...champs.map(({ nom, libelle, format }) => {
    const chiffres = /chiffres|MM/.test(format);
    const entree = el("input", { name: nom, required: true, autocomplete: "off", spellcheck: false, maxLength: 255 });
    if (chiffres) entree.inputMode = "numeric";
    if (format === "nombre") entree.inputMode = "decimal";
    if (format !== "texte" && format !== "nombre") entree.placeholder = format;
    return el("label", {}, libelle + " ", entree);
  }));
  $("exemples").replaceChildren(el("span", { textContent: "Remplir avec un exemple" }),
    ...Object.entries(EXEMPLES[paiement.type] ?? {}).map(([nom, valeurs]) => {
      const b = el("button", { type: "button", textContent: nom });
      b.addEventListener("click", () => {
        for (const [champ, v] of Object.entries(valeurs())) $("ecran-infos").elements[champ].value = String(v).replace(/^(\d+)\.(\d+)$/, "$1,$2");
        afficherErreur(null);
      });
      return b;
    }));
  // Pendant une vérification, le domaine interdit de changer de type.
  $("changer-type").hidden = paiement.statut === "EN_VERIFICATION";
  montrer("ecran-infos");
}

$("changer-type").addEventListener("click", () => agir(ecranType));

$("ecran-infos").addEventListener("submit", (evenement) => {
  evenement.preventDefault();
  const valeurs = Object.fromEntries(new FormData(evenement.target));
  if (valeurs.numeroCarte) valeurs.numeroCarte = valeurs.numeroCarte.replace(/\s/g, "");
  if (valeurs.iban) valeurs.iban = valeurs.iban.replace(/\s/g, "");
  if (valeurs.montantRemis) valeurs.montantRemis = nombre(valeurs.montantRemis);
  agir(() => confirmer(valeurs));
});

async function confirmer(valeurs) {
  clearTimeout(suivi);
  $("bouton-confirmer").textContent = "Vérification en cours…";
  try {
    definir(await appeler("POST", `/${paiement.id}/confirmation`, valeurs));
    saisie = valeurs;
    ecranResultat();
  } catch (e) {
    if (e.code !== 503) throw e; // saisie refusée : le client reste sur le formulaire
    saisie = valeurs;
    definir(await appeler("GET", `/${paiement.id}`));
    ecranResultat(true);
  } finally {
    $("bouton-confirmer").textContent = "Confirmer le paiement";
  }
}

// ---- Ecran 4 : le résultat

function ecranResultat(indisponible = false) {
  const p = paiement;
  const derniere = p.tentatives.at(-1);
  const boutons = [];
  const bouton = (texte, action, principal) => {
    const b = el("button", { type: "button", textContent: texte, className: principal ? "principal" : "discret" });
    b.addEventListener("click", action);
    boutons.push(b);
  };
  const reconfirmer = () => agir(() => (saisie ? confirmer(saisie) : ecranInfos()));
  let titre;
  let texte;
  $("attente").hidden = true;

  if (p.statut === "ACCEPTE") {
    titre = "Paiement accepté";
    texte = `${montant(p.montant, p.devise)} réglés par ${TYPES[p.type].toLowerCase()}.`;
    if (p.type === "ESPECES" && saisie) {
      texte += ` Monnaie à rendre : ${montant(Number(saisie.montantRemis) - p.montant, p.devise)}.`;
    }
    bouton("Payer une autre commande", nouvelleCommande, true);
  } else if (p.statut === "REFUSE") {
    titre = "Paiement refusé";
    texte = `Motif : ${MOTIFS[derniere.motifRefus] ?? derniere.motifRefus}. Rien n'a été débité.`;
    bouton("Choisir un autre moyen de paiement", () => agir(ecranType), true);
    bouton("Annuler le paiement", annuler);
  } else if (p.statut === "ANNULE") {
    titre = "Paiement annulé";
    texte = "La commande peut être payée à nouveau.";
    bouton("Payer une autre commande", nouvelleCommande, true);
  } else if (indisponible || p.type !== "VIREMENT") {
    titre = "Le service ne répond pas";
    texte = "Le résultat n'est pas encore connu. Confirmez à nouveau quand le service sera revenu : la même tentative est reprise, vous ne paierez pas deux fois.";
    bouton("Confirmer à nouveau", reconfirmer, true);
  } else {
    titre = "Virement en vérification";
    texte = "La banque vérifie le compte. Cette page se met à jour toute seule.";
    $("attente").hidden = false;
    bouton("Confirmer à nouveau", reconfirmer);
    suivre(p.id);
  }
  $("titre-resultat").textContent = titre;
  $("texte-resultat").textContent = texte;
  $("actions-resultat").replaceChildren(...boutons);
  montrer("ecran-resultat");
}

/** Interroge le service chaque seconde jusqu'au résultat du virement. */
function suivre(id) {
  clearTimeout(suivi);
  suivi = setTimeout(async () => {
    try {
      const p = await appeler("GET", "/" + id, undefined, { silencieux: true });
      if (paiement?.id !== id) return;
      afficherErreur(null);
      if (p.statut === "EN_VERIFICATION") return suivre(id);
      await appeler("GET", "/" + id).then(definir); // la réponse finale apparaît dans le journal
      ecranResultat();
    } catch (e) {
      if (paiement?.id !== id) return;
      afficherErreur(e.message);
      if (e.code !== 404) suivre(id);
    }
  }, 1000);
}

function annuler() {
  agir(async () => {
    definir(await appeler("POST", `/${paiement.id}/annulation`));
    ecranResultat();
  });
}

document.querySelector("[data-action=annuler]").addEventListener("click", annuler);

/** L'adresse contient l'identifiant du paiement : on peut recharger la page ou revenir depuis le suivi. */
async function ouvrir() {
  clearTimeout(suivi);
  const id = location.hash.slice(1);
  if (!id) return nouvelleCommande();
  await agir(async () => {
    try {
      definir(await appeler("GET", "/" + encodeURIComponent(id)));
    } catch (e) {
      nouvelleCommande();
      throw e.code === 404 || e.code === 400 ? new ErreurApi("Ce paiement n'existe plus : la base est vidée à chaque redémarrage du service.", e.code) : e;
    }
    if (paiement.statut === "INITIE") await ecranType();
    else if (paiement.statut === "TYPE_CHOISI") await ecranInfos();
    else ecranResultat();
  });
}

window.addEventListener("hashchange", ouvrir);
ouvrir();
