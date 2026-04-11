package ibam.miage.demo.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoginRequest(
        @JsonProperty("email") String email,
        @JsonProperty("motDePasse") String motDePasse
) {
}
