package io.github.nguyen_vietanh.ecommerce_api.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class EmailVerificationTokenUtilTests {

    @Test
    // method_expectedBehavior_condition
    public void generateRawToken_returnsUrlSafeBase64WithoutPadding_of43Chars() {
        // Arrange
        String regex = "^[A-Za-z0-9_-]{43}$";
        // Act
        String rawToken = OpaqueTokenUtil.generateRawToken();
        // Assert
        // assertTrue(rawToken.matches(regex)); // JUnit 5 API
        assertThat(rawToken).matches(regex); // AssertJ Fluent API
    }

    @Test
    public void generateRawToken_returnsDifferentTokens_onEachCall() {
        assertThat(OpaqueTokenUtil.generateRawToken())
            .isNotEqualTo(OpaqueTokenUtil.generateRawToken());
    }

    @Test
    public void hash_returnsLowercaseHex_of64Chars() {
        String rawToken = "abc";
        String regex = "^[0-9a-f]{64}$";

        String hashedToken = OpaqueTokenUtil.hash(rawToken);

        assertThat(hashedToken).matches(regex);
    }

    @Test
    public void hash_returnsSameOutput_forSameInput() {
        String rawToken = "abc";

        assertThat(OpaqueTokenUtil.hash(rawToken))
            .isEqualTo(OpaqueTokenUtil.hash(rawToken));
    }

    @Test
    public void hash_returnsDifferentOutputs_forDifferentInputs() {
        assertThat(OpaqueTokenUtil.hash("abc"))
            .isNotEqualTo(OpaqueTokenUtil.hash("abd"));
    }

    /**
     * Known-Answer Test (KAT).
     * Refer NIST's FIPS 180-4 document.
     * */ 
    @Test
    void hash_returnsKnownSha256Digest_forKnownInput() {
        assertThat(OpaqueTokenUtil.hash("abc"))
            .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}