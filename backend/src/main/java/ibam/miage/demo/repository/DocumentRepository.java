package ibam.miage.demo.repository;

import ibam.miage.demo.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    boolean existsByTitre(String titre);

    // Tous les docs validés pour comparaison sauf le doc actuel
    @Query("SELECT d FROM Document d WHERE d.validePourComparaison = true " +
           "AND d.id != :excludeId")
    List<Document> findAllValidesExcept(@Param("excludeId") Long excludeId);

    // Pour les PDFs seedés (sans etudiant lié)
    @Query("SELECT d FROM Document d WHERE d.validePourComparaison = true " +
           "AND d.etudiant IS NULL")
    List<Document> findAllDocumentsSeed();

    List<Document> findByValidePourComparaisonTrue();
}
