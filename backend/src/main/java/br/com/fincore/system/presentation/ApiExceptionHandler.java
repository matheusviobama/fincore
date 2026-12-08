
package br.com.fincore.system.presentation;

import br.com.fincore.cadastros.application.CadastroDuplicadoException;
import br.com.fincore.cadastros.application.CadastroNaoEncontradoException;
import br.com.fincore.movimentacoes.application.LancamentoGerenciadoException;
import br.com.fincore.movimentacoes.application.LancamentoNaoPendenteException;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.annotation.Order;

@Order(-1)
@RestControllerAdvice
class ApiExceptionHandler {

    private static final Logger LOG =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(CadastroNaoEncontradoException.class)
    ProblemDetail handleNaoEncontrado(
            CadastroNaoEncontradoException exception) {

        return criarProblema(
                HttpStatus.NOT_FOUND,
                "Cadastro não encontrado",
                exception.getMessage(),
                "CADASTRO_NAO_ENCONTRADO"
        );
    }

    @ExceptionHandler(CadastroDuplicadoException.class)
    ProblemDetail handleDuplicado(
            CadastroDuplicadoException exception) {

        return criarProblema(
                HttpStatus.CONFLICT,
                "Cadastro duplicado",
                exception.getMessage(),
                "CADASTRO_DUPLICADO"
        );
    }

    @ExceptionHandler(LancamentoGerenciadoException.class)
    ProblemDetail handleLancamentoGerenciado(LancamentoGerenciadoException exception) {
        return criarProblema(HttpStatus.CONFLICT, "Obrigação vinculada",
                exception.getMessage(), "LANCAMENTO_GERENCIADO");
    }

    @ExceptionHandler(LancamentoNaoPendenteException.class)
    ProblemDetail handleLancamentoNaoPendente(
            LancamentoNaoPendenteException exception) {
        return criarProblema(HttpStatus.CONFLICT, "Lançamento encerrado",
                exception.getMessage(), "LANCAMENTO_NAO_PENDENTE");
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidacao(
            MethodArgumentNotValidException exception) {

        ProblemDetail problem = criarProblema(
                HttpStatus.BAD_REQUEST,
                "Erro de validação",
                "Verifique os campos informados.",
                "ERRO_VALIDACAO"
        );

        Map<String, String> erros = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(erro -> erros.putIfAbsent(
                        erro.getField(),
                        erro.getDefaultMessage()
                ));

        problem.setProperty("erros", erros);

        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleArgumentoInvalido(
            IllegalArgumentException exception) {

        return criarProblema(
                HttpStatus.BAD_REQUEST,
                "Dados inválidos",
                "Os dados informados não atendem às regras da aplicação.",
                "DADOS_INVALIDOS"
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegridade(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {

        if (isViolacaoUnicidade(exception)) {

            return criarProblema(
                    HttpStatus.CONFLICT,
                    "Registro duplicado",
                    "Já existe um registro com os dados informados.",
                    "REGISTRO_DUPLICADO"
            );
        }

        return handle(exception, request);
    }

    private boolean isViolacaoUnicidade(Throwable exception) {

        Throwable causa = exception;

        while (causa != null) {

            if (causa instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())) {

                return true;
            }

            causa = causa.getCause();
        }

        return false;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handle(
            Exception exception,
            HttpServletRequest request) {

        if (exception instanceof ErrorResponse error) {

            return ProblemDetail.forStatusAndDetail(
                    error.getStatusCode(),
                    "A requisição não pôde ser atendida."
            );
        }

        LOG.error(
                "Falha HTTP inesperada em {} ({})",
                request.getMethod(),
                exception.getClass().getSimpleName()
        );

        return criarProblema(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno",
                "Falha interna da aplicação.",
                "ERRO_INTERNO"
        );
    }

    private ProblemDetail criarProblema(
            HttpStatus status,
            String titulo,
            String detalhe,
            String codigo) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(status, detalhe);

        problem.setTitle(titulo);
        problem.setProperty("codigo", codigo);

        return problem;
    }
}
