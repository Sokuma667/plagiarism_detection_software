package ibam.miage.demo.web;

import ibam.miage.demo.domain.*;
import ibam.miage.demo.repository.DepartementRepository;
import ibam.miage.demo.repository.EtudiantRepository;
import ibam.miage.demo.repository.UtilisateurRepository;
import ibam.miage.demo.security.JwtService;
import ibam.miage.demo.web.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UtilisateurRepository utilisateurRepository;
    private final EtudiantRepository etudiantRepository;
    private final DepartementRepository departementRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UtilisateurRepository utilisateurRepository,
                          EtudiantRepository etudiantRepository,
                          DepartementRepository departementRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.utilisateurRepository = utilisateurRepository;
        this.etudiantRepository = etudiantRepository;
        this.departementRepository = departementRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        if (request.email() == null || request.motDePasse() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email et motDePasse sont obligatoires");
        }
        Utilisateur utilisateur = utilisateurRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "identifiants invalides"));

        if (!checkPasswordAndUpgrade(utilisateur, request.motDePasse())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "identifiants invalides");
        }

        User principal = new User(utilisateur.getEmail(), utilisateur.getMotDePasse(), java.util.List.of());
        String token = jwtService.generateToken(principal, Map.of(
                "role", utilisateur.getRole().name(),
                "userId", utilisateur.getId()
        ));
        return toAuthResponse(token, utilisateur);
    }

    @PostMapping("/register-etudiant")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerEtudiant(@RequestBody RegisterEtudiantRequest request) {
        if (request.email() == null || request.ine() == null || request.filiere() == null || request.niveau() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email, ine, filiere, niveau sont obligatoires");
        }
        if (utilisateurRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "email déjà utilisé");
        }
        if (etudiantRepository.existsByIne(request.ine())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "INE déjà utilisé");
        }

        Filiere filiere;
        try {
            filiere = Filiere.valueOf(request.filiere().trim().toUpperCase());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "filiere invalide (MIAGE, ADB, ABF, MID, CCA)");
        }
        // if (departementRepository.findFirstByFilieresContaining(filiere).isEmpty()) {
        //     throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "filiere non rattachée à un département");
        // }


        Niveau niveau;
        try {
            niveau = Niveau.valueOf(request.niveau().trim().toUpperCase());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "niveau invalide (LICENCE ou MASTER)");
        }

        Etudiant etudiant = new Etudiant();
        etudiant.setNom(request.nom());
        etudiant.setPrenom(request.prenom());
        if (request.dateNaissance() != null && !request.dateNaissance().isBlank()) {
            etudiant.setDateNaissance(LocalDate.parse(request.dateNaissance()));
        }
        etudiant.setEmail(request.email());
        etudiant.setMotDePasse(passwordEncoder.encode(request.motDePasse()));
        etudiant.setRole(Role.ETUDIANT);
        etudiant.setIne(request.ine());
        etudiant.setFiliere(filiere);
        etudiant.setNiveau(niveau);

        Etudiant saved = etudiantRepository.save(etudiant);
        User principal = new User(saved.getEmail(), saved.getMotDePasse(), java.util.List.of());
        String token = jwtService.generateToken(principal, Map.of(
                "role", saved.getRole().name(),
                "userId", saved.getId()
        ));
        return toAuthResponse(token, saved);
    }

    @GetMapping("/etudiants/check")
    public CheckUniqueResponse checkEtudiant(@RequestParam(required = false) String email,
                                             @RequestParam(required = false) String ine) {
        boolean emailUsed = email != null && utilisateurRepository.existsByEmail(email);
        boolean ineUsed = ine != null && etudiantRepository.existsByIne(ine);
        return new CheckUniqueResponse(emailUsed, ineUsed);
    }

    private boolean checkPasswordAndUpgrade(Utilisateur utilisateur, String rawPassword) {
        String stored = utilisateur.getMotDePasse();
        if (stored == null) {
            return false;
        }
        boolean isBcrypt = stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$");
        if (isBcrypt) {
            return passwordEncoder.matches(rawPassword, stored);
        }
        if (stored.equals(rawPassword)) {
            utilisateur.setMotDePasse(passwordEncoder.encode(rawPassword));
            utilisateurRepository.save(utilisateur);
            return true;
        }
        return false;
    }

    private AuthResponse toAuthResponse(String token, Utilisateur utilisateur) {
        String filiere = null;
        String niveau = null;
        String departement = null;
        if (utilisateur instanceof Etudiant etudiant) {
            filiere = etudiant.getFiliere() == null ? null : etudiant.getFiliere().name();
            niveau = etudiant.getNiveau() == null ? null : etudiant.getNiveau().name();
        }
        if (utilisateur instanceof ChefDpt chef) {
            if (chef.getDepartement() != null) {
                departement = chef.getDepartement().getNomDepartement();
            }
        }
        return new AuthResponse(
                token,
                utilisateur.getId(),
                utilisateur.getRole().name(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                filiere,
                niveau,
                departement
        );
    }
}
