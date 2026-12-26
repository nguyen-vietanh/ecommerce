package io.github.nguyen_vietanh.ecommerce_api.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import io.github.nguyen_vietanh.ecommerce_api.dto.ErrorResponse;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Authentication")
public interface AuthApi {

    @Operation(
        summary = "Log in a user",
        description = """
            Authenticates a user whose email is verified and returns the tokens as `HttpOnly` cookies.

            The access token expires after 15 minutes and the refresh token after 7 days.

            The email address is trimmed and lowercased before validation.""",
        requestBody = @RequestBody(content = @Content(examples = @ExampleObject("""
            {"email": "new@email.com", "password": "Abcdefgh12!"}"""))))
    @ApiResponse(responseCode = "200", description = "User logged in", headers = @Header(
        name = HttpHeaders.SET_COOKIE,
        description = "Sent twice: once for the `access_token` cookie and once for the `refresh_token` cookie",
        schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "Invalid field or malformed JSON", content = {
        @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)),
        @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class))
    })
    @ApiResponse(responseCode = "401", description = "Unknown email, incorrect password, or email not verified")
    ResponseEntity<Void> login(UserDto userDto);
}
