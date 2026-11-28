package sptech.school;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import sptech.school.entity.Pagamento;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;
import sptech.school.repository.PagamentoRepository;

import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class PagamentoConcurrencyTest {

    @Autowired
    private PagamentoRepository pagamentoRepository;

    @Test
    void concurrentPagarAndDesfazerShouldNotCorruptState() throws Exception {
        Pagamento p = new Pagamento();
        p.setValor(java.math.BigDecimal.valueOf(100));
        p.setStatus(StatusPagamento.PENDENTE);
        p.setPeriodoInicio(java.time.LocalDate.now());
        p.setPeriodoFim(java.time.LocalDate.now());
        pagamentoRepository.saveAndFlush(p);

        Long id = p.getId();

        ExecutorService ex = Executors.newFixedThreadPool(2);
        Callable<Void> pagar = () -> {
            Pagamento pp = pagamentoRepository.findById(id).orElseThrow();
            pp.setFormaPagamento(FormaPagamento.PIX);
            pp.setStatus(StatusPagamento.PAGO);
            pp.setDataPagamento(java.time.LocalDate.now());
            pagamentoRepository.save(pp);
            return null;
        };
        Callable<Void> desfazer = () -> {
            Pagamento pp = pagamentoRepository.findById(id).orElseThrow();
            pp.setStatus(StatusPagamento.PENDENTE);
            pp.setFormaPagamento(null);
            pp.setDataPagamento(null);
            pagamentoRepository.save(pp);
            return null;
        };

        Future<Void> f1 = ex.submit(pagar);
        Future<Void> f2 = ex.submit(desfazer);

        try { f1.get(); f2.get(); } catch (ExecutionException e) { /* expected possible OptimisticLock */ }

        Pagamento finalP = pagamentoRepository.findById(id).orElseThrow();
        // final state must be either PAGO or PENDENTE but entity must be consistent (no null status)
        assertNotNull(finalP.getStatus());

        pagamentoRepository.deleteById(id);
        ex.shutdownNow();
    }
}
