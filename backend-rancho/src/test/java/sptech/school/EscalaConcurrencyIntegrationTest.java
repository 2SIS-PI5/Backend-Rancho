package sptech.school;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import sptech.school.dto.request.EscalaRequest;
import sptech.school.entity.Escala;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Pagamento;
import sptech.school.entity.PagamentoEscala;
import sptech.school.entity.Setor;
import sptech.school.entity.Usuario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;
import sptech.school.entity.enums.Turno;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.EscalaRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.PagamentoEscalaRepository;
import sptech.school.repository.PagamentoRepository;
import sptech.school.repository.SetorRepository;
import sptech.school.repository.UsuarioRepository;
import sptech.school.service.EscalaService;
import sptech.school.service.LoginService;
import sptech.school.service.RelatorioService;
import sptech.school.security.JwtService;
import sptech.school.entity.enums.PeriodoVisaoGeral;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class EscalaConcurrencyIntegrationTest {

    @Autowired private EscalaService service;
    @Autowired private EscalaRepository escalas;
    @Autowired private EscalaFuncionarioRepository membros;
    @Autowired private FuncionarioRepository funcionarios;
    @Autowired private SetorRepository setores;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private LoginService loginService;
    @Autowired private PagamentoRepository pagamentos;
    @Autowired private PagamentoEscalaRepository pagamentosEscalas;
    @Autowired private RelatorioService relatorios;
    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private FilterChainProxy filterChainProxy;
    @Autowired private JwtService jwtService;
    private MockMvc mockMvc;

    private Long escalaId;
    private Long primeiroFuncionarioId;
    private Long segundoFuncionarioId;
    private LocalDate data;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilters(filterChainProxy)
                .build();
        pagamentosEscalas.deleteAll();
        pagamentos.deleteAll();
        membros.deleteAll();
        escalas.deleteAll();
        funcionarios.deleteAll();
        setores.deleteAll();
        usuarios.deleteAll();

        Setor setor = new Setor();
        setor.setNome("QA Cozinha");
        setor = setores.save(setor);

        primeiroFuncionarioId = funcionarios.save(funcionario("QA One", setor)).getId();
        segundoFuncionarioId = funcionarios.save(funcionario("QA Two", setor)).getId();

        data = LocalDate.of(2026, 11, 25);
        Escala escala = new Escala();
        escala.setDataEscala(data);
        escala.setTurno(Turno.DIA);
        escalaId = escalas.save(escala).getId();
    }

    @Test
    void concurrentReplacementRequestsNeverMergeTheirAssignments() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> editar(primeiroFuncionarioId, ready, start));
            var second = executor.submit(() -> editar(segundoFuncionarioId, ready, start));

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);

            Set<Long> assigned = membros.findByEscalaId(escalaId).stream()
                    .map(EscalaFuncionario::getFuncionario)
                    .map(Funcionario::getId)
                    .collect(java.util.stream.Collectors.toSet());
            assertEquals(1, assigned.size());
            assertTrue(Set.of(primeiroFuncionarioId, segundoFuncionarioId).containsAll(assigned));
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void normalizedEmployeeEmailHasDatabaseUniquenessConstraint() {
        Setor setor = setores.findAll().get(0);
        Funcionario first = funcionario("QA Email One", setor);
        first.setEmail("duplicate@example.test");
        Long firstId = funcionarios.saveAndFlush(first).getId();
        assertTrue(funcionarios.existsEmailNormalizado(" DUPLICATE@example.test ", null));
        assertFalse(funcionarios.existsEmailNormalizado("duplicate@example.test", firstId));
        Funcionario duplicate = funcionario("QA Email Two", setor);
        duplicate.setEmail("duplicate@example.test");

        assertThrows(DataIntegrityViolationException.class,
                () -> funcionarios.saveAndFlush(duplicate));
    }

    @Test
    void logoutTokenVersionIsPersistedToTheIsolatedDatabase() {
        Usuario usuario = new Usuario();
        usuario.setNome("QA Manager");
        usuario.setEmail("qa-manager@example.test");
        usuario.setSenha("synthetic-hash");
        usuario.setRole("GESTOR");
        Long usuarioId = usuarios.saveAndFlush(usuario).getId();

        loginService.logout(usuarioId);

        assertEquals(1, usuarios.findById(usuarioId).orElseThrow().getTokenVersion());
    }

    @Test
    void concurrentLogoutRequestsPersistBothAtomicIncrements() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setNome("QA Concurrent Logout");
        usuario.setEmail("qa-concurrent-logout@example.test");
        usuario.setSenha("synthetic-hash");
        usuario.setRole("GESTOR");
        usuario = usuarios.saveAndFlush(usuario);
        final Long usuarioId = usuario.getId();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> {
                ready.countDown();
                awaitTestLatch(start);
                loginService.logout(usuarioId);
            });
            var second = executor.submit(() -> {
                ready.countDown();
                awaitTestLatch(start);
                loginService.logout(usuarioId);
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);

            assertEquals(2, usuarios.findById(usuarioId).orElseThrow().getTokenVersion());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private void awaitTestLatch(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent test did not start.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent test was interrupted.", exception);
        }
    }

    @Test
    void logoutRevokesTokenFromProtectedEndpoint() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setNome("QA Manager");
        usuario.setEmail("qa-logout@example.test");
        usuario.setSenha("synthetic-hash");
        usuario.setRole("GESTOR");
        usuario = usuarios.saveAndFlush(usuario);
        String token = jwtService.generateToken(usuario);

        mockMvc.perform(get("/funcionarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/login/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/funcionarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pdfKeepsPersistedPaidTotalAfterEmployeeDailyRateChanges() throws Exception {
        Funcionario funcionario = funcionarios.findAll().get(0);
        funcionario.setValorDiaria(new BigDecimal("130.25"));
        funcionario = funcionarios.save(funcionario);
        EscalaFuncionario primeiroDia = criarMembro(funcionario, LocalDate.of(2026, 1, 3));
        EscalaFuncionario segundoDia = criarMembro(funcionario, LocalDate.of(2026, 1, 4));

        Pagamento pagamento = new Pagamento();
        pagamento.setFuncionario(funcionario);
        pagamento.setValor(new BigDecimal("251.50"));
        pagamento.setStatus(StatusPagamento.PAGO);
        pagamento.setFormaPagamento(FormaPagamento.PIX);
        pagamento.setPeriodoInicio(LocalDate.of(2026, 1, 3));
        pagamento.setPeriodoFim(LocalDate.of(2026, 1, 4));
        pagamento.setDataPagamento(LocalDate.of(2026, 1, 5));
        pagamento = pagamentos.save(pagamento);
        pagamentosEscalas.save(link(pagamento, primeiroDia));
        pagamentosEscalas.save(link(pagamento, segundoDia));

        byte[] pdf = relatorios.gerarPdf(PeriodoVisaoGeral.MENSAL,
                LocalDate.of(2026, 1, 1), null);
        String text;
        try (PDDocument document = PDDocument.load(pdf)) {
            text = new PDFTextStripper().getText(document);
        }

        String normalizedText = text.replaceAll("[^\\p{L}\\p{N},$]", "");
        assertTrue(normalizedText.contains("PagoR$251,50"), text);
    }

    private void editar(Long funcionarioId, CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent test did not start.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent test was interrupted.", exception);
        }
        EscalaRequest request = new EscalaRequest();
        request.setDataEscala(data);
        request.setTurno(Turno.DIA);
        request.setFuncionariosIds(List.of(funcionarioId));
        service.editar(escalaId, request);
    }

    private Funcionario funcionario(String nome, Setor setor) {
        Funcionario funcionario = new Funcionario();
        funcionario.setNome(nome);
        funcionario.setTelefone("(11) 99999-9999");
        funcionario.setEmail(nome.toLowerCase().replace(' ', '.') + "@example.test");
        funcionario.setValorDiaria(new BigDecimal("100.00"));
        funcionario.setStatus(StatusFuncionario.ATIVO);
        funcionario.setSetor(setor);
        funcionario.setChavePix(nome);
        return funcionario;
    }

    private EscalaFuncionario criarMembro(Funcionario funcionario, LocalDate data) {
        Escala escala = new Escala();
        escala.setDataEscala(data);
        escala.setTurno(Turno.DIA);
        escala = escalas.save(escala);
        EscalaFuncionario membro = new EscalaFuncionario();
        membro.setEscala(escala);
        membro.setFuncionario(funcionario);
        return membros.save(membro);
    }

    private PagamentoEscala link(Pagamento pagamento, EscalaFuncionario membro) {
        PagamentoEscala link = new PagamentoEscala();
        link.setPagamento(pagamento);
        link.setEscalaFuncionario(membro);
        return link;
    }
}
