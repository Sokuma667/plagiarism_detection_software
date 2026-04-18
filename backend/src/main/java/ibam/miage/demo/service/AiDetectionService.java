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

    /**
     * Analyse le texte pour détecter la génération par IA.
     * Combine le score RoBERTa avec un calcul de Burstiness local.
     */
    public AiDetectionResult detect(String text) {
        if (text == null || text.trim().split("\\s+").length < 20) {
            return AiDetectionResult.builder()
                    .verdict("TEXTE_TROP_COURT")
                    .isAiGenerated(false)
                    .confidence(0.0)
                    .build();
        }

        // Appel au microservice Python via PythonNlpClient
        Double finalScore = pythonNlpClient.classifyText(text);

        String verdict;
        if (finalScore > 0.7) verdict = "IA";
        else if (finalScore > 0.4) verdict = "INDÉTERMINÉ";
        else verdict = "HUMAIN";

        return AiDetectionResult.builder()
                .isAiGenerated(finalScore > 0.7)
                .confidence(finalScore)
                .verdict(verdict)
                .build();
    }
}

