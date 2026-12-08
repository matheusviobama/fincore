package br.com.fincore.empresa.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ObrigacaoPj(Long id, TipoObrigacaoPj tipo, LocalDate mes, String referencia,
                          Long parametroId, Long proLaboreId, BigDecimal base, BigDecimal referenciaCalculo,
                          BigDecimal estimado, BigDecimal apurado, Long lancamentoId) {}
