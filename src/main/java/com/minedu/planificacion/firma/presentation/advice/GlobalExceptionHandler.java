package com.minedu.planificacion.firma.presentation.advice;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.minedu.planificacion.firma.domain.models.ResponseModel;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseModel<Void>> handleValidationException(MethodArgumentNotValidException ex, WebRequest request) {
        String detalles = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        log.warn("Validation error: {} - Path: {}", detalles, getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error("Datos de entrada inválidos", HttpStatus.BAD_REQUEST.value(), detalles);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(value = IllegalArgumentException.class)
    public ResponseEntity<ResponseModel<Void>> handleIllegalArgumentException(IllegalArgumentException ex, WebRequest request) {
        log.warn("Illegal argument: {} - Path: {}", ex.getMessage(), getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(ex.getMessage(), HttpStatus.BAD_REQUEST.value());
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(value = HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ResponseModel<Void>> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException ex, WebRequest request) {
        String mensaje = String.format("Método '%s' no soportado para esta URL", ex.getMethod());
        log.warn("Method not supported: {} - Path: {}", mensaje, getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(mensaje, HttpStatus.METHOD_NOT_ALLOWED.value());
        return new ResponseEntity<>(response, HttpStatus.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(value = NoHandlerFoundException.class)
    public ResponseEntity<ResponseModel<Void>> handleNoHandlerFoundException(NoHandlerFoundException ex, WebRequest request) {
        String mensaje = "Recurso no encontrado";
        log.warn("No handler found: {} - Path: {}", ex.getRequestURL(), getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(mensaje, HttpStatus.NOT_FOUND.value());
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(value = NoResourceFoundException.class)
    public ResponseEntity<ResponseModel<Void>> handleNoResourceFoundException(NoResourceFoundException ex, WebRequest request) {
        String mensaje = "Recurso estático no encontrado";
        log.warn("No resource found: {} - Path: {}", ex.getResourcePath(), getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(mensaje, HttpStatus.NOT_FOUND.value(), ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(value = MissingServletRequestParameterException.class)
    public ResponseEntity<ResponseModel<Void>> handleMissingParameterException(MissingServletRequestParameterException ex, WebRequest request) {
        String mensaje = String.format("Parámetro requerido '%s' no encontrado", ex.getParameterName());
        log.warn("Missing parameter: {} - Path: {}", mensaje, getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(mensaje, HttpStatus.BAD_REQUEST.value());
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(value = MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ResponseModel<Void>> handleTypeMismatchException(MethodArgumentTypeMismatchException ex, WebRequest request) {
        String mensaje = String.format("Tipo de dato incorrecto para el parámetro '%s'", ex.getName());
        log.warn("Type mismatch: {} - Path: {}", mensaje, getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(mensaje, HttpStatus.BAD_REQUEST.value());
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(value = HttpMessageNotReadableException.class)
    public ResponseEntity<ResponseModel<Void>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex, WebRequest request) {
        String mensaje = "Formato de datos inválido en el cuerpo de la petición";
        log.warn("Message not readable: {} - Path: {}", ex.getMessage(), getRequestPath(request));
        ResponseModel<Void> response = ResponseModel.error(mensaje, HttpStatus.BAD_REQUEST.value());
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(value = Exception.class)
    public ResponseEntity<ResponseModel<Void>> handleGenericException(Exception ex, WebRequest request) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        String mensaje = "Error interno del servidor";

        log.error("Exception caught: {} - Type: {} - Path: {}",
                ex.getMessage(), ex.getClass().getSimpleName(), getRequestPath(request), ex);

        ResponseModel<Void> response = ResponseModel.error(mensaje, status.value(), ex.getMessage());
        return new ResponseEntity<>(response, status);
    }

    private String getRequestPath(WebRequest request) {
        try {
            return request.getDescription(false).substring(4);
        } catch (Exception e) {
            return "unknown";
        }
    }
}
