package ibam.miage.demo.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SimilarityService {

    /**
     * Calcule la couverture du chunk dans le texte source (plus adapté au plagiat).
     * Score = (Nombre de mots du chunk trouvés dans la source) / (Nombre total de mots du chunk)
     */
    public double computeSimilarity(String chunk, String source) {
        if (chunk == null || source == null || chunk.isBlank() || source.isBlank()) return 0.0;
        
        // Nettoyer et tokeniser
        List<String> chunkTokens = tokenize(chunk);
        List<String> sourceTokens = tokenize(source);

        if (chunkTokens.isEmpty()) return 0.0;

        // Utiliser un Set pour une recherche rapide dans la source
        Set<String> sourceVocabulary = new HashSet<>(sourceTokens);

        // Compter combien de mots du chunk sont présents dans la source
        long matchedCount = chunkTokens.stream()
                .filter(sourceVocabulary::contains)
                .count();

        // Retourner le pourcentage de couverture
        double score = (double) matchedCount / chunkTokens.size();
        
        // Bonus si le texte brut contient la phrase exacte (sans ponctuation)
        if (source.toLowerCase().contains(chunk.toLowerCase().replaceAll("[^a-zA-ZÀ-ÿ0-9\\s]", " ").trim())) {
            score = Math.max(score, 0.95);
        }

        return score;
    }

    private List<String> tokenize(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.toLowerCase()
                .replaceAll("[^a-zA-ZÀ-ÿ0-9\\s]", " ")
                .split("\\s+"))
            .filter(w -> w.length() > 2)
            .collect(Collectors.toList());
    }
}
