package ibam.miage.demo.web.dto;

import ibam.miage.demo.domain.VerificationType;

public record CreateVerificationRequest(
        Long etudiantId,
        VerificationType typeAnalyse,
        Long documentId,
        Long themeId,
        String titre,
        String contenuBrut
) {
}
