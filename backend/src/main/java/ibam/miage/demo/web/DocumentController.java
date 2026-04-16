package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ChefDptRepository;
import ibam.miage.demo.repository.DirecteurAdjointRepository;
import ibam.miage.demo.repository.EtudiantRepository;
import ibam.miage.demo.web.dto.CreateDocumentRequest;
import ibam.miage.demo.web.dto.DecisionRequest;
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
public class DocumentController {

    private final DocumentRepository documentRepository;
    private final EtudiantRepository etudiantRepository;
    private final ChefDptRepository chefDptRepository;
    private final DirecteurAdjointRepository directeurAdjointRepository;

    public DocumentController(DocumentRepository documentRepository,
                              EtudiantRepository etudiantRepository,
                              ChefDptRepository chefDptRepository,
                              DirecteurAdjointRepository directeurAdjointRepository) {
        this.documentRepository = documentRepository;
        this.etudiantRepository = etudiantRepository;
        this.chefDptRepository = chefDptRepository;
        this.directeurAdjointRepository = directeurAdjointRepository;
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
        if (chef.getDepartement() == null || chef.getDepartement().getFilieres() == null
                || !chef.getDepartement().getFilieres().contains(document.getEtudiant().getFiliere())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "accès refusé au document hors département");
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
        if (chef.getDepartement() == null || chef.getDepartement().getFilieres() == null
                || !chef.getDepartement().getFilieres().contains(document.getEtudiant().getFiliere())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "accès refusé au document hors département");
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
        Document document = getDocument(id);
        if (document.getStatut() != DocumentStatus.VALIDE_DA && document.getStatut() != DocumentStatus.REJETE_DA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le document n'est pas prêt pour transmission.");
        }
        ChefDpt chef = chefDptRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
        
        document.setRapportFinal(request.rapport());
        if (document.getStatut() == DocumentStatus.VALIDE_DA) {
            document.setStatut(DocumentStatus.VALIDE_FINAL);
        } else {
            document.setStatut(DocumentStatus.REJETE_FINAL);
        }
        return documentRepository.save(document);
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
