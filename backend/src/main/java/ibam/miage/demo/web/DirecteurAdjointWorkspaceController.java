package ibam.miage.demo.web;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.domain.DocumentStatus;
import ibam.miage.demo.domain.Theme;
import ibam.miage.demo.domain.ThemeStatus;
import ibam.miage.demo.repository.DirecteurAdjointRepository;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ThemeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/da")
public class DirecteurAdjointWorkspaceController {

    private final DirecteurAdjointRepository directeurAdjointRepository;
    private final ThemeRepository themeRepository;
    private final DocumentRepository documentRepository;

    public DirecteurAdjointWorkspaceController(DirecteurAdjointRepository directeurAdjointRepository,
                                               ThemeRepository themeRepository,
                                               DocumentRepository documentRepository) {
        this.directeurAdjointRepository = directeurAdjointRepository;
        this.themeRepository = themeRepository;
        this.documentRepository = documentRepository;
    }

    @GetMapping("/{daId}/themes")
    public List<Theme> themesEnAttente(@PathVariable Long daId) {
        directeurAdjointRepository.findById(daId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "directeur adjoint introuvable"));
        return themeRepository.findAll().stream()
                .filter(t -> t.getStatut() == ThemeStatus.VALIDE_CHEF)
                .collect(Collectors.toList());
    }

    @GetMapping("/{daId}/documents")
    public List<Document> documentsEnAttente(@PathVariable Long daId) {
        directeurAdjointRepository.findById(daId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "directeur adjoint introuvable"));
        return documentRepository.findAll().stream()
                .filter(d -> d.getStatut() == DocumentStatus.VALIDE_CHEF)
                .collect(Collectors.toList());
    }
}
