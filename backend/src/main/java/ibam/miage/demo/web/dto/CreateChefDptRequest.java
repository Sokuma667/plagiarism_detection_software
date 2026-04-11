package ibam.miage.demo.web.dto;

public record CreateChefDptRequest(
        String nom,
        String prenom,
        String dateNaissance,
        String email,
        String motDePasse
) {
}
