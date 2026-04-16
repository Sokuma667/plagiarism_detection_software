package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.domain.Theme;
import ibam.miage.demo.domain.Verification;
import ibam.miage.demo.domain.VerificationType;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ThemeRepository;
import ibam.miage.demo.web.dto.AiDetectionResult;
import ibam.miage.demo.web.dto.PlagiarismResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@Slf4j
public class VerificationService {

    private final DocumentComparisonService documentComparisonService;
    private final AiDetectionService aiDetectionService;
    private final InternetPlagiarismService internetPlagiarismService;
    private final DocumentRepository documentRepository;
    private final ThemeRepository themeRepository;
    private final ObjectMapper objectMapper;

    public VerificationService(DocumentComparisonService documentComparisonService,
                               AiDetectionService aiDetectionService,
                               InternetPlagiarismService internetPlagiarismService,
                               DocumentRepository documentRepository,
                               ThemeRepository themeRepository,
                               ObjectMapper objectMapper) {
        this.documentComparisonService = documentComparisonService;
        this.aiDetectionService = aiDetectionService;
        this.internetPlagiarismService = internetPlagiarismService;
        this.documentRepository = documentRepository;
        this.themeRepository = themeRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Analyse complète d'une vérification.
     * Lance les analyses Locale, IA et Internet en parallèle.
     */
    public void effectuerAnalyseComplete(Verification verification) {
        String contenu = "";
        
        if (verification.getTypeAnalyse() == VerificationType.DOCUMENT && verification.getDocument() != null) {
            contenu = verification.getDocument().getContenuBrut();
        } else if (verification.getTypeAnalyse() == VerificationType.THEME && verification.getTheme() != null) {
            // Si c'est un thème, on pourrait vouloir agréger des documents, 
            // mais ici on garde la logique existante ou on laisse vide si pas de contenu direct.
            // Pour l'instant, on se concentre sur le type DOCUMENT.
            return; 
        }

        if (contenu == null || contenu.isBlank()) {
            return;
        }

        final String finalContenu = contenu;

        // 1. Analyse locale (déjà existante)
        CompletableFuture<Double> localFuture = CompletableFuture.supplyAsync(() -> {
            // Rechercher les documents approuvés
            List<Document> validDocs = documentRepository.findAll().stream()
                    .filter(Document::isValidePourComparaison)
                    .filter(d -> verification.getDocument() == null || !d.getId().equals(verification.getDocument().getId()))
                    .collect(Collectors.toList());
            
            // On ajoute aussi les thèmes approuvés comme base de comparaison (le titre du thème)
            List<Document> themePseudoDocs = themeRepository.findAll().stream()
                    .filter(Theme::isValidePourComparaison)
                    .filter(t -> verification.getTheme() == null || !t.getId().equals(verification.getTheme().getId()))
                    .map(t -> {
                        Document d = new Document();
                        d.setContenuBrut(t.getIntitule());
                        return d;
                    })
                    .collect(Collectors.toList());
            
            validDocs.addAll(themePseudoDocs);

            return documentComparisonService.calculerScoreLocal(finalContenu, validDocs);
        });

        // 2. Analyse IA
        CompletableFuture<AiDetectionResult> aiFuture = CompletableFuture.supplyAsync(() -> 
                aiDetectionService.detect(finalContenu));

        // 3. Analyse Internet
        CompletableFuture<PlagiarismResult> internetFuture = CompletableFuture.supplyAsync(() -> 
                internetPlagiarismService.check(finalContenu));

        // Attendre que tout soit fini ou timeout (simplifié ici avec join)
        CompletableFuture.allOf(localFuture, aiFuture, internetFuture).join();

        try {
            verification.setScorePlagiatLocal(localFuture.get());
            
            AiDetectionResult aiResult = aiFuture.get();
            verification.setScorePlagiatIA(aiResult.getConfidence() * 100);

            PlagiarismResult internetResult = internetFuture.get();
            verification.setScorePlagiatInternet(internetResult.getPlagiarismPercentage());
            
            // Mise à jour du rapport avec les sources trouvées
            if (verification.getRapport() != null) {
                try {
                    String sourcesJson = objectMapper.writeValueAsString(internetResult.getSources());
                    verification.getRapport().setListesSources(sourcesJson);
                } catch (Exception e) {
                    log.error("Erreur lors de la sérialisation des sources: {}", e.getMessage());
                }
                
                log.info("Analyse terminée pour la vérification {}. Local: {}, IA: {}, Internet: {}", 
                        verification.getId(), verification.getScorePlagiatLocal(), 
                        verification.getScorePlagiatIA(), verification.getScorePlagiatInternet());
            }

        } catch (Exception e) {
            log.error("Erreur lors de l'agrégation des résultats d'analyse: {}", e.getMessage());
        }
    }
}
