package ibam.miage.demo.service;

import ibam.miage.demo.client.PythonNlpClient;
import ibam.miage.demo.client.SerpSearchClient;
import ibam.miage.demo.web.dto.PlagiarismResult;
import ibam.miage.demo.web.dto.PlagiarismSource;
import ibam.miage.demo.web.dto.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InternetPlagiarismService {

    private final SerpSearchClient searchClient;
    private final PythonNlpClient pythonNlpClient;
    private final SimilarityService similarityService;

    /** Domaines non pertinents à exclure */
    private static final List<String> EXCLUDED_DOMAINS = List.of(
        "youtube.com", "youtu.be", "facebook.com",
        "twitter.com", "instagram.com", "tiktok.com",
        "reddit.com", "linkedin.com"
    );

    public InternetPlagiarismService(SerpSearchClient searchClient,
                                     PythonNlpClient pythonNlpClient,
                                     SimilarityService similarityService) {
        this.searchClient = searchClient;
        this.pythonNlpClient = pythonNlpClient;
        this.similarityService = similarityService;
    }

    /**
     * Analyse internet allégée :
     *  1. Extraire le thème principal du document (1 seul appel Python)
     *  2. Recherche SerpAPI avec le thème
     *  3. Comparer les SNIPPETS Google uniquement (pas de scraping)
     *  4. Calcul local de similarité (Jaccard)
     */
    public PlagiarismResult check(String texte, BiConsumer<Integer, String> progress) {
        if (texte == null || texte.isBlank()) {
            return buildEmptyResult();
        }

        try {
            // ÉTAPE 1 : Extraire le thème principal (1 seul appel Python)
            progress.accept(35, "Extraction du thème principal...");
            String theme = extractTheme(texte);
            log.info("🎯 Thème détecté: {}", theme);

            // ÉTAPE 2 : Recherche avec le thème
            progress.accept(45, "Recherche sur internet...");
            List<SearchResult> results = searchClient.search(theme);

            // Filtrer les domaines non pertinents et limiter à 6 sources
            List<SearchResult> filteredResults = results.stream()
                .filter(r -> !isExcludedDomain(r.getUrl()))
                .limit(6)
                .collect(Collectors.toList());

            log.info("🔎 {} sources pertinentes trouvées", filteredResults.size());

            if (filteredResults.isEmpty()) {
                progress.accept(85, "Aucune source pertinente trouvée.");
                return buildEmptyResult();
            }

            // ÉTAPE 3 : Extraire 5 phrases clés du texte soumis
            progress.accept(60, "Analyse des sources...");
            List<String> keyChunks = extractKeyChunks(texte, 5);

            List<PlagiarismSource> matches = new ArrayList<>();

            for (SearchResult result : filteredResults) {
                if (result.getSnippet() == null || result.getSnippet().isBlank()) continue;

                double bestScore = 0.0;
                String bestChunk = "";

                for (String chunk : keyChunks) {
                    // Similarité locale Jaccard — zéro appel réseau
                    double score = similarityService.computeLocalSimilarity(chunk, result.getSnippet());
                    if (score > bestScore) {
                        bestScore = score;
                        bestChunk = chunk;
                    }
                }

                log.info("📊 {} → score: {}", result.getUrl(), String.format("%.2f", bestScore));

                if (bestScore >= 0.45) {
                    matches.add(PlagiarismSource.builder()
                        .url(result.getUrl())
                        .pageTitle(result.getTitle())
                        .matchedText(bestChunk)
                        .similarityScore(bestScore)
                        .build());
                }
            }

            // Score proportionnel au nombre de sources matchées
            double percentage = matches.isEmpty() ? 0 : Math.min(100, matches.size() * 15.0);

            progress.accept(85, "Calcul du score...");

            return PlagiarismResult.builder()
                .plagiarismPercentage(Math.round(percentage * 10.0) / 10.0)
                .sources(deduplicateSources(matches))
                .chunksAnalyzed(keyChunks.size())
                .chunksMatched(matches.size())
                .build();

        } catch (Exception e) {
            log.error("❌ Erreur analyse internet: {}", e.getMessage());
            return buildEmptyResult();
        }
    }

    /**
     * Extrait les phrases les plus représentatives du texte :
     * une du début, une du milieu, une de la fin, puis complète si besoin.
     */
    private List<String> extractKeyChunks(String texte, int n) {
        String[] sentences = texte.split("(?<=[.!?])\\s+");
        List<String> chunks = Arrays.stream(sentences)
            .map(String::trim)
            .filter(s -> s.split("\\s+").length >= 8)
            .filter(s -> s.length() >= 50)
            .collect(Collectors.toList());

        List<String> keyChunks = new ArrayList<>();
        if (!chunks.isEmpty()) {
            keyChunks.add(chunks.get(0)); // Début
            if (chunks.size() > 2) {
                keyChunks.add(chunks.get(chunks.size() / 2)); // Milieu
            }
            if (chunks.size() > 1) {
                keyChunks.add(chunks.get(chunks.size() - 1)); // Fin
            }
            for (int i = 1; i < chunks.size() - 1 && keyChunks.size() < n; i += 2) {
                keyChunks.add(chunks.get(i));
            }
        }
        return keyChunks;
    }

    /**
     * Extrait le thème principal via Python, avec fallback local.
     */
    private String extractTheme(String texte) {
        try {
            String theme = pythonNlpClient.extractTheme(texte);
            if (theme != null && !theme.isBlank()) return theme;
        } catch (Exception e) {
            log.warn("⚠️ Extraction thème Python échouée, fallback local: {}", e.getMessage());
        }
        // Fallback : mots les plus longs du début
        return Arrays.stream(texte.split("\\s+"))
            .filter(w -> w.length() > 5)
            .limit(6)
            .collect(Collectors.joining(" "));
    }

    private boolean isExcludedDomain(String url) {
        if (url == null) return true;
        String lower = url.toLowerCase();
        return EXCLUDED_DOMAINS.stream().anyMatch(lower::contains);
    }

    private List<PlagiarismSource> deduplicateSources(List<PlagiarismSource> sources) {
        return sources.stream()
            .collect(Collectors.toMap(
                PlagiarismSource::getUrl,
                s -> s,
                (s1, s2) -> s1.getSimilarityScore() > s2.getSimilarityScore() ? s1 : s2
            ))
            .values().stream()
            .sorted(Comparator.comparingDouble(PlagiarismSource::getSimilarityScore).reversed())
            .collect(Collectors.toList());
    }

    private PlagiarismResult buildEmptyResult() {
        return PlagiarismResult.builder()
            .plagiarismPercentage(0.0)
            .sources(List.of())
            .chunksAnalyzed(0)
            .chunksMatched(0)
            .build();
    }
}
