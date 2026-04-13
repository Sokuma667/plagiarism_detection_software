package ibam.miage.demo.client;

import ibam.miage.demo.web.dto.GoogleSearchResponse;
import ibam.miage.demo.web.dto.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
public class GoogleSearchClient {

    private final WebClient webClient;

    @Value("${app.search.google-api-key}")
    private String googleApiKey;

    @Value("${app.search.google-cx}")
    private String googleCx;

    public GoogleSearchClient(WebClient webClient) {
        this.webClient = webClient;
    }

    /**
     * Recherche des pages web correspondant à une requête (fragment de texte).
     * Les résultats sont mis en cache dans Redis.
     */
    @Cacheable(value = "search-results", key = "#query")
    public List<SearchResult> search(String query) {
        try {
            // Tronquer la requête pour l'API Google (max 128-ish chars recommandés pour une recherche efficace)
            String shortQuery = query.length() > 100 ? query.substring(0, 100) : query;
            
            URI uri = UriComponentsBuilder.fromUriString("https://www.googleapis.com/customsearch/v1")
                    .queryParam("key", googleApiKey)
                    .queryParam("cx", googleCx)
                    .queryParam("q", "\"" + shortQuery + "\"")
                    .queryParam("num", 5)
                    .queryParam("siteSearch", "")        // Hack : siteSearch vide
                    .queryParam("siteSearchFilter", "e") // Hack : exclude (e) pour chercher partout
                    .build()
                    .toUri();

            GoogleSearchResponse response = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(GoogleSearchResponse.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();

            if (response != null && response.getItems() != null) {
                return response.getItems().stream()
                        .map(item -> SearchResult.builder()
                                .url(item.getLink())
                                .title(item.getTitle())
                                .snippet(item.getSnippet())
                                .build())
                        .collect(Collectors.toList());
            }
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("403")) {
                log.error("ERREUR 403 GOOGLE : Accès refusé. Vérifiez que l'API 'Custom Search' est activée dans la console Google Cloud et que la clé possède des quotas valides.");
            } else {
                log.error("Erreur recherche Google: {}", e.getMessage());
            }
        }
        return List.of();
    }
}
