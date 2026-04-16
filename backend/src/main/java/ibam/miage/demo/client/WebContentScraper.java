package ibam.miage.demo.client;

import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class WebContentScraper {

    /**
     * Extrait le contenu textuel d'une URL.
     * Le contenu est mis en cache pour éviter de scraper plusieurs fois la même page.
     */
    @Cacheable(value = "web-content", key = "#url")
    public String fetchPageContent(String url) {
        try {
            log.info("🌐 Scraping de: {}", url);
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36")
                    .timeout(10000) // 10 secondes timeout
                    .get();

            // On essaie de cibler le contenu principal pour éviter les headers/footers
            String mainText = doc.select("article, main, .content, .post, #content").text();
            
            if (mainText.isEmpty()) {
                mainText = doc.body().text();
            }

            log.info("📄 Contenu récupéré: {} caractères", mainText.length());

            if (mainText.isBlank()) {
                log.warn("⚠️ Contenu vide pour {}", url);
                return "";
            }

            // Limiter à 5000 caractères pour ne pas saturer la mémoire et rester dans les limites des modèles
            return mainText.substring(0, Math.min(5000, mainText.length()));

        } catch (Exception e) {
            log.warn("❌ Impossible de scraper {}: {}", url, e.getMessage());
            return "";
        }
    }
}
