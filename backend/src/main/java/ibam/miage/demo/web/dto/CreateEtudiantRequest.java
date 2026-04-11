package ibam.miage.demo.web.dto;

public record CreateEtudiantRequest(
        String nom,
        String prenom,
        String dateNaissance,
        String email,
        String motDePasse,
        String ine,
        String filiere,
        String niveau
) {
}
