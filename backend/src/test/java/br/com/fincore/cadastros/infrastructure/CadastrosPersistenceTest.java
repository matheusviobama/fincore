
package br.com.fincore.cadastros.infrastructure;


import br.com.fincore.cadastros.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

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
        @Test
        void naoDevePermitirContaDuplicadaNoMesmoContexto() {

            contaRepository.saveAndFlush(
                    new ContaFinanceira(
                            "Banco Teste",
                            ContextoFinanceiro.PF,
                            TipoConta.CONTA_CORRENTE,
                            BigDecimal.ZERO,
                            LocalDate.of(2026, 12, 1)
                    )
            );

            assertThrows(
                    DataIntegrityViolationException.class,
                    () -> contaRepository.saveAndFlush(
                            new ContaFinanceira(
                                    "BANCO TESTE",
                                    ContextoFinanceiro.PF,
                                    TipoConta.CONTA_CORRENTE,
                                    BigDecimal.ZERO,
                                    LocalDate.of(2026, 12, 1)
                            )
                    )
            );
        }

    @Test
    void devePermitirMesmoNomeEmContextosDiferentes() {

        ContaFinanceira contaPF = contaRepository.saveAndFlush(
                new ContaFinanceira(
                        "Banco Teste",
                        ContextoFinanceiro.PF,
                        TipoConta.CONTA_CORRENTE,
                        BigDecimal.ZERO,
                        LocalDate.of(2026, 12, 1)
                )
        );

        ContaFinanceira contaPJ = contaRepository.saveAndFlush(
                new ContaFinanceira(
                        "Banco Teste",
                        ContextoFinanceiro.PJ,
                        TipoConta.CONTA_CORRENTE,
                        BigDecimal.ZERO,
                        LocalDate.of(2026, 12, 1)
                )
        );

        assertNotNull(contaPF.getId());
        assertNotNull(contaPJ.getId());
        assertNotEquals(contaPF.getId(), contaPJ.getId());
    }

    @Test
    void naoDevePermitirCategoriaDuplicadaNoMesmoTipo() {

        categoriaRepository.saveAndFlush(
                new Categoria(
                        "Alimentação",
                        TipoCategoria.DESPESA
                )
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> categoriaRepository.saveAndFlush(
                        new Categoria(
                                "ALIMENTAÇÃO",
                                TipoCategoria.DESPESA
                        )
                )
        );
    }

    @Test
    void devePermitirCategoriaComMesmoNomeETipoDiferente() {

        Categoria receita = categoriaRepository.saveAndFlush(
                new Categoria(
                        "Outros",
                        TipoCategoria.RECEITA
                )
        );

        Categoria despesa = categoriaRepository.saveAndFlush(
                new Categoria(
                        "Outros",
                        TipoCategoria.DESPESA
                )
        );

        assertNotNull(receita.getId());
        assertNotNull(despesa.getId());
        assertNotEquals(receita.getId(), despesa.getId());
    }

    }

