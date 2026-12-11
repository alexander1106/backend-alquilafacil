package com.gaslac.arrendamientos.config;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.exception.ApiException;
import com.gaslac.arrendamientos.security.SesionInvalidaException;

/**
 * Convierte cualquier error que escape de un controller en el mismo
 * {@link ApiResponse} que usa el resto de la API, para que el frontend lo
 * muestre igual y nunca llegue una página de error ni un detalle interno.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);


    /** Errores de negocio que lanzan los services: cada uno trae su código y su mensaje. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> negocio(ApiException e) {
        return responder(e.getStatus(), e.getMessage());
    }

    /** @Valid: se responde con el mensaje del primer campo inválido, en el orden en que los declara el DTO. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> datosInvalidos(MethodArgumentNotValidException e) {

        List<String> orden = Arrays.stream(e.getBindingResult().getTarget().getClass().getDeclaredFields())
                .map(Field::getName)
                .toList();

        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .min(Comparator.comparingInt((FieldError f) -> orden.indexOf(f.getField())))
                .map(FieldError::getDefaultMessage)
                .orElse("Los datos enviados no son válidos.");

        return responder(HttpStatus.BAD_REQUEST, mensaje);
    }

    /** JSON mal formado, fechas o números con formato inválido, etc. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> cuerpoInvalido(HttpMessageNotReadableException e) {
        return responder(HttpStatus.BAD_REQUEST, "Los datos enviados no son válidos. Revisa los campos e inténtalo de nuevo.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return responder(HttpStatus.BAD_REQUEST, "El parámetro '" + e.getName() + "' no es válido.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> parametroFaltante(MissingServletRequestParameterException e) {
        return responder(HttpStatus.BAD_REQUEST, "Falta el parámetro '" + e.getParameterName() + "'.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> metodoNoPermitido(HttpRequestMethodNotSupportedException e) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "Ese método no está permitido en esta ruta.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> tipoNoSoportado(HttpMediaTypeNotSupportedException e) {
        return responder(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "El formato de los datos enviados no es compatible.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> noEncontrado(NoResourceFoundException e) {
        return responder(HttpStatus.NOT_FOUND, "Recurso no encontrado.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> archivoGrande(MaxUploadSizeExceededException e) {
        return responder(HttpStatus.CONTENT_TOO_LARGE,"El archivo supera el tamaño máximo permitido.");
    }

    /** Una restricción de la base (único, clave foránea) que ninguna validación previa atrapó. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> conflictoDeDatos(DataIntegrityViolationException e) {
        log.warn("Conflicto de integridad de datos: {}", e.getMostSpecificCause().getMessage());
        return responder(HttpStatus.CONFLICT, "La operación entra en conflicto con datos existentes. Revisa que no estén duplicados o en uso.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> accesoDenegado(AccessDeniedException e) {
        return responder(HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción.");
    }

    /** SecurityUtils lo lanza cuando no hay usuario autenticado en el contexto. Es el único caso que da 401. */
    @ExceptionHandler(SesionInvalidaException.class)
    public ResponseEntity<ApiResponse<Void>> sesionInvalida(SesionInvalidaException e) {
        log.warn("Sesión inválida: {}", e.getMessage());
        return responder(HttpStatus.UNAUTHORIZED, "Sesión no válida o vencida. Inicia sesión nuevamente.");
    }

    /** Último recurso: se registra el detalle en el servidor y al cliente solo le llega un mensaje genérico. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> inesperado(Exception e) {
        log.error("Error inesperado", e);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado. Inténtalo de nuevo en unos minutos.");
    }


    private ResponseEntity<ApiResponse<Void>> responder(HttpStatus status, String mensaje) {

        return ResponseEntity
                .status(status)
                .body(ApiResponse.<Void>builder()
                        .success(false)
                        .status(status.value())
                        .message(mensaje)
                        .timestamp(LocalDateTime.now())
                        .build());

    }

}
