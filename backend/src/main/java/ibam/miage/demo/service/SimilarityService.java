package ibam.miage.demo.service;

import ibam.miage.demo.client.PythonNlpClient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SimilarityService {

    private final PythonNlpClient pythonNlpClient;

    public SimilarityService(PythonNlpClient pythonNlpClient) {
        this.pythonNlpClient = pythonNlpClient;
    }

    /**
     * Calcule la similarité sémantique (Sentence-BERT) via le service Python.
     */
    public double computeSemanticSimilarity(String chunk, String source) {
        return pythonNlpClient.computeSimilarity(chunk, source);
    }

    /**
     * Calcule la similarité hybride (Token-based + Sémantique).
     */
    public double computeSimilarity(String chunk, String source) {
        if (chunk == null || source == null || chunk.isBlank() || source.isBlank()) return 0.0;
        
        // 1. Similarité de couverture de mots (Token-based)
        List<String> chunkTokens = tokenize(chunk);
        List<String> sourceTokens = tokenize(source);

        if (chunkTokens.isEmpty()) return 0.0;

        Set<String> sourceVocabulary = new HashSet<>(sourceTokens);
        long matchedCount = chunkTokens.stream()
                .filter(sourceVocabulary::contains)
                .count();

        double tokenScore = (double) matchedCount / chunkTokens.size();
        
        // 2. Similarité Sémantique (Sentence-BERT)
        double semanticScore = computeSemanticSimilarity(chunk, source);

        // 3. Score hybride : 30% token, 70% sémantique (Le microservice est prioritaire)
        double combinedScore = (tokenScore * 0.3) + (semanticScore * 0.7);

        // Bonus si le texte brut contient la phrase exacte (robustesse)
        if (source.toLowerCase().contains(chunk.toLowerCase().trim())) {
            combinedScore = Math.max(combinedScore, 0.98);
        }

        return combinedScore;
    }

    private List<String> tokenize(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.toLowerCase()
                .replaceAll("[^a-zA-ZÀ-ÿ0-9\\s]", " ")
                .split("\\s+"))
            .filter(w -> w.length() > 2)
            .collect(Collectors.toList());
    }

    /**
     * Calcule la meilleure similarité via fenêtre glissante.
     * Utilise Python en priorité, avec un fallback local si besoin.
     */
    public double computeWindowedSimilarity(String chunk, String source) {
        if (chunk == null || source == null || chunk.isBlank() || source.isBlank()) return 0.0;
        
        // 1. Appel Python (Sentence-BERT par fenêtre)
        double pythonScore = pythonNlpClient.computeWindowedSimilarity(chunk, source);
        
        // 2. Si Python échoue ou donne 0, on fait un fallback local basé sur les mots (Jaccard sur glissements)
        if (pythonScore < 0.1) {
            return computeLocalWindowedSimilarity(chunk, source);
        }
        
        return pythonScore;
    }

    private double computeLocalWindowedSimilarity(String chunk, String source) {
        List<String> chunkTokens = tokenize(chunk);
        List<String> sourceTokens = tokenize(source);
        if (chunkTokens.isEmpty()) return 0.0;

        int windowSize = chunkTokens.size();
        double maxScore = 0.0;
        
        Set<String> chunkSet = new HashSet<>(chunkTokens);

        // On parcourt la source avec une fenêtre glissante
        for (int i = 0; i <= sourceTokens.size() - windowSize; i++) {
            List<String> window = sourceTokens.subList(i, i + windowSize);
            long matchCount = window.stream().filter(chunkSet::contains).count();
            double score = (double) matchCount / windowSize;
            if (score > maxScore) maxScore = score;
            if (maxScore > 0.9) break; // Optimization
        }

        // Bonus si phrase exacte trouvée
        if (source.toLowerCase().contains(chunk.toLowerCase().trim())) {
            maxScore = Math.max(maxScore, 0.98);
        }

        return maxScore;
    }

    /**
     * Similarité 100% locale (Jaccard) — zéro appel Python.
     * Utilisée pour comparer un chunk avec un snippet Google.
     */
    public double computeLocalSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null || text1.isBlank() || text2.isBlank()) return 0.0;

        // Correspondance exacte en priorité
        if (text2.toLowerCase().contains(text1.toLowerCase().trim())) {
            return 0.95;
        }

        List<String> tokens1 = tokenize(text1);
        List<String> tokens2 = tokenize(text2);

        if (tokens1.isEmpty() || tokens2.isEmpty()) return 0.0;

        Set<String> set1 = new HashSet<>(tokens1);
        Set<String> set2 = new HashSet<>(tokens2);

        // Jaccard similarity
        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }
}


