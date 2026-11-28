package sptech.school.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.config.RanchoTime;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.service.exception.EmailProcessingRejectedException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
@Slf4j
public class AvaliacaoEmailService {
    private final AvaliacaoRepository repository;
    private final JavaMailSender mailSender;
    private final ApplicationContext applicationContext;
    private final AvaliacaoEmailTemplate template = new AvaliacaoEmailTemplate();

    @Value("${rancho.avaliacao.email.enabled:false}")
    private boolean enabled;
    @Value("${spring.mail.username:}")
    private String username;
    @Value("${rancho.avaliacao.email.remetente:}")
    private String remetente;
    @Value("${rancho.avaliacao.email.hora-envio:9}")
    private int horaEnvio;
    @Value("${rancho.avaliacao.email.janela-dias:3}")
    private int janelaDias;
    @Value("${rancho.avaliacao.email.max-tentativas:3}")
    private int maxTentativas;
    @Value("${rancho.avaliacao.email.teste:false}")
    private boolean teste;
    @Value("${rancho.avaliacao.email.manual-cooldown-segundos:60}")
    private long manualCooldownSegundos;

    private final AtomicBoolean processamentoEmAndamento = new AtomicBoolean(false);
    private final AtomicLong ultimoProcessamentoManual = new AtomicLong(0);

    public boolean isTesteHabilitado() {
        return teste;
    }

    public Resultado processar(boolean ignorarJanelaEData) {
        if (ignorarJanelaEData && !teste) {
            log.warn("Processamento manual de avaliações rejeitado: modo de teste desabilitado.");
            throw new EmailProcessingRejectedException("Processamento manual não habilitado.");
        }
        reservarProcessamento(ignorarJanelaEData);
        long inicioProcessamento = System.nanoTime();
        log.info("Processamento de avaliações iniciado. modo={}",
                ignorarJanelaEData ? "manual" : "automatico");
        try {
            return processarInterno(ignorarJanelaEData, inicioProcessamento);
        } catch (RuntimeException exception) {
            log.warn("Processamento de avaliações falhou. modo={}, tipoErro={}, duracaoMs={}",
                    ignorarJanelaEData ? "manual" : "automatico",
                    exception.getClass().getSimpleName(),
                    (System.nanoTime() - inicioProcessamento) / 1_000_000);
            throw exception;
        } finally {
            processamentoEmAndamento.set(false);
        }
    }

