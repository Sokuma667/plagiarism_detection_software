package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.domain.DocumentStatus;
import ibam.miage.demo.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class PdfIngestionService {

    private final DocumentRepository documentRepository;

    // Chemin relatif au dossier du projet
    private static final String RAPPORT_FOLDER = "rapport";

    public void ingestAll() {
        File folder = new File(RAPPORT_FOLDER);

        if (!folder.exists() || !folder.isDirectory()) {
            log.error("❌ Dossier introuvable: {}", 
                folder.getAbsolutePath());
            return;
        }

        File[] pdfs = folder.listFiles(
            (dir, name) -> name.toLowerCase().endsWith(".pdf"));

        if (pdfs == null || pdfs.length == 0) {
            log.warn("⚠️ Aucun PDF dans {}", folder.getAbsolutePath());
            return;
        }

        log.info("📂 {} PDFs trouvés dans {}", 
            pdfs.length, folder.getAbsolutePath());

        for (File pdf : pdfs) {
            try {
                ingestPdf(pdf);
            } catch (Exception e) {
                log.error("❌ Erreur sur {}: {}", 
                    pdf.getName(), e.getMessage());
            }
        }

        log.info("✅ Ingestion terminée !");
    }

    private void ingestPdf(File pdfFile) throws Exception {

        // Vérifier si déjà indexé par le titre
        String titre = pdfFile.getName().replace(".pdf", "");
        if (documentRepository.existsByTitre(titre)) {
            log.info("⏭️ Déjà indexé: {}", titre);
            return;
        }

        // Extraire le texte
        String contenu = extractText(pdfFile);
        if (contenu.isBlank() || contenu.length() < 100) {
            log.warn("⚠️ PDF vide ou illisible: {}", pdfFile.getName());
            return;
        }

        // Construire et sauvegarder le Document
        Document doc = new Document();
        doc.setTitre(titre);
        doc.setContenuBrut(cleanText(contenu));
        doc.setStatut(DocumentStatus.VALIDE);
        doc.setValidePourComparaison(true); // ← Clé pour le plagiat local
        documentRepository.save(doc);

        log.info("✅ Indexé: {} ({} caractères)", 
            titre, contenu.length());
    }

    private String extractText(File pdfFile) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String cleanText(String text) {
        return text
            .replaceAll("\\s+", " ")
            .replaceAll("[^\\p{L}\\p{N}\\s.,!?;:()'\"-]", " ")
            .replaceAll("(\\w)-(\\s)", "$1 ")
            .trim();
    }
}
