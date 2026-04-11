package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.ChefDptRepository;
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

    public ChefWorkspaceController(ChefDptRepository chefDptRepository,
                                   ThemeRepository themeRepository,
                                   DocumentRepository documentRepository) {
        this.chefDptRepository = chefDptRepository;
        this.themeRepository = themeRepository;
        this.documentRepository = documentRepository;
    }

    @GetMapping("/{chefId}/themes")
    public List<Theme> listThemes(@PathVariable Long chefId) {
        ChefDpt chef = chefDptRepository.findById(chefId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef introuvable"));
        Set<Filiere> filieres = chef.getDepartement() == null ? Set.of() : chef.getDepartement().getFilieres();
        if (filieres == null || filieres.isEmpty()) {
            // Fail-safe: si les filières ne sont pas en base, rendre tout visible
            return themeRepository.findAll();
        }
        return themeRepository.findAll().stream()
                .filter(t -> filieres.contains(t.getEtudiant().getFiliere()))
                .collect(Collectors.toList());
    }

    @GetMapping("/{chefId}/documents")
    public List<Document> listDocuments(@PathVariable Long chefId) {
        ChefDpt chef = chefDptRepository.findById(chefId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef introuvable"));
        Set<Filiere> filieres = chef.getDepartement() == null ? Set.of() : chef.getDepartement().getFilieres();
        if (filieres == null || filieres.isEmpty()) {
            // Fail-safe: si les filières ne sont pas en base, rendre tout visible
            return documentRepository.findAll();
        }
        return documentRepository.findAll().stream()
                .filter(d -> filieres.contains(d.getEtudiant().getFiliere()))
                .collect(Collectors.toList());
    }
}
