package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class AvaliacaoEmailScheduler {
    private final AvaliacaoEmailService service;

    @Scheduled(cron = "0 0 * * * *", zone = "America/Sao_Paulo")
    public void processarPorHora() {
        executar(false);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void processarAposInicializacao() {
        CompletableFuture.delayedExecutor(30, TimeUnit.SECONDS).execute(() -> {
            executar(false);
        });
    }

    private void executar(boolean teste) {
        try {
            if (teste || service.dentroDaJanela()) service.processar(false);
        } catch (RuntimeException ignored) {
            log.error("Falha inesperada no processamento de e-mails de avaliações.");
        }
    }
}
