package ibam.miage.demo.web;

import ibam.miage.demo.domain.ChefDpt;
import ibam.miage.demo.domain.Role;
import ibam.miage.demo.repository.ChefDptRepository;
import ibam.miage.demo.repository.UtilisateurRepository;
import ibam.miage.demo.web.dto.CreateChefDptRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/chef-dpt")
public class ChefDptController {

    private final ChefDptRepository chefDptRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public ChefDptController(ChefDptRepository chefDptRepository,
                             UtilisateurRepository utilisateurRepository,
                             PasswordEncoder passwordEncoder) {
        this.chefDptRepository = chefDptRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChefDpt creerChef(@RequestBody CreateChefDptRequest request) {
        if (request.email() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email est obligatoire");
        }
        if (utilisateurRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "email déjà utilisé");
        }
        ChefDpt chef = new ChefDpt();
        chef.setNom(request.nom());
        chef.setPrenom(request.prenom());
        if (request.dateNaissance() != null && !request.dateNaissance().isBlank()) {
            chef.setDateNaissance(LocalDate.parse(request.dateNaissance()));
        }
        chef.setEmail(request.email());
        String rawPassword = request.motDePasse() == null ? "" : request.motDePasse();
        chef.setMotDePasse(passwordEncoder.encode(rawPassword));
        chef.setRole(Role.CHEF_DPT);
        return chefDptRepository.save(chef);
    }

    @GetMapping
    public List<ChefDpt> lister() {
        return chefDptRepository.findAll();
    }
}
