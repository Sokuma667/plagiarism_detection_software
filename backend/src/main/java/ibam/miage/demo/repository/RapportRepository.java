package ibam.miage.demo.repository;

import ibam.miage.demo.domain.Rapport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RapportRepository extends JpaRepository<Rapport, Long> {
}
