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
    @Cacheable(value = "serp-search-results", key = "#query")
    public List<SearchResult> search(String query) {
        try {
            // La requête est déjà formatée dans InternetPlagiarismService, pas besoin d'ajouter des guillemets
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);

            log.info("🔍 Recherche SerpAPI pour: {}", query);
            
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
                        if (item.getLink() == null || item.getTitle() == null || item.getSnippet() == null) return false;
                        if (item.getSnippet().isBlank() || item.getSnippet().length() < 40) return false;
                        String link = item.getLink().toLowerCase();
                        // Exclure les fichiers non-HTML et les sitemaps/flux
                        return !link.endsWith(".xml")
                            && !link.endsWith(".docx")
                            && !link.endsWith(".pptx")
                            && !link.endsWith(".rss")
                            && !link.endsWith(".atom")
                            && !link.contains("/sitemap")
                            && !link.contains("sitemap.")
                            && !link.contains("/feed/")
                            && !link.contains("/reel/")
                            && !link.contains("/amp/")
                            && link.startsWith("http"); // URLs valides uniquement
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
}

