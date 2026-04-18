package ibam.miage.demo;

import ibam.miage.demo.service.PdfIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@Slf4j
@RequiredArgsConstructor
public class StartupIngestion implements 
        ApplicationListener<ApplicationReadyEvent> {

    private final PdfIngestionService pdfIngestionService;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        log.info("🚀 Lancement ingestion PDFs au démarrage...");
        // Lance en arrière-plan pour ne pas bloquer le démarrage
        CompletableFuture.runAsync(pdfIngestionService::ingestAll);
    }
}
