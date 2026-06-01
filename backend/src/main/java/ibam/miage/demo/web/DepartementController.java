package ibam.miage.demo.web;

import ibam.miage.demo.domain.ChefDpt;
import ibam.miage.demo.domain.Departement;
import ibam.miage.demo.domain.Filiere;
import ibam.miage.demo.repository.ChefDptRepository;
import ibam.miage.demo.repository.DepartementRepository;
import ibam.miage.demo.web.dto.CreateDepartementRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/departements")
public class DepartementController {

    private final DepartementRepository departementRepository;
    private final ChefDptRepository chefDptRepository;

    public DepartementController(DepartementRepository departementRepository, ChefDptRepository chefDptRepository) {
        this.departementRepository = departementRepository;
        this.chefDptRepository = chefDptRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Departement creer(@RequestBody CreateDepartementRequest request) {
        if (request.nomDepartement() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "nomDepartement est obligatoire");
        }
        Departement departement = new Departement();
        departement.setNomDepartement(request.nomDepartement());
        if (request.filieres() != null && !request.filieres().isEmpty()) {
            try {
                departement.setFilieres(request.filieres().stream()
                        .map(f -> Filiere.valueOf(f.trim().toUpperCase()))
                        .collect(java.util.stream.Collectors.toSet()));
            } catch (RuntimeException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "filieres invalides (MIAGE, ADB, ABF, MID, CCA)");
            }
        }
        if (request.chefDptId() != null) {
            ChefDpt chef = chefDptRepository.findById(request.chefDptId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef introuvable"));
            departement.setChefDpt(chef);
            chef.setDepartement(departement); // Maintenance de la relation bidirectionnelle
        }
        return departementRepository.save(departement);
    }

    @GetMapping
    public List<Departement> lister() {
        return departementRepository.findAll();
    }

    @PostMapping("/{id}/chef")
    public Departement assignerChef(@PathVariable Long id, @RequestBody CreateDepartementRequest request) {
        if (request.chefDptId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "chefDptId est obligatoire");
        }
        Departement departement = departementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "departement introuvable"));
        ChefDpt chef = chefDptRepository.findById(request.chefDptId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "chef introuvable"));
        departement.setChefDpt(chef);
        chef.setDepartement(departement); // Maintenance de la relation bidirectionnelle
        return departementRepository.save(departement);
    }
}
