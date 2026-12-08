package br.com.fincore.empresa.infrastructure;

import br.com.fincore.empresa.domain.ObrigacaoPj;
import br.com.fincore.empresa.domain.ParametrosTributarios;
import br.com.fincore.empresa.domain.TipoObrigacaoPj;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class EmpresaRepository {
    private final JdbcClient jdbc;

    public EmpresaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ParametrosTributarios> parametros() {
        return jdbc.sql("select * from parametros_tributarios order by inicio desc, identificacao, id")
                .query(ParametrosTributarios.class).list();
    }

    public Optional<ParametrosTributarios> parametro(long id) {
        return jdbc.sql("select * from parametros_tributarios where id = :id").param("id", id)
                .query(ParametrosTributarios.class).optional();
    }

    public ParametrosTributarios adicionar(ParametrosTributarios p) {
        var chave = new GeneratedKeyHolder();
        jdbc.sql("""
                insert into parametros_tributarios
                   (tipo, identificacao, inicio, fim, percentual, deducao, faixa_inicial, faixa_final)
                values (:tipoSql, :identificacao, :inicio, :fim, :percentual, :deducao, :faixaInicial, :faixaFinal)
                """).param("tipoSql", p.tipo().name()).param("identificacao", p.identificacao())
                .param("inicio", p.inicio()).param("fim", p.fim()).param("percentual", p.percentual())
                .param("deducao", p.deducao()).param("faixaInicial", p.faixaInicial()).param("faixaFinal", p.faixaFinal())
                .update(chave, "id");
        return parametro(chave.getKey().longValue()).orElseThrow();
    }

    public List<ObrigacaoPj> listar(LocalDate mes) {
        return jdbc.sql("select * from obrigacao_pj where mes = :mes order by tipo, referencia, id")
                .param("mes", mes).query(ObrigacaoPj.class).list();
    }

    public Optional<ObrigacaoPj> bloquear(long id) {
        return jdbc.sql("select * from obrigacao_pj where id = :id for update").param("id", id)
                .query(ObrigacaoPj.class).optional();
    }

    public Optional<ObrigacaoPj> buscar(long id) {
        return jdbc.sql("select * from obrigacao_pj where id = :id").param("id", id)
                .query(ObrigacaoPj.class).optional();
    }

    public ObrigacaoPj adicionar(ObrigacaoPj o) {
        var chave = new GeneratedKeyHolder();
        jdbc.sql("""
                insert into obrigacao_pj
                    (tipo, mes, referencia, parametro_id, pro_labore_id, base, referencia_calculo, estimado)
                values (:tipoSql, :mes, :referencia, :parametroId, :proLaboreId, :base, :referenciaCalculo, :estimado)
                """).param("tipoSql", o.tipo().name()).param("mes", o.mes()).param("referencia", o.referencia())
                .param("parametroId", o.parametroId()).param("proLaboreId", o.proLaboreId())
                .param("base", o.base()).param("referenciaCalculo", o.referenciaCalculo()).param("estimado", o.estimado())
                .update(chave, "id");
        return buscar(chave.getKey().longValue()).orElseThrow();
    }

    public BigDecimal tributosPagos(LocalDate inicio, LocalDate fim) {
        return jdbc.sql("""
                select coalesce(sum(q.valor), 0.00) from obrigacao_pj o
                join liquidacao_financeira q on q.lancamento_id = o.lancamento_id
                where o.tipo in ('SIMPLES', 'INSS') and q.data_liquidacao between :inicio and :fim
                """).param("inicio", inicio).param("fim", fim).query(BigDecimal.class).single();
    }

    public void apurar(long id, BigDecimal apurado, Long lancamentoId) {
        jdbc.sql("update obrigacao_pj set apurado = :valor, lancamento_id = :lancamento where id = :id")
                .param("valor", apurado).param("lancamento", lancamentoId).param("id", id).update();
    }
}
