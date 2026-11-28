package sptech.school.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sptech.school.service.exception.EmailProcessingRejectedException;

import java.util.Map;

@RestControllerAdvice
public class RestExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public org.springframework.http.ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("Dados inválidos.");
        return org.springframework.http.ResponseEntity.badRequest().body(Map.of("message", message));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Email ou senha inválidos"));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, String>> handleAuthenticationFailure() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Autenticação necessária."));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "Acesso negado."));
    }

    @ExceptionHandler(EmailProcessingRejectedException.class)
    public ResponseEntity<Map<String, String>> handleEmailProcessingRejected(
            EmailProcessingRejectedException exception) {
        return ResponseEntity.status(429)
                .body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntime(RuntimeException exception) {
        ResponseEntity<Map<String, String>> expectedResponse = expectedBusinessResponse(exception.getMessage());
        if (expectedResponse != null) {
            return expectedResponse;
        }

        log.error("Unexpected application exception", exception);
        return internalError();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException exception) {
        String message = exception.getMessage();
        if (message != null && isExpectedClientMessage(message)) {
            return ResponseEntity.badRequest().body(Map.of("message", message));
        }

        log.error("Unexpected argument exception", exception);
        return internalError();
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolation() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "Operação não permitida: registro vinculado a outros dados."));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Map<String, String>> handleBadRequest(Exception exception) {
        return ResponseEntity.badRequest().body(Map.of("message", "Parâmetro ou corpo da requisição inválido."));
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class,
            HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotAcceptableException.class,
            HttpMediaTypeNotSupportedException.class})
    public ResponseEntity<Map<String, String>> handleFrameworkClientError(Exception exception) {
        HttpStatus status;
        if (exception instanceof NoHandlerFoundException || exception instanceof NoResourceFoundException) {
            status = HttpStatus.NOT_FOUND;
        } else if (exception instanceof HttpRequestMethodNotSupportedException) {
            status = HttpStatus.METHOD_NOT_ALLOWED;
        } else if (exception instanceof HttpMediaTypeNotAcceptableException) {
            status = HttpStatus.NOT_ACCEPTABLE;
        } else {
            status = HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        }
        return ResponseEntity.status(status).body(Map.of("message", "Requisição não suportada."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpected(Exception exception) {
        log.error("Unexpected unhandled exception", exception);
        return internalError();
    }

    private ResponseEntity<Map<String, String>> expectedBusinessResponse(String message) {
        if (message == null || !isExpectedClientMessage(message)) {
            return null;
        }

        String normalized = message.toLowerCase();
        HttpStatus status;
        if (normalized.contains("não encontrado")) {
            status = HttpStatus.NOT_FOUND;
        } else if (normalized.contains("obrigatória")) {
            status = HttpStatus.BAD_REQUEST;
        } else {
            status = HttpStatus.CONFLICT;
        }
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private boolean isExpectedClientMessage(String message) {
        String normalized = message.toLowerCase();
        return normalized.contains("não encontrado")
                || normalized.contains("já existe")
                || normalized.contains("não pode")
                || normalized.contains("não é permitido")
                || normalized.contains("já foi")
                || normalized.contains("não é possível")
                || normalized.contains("ainda não foi realizado")
                || normalized.contains("obrigatória")
                || normalized.contains("a nota deve estar entre");
    }

    private ResponseEntity<Map<String, String>> internalError() {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "Ocorreu um erro interno. Tente novamente mais tarde."));
    }
}