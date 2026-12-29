// Page « Suivre une commande » : tous les paiements d'une commande.

let minuterie = null;

async function chercher(commandeId, silencieux = false) {
  clearTimeout(minuterie);
  afficherErreur(null);
  try {
    const paiements = await appeler("GET", "?commandeId=" + encodeURIComponent(commandeId), undefined, { silencieux });
    $("message").textContent = paiements.length === 0
      ? "Aucun paiement pour cette commande. Vérifiez le numéro." : "";
    $("tickets").replaceChildren(...paiements.map((p) => {
      const ticket = el("article", { className: "ticket" });
      dessinerTicket(ticket, p);
      if (!["ACCEPTE", "ANNULE"].includes(p.statut)) {
        ticket.append(el("a", { href: "index.html#" + p.id, className: "reprendre", textContent: "Reprendre ce paiement" }));
      }
      return ticket;
    }));
    if (paiements.some((p) => p.statut === "EN_VERIFICATION")) {
      minuterie = setTimeout(() => chercher(commandeId, true), 2000);
    }
  } catch (e) {
    $("message").textContent = "";
    $("tickets").replaceChildren();
    afficherErreur(e.message);
  }
}

$("recherche").addEventListener("submit", (evenement) => {
  evenement.preventDefault();
  const commandeId = evenement.target.elements.commandeId.value.trim();
  if (!commandeId) return afficherErreur("Saisissez un numéro de commande.");
  history.replaceState(null, "", "?commande=" + encodeURIComponent(commandeId));
  chercher(commandeId);
});

const demandee = new URLSearchParams(location.search).get("commande");
if (demandee) {
  $("recherche").elements.commandeId.value = demandee;
  chercher(demandee);
}
