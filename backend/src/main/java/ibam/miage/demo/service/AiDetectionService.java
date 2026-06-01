package ibam.miage.demo.service;

import ibam.miage.demo.client.PythonNlpClient;
import ibam.miage.demo.web.dto.AiDetectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@Slf4j
public class AiDetectionService {

    private final PythonNlpClient pythonNlpClient;

    public AiDetectionService(PythonNlpClient pythonNlpClient) {
        this.pythonNlpClient = pythonNlpClient;
    }

    public AiDetectionResult detect(String text) {
        if (text == null || text.trim().split("\\s+").length < 30) {
            return AiDetectionResult.builder()
                .verdict("TEXTE_TROP_COURT")
                .isAiGenerated(false)
                .confidence(0.0)
                .build();
        }

        // Limiter à 1500 mots pour éviter les timeouts GPT-2 sur de longs documents
        String truncated = truncateWords(text, 1500);
        double finalScore;

        try {
            Double pythonScore = pythonNlpClient.classifyText(truncated);

            // Dilatation du score Python pour améliorer la sensibilité
            double adjustedPython = pythonScore != null ? Math.pow(pythonScore, 0.3) : 0.0;

            double burstiness    = computeBurstiness(text);
            double lexicalScore  = computeLexicalDensity(text);

            finalScore = Math.max(adjustedPython, Math.max(burstiness, lexicalScore));

            log.info("🤖 Scores — Python(brut): {}, Python(adj): {}, Burstiness: {}, Lexical: {}, Final: {}",
                String.format("%.2f", pythonScore != null ? pythonScore : 0),
                String.format("%.2f", adjustedPython),
                String.format("%.2f", burstiness),
                String.format("%.2f", lexicalScore),
                String.format("%.2f", finalScore));

        } catch (Exception e) {
            log.warn("⚠️ Python timeout/erreur, fallback local (Burstiness + Densité Lexicale): {}", e.getMessage());
            finalScore = Math.max(computeBurstiness(text), computeLexicalDensity(text));
        }

        String verdict = finalScore > 0.65 ? "IA" :
                         finalScore > 0.40 ? "INDÉTERMINÉ" : "HUMAIN";

        return AiDetectionResult.builder()
            .isAiGenerated(finalScore > 0.65)
            .confidence(Math.round(finalScore * 100.0) / 100.0)
            .verdict(verdict)
            .build();
    }

    /**
     * Densité lexicale : longueur moyenne des mots.
     * Les textes IA ont souvent un vocabulaire très soutenu et uniforme.
     */
    private double computeLexicalDensity(String text) {
        double[] wordLengths = Arrays.stream(text.split("\\s+"))
            .map(String::trim)
            .map(w -> w.replaceAll("[^a-zA-ZÀ-ÿ]", ""))
            .filter(w -> !w.isEmpty())
            .mapToDouble(String::length)
            .toArray();

        if (wordLengths.length == 0) return 0.0;

        double avgWordLen = Arrays.stream(wordLengths).average().orElse(0);

        if (avgWordLen >= 6.2) return 0.70;
        if (avgWordLen >= 5.8) return 0.40;
        return 0.10;
    }

    /**
     * Burstiness : variation de la longueur des phrases.
     * Les textes IA ont des phrases très uniformes (faible coefficient de variation).
     */
    private double computeBurstiness(String text) {
        String[] sentences = text.split("[.!?]+");
        if (sentences.length < 4) return 0.50;

        double[] lengths = Arrays.stream(sentences)
            .filter(s -> !s.isBlank())
            .mapToDouble(s -> s.trim().split("\\s+").length)
            .toArray();

        double mean = Arrays.stream(lengths).average().orElse(1);
        double variance = Arrays.stream(lengths)
            .map(l -> Math.pow(l - mean, 2))
            .average().orElse(0);
        double std = Math.sqrt(variance);
        double cv = mean > 0 ? std / mean : 0;

        // Uniformité extrême (IA mécanique) → CV très bas
        if (cv <= 0.15) return 0.85;
        if (cv <= 0.25) return 0.45;
        return 0.05;
    }

    /** Raccourcit le texte à au plus {@code maxWords} mots. */
    private String truncateWords(String text, int maxWords) {
        String[] words = text.split("\\s+");
        if (words.length <= maxWords) return text;
        return String.join(" ", Arrays.copyOf(words, maxWords));
    }
}
