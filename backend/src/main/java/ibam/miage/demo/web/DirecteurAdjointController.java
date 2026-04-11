package ibam.miage.demo.web;

import ibam.miage.demo.domain.DirecteurAdjoint;
import ibam.miage.demo.domain.Role;
import ibam.miage.demo.repository.DirecteurAdjointRepository;
import ibam.miage.demo.repository.UtilisateurRepository;
import ibam.miage.demo.web.dto.CreateDirecteurAdjointRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/directeurs-adjoints")
public class DirecteurAdjointController {

    private final DirecteurAdjointRepository directeurAdjointRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public DirecteurAdjointController(DirecteurAdjointRepository directeurAdjointRepository,
                                      UtilisateurRepository utilisateurRepository,
                                      PasswordEncoder passwordEncoder) {
        this.directeurAdjointRepository = directeurAdjointRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DirecteurAdjoint creer(@RequestBody CreateDirecteurAdjointRequest request) {
        if (request.email() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email est obligatoire");
        }
        if (utilisateurRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "email déjà utilisé");
        }
        DirecteurAdjoint da = new DirecteurAdjoint();
        da.setNom(request.nom());
        da.setPrenom(request.prenom());
        if (request.dateNaissance() != null && !request.dateNaissance().isBlank()) {
            da.setDateNaissance(LocalDate.parse(request.dateNaissance()));
        }
        da.setEmail(request.email());
        String rawPassword = request.motDePasse() == null ? "" : request.motDePasse();
        da.setMotDePasse(passwordEncoder.encode(rawPassword));
        da.setRole(Role.DIRECTEUR_ADJOINT);
        return directeurAdjointRepository.save(da);
    }

    @GetMapping
    public List<DirecteurAdjoint> lister() {
        return directeurAdjointRepository.findAll();
    }
}
