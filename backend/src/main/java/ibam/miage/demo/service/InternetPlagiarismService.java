package ibam.miage.demo.service;

import ibam.miage.demo.client.SerpSearchClient;
import ibam.miage.demo.client.WebContentScraper;
import ibam.miage.demo.web.dto.PlagiarismResult;
import ibam.miage.demo.web.dto.PlagiarismSource;
import ibam.miage.demo.web.dto.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InternetPlagiarismService {

    private final SerpSearchClient searchClient;
    private final WebContentScraper scraper;
    private final SimilarityService similarityService;

    @Value("${app.plagiarism.chunk-size:50}")
    private int chunkSize;

    @Value("${app.plagiarism.chunk-overlap:10}")
    private int chunkOverlap;

    @Value("${app.plagiarism.similarity-threshold:0.75}")
    private double threshold;

    public InternetPlagiarismService(SerpSearchClient searchClient, 
                                     WebContentScraper scraper, 
                                     SimilarityService similarityService) {
        this.searchClient = searchClient;
        this.scraper = scraper;
        this.similarityService = similarityService;
    }

    /**
     * Analyse le texte pour détecter le plagiat sur internet.
     */
    public PlagiarismResult check(String text) {
        if (text == null || text.isBlank()) {
            return PlagiarismResult.builder().build();
        }

        List<String> chunks = splitIntoChunks(text);
        List<PlagiarismSource> allFindings = new ArrayList<>();
        int matchedChunks = 0;

        // On n'analyse pas tous les chunks si le texte est très long pour préserver les quotas API
        // On en choisit un échantillon représentatif (max 10 chunks par analyse par défaut)
        int maxChunksToProcess = 20;
        List<String> selectedChunks = chunks.size() <= maxChunksToProcess ? chunks : selectRepresentativeChunks(chunks, maxChunksToProcess);

        for (String chunk : selectedChunks) {
            List<PlagiarismSource> chunkSources = processChunk(chunk);
            if (!chunkSources.isEmpty()) {
                matchedChunks++;
                allFindings.addAll(chunkSources);
            }
        }

        // Consolider et dédupliquer les sources
        List<PlagiarismSource> finalSources = deduplicateSources(allFindings);

        double percentage = selectedChunks.isEmpty() ? 0 : 
                           (double) matchedChunks / selectedChunks.size() * 100;

        return PlagiarismResult.builder()
                .plagiarismPercentage(Math.round(percentage * 10.0) / 10.0)
                .sources(finalSources)
                .chunksAnalyzed(selectedChunks.size())
                .chunksMatched(matchedChunks)
                .build();
    }

    private List<PlagiarismSource> processChunk(String chunk) {
        List<PlagiarismSource> sourcesFound = new ArrayList<>();
        log.info("📦 Chunk analysé: '{}'...", chunk.substring(0, Math.min(50, chunk.length())));
        
        List<SearchResult> searchResults = searchClient.search(chunk);
        log.info("🔎 {} résultats trouvés", searchResults.size());

        for (SearchResult result : searchResults) {
            String pageContent = scraper.fetchPageContent(result.getUrl());
            if (pageContent.isBlank()) continue;

            // Comparaison sémantique locale
            Double similarity = similarityService.computeSimilarity(chunk, pageContent);
            log.info("📊 Similarité avec {}: {}", result.getUrl(), similarity);

            if (similarity >= threshold) {
                sourcesFound.add(PlagiarismSource.builder()
                        .url(result.getUrl())
                        .pageTitle(result.getTitle())
                        .matchedText(chunk)
                        .similarityScore(similarity)
                        .build());
            }
        }
        return sourcesFound;
    }

    private List<String> splitIntoChunks(String text) {
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();

        for (int i = 0; i < words.length - chunkSize; i += (chunkSize - chunkOverlap)) {
            String chunk = String.join(" ", 
                    Arrays.copyOfRange(words, i, Math.min(i + chunkSize, words.length)));
            if (chunk.length() > 20) {
                chunks.add(chunk);
            }
        }
        
        if (chunks.isEmpty() && text.length() > 20) {
            chunks.add(text);
        }
        
        return chunks;
    }

    private List<String> selectRepresentativeChunks(List<String> chunks, int max) {
        List<String> result = new ArrayList<>();
        int step = Math.max(1, chunks.size() / max);
        for (int i = 0; i < chunks.size() && result.size() < max; i += step) {
            result.add(chunks.get(i));
        }
        return result;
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
                .limit(10)
                .collect(Collectors.toList());
    }
}
