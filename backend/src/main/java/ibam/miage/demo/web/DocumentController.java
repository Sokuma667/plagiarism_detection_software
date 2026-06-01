package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ChefDptRepository;
import ibam.miage.demo.repository.DirecteurAdjointRepository;
import ibam.miage.demo.repository.EtudiantRepository;
import ibam.miage.demo.repository.DepartementRepository;
import ibam.miage.demo.web.dto.CreateDocumentRequest;
import ibam.miage.demo.web.dto.DecisionRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
@Slf4j
public class DocumentController {

    private final DocumentRepository documentRepository;
    private final EtudiantRepository etudiantRepository;
    private final ChefDptRepository chefDptRepository;
    private final DirecteurAdjointRepository directeurAdjointRepository;
    private final DepartementRepository departementRepository;

    public DocumentController(DocumentRepository documentRepository,
                              EtudiantRepository etudiantRepository,
                              ChefDptRepository chefDptRepository,
                              DirecteurAdjointRepository directeurAdjointRepository,
                              DepartementRepository departementRepository) {
        this.documentRepository = documentRepository;
        this.etudiantRepository = etudiantRepository;
        this.chefDptRepository = chefDptRepository;
        this.directeurAdjointRepository = directeurAdjointRepository;
        this.departementRepository = departementRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Document soumettreDocument(@RequestBody CreateDocumentRequest request) {
        if (request.etudiantId() == null || request.titre() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "etudiantId et titre sont obligatoires");
        }
        Etudiant etudiant = etudiantRepository.findById(request.etudiantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "etudiant introuvable"));
        Document document = new Document();
        document.setEtudiant(etudiant);
        document.setTitre(request.titre());
        document.setContenuBrut(request.contenuBrut());
        document.setEmpreinteNumerique(calculeEmpreinte(request.contenuBrut()));
        document.setStatut(DocumentStatus.SOUMIS);
        document.setValidePourComparaison(false);
        return documentRepository.save(document);
    }

    @GetMapping
    public List<Document> listerDocuments() {
        return documentRepository.findAll();
    }

    @GetMapping("/reference")
    public List<Document> listerReference() {
        return documentRepository.findByValidePourComparaisonTrue();
    }

    @GetMapping("/{id}")
    public Document getDocument(@PathVariable Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "document introuvable"));
    }

    @PostMapping("/{id}/valider-chef")
    public Document validerParChef(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Document document = getDocument(id);
        ChefDpt chef = chefDptRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
        
        Departement dept = getChefDepartement(chef);
        if (dept == null || dept.getFilieres() == null || !dept.getFilieres().contains(document.getEtudiant().getFiliere())) {
            log.error("❌ Accès refusé au document. Chef: {}, Dept found: {}", chef.getId(), (dept != null ? dept.getNomDepartement() : "null"));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
        
        document.setVerificateurChef(chef);
        document.setRapportChef(request.rapport());
        document.setStatut(DocumentStatus.VALIDE_CHEF);
        return documentRepository.save(document);
    }

    @PostMapping("/{id}/rejeter-chef")
    public Document rejeterParChef(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Document document = getDocument(id);
        ChefDpt chef = chefDptRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
        Departement dept = getChefDepartement(chef);
        if (dept == null || dept.getFilieres() == null || !dept.getFilieres().contains(document.getEtudiant().getFiliere())) {
            log.error("❌ Rejet refusé au document. Chef: {}, Dept found: {}", chef.getId(), (dept != null ? dept.getNomDepartement() : "null"));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
        
        document.setVerificateurChef(chef);
        document.setRapportChef(request.rapport());
        document.setStatut(DocumentStatus.REJETE_CHEF);
        document.setValidePourComparaison(false);
        return documentRepository.save(document);
    }

    @PostMapping("/{id}/valider-da")
    public Document validerParDA(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Document document = getDocument(id);
        if (document.getStatut() != DocumentStatus.VALIDE_CHEF) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "le document doit etre valide par le chef avant le DA");
        }
        DirecteurAdjoint da = directeurAdjointRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "directeur adjoint introuvable"));
        document.setValidateurDA(da);
        document.setRapportDA(request.rapport());
        document.setStatut(DocumentStatus.VALIDE_DA);
        document.setValidePourComparaison(true);
        return documentRepository.save(document);
    }

    @PostMapping("/{id}/rejeter-da")
    public Document rejeterParDA(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Document document = getDocument(id);
        DirecteurAdjoint da = directeurAdjointRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "directeur adjoint introuvable"));
        document.setValidateurDA(da);
        document.setRapportDA(request.rapport());
        document.setStatut(DocumentStatus.REJETE_DA);
        document.setValidePourComparaison(false);
        return documentRepository.save(document);
    }

    @PostMapping("/{id}/transmettre")
    public Document transmettreEtudiant(@PathVariable Long id, @RequestBody DecisionRequest request) {
        try {
            System.out.println(">>> [DEBUG] Tentative transmission Document ID: " + id + " par Chef ID: " + request.validateurId());
            log.info("📤 Tentative de transmission finale pour le document ID: {} par le validateur: {}", id, request.validateurId());
            
            Document document = getDocument(id);
            if (document.getStatut() != DocumentStatus.VALIDE_DA && document.getStatut() != DocumentStatus.REJETE_DA) {
                System.out.println(">>> [DEBUG] Statut incorrect: " + document.getStatut());
                log.warn("⚠️ Échec transmission : statut actuel {} incorrect pour le document {}", document.getStatut(), id);
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le document n'est pas prêt pour transmission.");
            }
            
            ChefDpt chef = chefDptRepository.findById(request.validateurId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
            
            Departement dept = getChefDepartement(chef);
            if (dept == null || dept.getFilieres() == null || !dept.getFilieres().contains(document.getEtudiant().getFiliere())) {
                String reason = (dept == null) ? "Département introuvable" : "Filière " + document.getEtudiant().getFiliere() + " non gérée par " + dept.getNomDepartement();
                System.out.println(">>> [DEBUG] Accès refusé: " + reason);
                log.error("🚫 Transmission refusée: {} pour le chef {} et l'étudiant {}", reason, chef.getId(), document.getEtudiant().getId());
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "accès refusé : " + reason);
            }

            document.setRapportFinal(request.rapport());
            if (document.getStatut() == DocumentStatus.VALIDE_DA) {
                document.setStatut(DocumentStatus.VALIDE_FINAL);
            } else {
                document.setStatut(DocumentStatus.REJETE_FINAL);
            }
            System.out.println(">>> [DEBUG] Transmission réussie. Nouveau statut: " + document.getStatut());
            log.info("✅ Transmission réussie pour le document {}. Nouveau statut: {}", id, document.getStatut());
            return documentRepository.save(document);
        } catch (Exception ex) {
            System.out.println(">>> [CRITICAL ERROR] Échec transmission document " + id + ": " + ex.getMessage());
            ex.printStackTrace();
            throw ex;
        }
    }

    private Departement getChefDepartement(ChefDpt chef) {
        if (chef.getDepartement() != null) {
            return chef.getDepartement();
        }
        // Fallback robust
        return departementRepository.findByChefDptId(chef.getId()).orElse(null);
    }

    private String calculeEmpreinte(String contenu) {
        if (contenu == null) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(contenu.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "hash indisponible");
        }
    }
}
