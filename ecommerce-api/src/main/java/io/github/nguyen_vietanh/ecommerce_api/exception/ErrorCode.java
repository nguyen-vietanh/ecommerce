package io.github.nguyen_vietanh.ecommerce_api.exception;

import java.util.Map;

public enum ErrorCode {

    NOT_NULL,
    NOT_BLANK,
    INVALID_FORMAT,
    INVALID_LENGTH,
    INVALID_VALUE,
    ALREADY_EXISTS,
    NOT_FOUND,
    EXPIRED;

    private static final Map<String, ErrorCode> BY_CONSTRAINT = Map.of(
        "NotNull", NOT_NULL,
        "NotBlank", NOT_BLANK,
        "Email", INVALID_FORMAT,
        "Pattern", INVALID_FORMAT,
        "Size", INVALID_LENGTH);

    public static ErrorCode fromConstraint(String constraintName) {
        return BY_CONSTRAINT.getOrDefault(constraintName, INVALID_VALUE);
    }
}
