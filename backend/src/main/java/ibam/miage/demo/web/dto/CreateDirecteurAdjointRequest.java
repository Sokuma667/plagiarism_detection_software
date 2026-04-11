package ibam.miage.demo.web.dto;

public record CreateDirecteurAdjointRequest(
        String nom,
        String prenom,
        String dateNaissance,
        String email,
        String motDePasse
) {
}
