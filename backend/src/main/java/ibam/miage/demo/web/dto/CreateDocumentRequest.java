package ibam.miage.demo.web.dto;

public record CreateDocumentRequest(
        Long etudiantId,
        String titre,
        String contenuBrut
) {
}
