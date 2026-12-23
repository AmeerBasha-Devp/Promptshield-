package com.promptshield.privacy;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PrivacySanitizationService {

    private final PrivacyRiskAssessmentService riskAssessment;

    public PrivacySanitizationService(PrivacyRiskAssessmentService riskAssessment) {
        this.riskAssessment = riskAssessment;
    }

    /*
     * Deterministic pattern and name-lexicon rules. They improve coverage for common
     * formats but cannot replace a trained NER model or guarantee complete detection.
     * Contextual rules run before broad name candidates to avoid masking their labels.
     */
    private static final Set<String> COMMON_GIVEN_NAMES = Set.of(
            "aaron", "abdul", "adam", "adrian", "aisha", "alex", "alexander", "alice", "ali", "amir", "ameer", "amy",
            "andrew", "anna", "anthony", "aria", "arjun", "asha", "ava", "ben", "benjamin", "brandon", "brian",
            "carlos", "charles", "chloe", "chris", "christopher", "daniel", "david", "diego", "elena", "ella",
            "emily", "emma", "ethan", "fatima", "george", "grace", "hannah", "henry", "ishaan", "jack",
            "james", "jasmine", "jean", "jennifer", "john", "jose", "julia", "karen", "kavya", "kevin", "lara",
            "leo", "liam", "linda", "luis", "maria", "mark", "maya", "mia", "michelle", "mohammed",
            "muhammad", "nina", "noah", "olivia", "omar", "oscar", "priya", "rajesh", "raj", "robert",
            "sarah", "sofia", "sophia", "sara", "sam", "sanjay", "thomas", "william", "yuki",
            "maryam", "maría",
            "zara", "zoe");

    private static final Set<String> NON_PERSON_PHRASES = Set.of(
            "new york", "los angeles", "san francisco", "united states", "united kingdom",
            "white house", "spring boot", "prompt shield", "google gemini", "alice springs", "monday morning",
            "good morning", "dear sir", "dear madam");

    private static final List<Rule> RULES = List.of(
            new Rule("API_KEY", Pattern.compile("\\b(?:AKIA[0-9A-Z]{16}|(?:sk|pk|api|key|token)[-_][A-Za-z0-9_-]{16,})\\b"), false, 0),
            new Rule("CARD", Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b"), false, 0),
            new Rule("SSN", Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b"), false, 0),
            new Rule("PASSPORT", Pattern.compile("(?i)\\b((?:passport|travel document)\\s*(?:number|no\\.?|#)?\\s*(?:is|:|=)?\\s*)([A-Z0-9]{6,12})\\b"), false, 2),
            new Rule("BANK_ACCOUNT", Pattern.compile("(?i)\\b((?:bank account|account)\\s*(?:number|no\\.?|#)\\s*(?:is|:|=)?\\s*)([0-9][0-9 -]{5,22}[0-9])\\b"), false, 2),
            new Rule("PIN", Pattern.compile("(?i)\\b((?:(?:my|atm|debit|credit)\\s+)*(?:pin|passcode|security code)\\b\\s*(?:(?:is|:|=)\\s*)?)(\\d{4,8})\\b"), false, 2),
            new Rule("DATE_OF_BIRTH", Pattern.compile("(?i)\\b((?:date of birth|birth date|dob)\\s*(?:is|:|=)?\\s*)((?:\\d{1,2}[/-]\\d{1,2}[/-](?:19|20)\\d{2})|(?:(?:19|20)\\d{2}-\\d{2}-\\d{2})|(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?\\s+\\d{1,2},?\\s+(?:19|20)\\d{2}))\\b"), false, 2),
            new Rule("EMAIL", Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"), false, 0),
            new Rule("ADDRESS", Pattern.compile("(?i)\\b\\d{1,6}[A-Z]?(?:-\\d{1,6})?\\s+(?:[\\p{L}\\p{N}.'’#-]+\\s+){0,5}(?:street|st\\.?|road|rd\\.?|avenue|ave\\.?|boulevard|blvd\\.?|lane|ln\\.?|drive|dr\\.?|court|ct\\.?|highway|hwy\\.?|parkway|pkwy\\.?|place|pl\\.?|terrace|trail|way|crescent|cres\\.?|close|cl\\.?|square|sq\\.?)\\b(?:\\s+(?:northwest|northeast|southwest|southeast|north|south|east|west|nw|ne|sw|se|n|s|e|w)\\b)?(?:\\s*,?\\s*(?:apt\\.?|apartment|unit|suite|ste\\.?)\\s*#?\\s*[\\p{L}\\p{N}-]+)?(?:\\s*,\\s*[\\p{L} .'-]{2,40}(?:,\\s*[A-Z]{2})?\\s+(?:\\d{5}(?:-\\d{4})?|[A-Z]{1,2}\\d[A-Z\\d]?\\s*\\d[A-Z]{2}))?"), false, 0),
            new Rule("PHONE", Pattern.compile("(?<![\\w.])(?:\\+91[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5}(?!\\w)"), false, 0),
            new Rule("PHONE", Pattern.compile("(?<![\\w.])(?:\\+?1[\\s.-]?)?(?:\\(\\d{3}\\)|\\d{3})[\\s.-]?\\d{3}[\\s.-]?\\d{4}(?!\\w)"), false, 0),
            new Rule("IP_ADDRESS", Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"), true, 0),
            new Rule("LOCATION", Pattern.compile("\\b((?i:i\\s+(?:live|stay)\\s+in|(?:live|stay|reside)s?\\s+in|my\\s+(?:home|address)\\s+is|located\\s+in|based\\s+in)\\s+)([\\p{Lu}][\\p{L}'’\\-]*(?:\\s+[\\p{Lu}][\\p{L}'’\\-]*){0,3}(?:,\\s*[A-Z]{2})?(?:\\s+\\d{5}(?:-\\d{4})?)?)"), true, 2),
            new Rule("PERSON", Pattern.compile("\\b((?i:my\\s+(?:full\\s+)?name\\s+is|my\\s+name's|i\\s+am\\s+called|i\\s+am|i'm|contact(?:\\s+person)?\\s*(?:is|:))\\s+)([\\p{Lu}][\\p{L}'’\\-]*(?:\\s+(?:(?i:de|del|da|do|dos|van|von|bin|al)\\s+)?[\\p{Lu}][\\p{L}'’\\-]*){0,2})"), true, 2),
            new Rule("PERSON", Pattern.compile("\\b[\\p{Lu}][\\p{Ll}]{1,}(?:['’\\-][\\p{L}]+)?\\s+(?:(?i:de|del|da|do|dos|van|von|bin|al)\\s+)?[\\p{Lu}][\\p{Ll}]{1,}(?:['’\\-][\\p{L}]+)?(?:\\s+[\\p{Lu}][\\p{Ll}]{1,}(?:['’\\-][\\p{L}]+)?)?\\b"), true, 0)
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
                if (rule.type().equals("PERSON") && rule.valueGroup() == 0 && !isLikelyPerson(value)) {
                    matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group()));
                    continue;
                }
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

    private static boolean isLikelyPerson(String value) {
        String normalized = value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
        if (NON_PERSON_PHRASES.contains(normalized)) return false;
        String[] parts = normalized.split("\\s+");
        if (parts.length < 2 || parts.length > 3) return false;
        String firstName = parts[0].split("[-’']", 2)[0].replaceAll("[^\\p{L}]", "");
        return COMMON_GIVEN_NAMES.contains(firstName);
    }

    private record Rule(String type, Pattern pattern, boolean strictOnly, int valueGroup) {
    }
}
