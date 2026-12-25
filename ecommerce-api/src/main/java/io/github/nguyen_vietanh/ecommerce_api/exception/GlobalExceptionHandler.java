package io.github.nguyen_vietanh.ecommerce_api.exception;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse;
import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse.FieldViolation;
import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse.GlobalViolation;
import jakarta.validation.ConstraintViolation;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String FIELDS_ATTRIBUTE = "fields";

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ErrorResponse> handleAppException(AppException appException) {
        return ResponseEntity.badRequest().body(appException.getErrorResponse());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(toErrorResponse(exception.getBindingResult()));
    }

    private ErrorResponse toErrorResponse(BindingResult bindingResult) {
        return new ErrorResponse(
            bindingResult.getFieldErrors().stream().map(this::toFieldViolation).toList(),
            bindingResult.getGlobalErrors().stream().map(this::toGlobalViolation).toList());
    }

    private FieldViolation toFieldViolation(FieldError fieldError) {
        return new FieldViolation(
            fieldError.getField(),
            ErrorCode.fromConstraint(fieldError.getCode()),
            fieldError.getDefaultMessage());
    }

    private GlobalViolation toGlobalViolation(ObjectError globalError) {
        return new GlobalViolation(
            fieldsOf(globalError),
            ErrorCode.fromConstraint(globalError.getCode()),
            globalError.getDefaultMessage());
    }

    private List<String> fieldsOf(ObjectError globalError) {
        if (!globalError.contains(ConstraintViolation.class)) {
            return List.of();
        }
        Object fields = globalError.unwrap(ConstraintViolation.class)
            .getConstraintDescriptor()
            .getAttributes()
            .get(FIELDS_ATTRIBUTE);
        return fields instanceof String[] names ? List.of(names) : List.of();
    }

    @ExceptionHandler(exception = { BadCredentialsException.class, DisabledException.class })
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public void handleAuthenticationFailure(AuthenticationException authenticationException) {
        log.error("authentication exception", authenticationException);
    }

    @ExceptionHandler(exception = { Exception.class })
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public void handleUncaughtException(Exception exception) {
        log.error("uncaught exception", exception);
    }
}
