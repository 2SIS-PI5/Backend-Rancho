package sptech.school;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.context.ApplicationContext;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.service.AvaliacaoEmailService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AvaliacaoEmailServiceTest {

    private AvaliacaoRepository repository;
    private JavaMailSender mailSender;
    private AvaliacaoEmailService service;
    private Avaliacao avaliacao;

    @BeforeEach
    void setUp() throws Exception {
        repository = mock(AvaliacaoRepository.class);
        mailSender = mock(JavaMailSender.class);
        service = new AvaliacaoEmailService(repository, mailSender, mock(ApplicationContext.class));
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(service, "username", "sender@example.com");
        ReflectionTestUtils.setField(service, "remetente", "sender@example.com");

        Funcionario funcionario = new Funcionario();
        funcionario.setId(2L);
        funcionario.setNome("Funcionário");
        funcionario.setEmail("employee@example.com");
        funcionario.setStatus(StatusFuncionario.ATIVO);

        avaliacao = new Avaliacao();
        avaliacao.setId(1L);
        avaliacao.setFuncionario(funcionario);
        avaliacao.setNota(5);
        avaliacao.setDescricao(null);
        avaliacao.setCriadoEm(LocalDateTime.now());
        when(repository.findAllByIdForEmailUpdate(List.of(1L))).thenReturn(List.of(avaliacao));
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
    }

    @Test
    void enviaAvaliacaoSemDescricaoEPersisteMarcadorDeSucesso() {
        assertTrue(service.enviarAvaliacao(1L));

        assertNotNull(avaliacao.getEmailEnviadoEm());
        assertNull(avaliacao.getEmailUltimoErro());
        verify(mailSender).send(any(MimeMessage.class));
        verify(repository).saveAll(List.of(avaliacao));
        verify(repository).findAllByIdForEmailUpdate(List.of(1L));
    }

    @Test
    void persisteTentativaQuandoEnvioFalhaSemFalharAvaliacao() {
        doThrow(new MailSendException("SMTP unavailable"))
                .when(mailSender).send(any(MimeMessage.class));

        assertFalse(service.enviarAvaliacao(1L));

        assertNull(avaliacao.getEmailEnviadoEm());
        assertEquals(1, avaliacao.getEmailTentativas());
        assertEquals("SMTP unavailable", avaliacao.getEmailUltimoErro());
        verify(repository).saveAll(List.of(avaliacao));
    }

    @Test
    void retriesAfterSmtpFailureAndRecordsSuccessOnSecondAttempt() {
        doThrow(new MailSendException("SMTP unavailable"))
                .doNothing()
                .when(mailSender).send(any(MimeMessage.class));

        assertFalse(service.enviarAvaliacao(1L));
        assertEquals(1, avaliacao.getEmailTentativas());
        assertNull(avaliacao.getEmailEnviadoEm());

        assertTrue(service.enviarAvaliacao(1L));

        assertEquals(1, avaliacao.getEmailTentativas());
        assertNotNull(avaliacao.getEmailEnviadoEm());
        assertNull(avaliacao.getEmailUltimoErro());
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void competingImmediateAndScheduledPathsSkipAnAlreadySentEvaluation() {
        when(repository.findAllByIdForEmailUpdate(List.of(1L)))
                .thenReturn(List.of(avaliacao), List.of(avaliacao));

        assertTrue(service.enviarAvaliacao(1L));
        assertTrue(service.enviarGrupo(List.of(avaliacao)));

        verify(repository, times(2)).findAllByIdForEmailUpdate(List.of(1L));
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void emailClaimUsesDatabasePessimisticWriteLock() throws Exception {
        Lock lock = AvaliacaoRepository.class
                .getMethod("findAllByIdForEmailUpdate", List.class)
                .getAnnotation(Lock.class);

        assertNotNull(lock);
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lock.value());
    }

    @Test
    void naoReenviaAvaliacaoJaMarcadaComoEnviada() {
        avaliacao.setEmailEnviadoEm(LocalDateTime.now());

        assertFalse(service.enviarAvaliacao(1L));

        verifyNoInteractions(mailSender);
        verify(repository, never()).saveAll(any());
    }
}
