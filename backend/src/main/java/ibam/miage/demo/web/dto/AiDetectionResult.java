package ibam.miage.demo.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDetectionResult {
    private boolean isAiGenerated;
    private double confidence;       // 0.0 - 1.0
    private double perplexityScore;
    private double burstinessScore;
    private String verdict;          // "IA", "HUMAIN", "INDÉTERMINÉ", "TEXTE_TROP_COURT"
}
