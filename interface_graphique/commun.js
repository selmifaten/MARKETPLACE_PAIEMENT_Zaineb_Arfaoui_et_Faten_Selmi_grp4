// Partagé par les deux pages : appels à paiement-service, journal des échanges et ticket.

const API = "/api/paiements";

const STATUTS = {
  INITIE: "Créé",
  TYPE_CHOISI: "À confirmer",
  EN_VERIFICATION: "En vérification",
  ACCEPTE: "Accepté",
  REFUSE: "Refusé",
  ANNULE: "Annulé",
};

const TYPES = { CARTE: "Carte bancaire nationale", VIREMENT: "Virement", ESPECES: "Espèces" };

const MOTIFS = {
  CARTE_INCONNUE: "carte inconnue",
  CARTE_BLOQUEE: "carte bloquée",
  CARTE_EXPIREE: "carte expirée",
  CVV_INCORRECT: "CVV incorrect",
  COMPTE_INCONNU: "compte inconnu",
  TITULAIRE_INCORRECT: "le titulaire ne correspond pas au compte",
  SOLDE_INSUFFISANT: "solde insuffisant",
  MONTANT_INSUFFISANT: "montant remis insuffisant",
  PLAFOND_DEPASSE: "plafond des paiements en espèces dépassé",
};

const $ = (id) => document.getElementById(id);

/** Crée un élément. Le texte passe par textContent : une saisie n'est jamais lue comme du HTML. */
function el(balise, proprietes = {}, ...enfants) {
  const e = Object.assign(document.createElement(balise), proprietes);
  e.append(...enfants.filter((x) => x !== null && x !== undefined));
  return e;
}

class ErreurApi extends Error {
  constructor(message, code) {
    super(message);
    this.code = code;
  }
}

/** Appelle paiement-service. Lève une ErreurApi dont le message peut être montré au client. */
async function appeler(methode, chemin, corps, { silencieux = false } = {}) {
  const debut = performance.now();
  let reponse;
  let json = null;
  try {
    reponse = await fetch(API + chemin, {
      method: methode,
      headers: corps ? { "Content-Type": "application/json" } : {},
      body: corps ? JSON.stringify(corps) : undefined,
    });
    json = await reponse.json().catch(() => null);
  } catch {
    journaliser(methode, chemin, corps, 0, null, performance.now() - debut);
    throw new ErreurApi("paiement-service ne répond pas. Vérifiez qu'il est démarré, puis réessayez.", 0);
  }
  if (!silencieux || !reponse.ok) {
    journaliser(methode, chemin, corps, reponse.status, json, performance.now() - debut);
  }
  if (!reponse.ok) {
    throw new ErreurApi(json?.detail ?? `Erreur ${reponse.status} de paiement-service.`, reponse.status);
  }
  return json;
}

/** Le numéro de carte, l'IBAN et le CVV ne sont jamais affichés en entier. */
function masquer(corps) {
  const copie = { ...corps };
  for (const champ of ["numeroCarte", "iban"]) {
    if (copie[champ]) copie[champ] = "•••• " + String(copie[champ]).slice(-4);
  }
  if (copie.cvv) copie.cvv = "•••";
  return copie;
}

// Le journal est gardé dans l'onglet (sessionStorage) : il suit le client d'une page à l'autre.
const CLE_JOURNAL = "journal-paiement";
const TAILLE_JOURNAL = 200;
let pageQuittee = false;

function lireJournal() {
  try {
    return JSON.parse(sessionStorage.getItem(CLE_JOURNAL)) ?? [];
  } catch {
    return [];
  }
}

/** Seule la version masquée de la saisie est enregistrée. */
function journaliser(methode, chemin, corps, code, reponse, duree) {
  if (code === 0 && pageQuittee) return; // appel coupé par le changement de page, pas une panne
  const echange = { methode, chemin, corps: corps ? masquer(corps) : null, code, reponse, duree };
  try {
    sessionStorage.setItem(CLE_JOURNAL, JSON.stringify([...lireJournal(), echange].slice(-TAILLE_JOURNAL)));
  } catch {
    // stockage plein ou interdit : l'échange reste visible sur cette page
  }
  afficherEchange(echange);
}

function afficherEchange({ methode, chemin, corps, code, reponse, duree }) {
  $("journal-vide").hidden = true;
  const etat = code === 0 ? "aucune réponse" : String(code);
  const classe = code >= 200 && code < 300 ? "ok" : "ko";
  $("journal").prepend(el("li", {},
    el("details", {},
      el("summary", {},
        el("b", { textContent: methode }),
        el("span", { className: "chemin", textContent: API + chemin }),
        el("span", { className: "code " + classe, textContent: etat }),
        el("span", { className: "duree", textContent: Math.round(duree) + " ms" })),
      corps ? el("pre", { textContent: "Envoyé\n" + JSON.stringify(corps, null, 2) }) : null,
      el("pre", { textContent: "Reçu\n" + (reponse ? JSON.stringify(reponse, null, 2) : "rien") }))));
}

function restaurerJournal() {
  $("journal").replaceChildren();
  lireJournal().forEach(afficherEchange);
}

restaurerJournal();
for (const depart of ["beforeunload", "pagehide"]) {
  addEventListener(depart, () => { pageQuittee = true; });
}
addEventListener("pageshow", (evenement) => {
  pageQuittee = false;
  if (evenement.persisted) restaurerJournal(); // retour arrière : le navigateur ressort l'ancienne page
});

function montant(valeur, devise) {
  return new Intl.NumberFormat("fr-FR", {
    minimumFractionDigits: devise === "TND" ? 3 : 2,
    maximumFractionDigits: 3,
  }).format(valeur) + " " + devise;
}

function heure(date) {
  return new Date(date).toLocaleTimeString("fr-FR");
}

function ligne(nom, valeur) {
  return el("div", {}, el("dt", { textContent: nom }), el("dd", { textContent: valeur }));
}

/** Affiche un paiement sous forme de ticket de caisse. */
function dessinerTicket(zone, p) {
  if (!p) {
    zone.replaceChildren(el("p", { className: "ticket-vide", textContent: "Le ticket se remplit au fil du paiement." }));
    return;
  }
  const tentatives = p.tentatives.map((t, i) => {
    const suite = t.statut === "ACCEPTEE" ? "acceptée"
      : t.statut === "REFUSEE" ? "refusée : " + (MOTIFS[t.motifRefus] ?? t.motifRefus)
      : "en cours";
    return el("li", {},
      el("span", { textContent: `${i + 1}. ${TYPES[t.type]}, ${suite}` }),
      el("small", { textContent: heure(t.dateFin ?? t.dateDebut) + (t.referenceExterne ? " · réf. " + t.referenceExterne : "") }));
  });
  zone.replaceChildren(
    el("p", { className: "ticket-montant", textContent: montant(p.montant, p.devise) }),
    el("dl", {},
      ligne("Commande", p.commandeId),
      ligne("Client", p.clientId),
      ligne("Moyen", p.type ? TYPES[p.type] : "à choisir"),
      ligne("Créé à", heure(p.dateCreation))),
    ...(tentatives.length
      ? [el("h2", { textContent: tentatives.length > 1 ? "Tentatives" : "Tentative" }), el("ol", {}, ...tentatives)]
      : []),
    el("p", { className: "tampon " + p.statut, textContent: STATUTS[p.statut] }));
}

function afficherErreur(message) {
  $("erreur").textContent = message ?? "";
  $("erreur").hidden = !message;
}
