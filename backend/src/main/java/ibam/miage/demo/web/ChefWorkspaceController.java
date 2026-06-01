package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.ChefDptRepository;
import ibam.miage.demo.repository.DepartementRepository;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ThemeRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chef-dpt")
public class ChefWorkspaceController {

    private final ChefDptRepository chefDptRepository;
    private final ThemeRepository themeRepository;
    private final DocumentRepository documentRepository;
    private final DepartementRepository departementRepository;

    public ChefWorkspaceController(ChefDptRepository chefDptRepository,
                                   ThemeRepository themeRepository,
                                   DocumentRepository documentRepository,
                                   DepartementRepository departementRepository) {
        this.chefDptRepository = chefDptRepository;
        this.themeRepository = themeRepository;
        this.documentRepository = documentRepository;
        this.departementRepository = departementRepository;
    }

    @GetMapping("/{chefId}/themes")
    public List<Theme> listThemes(@PathVariable Long chefId) {
        ChefDpt chef = chefDptRepository.findById(chefId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef introuvable"));
        
        Departement dept = getChefDepartement(chef);
        if (dept == null) return List.of();
        
        Set<Filiere> filieres = dept.getFilieres();
        if (filieres == null || filieres.isEmpty()) {
            return List.of();
        }
        return themeRepository.findAll().stream()
                .filter(t -> t.getEtudiant() != null && t.getEtudiant().getFiliere() != null && filieres.contains(t.getEtudiant().getFiliere()))
                .collect(Collectors.toList());
    }

    @GetMapping("/{chefId}/documents")
    public List<Document> listDocuments(@PathVariable Long chefId) {
        ChefDpt chef = chefDptRepository.findById(chefId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef introuvable"));
        
        Departement dept = getChefDepartement(chef);
        if (dept == null) return List.of();

        Set<Filiere> filieres = dept.getFilieres();
        if (filieres == null || filieres.isEmpty()) {
            return List.of();
        }
        return documentRepository.findAll().stream()
                .filter(d -> d.getEtudiant() != null && d.getEtudiant().getFiliere() != null && filieres.contains(d.getEtudiant().getFiliere()))
                .collect(Collectors.toList());
    }

    private Departement getChefDepartement(ChefDpt chef) {
        if (chef.getDepartement() != null) {
            return chef.getDepartement();
        }
        return departementRepository.findByChefDptId(chef.getId()).orElse(null);
    }
}
