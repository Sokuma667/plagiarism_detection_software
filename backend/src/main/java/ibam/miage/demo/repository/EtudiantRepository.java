package ibam.miage.demo.repository;

import ibam.miage.demo.domain.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    boolean existsByIne(String ine);
}
