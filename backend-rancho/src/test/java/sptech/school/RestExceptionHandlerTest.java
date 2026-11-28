package sptech.school;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import sptech.school.config.RestExceptionHandler;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RestExceptionHandlerTest {

    private final RestExceptionHandler handler = new RestExceptionHandler();

    @Test
    void mapsMissingRoutesAndResourcesToNotFound() {
        assertEquals(HttpStatus.NOT_FOUND, handler.handleFrameworkClientError(
                new NoHandlerFoundException("GET", "/missing", new HttpHeaders())).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, handler.handleFrameworkClientError(
                new NoResourceFoundException(HttpMethod.GET, "/missing", "missing")).getStatusCode());
    }

    @Test
    void mapsUnsupportedMethodsAndMediaTypesToClientErrors() {
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, handler.handleFrameworkClientError(
                new HttpRequestMethodNotSupportedException("TRACE")).getStatusCode());
        assertEquals(HttpStatus.NOT_ACCEPTABLE, handler.handleFrameworkClientError(
                new HttpMediaTypeNotAcceptableException(List.of())).getStatusCode());
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, handler.handleFrameworkClientError(
                new HttpMediaTypeNotSupportedException(MediaType.APPLICATION_JSON_VALUE)).getStatusCode());
    }
}
