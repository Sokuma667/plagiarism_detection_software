package ibam.miage.demo.service;

import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class ChunkingService {

    /**
     * Génère plusieurs tailles de chunks en parallèle pour une couverture maximale.
     */
    public Map<String, List<String>> generateMultiSizeChunks(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptyMap();
        }

        Map<String, List<String>> chunks = new HashMap<>();
        
        // Chunks par phrases (plus naturel et précis)
        chunks.put("sentences", splitBySentences(text));
        
        // Chunks courts (20 mots) — utile pour les correspondances exactes/brutes
        chunks.put("short", splitByWords(text, 20, 5));
        
        // Chunks moyens (40 mots) — fournit du contexte suffisant pour la sémantique
        chunks.put("medium", splitByWords(text, 40, 10));
        
        return chunks;
    }

    /**
     * Découpage par phrases (regroupe 2 phrases pour avoir assez de contexte).
     */
    public List<String> splitBySentences(String text) {
        // Regex pour séparer par phrases tout en gardant une certaine robustesse
        String[] sentences = text.split("(?<=[.!?])\\s+");
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        int count = 0;
        for (String sentence : sentences) {
            String trimmed = sentence.trim();
            if (trimmed.isEmpty()) continue;

            current.append(trimmed).append(" ");
            count++;

            // Regrouper 1 ou 2 phrases ensemble (min 60 caractères pour être significatif)
            if (count >= 1 && current.length() >= 60) {
                chunks.add(current.toString().trim());
                current = new StringBuilder();
                count = 0;
            }
        }
        
        if (current.length() > 20) {
            chunks.add(current.toString().trim());
        }
        
        return chunks;
    }

    /**
     * Découpage classique par nombre de mots avec chevauchement.
     */
    private List<String> splitByWords(String text, int size, int overlap) {
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();
        
        if (words.length <= size) {
            if (text.trim().length() > 10) {
                chunks.add(text.trim());
            }
            return chunks;
        }

        for (int i = 0; i < words.length - size; i += (size - overlap)) {
            chunks.add(String.join(" ",
                Arrays.copyOfRange(words, i, Math.min(i + size, words.length))));
        }
        
        return chunks;
    }
}
