package br.com.fincore.movimentacoes.application;

import br.com.fincore.cadastros.application.CadastroDuplicadoException;
import br.com.fincore.cadastros.application.CadastroNaoEncontradoException;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.Transferencia;
import br.com.fincore.movimentacoes.infrastructure.TransferenciaRepository;
import br.com.fincore.shared.domain.ValorMonetario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TransferenciaService {
    private final TransferenciaRepository repository;
    private final ContaFinanceiraService contas;

    public TransferenciaService(TransferenciaRepository repository, ContaFinanceiraService contas) {
        this.repository = repository;
        this.contas = contas;
    }

    public record Dados(Long origemId, Long destinoId, String descricao, BigDecimal valor, LocalDate data) {}

    public record Conta(Long id, String nome, ContextoFinanceiro contexto) {
        private Conta(ContaFinanceira conta) {
            this(conta.getId(), conta.getNome(), conta.getContexto());
        }
    }

    public record Registro(Long id, Conta origem, Conta destino, String descricao, BigDecimal valor, LocalDate data) {
        private Registro(Transferencia transferencia) {
            this(transferencia.getId(), new Conta(transferencia.getContaOrigem()),
                    new Conta(transferencia.getContaDestino()), transferencia.getDescricao(),
                    transferencia.getValor(), transferencia.getDataTransferencia());
        }
    }

    public record Cadastro(Registro registro, boolean criado) {}

    public Registro buscar(Long id) {
        return repository.findById(id).map(Registro::new)
                .orElseThrow(() -> new CadastroNaoEncontradoException("Transferência não encontrada."));
    }

    public List<Registro> listar(Long origem, Long destino, LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new IllegalArgumentException("Período inválido.");
        }
        return repository.filtrar(origem, destino, inicio, fim).stream().map(Registro::new).toList();
    }

    @Transactional
    public Cadastro cadastrar(UUID chave, Dados dados) {
        var valor = ValorMonetario.positivo(dados.valor());
        var descricao = dados.descricao() == null || dados.descricao().isBlank() ? null : dados.descricao().strip();
        var normalizados = new Dados(dados.origemId(), dados.destinoId(), descricao, valor, dados.data());

        var existente = repository.findByChaveOperacao(chave);
        if (existente.isPresent()) {
            return repetir(existente.get(), normalizados);
        }

        if (dados.origemId().equals(dados.destinoId())) {
            throw new IllegalArgumentException("As contas devem ser distintas.");
        }
        // A ordem de bloqueio é igual em transferências nos dois sentidos.
        var primeira = contas.bloquearPorId(Math.min(dados.origemId(), dados.destinoId()));
        var segunda = contas.bloquearPorId(Math.max(dados.origemId(), dados.destinoId()));
        existente = repository.findByChaveOperacao(chave);
        if (existente.isPresent()) {
            return repetir(existente.get(), normalizados);
        }

        boolean origemPrimeira = primeira.getId().equals(dados.origemId());
        var origem = origemPrimeira ? primeira : segunda;
        var destino = origemPrimeira ? segunda : primeira;
        var transferencia = new Transferencia(chave, origem, destino, descricao, valor, dados.data());
        return new Cadastro(new Registro(repository.saveAndFlush(transferencia)), true);
    }

    private Cadastro repetir(Transferencia transferencia, Dados dados) {
        var registro = new Registro(transferencia);
        if (!registro.origem().id().equals(dados.origemId()) || !registro.destino().id().equals(dados.destinoId())
                || !Objects.equals(registro.descricao(), dados.descricao())
                || registro.valor().compareTo(dados.valor()) != 0 || !registro.data().equals(dados.data())) {
            throw new CadastroDuplicadoException("A chave da operação já foi usada com outros dados.");
        }
        return new Cadastro(registro, false);
    }
}
