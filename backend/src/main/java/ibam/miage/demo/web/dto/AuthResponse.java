package ibam.miage.demo.web.dto;

public record AuthResponse(
        String token,
        Long id,
        String role,
        String nom,
        String prenom,
        String email,
        String filiere,
        String niveau,
        String departement
) {
}