    private Resultado processarInterno(boolean ignorarJanelaEData, long inicioProcessamento) {
        if (!enabled || username == null || username.isBlank()) {
            log.info("Processamento de avaliações encerrado sem envio: recurso desabilitado ou sem configuração.");
            return new Resultado(0, 0, 0, 0);
        }
        var agora = LocalDateTime.now(RanchoTime.CLOCK);
        LocalDate hoje = agora.toLocalDate();
        LocalDateTime inicio = ignorarJanelaEData
                ? hoje.atStartOfDay()
                : hoje.minusDays(Math.max(1, janelaDias)).atStartOfDay();
        LocalDateTime fim = ignorarJanelaEData ? agora.plusSeconds(1) : hoje.atStartOfDay();
        List<Avaliacao> pendentes = repository.buscarPendentesParaEmail(inicio, fim, maxTentativas);
        Map<Long, List<Avaliacao>> grupos = new LinkedHashMap<>();
        pendentes.forEach(a -> grupos.computeIfAbsent(a.getFuncionario().getId(),
                ignored -> new java.util.ArrayList<>()).add(a));
        int enviados = 0;
        int falhas = 0;
        int limite = 0;
        for (List<Avaliacao> grupo : grupos.values()) {
            if (limite++ >= 50) break;
            if (applicationContext.getBean(AvaliacaoEmailService.class).enviarGrupo(grupo)) enviados++;
            else falhas++;
            if (limite < 50) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        long semEmail = repository.countPendentesSemEmail(inicio, fim, maxTentativas);
        long semComentario = repository.countPendentesSemComentario(inicio, fim);
        Resultado resultado = new Resultado(enviados, falhas, semEmail, semComentario);
        log.info("Processamento de avaliações concluído. modo={}, gruposEnviados={}, gruposComFalha={}, "
                        + "semEmail={}, semComentario={}, duracaoMs={}",
                ignorarJanelaEData ? "manual" : "automatico",
                enviados, falhas, semEmail, semComentario,
                (System.nanoTime() - inicioProcessamento) / 1_000_000);
        return resultado;
    }

    private void reservarProcessamento(boolean manual) {
        if (!processamentoEmAndamento.compareAndSet(false, true)) {
            log.warn("Processamento de avaliações rejeitado: já existe uma execução em andamento.");
            throw new EmailProcessingRejectedException("Já existe um processamento em andamento.");
        }
        if (manual) {
            long agora = System.currentTimeMillis();
            long ultimo = ultimoProcessamentoManual.get();
            long cooldownMillis = Math.max(0, manualCooldownSegundos) * 1000;
            if (agora - ultimo < cooldownMillis
                    || !ultimoProcessamentoManual.compareAndSet(ultimo, agora)) {
                processamentoEmAndamento.set(false);
                log.warn("Processamento manual de avaliações rejeitado: intervalo mínimo não atingido.");
                throw new EmailProcessingRejectedException(
                        "Aguarde antes de iniciar outro processamento manual.");
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean enviarGrupo(List<Avaliacao> grupo) {
        return claimAndSend(grupo.stream().map(Avaliacao::getId).toList(), true);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean enviarAvaliacao(Long avaliacaoId) {
        if (!enabled || username == null || username.isBlank()) {
            return false;
        }
        return claimAndSend(List.of(avaliacaoId), false);
    }

    private boolean claimAndSend(List<Long> avaliacaoIds, boolean noPendingIsSuccess) {
        // After acquiring PESSIMISTIC_WRITE lock in repository.findAllByIdForEmailUpdate,
        // re-check the retry limit against fresh DB state by filtering using current emailTentativas
        List<Avaliacao> pendentes = repository.findAllByIdForEmailUpdate(avaliacaoIds)
                .stream()
                .filter(avaliacao -> avaliacao.getEmailEnviadoEm() == null)
                .filter(avaliacao -> (avaliacao.getEmailTentativas() == null ? 0 : avaliacao.getEmailTentativas()) < maxTentativas)
                .filter(avaliacao -> avaliacao.getFuncionario().getStatus() == StatusFuncionario.ATIVO)
                .filter(avaliacao -> avaliacao.getFuncionario().getEmail() != null
                        && !avaliacao.getFuncionario().getEmail().isBlank())
                .toList();
        if (pendentes.isEmpty()) {
            return noPendingIsSuccess;
        }
        Funcionario funcionario = pendentes.get(0).getFuncionario();
        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, true, "UTF-8");
            helper.setFrom(remetente == null || remetente.isBlank() ? username : remetente, "Rancho do Comanche");
            helper.setTo(funcionario.getEmail());
            helper.setSubject(template.assunto(pendentes.size()));
            AvaliacaoEmailTemplate.Conteudo conteudo = template.criar(funcionario, pendentes);
            ClassPathResource logo = new ClassPathResource("email/logo_rancho.png");
            String html = logo.exists()
                    ? conteudo.html()
                    : conteudo.html().replaceFirst("<img src=\"cid:logo\"[^>]*>", "");
            helper.setText(conteudo.texto(), html);
            if (logo.exists()) {
                helper.addInline("logo", logo);
            }
            mailSender.send(mensagem);
        } catch (Exception erro) {
            String mensagem = sanitizarErro(erro.getMessage());
            pendentes.forEach(avaliacao -> {
                avaliacao.setEmailTentativas((avaliacao.getEmailTentativas() == null ? 0 : avaliacao.getEmailTentativas()) + 1);
                avaliacao.setEmailUltimoErro(mensagem);
            });
            repository.saveAll(pendentes);
            log.warn("Falha ao enviar avaliações do funcionário ID {}", funcionario.getId());
            return false;
        }
        LocalDateTime agora = LocalDateTime.now(RanchoTime.CLOCK);
        pendentes.forEach(avaliacao -> {
            avaliacao.setEmailEnviadoEm(agora);
            avaliacao.setEmailUltimoErro(null);
        });
        repository.saveAll(pendentes);
        return true;
    }

    private String sanitizarErro(String erro) {
        if (erro == null || erro.isBlank()) return "Falha ao enviar e-mail";
        String limpo = erro.replaceAll("(?i)(password|username|user|pass)\\s*[:=]\\s*[^\\s,;]+", "$1=[redacted]")
                .replaceAll("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+", "[redacted]");
        return limpo.length() > 255 ? limpo.substring(0, 255) : limpo;
    }

    public boolean dentroDaJanela() {
        int hora = LocalDateTime.now(RanchoTime.CLOCK).getHour();
        return hora >= horaEnvio && hora <= 21;
    }

    public String preview(boolean plural) {
        Funcionario funcionario = new Funcionario();
        funcionario.setNome("Maria Souza");
        List<Avaliacao> amostras = new java.util.ArrayList<>();
        int[] notas = plural ? new int[]{5, 3, 4} : new int[]{5};
        String[] descricoes = {
                "Excelente trabalho nesta semana.",
                "A organização melhorou muito.\nAtenção especial ao atendimento, acentos & <b>detalhes</b>.",
                "Boa evolução e colaboração com a equipe."
        };
        for (int i = 0; i < notas.length; i++) {
            Avaliacao avaliacao = new Avaliacao();
            avaliacao.setNota(notas[i]);
            avaliacao.setDescricao(descricoes[i]);
            avaliacao.setCriadoEm(LocalDateTime.now(RanchoTime.CLOCK).minusDays(i + 1));
            amostras.add(avaliacao);
        }
        String html = template.criar(funcionario, amostras).html();
        ClassPathResource logo = new ClassPathResource("email/logo_rancho.png");
        if (logo.exists()) {
            try (var input = logo.getInputStream()) {
                String dataUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(input.readAllBytes());
                return html.replace("cid:logo", dataUri);
            } catch (java.io.IOException ignored) {
                return html.replaceFirst("<img src=\"cid:logo\"[^>]*>", "");
            }
        }
        return html.replaceFirst("<img src=\"cid:logo\"[^>]*>", "");
    }

    public record Resultado(int enviados, int falhas, long semEmail, long semComentario) {
    }
}
