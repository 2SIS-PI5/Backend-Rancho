package sptech.school;

import org.junit.jupiter.api.Test;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.service.AvaliacaoEmailService;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AvaliacaoEmailRetryLimitUnitTest {
    @Test
    void doesNotSendWhenAtMaxAttempts() {
        AvaliacaoRepository repo = mock(AvaliacaoRepository.class);
        JavaMailSender mail = mock(JavaMailSender.class);
        AvaliacaoEmailService svc = new AvaliacaoEmailService(repo, mail, mock(org.springframework.context.ApplicationContext.class));
        // enable and configure
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "enabled", true);
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "username", "a");
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "remetente", "a");
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "maxTentativas", 3);

        Funcionario f = new Funcionario(); f.setId(1L); f.setStatus(StatusFuncionario.ATIVO); f.setEmail("x@y");
        Avaliacao a = new Avaliacao(); a.setId(1L); a.setFuncionario(f); a.setDescricao("ok"); a.setCriadoEm(LocalDateTime.now()); a.setEmailTentativas(3);
        when(repo.findAllByIdForEmailUpdate(List.of(1L))).thenReturn(List.of(a));

        // attempt should short-circuit due to attempts >= max
        boolean result = svc.enviarAvaliacao(1L);
        // because after lock we re-check attempts, should return false (no send)
        assertFalse(result);
        verify(repo).findAllByIdForEmailUpdate(List.of(1L));
        verifyNoInteractions(mail);
    }
}
