package sptech.school;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.SetorRepository;
import sptech.school.service.AvaliacaoEmailService;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@Import(AvaliacaoEmailClaimMySqlIntegrationTest.MailCaptureConfiguration.class)
@EnabledIfEnvironmentVariable(
        named = "RANCHO_EMAIL_TEST_DB_URL",
        matches = "jdbc:mysql://[^/]+/rancho_email_test_[A-Za-z0-9_]+(?:\\?.*)?")
class AvaliacaoEmailClaimMySqlIntegrationTest {

    private static final String TEST_JWT_SECRET = "rancho-email-claim-test-secret-012345";

    @Autowired private DataSource dataSource;
    @Autowired private AvaliacaoEmailService emailService;
    @Autowired private AvaliacaoRepository avaliacoes;
    @Autowired private FuncionarioRepository funcionarios;
    @Autowired private SetorRepository setores;
    @Autowired private JavaMailSender mailSender;
    private Long setorId;
    private Long funcionarioId;
    private final List<Long> avaliacaoIds = new ArrayList<>();

    @DynamicPropertySource
    static void isolatedMysqlProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", AvaliacaoEmailClaimMySqlIntegrationTest::isolatedJdbcUrl);
        registry.add("spring.datasource.username", () -> requiredEnvironment("RANCHO_EMAIL_TEST_DB_USERNAME"));
        registry.add("spring.datasource.password", () -> environmentOrEmpty("RANCHO_EMAIL_TEST_DB_PASSWORD"));
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("jwt.secret", () -> TEST_JWT_SECRET);
        registry.add("rancho.avaliacao.email.enabled", () -> "false");
        registry.add("rancho.avaliacao.email.teste", () -> "false");
    }

    @BeforeEach
    void setUp() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            String catalog = connection.getCatalog();
            assertNotNull(catalog);
            assertTrue(catalog.matches("rancho_email_test_[A-Za-z0-9_]+"),
                    "Integration test refuses to write outside its dedicated MySQL schema.");
        }

        reset(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(ignored ->
                new MimeMessage(Session.getInstance(new Properties())));
        ReflectionTestUtils.setField(emailService, "enabled", true);
        ReflectionTestUtils.setField(emailService, "username", "test-sender@example.invalid");
        ReflectionTestUtils.setField(emailService, "remetente", "test-sender@example.invalid");

        String suffix = UUID.randomUUID().toString().replace("-", "");
        Setor setor = new Setor();
        setor.setNome("Email claim test " + suffix);
        setor = setores.saveAndFlush(setor);
        setorId = setor.getId();

        Funcionario funcionario = new Funcionario();
        funcionario.setNome("Email claim test " + suffix);
        funcionario.setTelefone("0000000000");
        funcionario.setEmail("email-claim-" + suffix + "@example.invalid");
        funcionario.setValorDiaria(new java.math.BigDecimal("100.00"));
        funcionario.setStatus(StatusFuncionario.ATIVO);
        funcionario.setSetor(setor);
        funcionarioId = funcionarios.saveAndFlush(funcionario).getId();
    }

    @AfterEach
    void cleanOnlyCreatedRows() {
        if (!avaliacaoIds.isEmpty()) {
            avaliacoes.deleteAllById(avaliacaoIds);
            avaliacoes.flush();
        }
        if (funcionarioId != null) {
            funcionarios.deleteById(funcionarioId);
            funcionarios.flush();
        }
        if (setorId != null) {
            setores.deleteById(setorId);
            setores.flush();
        }
        ReflectionTestUtils.setField(emailService, "enabled", false);
    }

    @Test
    void concurrentProcessorsClaimAndSendTheSameGroupOnlyOnce() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 10; attempt++) {
                List<Avaliacao> group = createGroup("round-" + attempt);
                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);
                CountDownLatch smtpEntered = new CountDownLatch(1);
                CountDownLatch releaseSmtp = new CountDownLatch(1);
                doAnswer(invocation -> {
                    smtpEntered.countDown();
                    assertTrue(releaseSmtp.await(5, TimeUnit.SECONDS));
                    return null;
                }).when(mailSender).send(any(MimeMessage.class));

                var first = executor.submit(() -> processGroup(group, ready, start));
                var second = executor.submit(() -> processGroup(group, ready, start));
                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();
                assertTrue(smtpEntered.await(5, TimeUnit.SECONDS));
                Thread.sleep(100);
                releaseSmtp.countDown();
                assertTrue(first.get(10, TimeUnit.SECONDS));
                assertTrue(second.get(10, TimeUnit.SECONDS));

                verify(mailSender, times(attempt + 1)).send(any(MimeMessage.class));
                for (Avaliacao item : group) {
                    Avaliacao persisted = avaliacoes.findById(item.getId()).orElseThrow();
                    assertNotNull(persisted.getEmailEnviadoEm());
                    assertNull(persisted.getEmailUltimoErro());
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void retryAfterSmtpFailureCanClaimAgainAndPersistSuccess() {
        List<Avaliacao> group = createGroup("retry");
        doThrow(new MailSendException("controlled SMTP failure"))
                .doNothing()
                .when(mailSender).send(any(MimeMessage.class));

        assertFalse(emailService.enviarGrupo(group));
        Avaliacao failed = avaliacoes.findById(group.get(0).getId()).orElseThrow();
        assertEquals(1, failed.getEmailTentativas());
        assertNotNull(failed.getEmailUltimoErro());
        assertNull(failed.getEmailEnviadoEm());

        assertTrue(emailService.enviarGrupo(group));
        Avaliacao sent = avaliacoes.findById(group.get(0).getId()).orElseThrow();
        assertEquals(1, sent.getEmailTentativas());
        assertNull(sent.getEmailUltimoErro());
        assertNotNull(sent.getEmailEnviadoEm());
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void immediateAndScheduledPathsCannotSendTheSameEvaluationTwice() throws Exception {
        List<Avaliacao> group = createGroup("competing-paths");
        CountDownLatch smtpEntered = new CountDownLatch(1);
        CountDownLatch releaseSmtp = new CountDownLatch(1);
        CountDownLatch directStarted = new CountDownLatch(1);
        doAnswer(invocation -> {
            smtpEntered.countDown();
            assertTrue(releaseSmtp.await(5, TimeUnit.SECONDS));
            return null;
        }).when(mailSender).send(any(MimeMessage.class));

        var executor = Executors.newFixedThreadPool(2);
        try {
            var scheduled = executor.submit(() -> emailService.enviarGrupo(group));
            assertTrue(smtpEntered.await(5, TimeUnit.SECONDS));
            var direct = executor.submit(() -> {
                directStarted.countDown();
                emailService.enviarAvaliacao(group.get(0).getId());
            });
            assertTrue(directStarted.await(5, TimeUnit.SECONDS));
            Thread.sleep(100);
            releaseSmtp.countDown();
            assertTrue(scheduled.get(10, TimeUnit.SECONDS));
            direct.get(10, TimeUnit.SECONDS);

            verify(mailSender, times(1)).send(any(MimeMessage.class));
            group.forEach(item -> assertNotNull(
                    avaliacoes.findById(item.getId()).orElseThrow().getEmailEnviadoEm()));
        } finally {
            releaseSmtp.countDown();
            executor.shutdownNow();
        }
    }

    private List<Avaliacao> createGroup(String suffix) {
        List<Avaliacao> group = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Avaliacao avaliacao = new Avaliacao();
            avaliacao.setFuncionario(funcionarios.findById(funcionarioId).orElseThrow());
            avaliacao.setNota(5);
            avaliacao.setDescricao(suffix + "-comment-" + i);
            avaliacao.setCriadoEm(LocalDateTime.now().minusMinutes(1));
            group.add(avaliacoes.saveAndFlush(avaliacao));
            avaliacaoIds.add(avaliacao.getId());
        }
        return group;
    }

    private boolean processGroup(List<Avaliacao> group, CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent test did not start.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent test was interrupted.", exception);
        }
        return emailService.enviarGrupo(group);
    }

    private static String isolatedJdbcUrl() {
        String url = requiredEnvironment("RANCHO_EMAIL_TEST_DB_URL");
        if (!url.matches("jdbc:mysql://[^/]+/rancho_email_test_[A-Za-z0-9_]+(?:\\?.*)?")
                || url.toLowerCase().contains("createdatabaseifnotexist=true")) {
            throw new IllegalStateException("Email integration tests require a dedicated, pre-created MySQL test schema.");
        }
        return url;
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required for the isolated MySQL integration test.");
        }
        return value;
    }

    private static String environmentOrEmpty(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class MailCaptureConfiguration {
        @Bean
        @Primary
        JavaMailSender testMailSender() {
            return mock(JavaMailSender.class);
        }
    }
}
