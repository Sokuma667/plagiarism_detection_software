package ibam.miage.demo.client;

import ibam.miage.demo.web.dto.SearchResult;
import ibam.miage.demo.web.dto.SerpApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;


@Component
@Slf4j
@RequiredArgsConstructor
public class SerpSearchClient {

    private final WebClient webClient;

    @Value("${app.search.serp-api-key}")
    private String serpApiKey;

    /**
     * Recherche des pages web via SerpAPI.
     * Les résultats sont mis en cache pour optimiser les quotas.
     */
    @Cacheable(value = "serp-search-results", key = "#chunk")
    public List<SearchResult> search(String chunk) {
        try {
            String smartQuery = buildSmartQuery(chunk);
            String encodedQuery = URLEncoder.encode(smartQuery, StandardCharsets.UTF_8);

            log.info("🔍 Recherche SerpAPI pour: {}", smartQuery);
            
            String url = "https://serpapi.com/search?q=" + encodedQuery + 
                         "&api_key=" + serpApiKey + 
                         "&num=5&hl=fr&engine=google";


            SerpApiResponse response = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(SerpApiResponse.class)
                    .timeout(Duration.ofSeconds(15))
                    .block();

            if (response == null || response.getOrganicResults() == null) {
                log.warn("⚠️ SerpAPI n'a retourné aucun résultat !");
                return List.of();
            }

            log.info("✅ SerpAPI a retourné {} résultats", response.getOrganicResults().size());
            response.getOrganicResults().forEach(r -> log.info("  → {}", r.getLink()));

            return response.getOrganicResults().stream()
                    .filter(item -> {
                        String link = item.getLink().toLowerCase();
                        return !link.endsWith(".pdf") && 
                               !link.endsWith(".docx") && 
                               !link.endsWith(".pptx") && 
                               !link.contains("/reel/");
                    })
                    .map(item -> SearchResult.builder()
                            .url(item.getLink())
                            .title(item.getTitle())
                            .snippet(item.getSnippet())
                            .build())
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("❌ Erreur SerpAPI: {}", e.getMessage());
            return List.of();
        }
    }


    private String buildSmartQuery(String chunk) {

        if (chunk == null || chunk.isBlank()) return "";
        
        String[] words = chunk.split("\\s+");
        
        // Si le chunk est court (moins de 12 mots) -> recherche exacte entre guillemets
        if (words.length <= 12) {
            return "\"" + chunk.trim() + "\"";
        }
        
        // Si le chunk est long -> extraire une phrase clé significative du milieu
        // On prend 10 mots au milieu pour maximiser les chances de hit sans être trop spécifique
        int middle = words.length / 2;
        int start = Math.max(0, middle - 5);
        int end = Math.min(words.length, middle + 5);
        
        String keyPhrase = String.join(" ", Arrays.copyOfRange(words, start, end));
        
        return "\"" + keyPhrase + "\"";
    }
}

