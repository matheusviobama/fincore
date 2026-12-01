
package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.cadastros.domain.*;
import br.com.fincore.cadastros.infrastructure.CategoriaRepository;
import br.com.fincore.cadastros.infrastructure.ContaFinanceiraRepository;
import br.com.fincore.movimentacoes.domain.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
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
class MovimentacoesPersistenceTest {

    @Autowired
    private ContaFinanceiraRepository contaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private LancamentoFinanceiroRepository lancamentoRepository;

    @Autowired
    private LiquidacaoFinanceiraRepository liquidacaoRepository;

    @Autowired
    private TransferenciaRepository transferenciaRepository;

    @Autowired
    private EntityManager entityManager;

    private ContaFinanceira contaPF;
    private ContaFinanceira contaPJ;
    private Categoria categoriaReceita;
    private Categoria categoriaDespesa;

    private static final LocalDate DATA =
            LocalDate.of(2026, 12, 1);

    @BeforeEach
    void prepararDados() {

        contaPF = contaRepository.saveAndFlush(
                new ContaFinanceira(
                        "Conta PF Teste",
                        ContextoFinanceiro.PF,
                        TipoConta.CONTA_CORRENTE,
                        BigDecimal.ZERO,
                        DATA
                )
        );

        contaPJ = contaRepository.saveAndFlush(
                new ContaFinanceira(
                        "Conta PJ Teste",
                        ContextoFinanceiro.PJ,
                        TipoConta.CONTA_CORRENTE,
                        BigDecimal.ZERO,
                        DATA
                )
        );

        categoriaReceita = categoriaRepository.saveAndFlush(
                new Categoria(
                        "Serviços Teste",
                        TipoCategoria.RECEITA
                )
        );

        categoriaDespesa = categoriaRepository.saveAndFlush(
                new Categoria(
                        "Energia Teste",
                        TipoCategoria.DESPESA
                )
        );
    }

    private LancamentoFinanceiro criarDespesa() {

        return lancamentoRepository.saveAndFlush(
                new LancamentoFinanceiro(
                        categoriaDespesa,
                        "Conta de energia",
                        ContextoFinanceiro.PF,
                        TipoLancamento.DESPESA,
                        new BigDecimal("300.00"),
                        DATA,
                        DATA.plusDays(10),
                        null
                )
        );
    }

    @Test
    void deveCadastrarReceita() {

        LancamentoFinanceiro receita =
                new LancamentoFinanceiro(
                        categoriaReceita,
                        "Prestação de serviços",
                        ContextoFinanceiro.PJ,
                        TipoLancamento.RECEITA,
                        new BigDecimal("14000.00"),
                        DATA,
                        DATA,
                        null
                );

        lancamentoRepository.saveAndFlush(receita);

        assertNotNull(receita.getId());

        assertEquals(
                StatusLancamento.PENDENTE,
                receita.getStatus()
        );

        assertEquals(
                new BigDecimal("14000.00"),
                receita.getValorPrevisto()
        );
    }

    @Test
    void deveCadastrarDespesa() {

        LancamentoFinanceiro despesa = criarDespesa();

        assertNotNull(despesa.getId());

        assertEquals(
                TipoLancamento.DESPESA,
                despesa.getTipo()
        );

        assertEquals(
                StatusLancamento.PENDENTE,
                despesa.getStatus()
        );
    }

    @Test
    void deveLiquidarDespesaIntegralmente() {

        LancamentoFinanceiro despesa = criarDespesa();

        LiquidacaoFinanceira liquidacao =
                new LiquidacaoFinanceira(
                        despesa,
                        contaPF,
                        new BigDecimal("280.00"),
                        DATA.plusDays(5),
                        "Pagamento integral"
                );

        liquidacaoRepository.saveAndFlush(liquidacao);

        Long lancamentoId = despesa.getId();
        Long liquidacaoId = liquidacao.getId();

        entityManager.clear();

        LancamentoFinanceiro lancamentoPersistido =
                lancamentoRepository.findById(lancamentoId)
                        .orElseThrow();

        LiquidacaoFinanceira liquidacaoPersistida =
                liquidacaoRepository.findById(liquidacaoId)
                        .orElseThrow();

        assertEquals(
                StatusLancamento.LIQUIDADO,
                lancamentoPersistido.getStatus()
        );

        assertEquals(
                new BigDecimal("300.00"),
                lancamentoPersistido.getValorPrevisto()
        );

        assertEquals(
                new BigDecimal("280.00"),
                liquidacaoPersistida.getValor()
        );

        assertTrue(
                liquidacaoRepository.existsByLancamentoId(
                        lancamentoId
                )
        );
    }

