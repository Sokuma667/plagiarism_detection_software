package ibam.miage.demo.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RegisterEtudiantRequest(
        @JsonProperty("nom") String nom,
        @JsonProperty("prenom") String prenom,
        @JsonProperty("dateNaissance") String dateNaissance,
        @JsonProperty("email") String email,
        @JsonProperty("motDePasse") String motDePasse,
        @JsonProperty("ine") String ine,
        @JsonProperty("filiere") String filiere,
        @JsonProperty("niveau") String niveau
) {
}
