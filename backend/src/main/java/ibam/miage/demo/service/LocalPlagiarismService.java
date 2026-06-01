package ibam.miage.demo.service;

import ibam.miage.demo.domain.Document;
import ibam.miage.demo.domain.Theme;
import ibam.miage.demo.repository.DocumentRepository;
import ibam.miage.demo.repository.ThemeRepository;
import ibam.miage.demo.web.dto.PlagiarismResult;
import ibam.miage.demo.web.dto.PlagiarismSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class LocalPlagiarismService {

    private final DocumentRepository documentRepository;

    public PlagiarismResult check(String texte, Long documentId) {
        // ... (existing logic for documents)
        List<Document> references = documentId != null
            ? documentRepository.findAllValidesExcept(documentId)
            : documentRepository.findAll().stream()
                .filter(Document::isValidePourComparaison)
                .collect(Collectors.toList());

        if (references.isEmpty()) {
            log.warn("⚠️ Aucun document de référence en BD");
            return buildEmptyResult();
        }

        log.info("📚 {} documents de référence disponibles", references.size());

        // Normaliser le texte soumis
        String texteNorm = normalize(texte);
        
        // Découper en phrases significatives (min 8 mots)
        List<String> phrases = Arrays.stream(texte.split("[.!?]+"))
            .map(String::trim)
            .filter(p -> p.split("\\s+").length >= 8)
            .collect(Collectors.toList());

        if (phrases.isEmpty()) {
            log.warn("⚠️ Aucune phrase significative détectée");
            return buildEmptyResult();
        }

        log.info("📝 {} phrases à analyser", phrases.size());

        // Pré-calculer les n-grams de chaque doc de référence
        Map<Long, Set<String>> refNgrams = new HashMap<>();
        Map<Long, String> refTexts = new HashMap<>();
        
        for (Document ref : references) {
            if (ref.getContenuBrut() != null && !ref.getContenuBrut().isBlank()) {
                String refNorm = normalize(ref.getContenuBrut());
                refTexts.put(ref.getId(), refNorm);
                refNgrams.put(ref.getId(), generateNgrams(refNorm, 5));
            }
        }

        List<PlagiarismSource> allMatches = new ArrayList<>();
        int phrasesMatchees = 0;

        // Pour chaque phrase du texte soumis
        for (String phrase : phrases) {
            if (isBoilerplate(phrase)) {
                log.info("⏭️ Saut d'une phrase (boilerplate détecté) : {}", phrase.substring(0, Math.min(30, phrase.length())) + "...");
                continue;
            }
            String phraseNorm = normalize(phrase);
            if (phraseNorm.length() < 30) continue;

            Set<String> phraseNgrams = generateNgrams(phraseNorm, 5);
            double bestScore = 0.0;
            Document bestDoc = null;

            // Comparer avec chaque doc de référence
            for (Document ref : references) {
                String refText = refTexts.get(ref.getId());
                if (refText == null) continue;

                // MÉTHODE 1 : Détection de sous-chaîne exacte (30+ caractères)
                if (refText.contains(phraseNorm.substring(0, Math.min(phraseNorm.length(), 30)))) {
                    bestScore = 1.0;
                    bestDoc = ref;
                    break;
                }

                // MÉTHODE 2 : Similarité par n-grams (Jaccard sur n-grams)
                Set<String> refNg = refNgrams.get(ref.getId());
                if (refNg == null || refNg.isEmpty()) continue;

                double score = jaccardSimilarity(phraseNgrams, refNg);
                
                if (score > bestScore) {
                    bestScore = score;
                    bestDoc = ref;
                }
            }

            // Seuil : 0.25 pour n-grams, 1.0 pour match exact
            if (bestScore >= 0.25 && bestDoc != null) {
                phrasesMatchees++;
                
                allMatches.add(PlagiarismSource.builder()
                    .url("Document local: " + bestDoc.getTitre())
                    .pageTitle(bestDoc.getTitre())
                    .matchedText(phrase.substring(0, Math.min(100, phrase.length())) + "...")
                    .similarityScore(Math.round(bestScore * 100.0) / 100.0)
                    .build());
                
                log.info("🎯 Match phrase → {} (score: {})", 
                    bestDoc.getTitre(), 
                    String.format("%.2f", bestScore));
            }
        }

        double percentage = phrases.isEmpty() ? 0.0 :
            (double) phrasesMatchees / phrases.size() * 100.0;

        log.info("📊 Plagiat local: {}% ({}/{} phrases matchées)",
            Math.round(percentage * 10.0) / 10.0,
            phrasesMatchees, phrases.size());

        return PlagiarismResult.builder()
            .plagiarismPercentage(Math.round(percentage * 10.0) / 10.0)
            .sources(deduplicateAndLimit(allMatches, 10))
            .chunksAnalyzed(phrases.size())
            .chunksMatched(phrasesMatchees)
            .build();
    }

    private final ThemeRepository themeRepository;

    public PlagiarismResult checkTheme(String themeIntitule) {
        log.info("🔍 Vérification locale du thème : {}", themeIntitule);
        String themeNorm = normalize(themeIntitule);
        // Utilisation de n-grams plus courts (4) pour les thèmes pour capturer plus de similarité
        Set<String> themeNgrams = generateNgrams(themeNorm, 4);

        List<PlagiarismSource> allMatches = new ArrayList<>();
        double highestScore = 0.0;

        // 1. Comparer avec les thèmes extraits des documents de référence
        List<Document> references = documentRepository.findAll().stream()
            .filter(d -> d.isValidePourComparaison() && d.getThemeExtrait() != null)
            .collect(Collectors.toList());

        for (Document doc : references) {
            String refThemeNorm = normalize(doc.getThemeExtrait());
            double score = jaccardSimilarity(themeNgrams, generateNgrams(refThemeNorm, 4));
            
            // Seuil abaissé à 0.25 pour les thèmes courts
            if (score > 0.25) { 
                allMatches.add(PlagiarismSource.builder()
                    .url("Thème extrait du document : " + doc.getTitre())
                    .pageTitle(doc.getTitre())
                    .matchedText(doc.getThemeExtrait())
                    .similarityScore(Math.round(score * 100.0) / 100.0)
                    .build());
                if (score > highestScore) highestScore = score;
            }
        }

        // 2. Comparer avec les autres thèmes validés en base
        List<Theme> existingThemes = themeRepository.findAll().stream()
            .filter(Theme::isValidePourComparaison)
            .collect(Collectors.toList());

        log.info("📊 Comparaison avec {} thèmes validés en base", existingThemes.size());

        for (Theme t : existingThemes) {
            String refThemeNorm = normalize(t.getIntitule());
            double score = jaccardSimilarity(themeNgrams, generateNgrams(refThemeNorm, 4));
            
            if (score > 0.25) {
                allMatches.add(PlagiarismSource.builder()
                    .url("Thème validé : " + t.getIntitule())
                    .pageTitle(t.getIntitule())
                    .matchedText(t.getIntitule())
                    .similarityScore(Math.round(score * 100.0) / 100.0)
                    .build());
                if (score > highestScore) highestScore = score;
            }
        }

        // Le pourcentage est directement le plus haut score de similarité
        double percentage = Math.min(100.0, highestScore * 100.0);

        return PlagiarismResult.builder()
            .plagiarismPercentage(Math.round(percentage * 10.0) / 10.0)
            .sources(deduplicateAndLimit(allMatches, 5))
            .chunksAnalyzed(1)
            .chunksMatched(highestScore > 0.4 ? 1 : 0) // On considère matché si score > 40%
            .build();
    }

    /**
     * Normalise le texte : minuscules, suppression ponctuation, espaces multiples
     */
    private String normalize(String text) {
        if (text == null) return "";
        return text.toLowerCase()
            .replaceAll("[^a-zà-ÿ0-9\\s]", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    /**
     * Détecte si une phrase fait partie des sections à ignorer (Remerciements, Présentation, etc.)
     */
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

    /**
     * Génère les n-grams (séquences de n caractères consécutifs)
     * Exemple : "bonjour" avec n=3 → ["bon", "onj", "njo", "jou", "our"]
     */
    private Set<String> generateNgrams(String text, int n) {
        Set<String> ngrams = new HashSet<>();
        if (text.length() < n) return ngrams;
        
        for (int i = 0; i <= text.length() - n; i++) {
            ngrams.add(text.substring(i, i + n));
        }
        return ngrams;
    }

    /**
     * Similarité de Jaccard : |A ∩ B| / |A ∪ B|
     * Valeur entre 0 et 1 (1 = identiques)
     */
    private double jaccardSimilarity(Set<String> set1, Set<String> set2) {
        if (set1.isEmpty() || set2.isEmpty()) return 0.0;
        
        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        
        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);
        
        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    /**
     * Déduplique par titre et garde les meilleurs scores
     */
    private List<PlagiarismSource> deduplicateAndLimit(
            List<PlagiarismSource> sources, int limit) {
        // Regrouper par titre de document
        Map<String, List<PlagiarismSource>> grouped = sources.stream()
            .collect(Collectors.groupingBy(PlagiarismSource::getPageTitle));

        List<PlagiarismSource> consolidated = new ArrayList<>();

        for (Map.Entry<String, List<PlagiarismSource>> entry : grouped.entrySet()) {
            List<PlagiarismSource> matches = entry.getValue();
            // Trier par score de similarité décroissant
            matches.sort(Comparator.comparingDouble(PlagiarismSource::getSimilarityScore).reversed());

            // Prendre le meilleur score comme score de la source
            double bestScore = matches.get(0).getSimilarityScore();
            
            // Collecter les extraits uniques (en limiter le nombre pour rester lisible)
            String aggregatedText = matches.stream()
                .map(PlagiarismSource::getMatchedText)
                .distinct()
                .limit(3) // On limite à 3 extraits significatifs par doc pour ne pas saturer le rapport
                .collect(Collectors.joining(" [...] "));

            consolidated.add(PlagiarismSource.builder()
                .pageTitle(entry.getKey())
                .url("[Base de données locale] " + entry.getKey())
                .similarityScore(bestScore)
                .matchedText(aggregatedText)
                .build());
        }

        return consolidated.stream()
            .sorted(Comparator.comparingDouble(PlagiarismSource::getSimilarityScore).reversed())
            .limit(limit)
            .collect(Collectors.toList());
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
