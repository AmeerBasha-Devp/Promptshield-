package com.promptshield.privacy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrivacySanitizationServiceTest {

    private PrivacySanitizationService service;

    @BeforeEach
    void setUp() {
        service = new PrivacySanitizationService(new PrivacyRiskAssessmentService());
    }

    @Test
    void strictModeMasksNameEmailLuhnValidCardAndPhone() {
        var result = service.sanitize(
                "My name is Alex Morgan. Email alex@example.com. Card 4111 1111 1111 1111. Call 9876543210.",
                PrivacyMode.STRICT);

        assertEquals("My name is [PERSON_1]. Email [EMAIL_1]. Card [CARD_1]. Call [PHONE_1].",
                result.sanitizedText());
        assertEquals(4, result.piiCount());
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("PERSON")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("EMAIL")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("CARD")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("PHONE")));
        assertFalse(result.sanitizedText().contains("alex@example.com"));
        assertFalse(result.sanitizedText().contains("4111 1111 1111 1111"));
    }

    @Test
    void balancedModeMasksContactAndFinancialDataButKeepsNameAndIp() {
        var result = service.sanitize(
                "My name is Alex Morgan. Email alex@example.com. Card 4111 1111 1111 1111. " +
                        "Call 9876543210. Server 192.168.1.10.",
                PrivacyMode.BALANCED);

        assertEquals("My name is Alex Morgan. Email [EMAIL_1]. Card [CARD_1]. " +
                        "Call [PHONE_1]. Server 192.168.1.10.", result.sanitizedText());
        assertEquals(3, result.piiCount());
        assertTrue(result.detections().stream().noneMatch(d -> d.type().equals("PERSON")));
        assertTrue(result.detections().stream().noneMatch(d -> d.type().equals("IP_ADDRESS")));
    }

    @Test
    void offModeLeavesTextUnchangedButStillReportsRisk() {
        String text = "Email alex@example.com and call 9876543210.";

        var result = service.sanitize(text, PrivacyMode.OFF);

        assertEquals(text, result.sanitizedText());
        assertEquals(2, result.piiCount());
        assertEquals(PrivacyRiskAssessment.Level.MODERATE, result.riskAssessment().level());
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("EMAIL")));
    }

    @Test
    void reusesPlaceholderForRepeatedSameValueButCountsEachOccurrence() {
        var result = service.sanitize("alex@example.com and alex@example.com", PrivacyMode.STRICT);

        assertEquals("[EMAIL_1] and [EMAIL_1]", result.sanitizedText());
        assertEquals(2, result.piiCount());
        assertEquals(result.detections().get(0).placeholder(), result.detections().get(1).placeholder());
    }

    @Test
    void rejectsCardNumbersThatFailLuhnCheck() {
        String text = "Card 4111 1111 1111 1112";

        var result = service.sanitize(text, PrivacyMode.STRICT);

        assertEquals(text, result.sanitizedText());
        assertEquals(0, result.piiCount());
    }

    @Test
    void doesNotMaskInvalidIpv4Octets() {
        String text = "Host 999.168.1.10";

        var result = service.sanitize(text, PrivacyMode.STRICT);

        assertEquals(text, result.sanitizedText());
        assertEquals(0, result.piiCount());
    }

    @Test
    void detectsSsnAndApiKeyLikeValues() {
        var result = service.sanitize("SSN 123-45-6789 and key sk_test_12345678901234567890", PrivacyMode.STRICT);

        assertTrue(result.sanitizedText().contains("[SSN_1]"));
        assertTrue(result.sanitizedText().contains("[API_KEY_1]"));
        assertEquals(2, result.piiCount());
        assertFalse(result.sanitizedText().contains("123-45-6789"));
        assertFalse(result.sanitizedText().contains("sk_test_12345678901234567890"));
    }

    @Test
    void onlyDetectsNamesWhenIntroducedBySupportedContextPhrase() {
        String text = "Alex Morgan will review this.";

        var result = service.sanitize(text, PrivacyMode.STRICT);

        assertEquals(text, result.sanitizedText());
        assertEquals(0, result.piiCount());
    }

    @Test
    void strictModeMasksFullNameWithExpandedContextPhrase() {
        var result = service.sanitize("My full name is Alex Morgan", PrivacyMode.STRICT);

        assertEquals("My full name is [PERSON_1]", result.sanitizedText());
        assertEquals(1, result.piiCount());
    }

    @Test
    void balancedModeMasksLabeledPinButKeepsName() {
        var result = service.sanitize("My name is Alex Morgan. My ATM PIN is 1234.", PrivacyMode.BALANCED);

        assertEquals("My name is Alex Morgan. My ATM PIN is [PIN_1].", result.sanitizedText());
        assertEquals(1, result.piiCount());
        assertEquals("PIN", result.detections().get(0).type());
    }

    @Test
    void detailedResultKeepsOriginalValuesOnlyInInternalPlaceholderMap() {
        var result = service.sanitizeWithMapping(
                "My name is Alex Morgan. My ATM PIN is 7319. Email alex@example.test.", PrivacyMode.STRICT);

        assertEquals("Alex Morgan", result.placeholderValues().get("[PERSON_1]"));
        assertEquals("7319", result.placeholderValues().get("[PIN_1]"));
        assertEquals("alex@example.test", result.placeholderValues().get("[EMAIL_1]"));
        assertFalse(result.response().sanitizedText().contains("Alex Morgan"));
        assertFalse(result.response().sanitizedText().contains("7319"));
        assertFalse(result.response().sanitizedText().contains("alex@example.test"));
    }
}
