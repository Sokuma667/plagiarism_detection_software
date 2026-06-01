package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.domain.Theme;
import ibam.miage.demo.domain.Verification;
import ibam.miage.demo.domain.VerificationType;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ThemeRepository;
import ibam.miage.demo.web.dto.AiDetectionResult;
import ibam.miage.demo.web.dto.PlagiarismResult;
import ibam.miage.demo.web.dto.PlagiarismSource;
import ibam.miage.demo.repository.VerificationRepository;
import ibam.miage.demo.domain.Rapport;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Service
@Slf4j
public class VerificationService {

    private final DocumentComparisonService documentComparisonService;
    private final AiDetectionService aiDetectionService;
    private final InternetPlagiarismService internetPlagiarismService;
    private final DocumentRepository documentRepository;
    private final ThemeRepository themeRepository;
    private final VerificationRepository verificationRepository;
    private final LocalPlagiarismService localPlagiarismService;
    private final ObjectMapper objectMapper;

    public VerificationService(DocumentComparisonService documentComparisonService,
                               AiDetectionService aiDetectionService,
                               InternetPlagiarismService internetPlagiarismService,
                               DocumentRepository documentRepository,
                               ThemeRepository themeRepository,
                               VerificationRepository verificationRepository,
                               LocalPlagiarismService localPlagiarismService,
                               ObjectMapper objectMapper) {
        this.documentComparisonService = documentComparisonService;
        this.aiDetectionService = aiDetectionService;
        this.internetPlagiarismService = internetPlagiarismService;
        this.documentRepository = documentRepository;
        this.themeRepository = themeRepository;
        this.verificationRepository = verificationRepository;
        this.localPlagiarismService = localPlagiarismService;
        this.objectMapper = objectMapper;
    }

    /**
     * Analyse complète d'une vérification.
     * Lance les analyses Locale, IA et Internet en arrière-plan.
     */
    @Async
    @Transactional
    public void effectuerAnalyseComplete(Verification verification) {
        String contenu = "";
        
        try {
            updateProgress(verification, 5, "Initialisation de l'analyse...");

            if (verification.getContenuBrut() != null && !verification.getContenuBrut().isBlank()) {
                contenu = verification.getContenuBrut();
            } else if (verification.getTypeAnalyse() == VerificationType.DOCUMENT && verification.getDocument() != null) {
                contenu = verification.getDocument().getContenuBrut();
            } else if (verification.getTypeAnalyse() == VerificationType.THEME && verification.getTheme() != null) {
                contenu = verification.getTheme().getIntitule();
            }

            if (contenu == null || contenu.isBlank()) {
                updateProgress(verification, 100, "Analyse terminée (contenu vide)");
                return;
            }

            final String finalContenu = contenu;
            final boolean isTheme = verification.getTypeAnalyse() == VerificationType.THEME;

            // 1. Analyse locale
            updateProgress(verification, 10, "Lancement de l'analyse locale...");
            CompletableFuture<PlagiarismResult> localFuture = CompletableFuture.supplyAsync(() -> {
                if (isTheme) {
                    return localPlagiarismService.checkTheme(finalContenu);
                } else {
                    Long docId = (verification.getDocument() != null) ? verification.getDocument().getId() : null;
                    return localPlagiarismService.check(finalContenu, docId);
                }
            });

            // 2. Analyse IA (Seulement pour les documents)
            CompletableFuture<AiDetectionResult> aiFuture;
            if (!isTheme) {
                updateProgress(verification, 20, "Lancement de l'analyse IA (ChatGPT Detector)...");
                aiFuture = CompletableFuture.supplyAsync(() -> 
                        aiDetectionService.detect(finalContenu));
            } else {
                aiFuture = CompletableFuture.completedFuture(
                        AiDetectionResult.builder().confidence(0.0).verdict("N/A").build());
            }

            // 3. Analyse Internet
            updateProgress(verification, 30, "Lancement de l'analyse Internet (ceci peut prendre du temps)...");
            CompletableFuture<PlagiarismResult> internetFuture = CompletableFuture.supplyAsync(() -> 
                    internetPlagiarismService.check(finalContenu, (perc, msg) -> updateProgress(verification, perc, msg)));

            // Attendre les résultats — timeout 90 secondes max
            try {
                CompletableFuture.allOf(localFuture, aiFuture, internetFuture)
                    .get(90, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.warn("⏱️ Timeout analyse — récupération des résultats partiels");
            }

            updateProgress(verification, 90, "Finalisation du rapport...");
            
            PlagiarismResult localResult = localFuture.isDone()
                ? localFuture.get()
                : PlagiarismResult.builder().plagiarismPercentage(0.0).sources(List.of()).chunksAnalyzed(0).chunksMatched(0).build();
            verification.setScorePlagiatLocal(localResult.getPlagiarismPercentage());

            AiDetectionResult aiResult = aiFuture.isDone()
                ? aiFuture.get()
                : AiDetectionResult.builder().confidence(0.0).verdict("N/A").perplexityScore(0.0).burstinessScore(0.0).build();
            verification.setScorePlagiatIA(aiResult.getConfidence() * 100);

            PlagiarismResult internetResult = internetFuture.isDone()
                ? internetFuture.get()
                : PlagiarismResult.builder().plagiarismPercentage(0.0).sources(List.of()).chunksAnalyzed(0).chunksMatched(0).build();
            verification.setScorePlagiatInternet(internetResult.getPlagiarismPercentage());

            // Fusion de toutes les sources (locales + internet)
            List<PlagiarismSource> allSources = new ArrayList<>();
            if (localResult.getSources() != null) allSources.addAll(localResult.getSources());
            if (internetResult.getSources() != null) allSources.addAll(internetResult.getSources());

            if (verification.getRapport() == null) {
                Rapport rapport = new Rapport();
                rapport.setVerification(verification);
                verification.setRapport(rapport);
            }
            verification.getRapport().setListesSources(objectMapper.writeValueAsString(allSources));

            verification.setStatutAnalyse("COMPLETED");
            verification.setProgression(100);
            verification.setMessageStatus("Analyse terminée avec succès");
            verificationRepository.save(verification);

        } catch (Exception e) {
            log.error("Erreur lors de l'analyse: {}", e.getMessage());
            verification.setStatutAnalyse("FAILED");
            verification.setMessageStatus("Erreur : " + e.getMessage());
            verificationRepository.save(verification);
        }
    }

    private void updateProgress(Verification v, int progress, String message) {
        v.setProgression(progress);
        v.setMessageStatus(message);
        v.setStatutAnalyse("PROCESSING");
        verificationRepository.save(v);
        log.info("[Verification {}] {} % - {}", v.getId(), progress, message);
    }
}
