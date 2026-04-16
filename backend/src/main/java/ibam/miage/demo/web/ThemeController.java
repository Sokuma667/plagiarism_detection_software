package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.ChefDptRepository;
import ibam.miage.demo.repository.DirecteurAdjointRepository;
import ibam.miage.demo.repository.EtudiantRepository;
import ibam.miage.demo.repository.ThemeRepository;
import ibam.miage.demo.web.dto.CreateThemeRequest;
import ibam.miage.demo.web.dto.DecisionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/themes")
public class ThemeController {

    private final ThemeRepository themeRepository;
    private final EtudiantRepository etudiantRepository;
    private final ChefDptRepository chefDptRepository;
    private final DirecteurAdjointRepository directeurAdjointRepository;

    public ThemeController(ThemeRepository themeRepository,
                           EtudiantRepository etudiantRepository,
                           ChefDptRepository chefDptRepository,
                           DirecteurAdjointRepository directeurAdjointRepository) {
        this.themeRepository = themeRepository;
        this.etudiantRepository = etudiantRepository;
        this.chefDptRepository = chefDptRepository;
        this.directeurAdjointRepository = directeurAdjointRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Theme soumettreTheme(@RequestBody CreateThemeRequest request) {
        if (request.etudiantId() == null || request.intitule() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "etudiantId et intitule sont obligatoires");
        }
        Etudiant etudiant = etudiantRepository.findById(request.etudiantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "etudiant introuvable"));
        Theme theme = new Theme();
        theme.setEtudiant(etudiant);
        theme.setIntitule(request.intitule());
        theme.setStatut(ThemeStatus.SOUMIS);
        return themeRepository.save(theme);
    }

    @GetMapping
    public List<Theme> listerThemes() {
        return themeRepository.findAll();
    }

    @GetMapping("/{id}")
    public Theme getTheme(@PathVariable Long id) {
        return themeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "theme introuvable"));
    }

    @PostMapping("/{id}/valider-chef")
    public Theme validerParChef(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Theme theme = getTheme(id);
        ChefDpt chef = chefDptRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
        if (chef.getDepartement() == null || chef.getDepartement().getFilieres() == null
                || !chef.getDepartement().getFilieres().contains(theme.getEtudiant().getFiliere())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "accès refusé au thème hors département");
        }
        theme.setValidateurChef(chef);
        theme.setRapportChef(request.rapport());
        theme.setStatut(ThemeStatus.VALIDE_CHEF);
        return themeRepository.save(theme);
    }

    @PostMapping("/{id}/rejeter-chef")
    public Theme rejeterParChef(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Theme theme = getTheme(id);
        ChefDpt chef = chefDptRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
        if (chef.getDepartement() == null || chef.getDepartement().getFilieres() == null
                || !chef.getDepartement().getFilieres().contains(theme.getEtudiant().getFiliere())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "accès refusé au thème hors département");
        }
        theme.setValidateurChef(chef);
        theme.setStatut(ThemeStatus.REJETE_CHEF);
        return themeRepository.save(theme);
    }

    @PostMapping("/{id}/valider-da")
    public Theme validerParDA(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Theme theme = getTheme(id);
        if (theme.getStatut() != ThemeStatus.VALIDE_CHEF) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "le theme doit etre valide par le chef avant le DA");
        }
        DirecteurAdjoint da = directeurAdjointRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "directeur adjoint introuvable"));
        theme.setValidateurDA(da);
        theme.setRapportDA(request.rapport());
        theme.setStatut(ThemeStatus.VALIDE_DA);
        theme.setValidePourComparaison(true);
        return themeRepository.save(theme);
    }

    @PostMapping("/{id}/rejeter-da")
    public Theme rejeterParDA(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Theme theme = getTheme(id);
        DirecteurAdjoint da = directeurAdjointRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "directeur adjoint introuvable"));
        theme.setValidateurDA(da);
        theme.setRapportDA(request.rapport());
        theme.setStatut(ThemeStatus.REJETE_DA);
        theme.setValidePourComparaison(false);
        return themeRepository.save(theme);
    }

    @PostMapping("/{id}/transmettre")
    public Theme transmettreEtudiant(@PathVariable Long id, @RequestBody DecisionRequest request) {
        Theme theme = getTheme(id);
        if (theme.getStatut() != ThemeStatus.VALIDE_DA && theme.getStatut() != ThemeStatus.REJETE_DA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le thème n'est pas prêt pour transmission.");
        }
        ChefDpt chef = chefDptRepository.findById(request.validateurId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef de departement introuvable"));
        
        theme.setRapportFinal(request.rapport());
        if (theme.getStatut() == ThemeStatus.VALIDE_DA) {
            theme.setStatut(ThemeStatus.VALIDE_FINAL);
        } else {
            theme.setStatut(ThemeStatus.REJETE_FINAL);
        }
        return themeRepository.save(theme);
    }
}
