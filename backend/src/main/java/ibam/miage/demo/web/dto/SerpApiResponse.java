package ibam.miage.demo.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SerpApiResponse {

    @JsonProperty("organic_results")
    private List<OrganicResult> organicResults;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OrganicResult {
        private String title;
        private String link;
        private String snippet;
    }
}
