package ibam.miage.demo.web;

import ibam.miage.demo.domain.Etudiant;
import ibam.miage.demo.domain.Filiere;
import ibam.miage.demo.domain.Niveau;
import ibam.miage.demo.domain.Role;
import ibam.miage.demo.repository.DepartementRepository;
import ibam.miage.demo.repository.EtudiantRepository;
import ibam.miage.demo.repository.UtilisateurRepository;
import ibam.miage.demo.web.dto.CreateEtudiantRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantController {

    private final EtudiantRepository etudiantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final DepartementRepository departementRepository;
    private final PasswordEncoder passwordEncoder;

    public EtudiantController(EtudiantRepository etudiantRepository,
                              UtilisateurRepository utilisateurRepository,
                              DepartementRepository departementRepository,
                              PasswordEncoder passwordEncoder) {
        this.etudiantRepository = etudiantRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.departementRepository = departementRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Etudiant creerEtudiant(@RequestBody CreateEtudiantRequest request) {
        if (request.email() == null || request.ine() == null || request.filiere() == null || request.niveau() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email, ine, filiere, niveau sont obligatoires");
        }
        if (utilisateurRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "email déjà utilisé");
        }
        if (etudiantRepository.existsByIne(request.ine())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "INE déjà utilisé");
        }
        Etudiant etudiant = new Etudiant();
        etudiant.setNom(request.nom());
        etudiant.setPrenom(request.prenom());
        if (request.dateNaissance() != null && !request.dateNaissance().isBlank()) {
            etudiant.setDateNaissance(LocalDate.parse(request.dateNaissance()));
        }
        etudiant.setEmail(request.email());
        String rawPassword = request.motDePasse() == null ? "" : request.motDePasse();
        etudiant.setMotDePasse(passwordEncoder.encode(rawPassword));
        etudiant.setRole(Role.ETUDIANT);
        etudiant.setIne(request.ine());
        Filiere filiere;
        try {
            filiere = Filiere.valueOf(request.filiere().trim().toUpperCase());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "filiere invalide (MIAGE, ADB, ABF, MID, CCA)");
        }
        if (departementRepository.findFirstByFilieresContaining(filiere).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "filiere non rattachée à un département");
        }
        etudiant.setFiliere(filiere);
        try {
            etudiant.setNiveau(Niveau.valueOf(request.niveau().trim().toUpperCase()));
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "niveau invalide (LICENCE ou MASTER)");
        }
        return etudiantRepository.save(etudiant);
    }

    @GetMapping
    public List<Etudiant> listerEtudiants() {
        return etudiantRepository.findAll();
    }

    @GetMapping("/{id}")
    public Etudiant getEtudiant(@PathVariable Long id) {
        return etudiantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "etudiant introuvable"));
    }
}
