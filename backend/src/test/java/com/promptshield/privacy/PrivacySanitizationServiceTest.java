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
    void masksCommonNameCandidatesWithoutAnIntroductionPhrase() {
        String text = "Alex Morgan and Ameer Basha will review this.";

        var result = service.sanitize(text, PrivacyMode.STRICT);

        assertEquals("[PERSON_1] and [PERSON_2] will review this.", result.sanitizedText());
        assertEquals(2, result.piiCount());
        assertEquals("Alex Morgan", service.sanitizeWithMapping(text, PrivacyMode.STRICT)
                .placeholderValues().get("[PERSON_1]"));
        assertEquals("Ameer Basha", service.sanitizeWithMapping(text, PrivacyMode.STRICT)
                .placeholderValues().get("[PERSON_2]"));
    }

    @Test
    void doesNotMaskCommonCapitalizedPlaceNamesAsPeople() {
        String text = "We visited New York and the United States office.";

        var result = service.sanitize(text, PrivacyMode.STRICT);

        assertEquals(text, result.sanitizedText());
        assertEquals(0, result.piiCount());
    }

    @Test
    void detectsCuedAccentedHyphenatedAndParticleNames() {
        var result = service.sanitize(
                "Contact: José da Silva. My full name is María-José García. Jean-Luc Picard emailed us.",
                PrivacyMode.STRICT);

        assertEquals("Contact: [PERSON_1]. My full name is [PERSON_2]. [PERSON_3] emailed us.",
                result.sanitizedText());
        assertEquals(3, result.piiCount());
    }

    @Test
    void detectsDirectionalUsAndUkStreetAddressesWithPostalCodes() {
        var result = service.sanitize(
                "Ship to 1600 Pennsylvania Avenue NW, Washington, DC 20500 or 221B Baker Street, London W1U 6RS.",
                PrivacyMode.STRICT);

        assertEquals("Ship to [ADDRESS_1] or [ADDRESS_2].", result.sanitizedText());
        assertEquals(2, result.piiCount());
    }

    @Test
    void doesNotTreatKnownPlaceNameAliceSpringsAsPerson() {
        String text = "Alice Springs is an Australian city.";

        var result = service.sanitize(text, PrivacyMode.STRICT);

        assertEquals(text, result.sanitizedText());
        assertEquals(0, result.piiCount());
    }

    @Test
    void uncuedHyphenatedNameUsesKnownGivenNamePrefix() {
        var result = service.sanitize("Jean-Luc Picard is the captain.", PrivacyMode.STRICT);

        assertEquals("[PERSON_1] is the captain.", result.sanitizedText());
        assertEquals(1, result.piiCount());
    }

    @Test
    void masksStreetAddressAndApartmentDetails() {
        var result = service.sanitize("Please send it to 221B Baker Street, Apt 4B.", PrivacyMode.STRICT);

        assertEquals("Please send it to [ADDRESS_1].", result.sanitizedText());
        assertEquals(1, result.piiCount());
        assertEquals("ADDRESS", result.detections().get(0).type());
    }

    @Test
    void masksNewPiiTypesTogetherInOnePrompt() {
        var result = service.sanitize(
                "My name is Alex Morgan. My ATM PIN is 7319. Email alex.morgan@example.test. " +
                        "Home: 221B Baker Street. DOB: 04/12/1988.", PrivacyMode.STRICT);

        assertEquals("My name is [PERSON_1]. My ATM PIN is [PIN_1]. Email [EMAIL_1]. " +
                "Home: [ADDRESS_1]. DOB: [DATE_OF_BIRTH_1].", result.sanitizedText());
        assertEquals(5, result.piiCount());
    }

    @Test
    void masksContextualLocationDateOfBirthPassportAndBankAccount() {
        var result = service.sanitize(
                "I live in London. DOB: 04/12/1988. Passport number: X1234567. Account no: 123456789012.",
                PrivacyMode.STRICT);

        assertEquals("I live in [LOCATION_1]. DOB: [DATE_OF_BIRTH_1]. " +
                "Passport number: [PASSPORT_1]. Account no: [BANK_ACCOUNT_1].", result.sanitizedText());
        assertEquals(4, result.piiCount());
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("LOCATION")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("DATE_OF_BIRTH")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("PASSPORT")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("BANK_ACCOUNT")));
    }

    @Test
    void masksAddressAndUncuedNameAlongsideContextualLocationAndIdentifiers() {
        var result = service.sanitize(
                "Alex Morgan lives in London at 221B Baker Street. DOB: 04/12/1988. Passport number: X1234567.",
                PrivacyMode.STRICT);

        assertEquals("[PERSON_1] lives in [LOCATION_1] at [ADDRESS_1]. " +
                "DOB: [DATE_OF_BIRTH_1]. Passport number: [PASSPORT_1].", result.sanitizedText());
        assertEquals(5, result.piiCount());
    }

    @Test
    void balancedModeAlsoMasksAddressAndExplicitPersonalIdentifiersButKeepsPersonAndLocation() {
        var result = service.sanitize(
                "Alex Morgan lives in London at 12 King Street. DOB: 1990-05-04.", PrivacyMode.BALANCED);

        assertEquals("Alex Morgan lives in London at [ADDRESS_1]. DOB: [DATE_OF_BIRTH_1].", result.sanitizedText());
        assertEquals(2, result.piiCount());
        assertTrue(result.detections().stream().noneMatch(d -> d.type().equals("PERSON")));
        assertTrue(result.detections().stream().noneMatch(d -> d.type().equals("LOCATION")));
    }

    @Test
    void offModeScansExpandedTypesButDoesNotChangeText() {
        String text = "I live in London at 12 King Street.";

        var result = service.sanitize(text, PrivacyMode.OFF);

        assertEquals(text, result.sanitizedText());
        assertEquals(2, result.piiCount());
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("ADDRESS")));
        assertTrue(result.detections().stream().anyMatch(d -> d.type().equals("LOCATION")));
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