    @Test
    void naoDevePermitirLiquidacaoDuplicada() {

        LancamentoFinanceiro despesa = criarDespesa();

        liquidacaoRepository.saveAndFlush(
                new LiquidacaoFinanceira(
                        despesa,
                        contaPF,
                        new BigDecimal("300.00"),
                        DATA,
                        null
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> new LiquidacaoFinanceira(
                        despesa,
                        contaPF,
                        new BigDecimal("300.00"),
                        DATA,
                        null
                )
        );
    }

    @Test
    void naoDeveLiquidarLancamentoCancelado() {

        LancamentoFinanceiro despesa = criarDespesa();

        despesa.cancelar();

        assertThrows(
                IllegalStateException.class,
                () -> new LiquidacaoFinanceira(
                        despesa,
                        contaPF,
                        new BigDecimal("300.00"),
                        DATA,
                        null
                )
        );
    }

    @Test
    void naoDeveLiquidarEmContaDeOutroContexto() {

        LancamentoFinanceiro despesa = criarDespesa();

        assertThrows(
                IllegalArgumentException.class,
                () -> new LiquidacaoFinanceira(
                        despesa,
                        contaPJ,
                        new BigDecimal("300.00"),
                        DATA,
                        null
                )
        );

        assertEquals(
                StatusLancamento.PENDENTE,
                despesa.getStatus()
        );
    }

    @Test
    void naoDeveAceitarCategoriaIncompativel() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LancamentoFinanceiro(
                        categoriaReceita,
                        "Despesa inválida",
                        ContextoFinanceiro.PF,
                        TipoLancamento.DESPESA,
                        new BigDecimal("100.00"),
                        DATA,
                        DATA,
                        null
                )
        );
    }

    @Test
    void deveTransferirEntreContasPFEPJ() {

        Transferencia transferencia =
                new Transferencia(
                        contaPJ,
                        contaPF,
                        "Transferência mensal",
                        new BigDecimal("10000.00"),
                        DATA,
                        null
                );

        transferenciaRepository.saveAndFlush(transferencia);

        Long transferenciaId = transferencia.getId();
        Long origemId = contaPJ.getId();
        Long destinoId = contaPF.getId();

        entityManager.clear();

        Transferencia persistida =
                transferenciaRepository.findById(transferenciaId)
                        .orElseThrow();

        assertEquals(
                new BigDecimal("10000.00"),
                persistida.getValor()
        );

        assertEquals(
                origemId,
                persistida.getContaOrigem().getId()
        );

        assertEquals(
                destinoId,
                persistida.getContaDestino().getId()
        );
    }

    @Test
    void naoDeveTransferirParaMesmaConta() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Transferencia(
                        contaPF,
                        contaPF,
                        "Transferência inválida",
                        new BigDecimal("100.00"),
                        DATA,
                        null
                )
        );
    }

    @Test
    void deveIdentificarLancamentoVencido() {

        LancamentoFinanceiro despesa = criarDespesa();

        assertFalse(
                despesa.isVencido(DATA.plusDays(5))
        );

        assertFalse(
                despesa.isVencido(DATA.plusDays(10))
        );

        assertTrue(
                despesa.isVencido(DATA.plusDays(15))
        );
    }

    @Test
    void naoDeveAceitarValorMonetarioInvalido() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Transferencia(
                        contaPJ,
                        contaPF,
                        "Valor inválido",
                        new BigDecimal("100.123"),
                        DATA,
                        null
                )
        );
    }
}
