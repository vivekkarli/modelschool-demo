package com.demo.modelschool.common;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ContactMatchSupport {

    private ContactMatchSupport() {}

    public static <T> AccountContactInfo verifyForSignup(
            String roleLabel,
            String rawEmail,
            String rawPhone,
            Function<String, Optional<T>> byEmail,
            Function<String, Optional<T>> byPhone,
            Function<T, Integer> idExtractor,
            Function<T, Integer> userIdExtractor,
            Function<T, String> emailExtractor,
            Function<T, String> phoneExtractor
    ) {
        String email = ContactNormalizer.normalizeEmail(rawEmail);
        String phone = ContactNormalizer.normalizePhone(rawPhone);

        if (email == null && phone == null) {
            throw ApiException.unprocessable("CONTACT_REQUIRED",
                    "At least one of email or phoneNumber must be provided.");
        }

        Optional<T> emailMatch = email != null ? byEmail.apply(email) : Optional.empty();
        Optional<T> phoneMatch = phone != null ? byPhone.apply(phone) : Optional.empty();

        if (email != null && phone != null) {
            if (emailMatch.isPresent() && phoneMatch.isPresent()) {
                Integer emailId = idExtractor.apply(emailMatch.get());
                Integer phoneId = idExtractor.apply(phoneMatch.get());
                if (!emailId.equals(phoneId)) {
                    throw ApiException.conflict("IDENTIFIER_MISMATCH",
                            "Provided email and phoneNumber belong to different " + roleLabel + " records.");
                }
            } else if (emailMatch.isPresent() || phoneMatch.isPresent()) {
                throw ApiException.conflict("IDENTIFIER_MISMATCH",
                        "Provided email and phoneNumber do not both match the same " + roleLabel + " record.");
            }
        }

        Supplier<ApiException> notFound = () -> ApiException.notFound("NOT_ENROLLED",
                "No pre-enrolled " + roleLabel + " found matching the provided contact details.");

        T matched = emailMatch.or(() -> phoneMatch).orElseThrow(notFound);

        if (userIdExtractor.apply(matched) != null) {
            throw ApiException.conflict("ALREADY_REGISTERED",
                    "An account is already registered for this " + roleLabel + ". Please log in.");
        }

        return new AccountContactInfo(
                idExtractor.apply(matched),
                emailExtractor.apply(matched),
                phoneExtractor.apply(matched)
        );
    }
}
