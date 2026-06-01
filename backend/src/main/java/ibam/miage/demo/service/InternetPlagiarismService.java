package ibam.miage.demo.service;

import ibam.miage.demo.client.SerpSearchClient;
import ibam.miage.demo.web.dto.PlagiarismResult;
import ibam.miage.demo.web.dto.PlagiarismSource;
import ibam.miage.demo.web.dto.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InternetPlagiarismService {

    private final SerpSearchClient searchClient;

    private static final Set<String> STOP_WORDS = Set.of(
        "le", "la", "les", "un", "une", "de", "du", "des", "et", "ou",
        "dans", "sur", "pour", "avec", "par", "est", "sont", "cette",
        "ces", "son", "sa", "ses", "leur", "leurs", "nous", "vous",
        "université", "rapport", "stage", "projet", "master", "licence",
        "introduction", "conclusion", "chapitre", "annexe", "page",
        "ainsi", "donc", "mais", "car", "que", "qui", "quoi", "dont",
        "the", "and", "for", "with", "that", "this", "from", "are"
    );

    private static final List<String> EXCLUDED_DOMAINS = List.of(
        "youtube.com", "facebook.com", "twitter.com", "instagram.com",
        "reddit.com", "tiktok.com", "play.google.com", "apps.apple.com",
        "amazon.", "pinterest.", "linkedin.com", "snapchat.com"
    );

    public InternetPlagiarismService(SerpSearchClient searchClient) {
        this.searchClient = searchClient;
    }

    public PlagiarismResult check(String texte, BiConsumer<Integer, String> progress) {
        if (texte == null || texte.isBlank()) {
            return buildEmptyResult();
        }

        try {
            boolean isShortText = texte.trim().split("\\s+").length < 20;
            List<String> allPhrases;

            if (isShortText) {
                progress.accept(35, "Analyse d'un texte court (Thème)...");
                allPhrases = List.of(texte.trim());
            } else {
                progress.accept(35, "Extraction des phrases significatives...");
                allPhrases = extractAllLongPhrases(texte);
                if (allPhrases.isEmpty()) {
                    log.warn("⚠️ Aucune phrase significative extraite du document.");
                    // Fallback : essayer sans ignorer les 300 premiers caractères
                    allPhrases = extractAllLongPhrasesBasic(texte);
                }
                
                if (allPhrases.isEmpty()) {
                    log.warn("❌ Toujours aucune phrase extraite. Texte trop court ou mal formaté.");
                    return buildEmptyResult();
                }
            }

            log.info("📄 {} phrases extraites pour comparaison", allPhrases.size());

            // Étape 2 : Construire des requêtes SerpAPI
            progress.accept(40, "Recherche sur internet...");
            
            Set<SearchResult> allRawResults = new LinkedHashSet<>();
            
            // Requête 1 : Bloc de texte exact (en guillemets pour précision)
            String exactQuery = constructExactQuery(texte);
            if (!exactQuery.isBlank()) {
                log.info("🔍 Requête 1 (Exacte) : \"{}\"", exactQuery);
                allRawResults.addAll(searchClient.search("\"" + exactQuery + "\""));
            }

            // Requête 2 : Titre + mots clés
            if (!isShortText) {
                String title = extractTitle(texte);
                if (!title.isBlank()) {
                    String titleQuery = title + " (site:scribd.com OR site:studocu.com OR \"rapport de stage\")";
                    log.info("🔍 Requête 2 (Titre) : {}", titleQuery);
                    allRawResults.addAll(searchClient.search(titleQuery));
                }
            }

            // Requête 3 : Mots clés larges si besoin
            if (allRawResults.isEmpty()) {
                String broadQuery = constructBroadQuery(texte);
                log.info("🔍 Requête 3 (Large) : {}", broadQuery);
                allRawResults.addAll(searchClient.search(broadQuery));
            }

            // Déduplication et filtrage
            List<SearchResult> validResults = allRawResults.stream()
                .filter(r -> r.getUrl() != null && r.getUrl().startsWith("http"))
                .filter(r -> !isExcludedDomain(r.getUrl()))
                .collect(Collectors.toMap(
                    SearchResult::getUrl,
                    r -> r,
                    (r1, r2) -> r1
                ))
                .values().stream()
                .limit(10) // Augmenté à 10 sources pour plus de chance de succès
                .collect(Collectors.toList());

            log.info("🔎 {} sources potentielles trouvées", validResults.size());

            if (validResults.isEmpty()) {
                progress.accept(85, "Aucune source trouvée sur internet.");
                return buildEmptyResult();
            }

            // Étape 4 : Scrap + comparaison
            progress.accept(60, "Analyse des sources...");

            List<PlagiarismSource> confirmedSources = new ArrayList<>();
            int totalPhrasesMatchees = 0;
            Set<String> uniquePhrasesMatchees = new HashSet<>();

            for (SearchResult result : validResults) {
                String pageContent = fetchPageContent(result.getUrl(), 8000);
                
                // Fallback snippet si scrap échoue
                String textToCompare = (pageContent != null && pageContent.length() > 200) 
                    ? pageContent 
                    : (result.getSnippet() != null ? result.getSnippet() : "");

                if (textToCompare.isBlank()) continue;

                String pageNorm = normalize(textToCompare);
                Set<String> pageTrigrams = wordTrigrams(pageNorm);
                
                int matchedInThisPage = 0;
                String firstMatchedPhrase = "";

                for (String phrase : allPhrases) {
                    String phraseNorm = normalize(phrase);
                    if (phraseNorm.length() < 15) continue;
                    
                    boolean isMatch = false;
                    // Vérification par sous-chaîne (robuste)
                    String sub = phraseNorm.substring(0, Math.min(phraseNorm.length(), 50));
                    if (pageNorm.contains(sub)) {
                        isMatch = true;
                    } else {
                        // Vérification par trigrammes (flexible)
                        Set<String> phraseTg = wordTrigrams(phraseNorm);
                        if (!phraseTg.isEmpty()) {
                            int totalTg = phraseTg.size();
                            int common = 0;
                            for (String tg : phraseTg) {
                                if (pageTrigrams.contains(tg)) common++;
                            }
                            double overlap = (double) common / totalTg;
                            if (overlap >= (isShortText ? 0.40 : 0.50)) {
                                isMatch = true;
                            }
                        }
                    }

                    if (isMatch) {
                        matchedInThisPage++;
                        if (firstMatchedPhrase.isEmpty()) firstMatchedPhrase = phrase;
                        if (!uniquePhrasesMatchees.contains(phrase)) {
                            uniquePhrasesMatchees.add(phrase);
                        }
                    }
                }

                if (matchedInThisPage > 0) {
                    double score = (double) matchedInThisPage / allPhrases.size();
                    log.info("✅ Match ! Source: {} | Phrases: {} | Score: {}%", 
                        result.getUrl(), matchedInThisPage, Math.round(score * 100));

                    confirmedSources.add(PlagiarismSource.builder()
                        .url(result.getUrl())
                        .pageTitle(result.getTitle())
                        .matchedText(firstMatchedPhrase)
                        .similarityScore(Math.round(score * 100.0) / 100.0)
                        .build());
                }
            }

            double finalPercentage = allPhrases.isEmpty() ? 0.0 
                : (double) uniquePhrasesMatchees.size() / allPhrases.size() * 100.0;

            log.info("📊 Score final Internet : {}% ({} phrases sur {})", 
                Math.round(finalPercentage * 10.0) / 10.0, uniquePhrasesMatchees.size(), allPhrases.size());

            progress.accept(90, "Finalisation...");

            return PlagiarismResult.builder()
                .plagiarismPercentage(Math.round(finalPercentage * 10.0) / 10.0)
                .sources(confirmedSources.stream()
                    .sorted(Comparator.comparingDouble(PlagiarismSource::getSimilarityScore).reversed())
                    .limit(5)
                    .collect(Collectors.toList()))
                .chunksAnalyzed(allPhrases.size())
                .chunksMatched(uniquePhrasesMatchees.size())
                .build();

        } catch (Exception e) {
            log.error("❌ Erreur critique InternetPlagiarismService : ", e);
            return buildEmptyResult();
        }
    }


    // ──────────────────────────────────────────────────────────────────
    // Scraping
    // ──────────────────────────────────────────────────────────────────

    /**
     * Récupère le contenu textuel d'une page web avec un timeout strict.
     * Retourne null si la page est inaccessible.
     */
    private String fetchPageContent(String url, int timeoutMs) {
        try {
            String lowerUrl = url.toLowerCase();
            
            // Gestion spécifique des PDF
            if (lowerUrl.endsWith(".pdf")) {
                log.info("📥 Téléchargement et extraction du PDF : {}", url);
                byte[] pdfBytes = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36")
                    .timeout(timeoutMs + 5000) // Un peu plus de temps pour les PDF
                    .ignoreContentType(true)
                    .execute()
                    .bodyAsBytes();
                
                try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    // Limiter l'extraction aux 20 premières pages pour éviter les timeouts et la mémoire
                    int pages = Math.min(20, document.getNumberOfPages());
                    stripper.setStartPage(1);
                    stripper.setEndPage(pages);
                    String pdfText = stripper.getText(document);
                    log.info("📄 PDF extrait : {} caractères ({} pages)", pdfText.length(), pages);
                    return pdfText;
                }
            }

            // Scraping HTML classique avec Jsoup
            org.jsoup.nodes.Document doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36")
                .timeout(timeoutMs)
                .ignoreHttpErrors(true)
                .get();

            // Cibler le contenu principal
            String main = doc.select("article, main, .content, #content, .post-content, p, section").text();
            if (main.isBlank()) {
                main = doc.body() != null ? doc.body().text() : "";
            }

            // Limiter à 100k caractères pour les documents
            String content = main.length() > 100000 ? main.substring(0, 100000) : main;
            log.debug("📄 Scraping {} → {} caractères", url, content.length());
            return content;
        } catch (Exception e) {
            log.warn("⚠️ Impossible de scraper {} : {}", url, e.getMessage());
            return null;
        }
    }

    // ──────────────────────────────────────────────────────────────────
    // Méthodes de similarité
    // ──────────────────────────────────────────────────────────────────



    // ──────────────────────────────────────────────────────────────────
    // Extraction de mots-clés et phrases
    // ──────────────────────────────────────────────────────────────────

    /**
     * Construit la requête Google à partir d'un bloc continu de 25 mots
     * tiré du premier paragraphe significatif du document.
     * Google est bien meilleur pour trouver l'origine d'un bloc continu que de mots-clés épars.
     */
    private String constructExactQuery(String texte) {
        String[] lines = texte.split("\n");
        for (String line : lines) {
            String clean = line.replaceAll("[^a-zA-ZÀ-ÿ0-9\\s]", " ").replaceAll("\\s+", " ").trim();
            String[] words = clean.split("\\s+");
            if (words.length >= 12 && words.length <= 25) {
                return clean;
            }
        }
        return "";
    }

    private String constructBroadQuery(String texte) {
        String clean = normalize(texte);
        String[] words = clean.split("\\s+");
        int count = 0;
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.length() > 3 && !STOP_WORDS.contains(w)) {
                sb.append(w).append(" ");
                count++;
            }
            if (count > 10) break;
        }
        return sb.toString().trim();
    }

    private String extractTitle(String text) {
        String[] lines = text.split("\n");
        for (int i = 0; i < Math.min(15, lines.length); i++) {
            String trimmed = lines[i].trim();
            if (trimmed.length() > 20 && trimmed.length() < 120) {
                if (!isBoilerplate(trimmed)) return trimmed;
            }
        }
        return "";
    }

    private Set<String> wordTrigrams(String text) {
        String[] words = text.split("\\s+");
        Set<String> trigrams = new HashSet<>();
        for (int i = 0; i <= words.length - 3; i++) {
            trigrams.add(words[i] + " " + words[i + 1] + " " + words[i + 2]);
        }
        return trigrams;
    }

    /**
     * Extrait toutes les phrases d'au moins 8 mots du document.
     */
    private List<String> extractAllLongPhrases(String text) {
        // Prétraitement pour PDF : recoller les lignes qui ne finissent pas par une ponctuation
        String joinedText = text.replaceAll("([^.!?])\\n", "$1 ");
        
        String body = joinedText.length() > 500 ? joinedText.substring(300) : joinedText;
        return Arrays.stream(body.split("[.!?]+"))
            .map(String::trim)
            .filter(s -> s.split("\\s+").length >= 8)
            .filter(s -> !isBoilerplate(s))
            .collect(Collectors.toList());
    }

    private List<String> extractAllLongPhrasesBasic(String text) {
        return Arrays.stream(text.split("[.!?\\n]+"))
            .map(String::trim)
            .filter(s -> s.split("\\s+").length >= 6)
            .collect(Collectors.toList());
    }

    private String normalize(String text) {
        if (text == null) return "";
        return text.toLowerCase()
            .replaceAll("[^a-zà-ÿ0-9\\s]", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private boolean isBoilerplate(String text) {
        if (text == null) return false;
        String lower = text.toLowerCase();
        return lower.contains("remerciement") || 
               lower.contains("dédicace") ||
               lower.contains("dedicace") ||
               lower.contains("présentation de la structure") ||
               lower.contains("presentation de la structure") ||
               lower.contains("présentation de l'entreprise") ||
               lower.contains("presentation de l'entreprise") ||
               lower.contains("historique de l'entreprise") ||
               lower.contains("organigramme") ||
               lower.contains("sommaire") ||
               lower.contains("table des matières");
    }

    private boolean isExcludedDomain(String url) {
        if (url == null) return true;
        String lower = url.toLowerCase();
        return EXCLUDED_DOMAINS.stream().anyMatch(lower::contains);
    }

    private PlagiarismResult buildEmptyResult() {
        return PlagiarismResult.builder()
            .plagiarismPercentage(0.0)
            .sources(List.of())
            .chunksAnalyzed(0)
            .chunksMatched(0)
            .build();
    }
}
