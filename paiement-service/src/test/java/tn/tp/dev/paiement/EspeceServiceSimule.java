package tn.tp.dev.paiement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Petit serveur HTTP qui respecte le contrat de espece-service, pour tester sans le démarrer. */
public class EspeceServiceSimule implements AutoCloseable {

    private final HttpServer serveur;
    private final ExecutorService executeur = Executors.newCachedThreadPool();
    private volatile Integer codeImpose;
    private volatile String corpsImpose;
    private volatile long attenteMs;
    private volatile JsonNode derniereRequete;

    public EspeceServiceSimule() {
        try {
            serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        serveur.createContext("/api/especes/encaissements", this::traiter);
        serveur.setExecutor(executeur);
        serveur.start();
    }

    public String url() {
        return "http://127.0.0.1:" + serveur.getAddress().getPort();
    }

    public void repondre(int code, String corps) {
        corpsImpose = corps;
        codeImpose = code;
    }

    public void repondreNormalement() {
        codeImpose = null;
        attenteMs = 0;
    }

    public void attendre(long ms) {
        attenteMs = ms;
    }

    public JsonNode derniereRequete() {
        return derniereRequete;
    }

    private void traiter(HttpExchange echange) throws IOException {
        try (echange) {
            derniereRequete = new ObjectMapper().readTree(echange.getRequestBody());
            Thread.sleep(attenteMs);
            boolean suffisant = derniereRequete.get("montantRemis").decimalValue()
                    .compareTo(derniereRequete.get("montantDu").decimalValue()) >= 0;
            String corps = codeImpose != null ? corpsImpose : suffisant
                    ? "{\"id\":\"" + UUID.randomUUID() + "\",\"statut\":\"ENCAISSE\",\"motifRefus\":null,\"monnaieRendue\":0}"
                    : "{\"id\":\"" + UUID.randomUUID() + "\",\"statut\":\"REFUSE\",\"motifRefus\":\"MONTANT_INSUFFISANT\"}";
            byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().add("Content-Type", "application/json");
            echange.sendResponseHeaders(codeImpose != null ? codeImpose : 200, octets.length);
            echange.getResponseBody().write(octets);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        serveur.stop(0);
        executeur.shutdownNow();
    }
}
