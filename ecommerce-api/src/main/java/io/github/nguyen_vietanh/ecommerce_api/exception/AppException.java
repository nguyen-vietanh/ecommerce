package io.github.nguyen_vietanh.ecommerce_api.exception;

import java.util.List;

import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse;
import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse.FieldViolation;
import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse.GlobalViolation;
import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

    private final transient ErrorResponse errorResponse;

    private AppException(String message, ErrorResponse errorResponse) {
        super(message);
        this.errorResponse = errorResponse;
    }

    public static AppException field(String field, ErrorCode code, String message) {
        FieldViolation violation = new FieldViolation(field, code, message);
        return new AppException(message, new ErrorResponse(List.of(violation), List.of()));
    }

    public static AppException global(ErrorCode code, String message, String... fields) {
        GlobalViolation violation = new GlobalViolation(List.of(fields), code, message);
        return new AppException(message, new ErrorResponse(List.of(), List.of(violation)));
    }
}
