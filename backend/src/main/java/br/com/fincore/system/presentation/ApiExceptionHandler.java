package br.com.fincore.system.presentation;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    ProblemDetail handle(Exception exception, HttpServletRequest request) {
        if (exception instanceof ErrorResponse error) {
            return ProblemDetail.forStatusAndDetail(error.getStatusCode(), "A requisição não pôde ser atendida.");
        }

        LOG.error("Falha HTTP inesperada em {} ({})", request.getMethod(), exception.getClass().getSimpleName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Falha interna da aplicação.");
    }
}
