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

@Component
@Slf4j
public class HuggingFaceClient {

    private final WebClient webClient;

    @Value("${app.huggingface.api-key}")
    private String apiKey;

    @Value("${app.huggingface.base-url}")
    private String baseUrl;

    @Value("${app.huggingface.ai-detector-model}")
    private String detectorModel;

    @Value("${app.huggingface.similarity-model}")
    private String similarityModel;

    public HuggingFaceClient(WebClient webClient) {
        this.webClient = webClient;
    }

    /**
     * Détecte si le texte est généré par IA.
     * Retourne la confiance (score pour le label AI).
     */
    public Double classifyText(String text) {
        try {
            // Le modèle attend un texte, on le tronque si besoin pour éviter les erreurs d'entrée trop longue
            String input = text.substring(0, Math.min(1500, text.length()));
            Map<String, String> body = Map.of("inputs", input);

            List<List<Map<String, Object>>> response = webClient.post()
                    .uri(baseUrl + "/" + detectorModel)
                    .header("Authorization", "Bearer " + apiKey)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<List<Map<String, Object>>>>() {})
                    .timeout(Duration.ofSeconds(30))
                    .block();

            if (response != null && !response.isEmpty() && !response.get(0).isEmpty()) {
                // Le modèle peut retourner "LABEL_1" ou "AI" selon la version
                return response.get(0).stream()
                        .filter(r -> "LABEL_1".equals(r.get("label")) || "AI".equals(r.get("label")) || "Fake".equals(r.get("label")))
                        .mapToDouble(r -> ((Number) r.get("score")).doubleValue())
                        .findFirst()
                        .orElse(0.5);
            }
        } catch (Exception e) {
            log.error("Erreur HuggingFace classifier: {}", e.getMessage());
        }
        return 0.5;
    }

    /**
     * Calcule la similarité sémantique entre deux textes.
     */
    public Double computeSimilarity(String source, String candidate) {
        try {
            Map<String, Object> body = Map.of(
                    "inputs", Map.of(
                            "source_sentence", source,
                            "sentences", List.of(candidate)
                    )
            );

            List<Double> scores = webClient.post()
                    .uri(baseUrl + "/" + similarityModel)
                    .header("Authorization", "Bearer " + apiKey)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<Double>>() {})
                    .timeout(Duration.ofSeconds(20))
                    .onErrorReturn(List.of(0.0))
                    .block();

            Double score = (scores != null && !scores.isEmpty()) ? scores.get(0) : 0.0;
            log.info("Score de similarité HuggingFace: {}", score);
            return score;
        } catch (Exception e) {
            log.error("Erreur HuggingFace similarity: {}", e.getMessage());
        }
        return 0.0;
    }
}
