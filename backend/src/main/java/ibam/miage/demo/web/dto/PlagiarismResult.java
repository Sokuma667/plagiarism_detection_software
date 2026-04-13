package ibam.miage.demo.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlagiarismResult {
    private double plagiarismPercentage;
    private List<PlagiarismSource> sources;
    private int chunksAnalyzed;
    private int chunksMatched;
}
