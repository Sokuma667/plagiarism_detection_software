package ibam.miage.demo.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class PythonNlpClient {

    private final WebClient webClient;
    
    // Limitation des appels concurrents pour ne pas saturer le service Python
    private final Semaphore semaphore = new Semaphore(4);
    
    @Value("${app.python-service.base-url}")
    private String baseUrl;

    public PythonNlpClient(WebClient webClient) {
        this.webClient = webClient;
    }

    /**
     * Détecte si le texte est généré par IA via le microservice Python.
     */
    public Double classifyText(String text) {
        try {
            Map<String, String> body = Map.of("text", text);

            Map<String, Object> response = webClient.post()
                    .uri(baseUrl + "/detect-ai")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                    .timeout(Duration.ofSeconds(35))
                    .block();

            if (response != null && response.containsKey("confidence")) {
                return ((Number) response.get("confidence")).doubleValue();
            }
        } catch (Exception e) {
            log.error("Erreur Python service classifier: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Calcule la similarité sémantique entre deux textes via le microservice Python.
     */
    public Double computeSimilarity(String source, String candidate) {
        if (!tryAcquire()) return 0.0;
        try {
            Map<String, Object> body = Map.of(
                    "source_sentence", source,
                    "sentences", List.of(candidate)
            );

            List<Double> scores = webClient.post()
                    .uri(baseUrl + "/similarity")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<Double>>() {})
                    .timeout(Duration.ofSeconds(45))
                    .retry(2)
                    .onErrorReturn(List.of(0.0))
                    .block();

            Double score = (scores != null && !scores.isEmpty()) ? scores.get(0) : 0.0;
            return score;
        } catch (Exception e) {
            log.error("Erreur Python similarity: {}", e.getMessage());
        } finally {
            semaphore.release();
        }
        return 0.0;
    }

    private boolean tryAcquire() {
        try {
            // Attendre qu'un slot se libère dans le service Python (max 30s)
            if (semaphore.tryAcquire(30, TimeUnit.SECONDS)) {
                return true;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.warn("⏳ File d'attente Python saturée, retour score 0 par défaut");
        return false;
    }

    /**
     * Génère des fingerprints (Winnowing) via le microservice Python.
     */
    public List<Long> generateFingerprints(String text) {
        try {
            Map<String, Object> body = Map.of("text", text);

            Map<String, Object> response = webClient.post()
                    .uri(baseUrl + "/fingerprint")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                    .timeout(Duration.ofSeconds(30))
                    .block();

            if (response != null && response.containsKey("fingerprints")) {
                return (List<Long>) response.get("fingerprints");
            }
        } catch (Exception e) {
            log.error("Erreur Python service fingerprinting: {}", e.getMessage());
        }
        return List.of();
    }

    /**
     * Calcule la meilleure similarité entre un chunk et une fenêtre glissante via le microservice Python.
     */
    public Double computeWindowedSimilarity(String chunk, String targetText) {
        if (!tryAcquire()) return 0.0;
        try {
            Map<String, String> body = Map.of(
                    "chunk", chunk,
                    "target", targetText
            );

            Map<String, Object> response = webClient.post()
                    .uri(baseUrl + "/similarity/windowed")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                    .timeout(Duration.ofSeconds(60))
                    .retry(1)
                    .block();

            if (response != null && response.containsKey("similarity")) {
                return ((Number) response.get("similarity")).doubleValue();
            }
        } catch (Exception e) {
            log.error("Erreur Python windowed similarity: {}", e.getMessage());
        } finally {
            semaphore.release();
        }
        return 0.0;
    }

    /**
     * Extrait le thème principal d'un document via le microservice Python.
     * Utilisé pour construire une requête SerpAPI pertinente.
     */
    public String extractTheme(String text) {
        try {
            Map<String, String> body = Map.of(
                "text", text.substring(0, Math.min(text.length(), 3000))
            );

            Map<String, Object> response = webClient.post()
                .uri(baseUrl + "/extract-theme")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .timeout(Duration.ofSeconds(10))
                .block();

            return response != null && response.containsKey("theme")
                ? (String) response.get("theme")
                : "";

        } catch (Exception e) {
            log.error("❌ Erreur extraction thème: {}", e.getMessage());
            return "";
        }
    }
}



