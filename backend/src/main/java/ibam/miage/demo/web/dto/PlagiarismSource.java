package ibam.miage.demo.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlagiarismSource {
    private String url;
    private String matchedText;
    private double similarityScore;
    private String pageTitle;
}
