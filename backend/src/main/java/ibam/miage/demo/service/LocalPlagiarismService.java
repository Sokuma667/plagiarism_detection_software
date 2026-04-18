package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.web.dto.PlagiarismResult;
import ibam.miage.demo.web.dto.PlagiarismSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class LocalPlagiarismService {

    private final DocumentRepository documentRepository;
    private final ChunkingService chunkingService;

    public PlagiarismResult check(String texte, Long documentId) {

        List<Document> references = documentId != null
            ? documentRepository.findAllValidesExcept(documentId)
            : documentRepository.findAll().stream()
                .filter(Document::isValidePourComparaison)
                .collect(Collectors.toList());

        if (references.isEmpty()) {
            log.warn("⚠️ Aucun document de référence en BD");
            return buildEmptyResult();
        }

        log.info("📚 {} documents de référence", references.size());

        // Pré-tokeniser tous les documents de référence UNE SEULE FOIS
        // Évite de retokeniser à chaque chunk → gain de temps énorme
        Map<Long, List<String>> refTokensMap = new HashMap<>();
        for (Document ref : references) {
            if (ref.getContenuBrut() != null) {
                refTokensMap.put(ref.getId(), tokenize(ref.getContenuBrut()));
            }
        }

        List<String> chunks = chunkingService.splitBySentences(texte);
        log.info("📝 {} chunks à analyser", chunks.size());

        List<PlagiarismSource> matches = new ArrayList<>();
        int matchedChunks = 0;

        for (String chunk : chunks) {
            if (chunk.length() < 50) continue;

            List<String> chunkTokens = tokenize(chunk);
            if (chunkTokens.isEmpty()) continue;

            PlagiarismSource bestMatch = findBestMatchOptimized(
                chunk, chunkTokens, references, refTokensMap);

            if (bestMatch != null) {
                matchedChunks++;
                matches.add(bestMatch);
            }
        }

        double percentage = chunks.isEmpty() ? 0 :
            (double) matchedChunks / chunks.size() * 100;

        log.info("📊 Plagiat local: {}% ({}/{} chunks)",
            Math.round(percentage * 10.0) / 10.0,
            matchedChunks, chunks.size());

        return PlagiarismResult.builder()
            .plagiarismPercentage(Math.round(percentage * 10.0) / 10.0)
            .sources(deduplicateSources(matches))
            .chunksAnalyzed(chunks.size())
            .chunksMatched(matchedChunks)
            .build();
    }

    private PlagiarismSource findBestMatchOptimized(
            String chunk,
            List<String> chunkTokens,
            List<Document> references,
            Map<Long, List<String>> refTokensMap) {

        double bestScore = 0.0;
        PlagiarismSource bestMatch = null;
        Set<String> chunkSet = new HashSet<>(chunkTokens);

        for (Document ref : references) {
            List<String> refTokens = refTokensMap.get(ref.getId());
            if (refTokens == null || refTokens.isEmpty()) continue;

            // ÉTAPE 1 : Filtre rapide par token overlap (sans appel Python)
            // Si moins de 25% de mots en commun → ignorer ce document
            long commonTokens = refTokens.stream()
                .filter(chunkSet::contains)
                .distinct()
                .count();
            double tokenOverlap = (double) commonTokens / chunkSet.size();

            if (tokenOverlap < 0.25) continue; // Filtre rapide

            log.debug("🔍 Token overlap avec '{}': {}", ref.getTitre(), tokenOverlap);

            // ÉTAPE 2 : Vérification de correspondance exacte (sans Python, très rapide)
            String contenuLower = ref.getContenuBrut().toLowerCase();
            String chunkLower = chunk.toLowerCase().trim();
            if (contenuLower.contains(chunkLower)) {
                log.info("✅ Correspondance exacte avec: {}", ref.getTitre());
                return PlagiarismSource.builder()
                    .url("Document local: " + ref.getTitre())
                    .pageTitle(ref.getTitre())
                    .matchedText(chunk)
                    .similarityScore(0.99)
                    .build();
            }

            // ÉTAPE 3 : Fenêtre glissante locale (sans appel Python)
            double windowScore = computeLocalWindowScore(chunkTokens, refTokens);

            log.debug("📊 Window score avec '{}': {}", ref.getTitre(), windowScore);

            if (windowScore > bestScore) {
                bestScore = windowScore;
                if (windowScore >= 0.60) {
                    bestMatch = PlagiarismSource.builder()
                        .url("Document local: " + ref.getTitre())
                        .pageTitle(ref.getTitre())
                        .matchedText(chunk)
                        .similarityScore(windowScore)
                        .build();
                }
            }
        }

        if (bestMatch != null) {
            log.info("🎯 Match: {} (score: {})", bestMatch.getPageTitle(), bestScore);
        }

        return bestMatch;
    }

    /**
     * Fenêtre glissante 100% locale — zéro appel réseau.
     * Compare les tokens du chunk avec des fenêtres de même taille dans le document de référence.
     */
    private double computeLocalWindowScore(List<String> chunkTokens, List<String> refTokens) {
        if (chunkTokens.isEmpty() || refTokens.isEmpty()) return 0.0;

        int windowSize = chunkTokens.size();
        if (refTokens.size() < windowSize) return 0.0;

        Set<String> chunkSet = new HashSet<>(chunkTokens);
        double maxScore = 0.0;

        // Pas de 3 pour accélérer (au lieu de 1)
        for (int i = 0; i <= refTokens.size() - windowSize; i += 3) {
            List<String> window = refTokens.subList(i, Math.min(i + windowSize, refTokens.size()));

            long matchCount = window.stream()
                .filter(chunkSet::contains)
                .count();

            double score = (double) matchCount / windowSize;
            if (score > maxScore) maxScore = score;
            if (maxScore > 0.90) break; // Score suffisant trouvé, on s'arrête
        }

        return maxScore;
    }

    private List<String> tokenize(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(
                text.toLowerCase()
                    .replaceAll("[^a-zA-ZÀ-ÿ0-9\\s]", " ")
                    .split("\\s+"))
            .filter(w -> w.length() > 2)
            .collect(Collectors.toList());
    }

    private List<PlagiarismSource> deduplicateSources(List<PlagiarismSource> sources) {
        return sources.stream()
            .collect(Collectors.toMap(
                PlagiarismSource::getPageTitle,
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
