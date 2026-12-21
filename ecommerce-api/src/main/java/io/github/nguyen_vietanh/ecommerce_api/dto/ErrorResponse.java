package io.github.nguyen_vietanh.ecommerce_api.dto;

import java.util.List;

import io.github.nguyen_vietanh.ecommerce_api.exception.ErrorCode;

public record ErrorResponse(List<FieldViolation> fieldErrors, List<GlobalViolation> globalErrors) {

    public record FieldViolation(String field, ErrorCode code, String message) {
    }

    public record GlobalViolation(List<String> fields, ErrorCode code, String message) {
    }
}
