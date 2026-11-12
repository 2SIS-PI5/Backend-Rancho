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
import sptech.school.repository.AvaliacaoRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Base64;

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

    public boolean isTesteHabilitado() {
        return teste;
    }

    public Resultado processar(boolean ignorarJanelaEData) {
        if (!enabled || username == null || username.isBlank()) {
            log.info("Envio de avaliações por e-mail desabilitado ou sem configuração.");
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
        return new Resultado(enviados, falhas, semEmail, semComentario);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean enviarGrupo(List<Avaliacao> grupo) {
        Funcionario funcionario = grupo.get(0).getFuncionario();
        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, true, "UTF-8");
            helper.setFrom(remetente == null || remetente.isBlank() ? username : remetente, "Rancho do Comanche");
            helper.setTo(funcionario.getEmail());
            helper.setSubject(template.assunto(grupo.size()));
            AvaliacaoEmailTemplate.Conteudo conteudo = template.criar(funcionario, grupo);
            ClassPathResource logo = new ClassPathResource("email/logo_rancho.png");
            String html = logo.exists()
                    ? conteudo.html()
                    : conteudo.html().replaceFirst("<img src=\"cid:logo\"[^>]*>", "");
            helper.setText(conteudo.texto(), html);
            if (logo.exists()) {
                helper.addInline("logo", logo);
            }
            mailSender.send(mensagem);
            LocalDateTime agora = LocalDateTime.now(RanchoTime.CLOCK);
            grupo.forEach(avaliacao -> {
                avaliacao.setEmailEnviadoEm(agora);
                avaliacao.setEmailUltimoErro(null);
            });
            return true;
        } catch (Exception erro) {
            String mensagem = sanitizarErro(erro.getMessage());
            grupo.forEach(avaliacao -> {
                avaliacao.setEmailTentativas((avaliacao.getEmailTentativas() == null ? 0 : avaliacao.getEmailTentativas()) + 1);
                avaliacao.setEmailUltimoErro(mensagem);
            });
            log.warn("Falha ao enviar avaliações do funcionário ID {}", funcionario.getId());
            return false;
        }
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
