package br.com.panelward.shared.exception;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.validation.FieldError;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler{

    private static final Logger log =
        LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleNotFound(
        ResourceNotFoundException exception,
        WebRequest request
    ){
        return createResponseEntity(
            ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
            ),
            new HttpHeaders(),
            HttpStatus.NOT_FOUND,
            request
        );
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Object> handleConflict(
        ConflictException exception,
        WebRequest request
    ){
        return createResponseEntity(
            ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
            ),
            new HttpHeaders(),
            HttpStatus.CONFLICT,
            request
        );
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        Map<String, List<String>> errors =
            new LinkedHashMap<>();

        exception.getBindingResult()
            .getAllErrors()
            .forEach(error -> {
                String field = error instanceof FieldError fieldError
                    ? fieldError.getField()
                    : "_global";

                addError(
                    errors,
                    field,
                    error.getDefaultMessage()
                );
            });

        return handleExceptionInternal(
            exception,
            validationProblem(errors),
            headers,
            status,
            request
        );
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        if (exception.isForReturnValue()) {

            return super.handleHandlerMethodValidationException(
                exception,
                headers,
                status,
                request
            );
        }

        Map<String, List<String>> errors =
            new LinkedHashMap<>();

        exception.getParameterValidationResults()
            .forEach(result -> {

                var parameter = result.getMethodParameter();

                String parameterName = Objects.requireNonNullElse(
                    parameter.getParameterName(),
                    "arg" + parameter.getParameterIndex()
                );

                result.getResolvableErrors()
                    .forEach(error -> {

                        String field = error instanceof FieldError fieldError
                            ? fieldError.getField()
                            : parameterName;

                        addError(
                            errors,
                            field,
                            error.getDefaultMessage()
                        );
                    });
            });

        exception.getCrossParameterValidationResults()
            .forEach(error -> addError(
                errors,
                "_global",
                error.getDefaultMessage()
            ));

        return handleExceptionInternal(
            exception,
            validationProblem(errors),
            headers,
            status,
            request
        );
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        var problem = ProblemDetail.forStatusAndDetail(
            status,
            "O corpo da requisição está inválido ou malformado."
        );

        return handleExceptionInternal(
            exception,
            problem,
            headers,
            status,
            request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(
            Exception exception,
            WebRequest request
    ) {

        log.error(
            "Unexpected application failure. exceptionType={}",
            exception.getClass().getName()
        );

        return createResponseEntity(
            ProblemDetail.forStatus(
                HttpStatus.INTERNAL_SERVER_ERROR
            ),
            new HttpHeaders(),
            HttpStatus.INTERNAL_SERVER_ERROR,
            request
        );
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {

        if (statusCode.is5xxServerError()) {

            body = ProblemDetail.forStatusAndDetail(
                statusCode,
                "Ocorreu um erro interno na aplicação."
            );
        }

        if (body instanceof ProblemDetail problem) {

            String requestId = MDC.get("requestId");

            if (requestId != null) {
                problem.setProperty("requestId", requestId);
            }
        }

        return super.createResponseEntity(
            body,
            headers,
            statusCode,
            request
        );
    }

    private ProblemDetail validationProblem(
            Map<String, List<String>> errors
    ) {

        var problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Existem campos inválidos na requisição."
        );

        problem.setTitle("Erro de validação");
        problem.setProperty("errors", errors);

        return problem;
    }

    private void addError(
            Map<String, List<String>> errors,
            String field,
            String message
    ) {

        errors.computeIfAbsent(
            field,
            key -> new ArrayList<>()
        ).add(
            Objects.requireNonNullElse(
                message,
                "Valor inválido."
            )
        );
    }
}
