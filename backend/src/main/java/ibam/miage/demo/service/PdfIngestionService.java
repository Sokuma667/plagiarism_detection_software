package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.domain.DocumentStatus;
import ibam.miage.demo.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@Slf4j
@RequiredArgsConstructor
public class PdfIngestionService {

    private final DocumentRepository documentRepository;

    // Chemin configurable — par défaut "rapport" relatif au répertoire de lancement
    @Value("${app.rapport.folder:rapport}")
    private String rapportFolder;

    public void ingestAll() {
        File folder = resolveRapportFolder();

        if (!folder.exists() || !folder.isDirectory()) {
            log.error("❌ Dossier 'rapport' introuvable: {}", folder.getAbsolutePath());
            log.error("   → Vérifiez que le backend est lancé depuis le bon répertoire ({})", 
                Paths.get("").toAbsolutePath());
            return;
        }

        log.info("📂 Dossier rapport trouvé : {}", folder.getAbsolutePath());

        File[] pdfs = folder.listFiles(
            (dir, name) -> name.toLowerCase().endsWith(".pdf"));

        if (pdfs == null || pdfs.length == 0) {
            log.warn("⚠️ Aucun PDF dans {}", folder.getAbsolutePath());
            return;
        }

        log.info("📚 {} PDFs trouvés dans {}", pdfs.length, folder.getAbsolutePath());

        int indexed = 0;
        int skipped = 0;
        int errors = 0;

        for (File pdf : pdfs) {
            try {
                boolean wasIndexed = ingestPdf(pdf);
                if (wasIndexed) indexed++;
                else skipped++;
            } catch (Exception e) {
                errors++;
                log.error("❌ Erreur sur {}: {}", pdf.getName(), e.getMessage());
            }
        }

        long totalValides = documentRepository.findAll().stream()
            .filter(Document::isValidePourComparaison).count();

        log.info("✅ Ingestion terminée — {} nouveaux, {} déjà présents, {} erreurs", 
            indexed, skipped, errors);
        log.info("📊 Base de référence : {} documents disponibles pour comparaison", totalValides);
    }

    /**
     * Ingère un PDF. Retourne true si indexé, false si déjà présent.
     */
    public boolean ingestPdf(File pdfFile) throws Exception {
        String titre = pdfFile.getName().replace(".pdf", "");
        
        if (documentRepository.existsByTitre(titre)) {
            log.info("⏭️ Déjà indexé: {}", titre);
            return false;
        }

        String contenu = extractText(pdfFile);
        if (contenu == null || contenu.isBlank() || contenu.length() < 100) {
            log.warn("⚠️ PDF vide ou illisible: {} ({} caractères)", 
                pdfFile.getName(), contenu == null ? 0 : contenu.length());
            return false;
        }

        String firstPage = extractFirstPage(pdfFile);
        String extractedTheme = findThemeInText(firstPage);

        String cleaned = cleanText(contenu);

        Document doc = new Document();
        doc.setTitre(titre);
        doc.setContenuBrut(cleaned);
        doc.setThemeExtrait(extractedTheme);
        doc.setStatut(DocumentStatus.VALIDE);
        doc.setValidePourComparaison(true); // ← Clé pour le plagiat local
        documentRepository.save(doc);

        log.info("✅ Indexé: {} (Thème extrait: {})", titre, extractedTheme);
        return true;
    }

    private String extractFirstPage(File pdfFile) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(1);
            stripper.setEndPage(1);
            return stripper.getText(document);
        }
    }

    private String findThemeInText(String text) {
        if (text == null) return null;
        // Regex pour trouver "Theme" suivi de ":" ou d'espaces, puis capturer le reste de la ligne
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
            "(?i)th[èe]me\\s*[:\\s]\\s*(.*)", java.util.regex.Pattern.MULTILINE);
        java.util.regex.Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            String theme = matcher.group(1).trim();
            // On s'arrête si on rencontre un retour à la ligne ou un point trop loin
            return theme.split("\\n")[0].trim();
        }
        return null;
    }

    /**
     * Résout le chemin du dossier rapport.
     * Cherche d'abord en absolu, puis relatif au répertoire courant.
     */
    private File resolveRapportFolder() {
        File f = new File(rapportFolder);
        if (f.isAbsolute()) return f;
        
        // Chemin relatif au répertoire de lancement courant
        Path cwd = Paths.get("").toAbsolutePath();
        File fromCwd = cwd.resolve(rapportFolder).toFile();
        log.info("🔍 Tentative de résolution du dossier rapport: {}", fromCwd.getAbsolutePath());
        return fromCwd;
    }

    private String extractText(File pdfFile) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String cleanText(String text) {
        return text
            // Normaliser les espaces (espaces multiples, tabs, etc.)
            .replaceAll("\\s+", " ")
            // Retirer les caractères non-alphanumérique sauf ponctuation de base
            .replaceAll("[^\\p{L}\\p{N}\\s.,!?;:()'\"\\-]", " ")
            // Réparer les mots coupés par trait d'union en fin de ligne
            .replaceAll("(\\w)-(\\s)", "$1 ")
            .trim();
    }
}
