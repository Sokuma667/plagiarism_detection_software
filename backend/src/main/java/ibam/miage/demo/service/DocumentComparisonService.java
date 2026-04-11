package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DocumentComparisonService {

    public double calculerScoreLocal(String contenuSoumis, List<Document> documentsReference) {
        if (contenuSoumis == null || contenuSoumis.trim().isEmpty() || documentsReference.isEmpty()) {
            return 0.0;
        }

        Set<String> nGramsSoumis = buildNGrams(contenuSoumis, 3);
        if (nGramsSoumis.isEmpty()) {
            return 0.0;
        }

        double maxScore = 0.0;
        for (Document ref : documentsReference) {
            if (ref.getContenuBrut() != null && !ref.getContenuBrut().trim().isEmpty()) {
                Set<String> nGramsRef = buildNGrams(ref.getContenuBrut(), 3);
                Set<String> intersection = new HashSet<>(nGramsSoumis);
                intersection.retainAll(nGramsRef);
                
                // Pourcentage de contenu cible trouvé dans le contenu de référence
                double score = ((double) intersection.size() / nGramsSoumis.size()) * 100.0;
                if (score > maxScore) {
                    maxScore = score;
                }
            }
        }
        
        // Arrondir à 2 décimales
        return Math.round(maxScore * 100.0) / 100.0;
    }

    private Set<String> buildNGrams(String text, int n) {
        String[] words = text.toLowerCase().replaceAll("[^a-z0-9àâäéèêëïîôöùûüç\\s]", "").split("\\s+");
        Set<String> ngrams = new HashSet<>();
        for (int i = 0; i <= words.length - n; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < n; j++) {
                sb.append(words[i + j]);
                if (j < n - 1) sb.append(" ");
            }
            ngrams.add(sb.toString());
        }
        return ngrams;
    }
}
