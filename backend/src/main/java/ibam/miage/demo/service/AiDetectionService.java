package ibam.miage.demo.service;

import ibam.miage.demo.client.HuggingFaceClient;
import ibam.miage.demo.web.dto.AiDetectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@Slf4j
public class AiDetectionService {

    private final HuggingFaceClient huggingFaceClient;

    public AiDetectionService(HuggingFaceClient huggingFaceClient) {
        this.huggingFaceClient = huggingFaceClient;
    }

    /**
     * Analyse le texte pour détecter la génération par IA.
     * Combine le score RoBERTa avec un calcul de Burstiness local.
     */
    public AiDetectionResult detect(String text) {
        if (text == null || text.trim().split("\\s+").length < 50) {
            return AiDetectionResult.builder()
                    .verdict("TEXTE_TROP_COURT")
                    .isAiGenerated(false)
                    .confidence(0.0)
                    .build();
        }

        // Appel API HuggingFace
        Double aiConfidence = huggingFaceClient.classifyText(text);

        // Analyse Burstiness (variation de structure - les IA sont souvent plus uniformes)
        double burstiness = calculateBurstiness(text);

        // Score combiné : 70% modèle RoBERTa, 30% Burstiness
        // Plus le Burstiness est BAS (proche de 0), plus la probabilité IA est ÉLEVÉE.
        double normalizedBurstinessImpact = 1.0 - burstiness; 
        double finalScore = (aiConfidence * 0.7) + (normalizedBurstinessImpact * 0.3);

        String verdict;
        if (finalScore > 0.8) verdict = "IA";
        else if (finalScore > 0.5) verdict = "INDÉTERMINÉ";
        else verdict = "HUMAIN";

        return AiDetectionResult.builder()
                .isAiGenerated(finalScore > 0.8)
                .confidence(finalScore)
                .burstinessScore(burstiness)
                .verdict(verdict)
                .build();
    }

    /**
     * Calcule la variation de la longueur des phrases.
     * Un score proche de 1 signifie une grande variation (Humain).
     * Un score proche de 0 signifie une structure monotone (IA).
     */
    private double calculateBurstiness(String text) {
        String[] sentences = text.split("[.!?]+");
        if (sentences.length < 3) return 0.5;

        double[] lengths = Arrays.stream(sentences)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .mapToDouble(s -> s.split("\\s+").length)
                .toArray();

        if (lengths.length == 0) return 0.5;

        double mean = Arrays.stream(lengths).average().orElse(0);
        double variance = Arrays.stream(lengths)
                .map(l -> Math.pow(l - mean, 2))
                .average().orElse(0);
        
        double std = Math.sqrt(variance);
        
        // Normalisation
        double result = std / (mean + 1); // Coefficient de variation
        return Math.min(1.0, result / 2.0); // Arbitraire : au-delà de 2.0 CV, on considère que c'est très varié
    }
}
