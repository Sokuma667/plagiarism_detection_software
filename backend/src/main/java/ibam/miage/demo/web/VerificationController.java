package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.*;
import ibam.miage.demo.web.dto.CreateVerificationRequest;
import ibam.miage.demo.service.DocumentComparisonService;
import ibam.miage.demo.service.VerificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/verifications")
public class VerificationController {

    private final VerificationRepository verificationRepository;
    private final EtudiantRepository etudiantRepository;
    private final DocumentRepository documentRepository;
    private final ThemeRepository themeRepository;
    private final VerificationService verificationService;

    public VerificationController(VerificationRepository verificationRepository,
                                  EtudiantRepository etudiantRepository,
                                  DocumentRepository documentRepository,
                                  ThemeRepository themeRepository,
                                  VerificationService verificationService) {
        this.verificationRepository = verificationRepository;
        this.etudiantRepository = etudiantRepository;
        this.documentRepository = documentRepository;
        this.themeRepository = themeRepository;
        this.verificationService = verificationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Verification lancerVerification(@RequestBody CreateVerificationRequest request) {
        if (request.etudiantId() == null || request.typeAnalyse() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "etudiantId et typeAnalyse sont obligatoires");
        }
        Etudiant etudiant = etudiantRepository.findById(request.etudiantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "etudiant introuvable"));

        Verification verification = new Verification();
        verification.setEtudiant(etudiant);
        verification.setTypeAnalyse(request.typeAnalyse());
        verification.setScorePlagiatIA(0.0);
        verification.setScorePlagiatInternet(0.0);

        double scoreLocal = 0.0;

        if (request.typeAnalyse() == VerificationType.DOCUMENT) {
            if (request.documentId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "documentId est obligatoire pour un document");
            }
            Document document = documentRepository.findById(request.documentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "document introuvable"));
            verification.setDocument(document);

        } else if (request.typeAnalyse() == VerificationType.THEME) {
            if (request.themeId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "themeId est obligatoire pour un theme");
            }
            Theme theme = themeRepository.findById(request.themeId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "theme introuvable"));
            verification.setTheme(theme);
        }

        // On initialise le rapport car effectuerAnalyseComplete peut en avoir besoin
        Rapport rapport = new Rapport();
        rapport.setListesSources("[]");
        rapport.setPartiesConcernees("[]");
        rapport.setVerification(verification);
        verification.setRapport(rapport);

        // On sauvegarde d'abord pour avoir un ID (utile pour les logs et le rapport)
        verification.setStatutAnalyse("PROCESSING");
        verification.setProgression(0);
        verification.setMessageStatus("Démarrage de l'analyse...");
        verification = verificationRepository.save(verification);

        // Lancer l'analyse complète (Locale + IA + Internet) en ARRIÈRE-PLAN
        verificationService.effectuerAnalyseComplete(verification);

        return verification;
    }

    @GetMapping
    public List<Verification> listerVerifications() {
        return verificationRepository.findAll();
    }

    @GetMapping("/{id}")
    public Verification getVerification(@PathVariable Long id) {
        return verificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "verification introuvable"));
    }
}
