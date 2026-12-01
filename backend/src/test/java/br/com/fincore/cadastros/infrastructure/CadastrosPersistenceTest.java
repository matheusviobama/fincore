
package br.com.fincore.cadastros.infrastructure;

import br.com.fincore.cadastros.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CadastrosPersistenceTest {

    @Autowired
    private ContaFinanceiraRepository contaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void deveCadastrarContaFinanceira() {

        ContaFinanceira conta = new ContaFinanceira(
                "Conta Teste",
                ContextoFinanceiro.PF,
                TipoConta.CONTA_CORRENTE,
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 12, 1)
        );

        ContaFinanceira salva =
                contaRepository.saveAndFlush(conta);

        assertNotNull(salva.getId());
        assertTrue(salva.isAtivo());
        assertNotNull(salva.getCriadoEm());

        assertTrue(contaRepository
                .existsByNomeIgnoreCaseAndContexto(
                        "conta teste",
                        ContextoFinanceiro.PF
                ));
    }

    @Test
    void deveCadastrarCategoria() {

        Categoria categoria = new Categoria(
                "Moradia Teste",
                TipoCategoria.DESPESA
        );

        Categoria salva =
                categoriaRepository.saveAndFlush(categoria);

        assertNotNull(salva.getId());
        assertTrue(salva.isAtivo());

        assertTrue(categoriaRepository
                .existsByNomeIgnoreCaseAndTipo(
                        "moradia teste",
                        TipoCategoria.DESPESA
                ));
    }

    @Test
    void deveInativarContaFinanceira() {

        ContaFinanceira conta = new ContaFinanceira(
                "Conta Inativa Teste",
                ContextoFinanceiro.PJ,
                TipoConta.CONTA_CORRENTE,
                BigDecimal.ZERO,
                LocalDate.of(2026, 12, 1)
        );

        contaRepository.saveAndFlush(conta);

        conta.inativar();

        contaRepository.saveAndFlush(conta);

        assertFalse(conta.isAtivo());

        assertFalse(contaRepository
                .findByContextoAndAtivoTrue(
                        ContextoFinanceiro.PJ
                )
                .stream()
                .anyMatch(c -> c.getId().equals(conta.getId())));
    }

    @Test
    void deveRejeitarCategoriaSemNome() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Categoria(
                        "",
                        TipoCategoria.DESPESA
                )
        );
    }

    @Test
    void deveRejeitarSaldoComPrecisaoInvalida() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ContaFinanceira(
                        "Conta Teste",
                        ContextoFinanceiro.PF,
                        TipoConta.CONTA_CORRENTE,
                        new BigDecimal("100.123"),
                        LocalDate.of(2026, 12, 1)
                )
        );
    }
}
