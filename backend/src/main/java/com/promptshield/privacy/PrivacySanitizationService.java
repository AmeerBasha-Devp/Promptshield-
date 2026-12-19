package com.promptshield.privacy;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PrivacySanitizationService {

    private final PrivacyRiskAssessmentService riskAssessment;

    public PrivacySanitizationService(PrivacyRiskAssessmentService riskAssessment) {
        this.riskAssessment = riskAssessment;
    }

    /*
     * This first version is deliberately pattern-based. It does not claim to find
     * every person name, address, or other contextual PII value. Add an NLP/NER
     * detector behind this service before treating it as comprehensive protection.
     */
    private static final List<Rule> RULES = List.of(
            new Rule("API_KEY", Pattern.compile("\\b(?:AKIA[0-9A-Z]{16}|(?:sk|pk|api|key|token)[-_][A-Za-z0-9_-]{16,})\\b"), false, 0),
            new Rule("CARD", Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b"), false, 0),
            new Rule("SSN", Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b"), false, 0),
            new Rule("PIN", Pattern.compile("(?i)\\b((?:(?:my|atm|debit|credit)\\s+)*(?:pin|passcode|security code)\\b\\s*(?:(?:is|:|=)\\s*)?)(\\d{4,8})\\b"), false, 2),
            new Rule("EMAIL", Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"), false, 0),
            new Rule("PHONE", Pattern.compile("(?<![\\w.])(?:\\+91[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5}(?!\\w)"), false, 0),
            new Rule("PHONE", Pattern.compile("(?<![\\w.])(?:\\+?1[\\s.-]?)?(?:\\(\\d{3}\\)|\\d{3})[\\s.-]?\\d{3}[\\s.-]?\\d{4}(?!\\w)"), false, 0),
            new Rule("IP_ADDRESS", Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"), true, 0),
            new Rule("PERSON", Pattern.compile("\\b((?i:my\\s+(?:full\\s+)?name\\s+is|my\\s+name's|i\\s+am\\s+called|i\\s+am|i'm)\\s+)([\\p{Lu}][\\p{L}'’\\-]*(?:\\s+[\\p{Lu}][\\p{L}'’\\-]*){0,2})"), true, 2)
    );

    public PrivacySanitizeResponse sanitize(String text, PrivacyMode mode) {
        return sanitizeWithMapping(text, mode).response();
    }

    public SanitizationResult sanitizeWithMapping(String text, PrivacyMode mode) {
        if (mode == PrivacyMode.OFF) {
            PrivacySanitizeResponse scan = sanitizeWithMapping(text, PrivacyMode.STRICT).response();
            return new SanitizationResult(new PrivacySanitizeResponse(text, scan.piiCount(), scan.detections(),
                    scan.riskAssessment()), Map.of());
        }

        String sanitized = text;
        List<PrivacySanitizeResponse.Detection> detections = new ArrayList<>();
        Map<String, String> placeholders = new HashMap<>();
        Map<String, String> originalValues = new HashMap<>();
        Map<String, Integer> counters = new HashMap<>();

        for (Rule rule : RULES) {
            if (mode == PrivacyMode.BALANCED && rule.strictOnly()) {
                continue;
            }

            Matcher matcher = rule.pattern().matcher(sanitized);
            StringBuffer result = new StringBuffer();
            while (matcher.find()) {
                String value = matcher.group(rule.valueGroup());
                if (rule.type().equals("CARD") && !passesLuhn(value)) {
                    matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group()));
                    continue;
                }
                if (rule.type().equals("IP_ADDRESS") && !isValidIpv4(value)) {
                    matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group()));
                    continue;
                }

                String key = rule.type() + "|" + value.toLowerCase(Locale.ROOT);
                String placeholder = placeholders.get(key);
                if (placeholder == null) {
                    int number = counters.merge(rule.type(), 1, Integer::sum);
                    placeholder = "[" + rule.type() + "_" + number + "]";
                    placeholders.put(key, placeholder);
                    originalValues.put(key, value);
                }

                detections.add(new PrivacySanitizeResponse.Detection(rule.type(), placeholder));
                String replacement = rule.valueGroup() == 0
                        ? placeholder
                        : matcher.group(1) + placeholder;
                matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(result);
            sanitized = result.toString();
        }

        Map<String, String> reversible = new HashMap<>();
        placeholders.forEach((key, placeholder) -> reversible.put(placeholder, originalValues.get(key)));
        List<PrivacySanitizeResponse.Detection> immutableDetections = List.copyOf(detections);
        return new SanitizationResult(new PrivacySanitizeResponse(sanitized, detections.size(), immutableDetections,
                riskAssessment.assess(immutableDetections)), Map.copyOf(reversible));
    }

    public record SanitizationResult(PrivacySanitizeResponse response, Map<String, String> placeholderValues) {}

    private static boolean passesLuhn(String value) {
        String digits = value.replaceAll("\\D", "");
        if (digits.length() < 13 || digits.length() > 19) return false;
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }

    private static boolean isValidIpv4(String value) {
        String[] octets = value.split("\\.");
        if (octets.length != 4) return false;
        for (String octet : octets) {
            try {
                int number = Integer.parseInt(octet);
                if (number < 0 || number > 255) return false;
            } catch (NumberFormatException ex) {
                return false;
            }
        }
        return true;
    }

    private record Rule(String type, Pattern pattern, boolean strictOnly, int valueGroup) {
    }
}
