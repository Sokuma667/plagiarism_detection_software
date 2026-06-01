package ibam.miage.demo.repository;

import ibam.miage.demo.domain.Departement;
import ibam.miage.demo.domain.Filiere;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DepartementRepository extends JpaRepository<Departement, Long> {
    Optional<Departement> findFirstByFilieresContaining(Filiere filiere);
    Optional<Departement> findByChefDptId(Long chefDptId);
}
