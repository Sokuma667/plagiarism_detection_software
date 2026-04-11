package ibam.miage.demo.repository;

import ibam.miage.demo.domain.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    boolean existsByEmail(String email);
    java.util.Optional<Utilisateur> findByEmail(String email);
}
