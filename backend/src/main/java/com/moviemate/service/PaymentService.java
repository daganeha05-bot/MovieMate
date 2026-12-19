package com.moviemate.service;

import com.moviemate.entity.Booking;
import com.moviemate.entity.Payment;
import com.moviemate.entity.enums.PaymentMethod;
import com.moviemate.entity.enums.PaymentStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Simulated payment processor for MovieMate DEMO checkout.
 * Never processes real money or stores full card credentials / CVV / passwords.
 */
@Service
public class PaymentService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public Payment processSimulatedPayment(
            Booking booking,
            PaymentMethod method,
            String demoReference,
            boolean shouldSucceed
    ) {
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionRef(generateTransactionRef());
        payment.setPaymentMethod(method);
        payment.setMaskedDetails(sanitizeDemoReference(method, demoReference));
        payment.setAmount(booking.getTotalAmount());
        payment.setDemo(true);

        if (shouldSucceed) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setFailureReason(null);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(pickFailureReason(method));
        }
        return payment;
    }

    private String sanitizeDemoReference(PaymentMethod method, String raw) {
        String value = (raw == null || raw.isBlank()) ? defaultLabel(method) : raw.trim();
        if (value.length() > 80) {
            value = value.substring(0, 80);
        }
        // Extra safety: if user typed digits resembling a card number, keep only last 4
        if (method == PaymentMethod.CARD) {
            String digits = value.replaceAll("\\D", "");
            if (digits.length() >= 4) {
                return "DEMO CARD •••• " + digits.substring(digits.length() - 4);
            }
            return "DEMO CARD •••• 4242";
        }
        return "DEMO " + value;
    }

    private String defaultLabel(PaymentMethod method) {
        return switch (method) {
            case UPI -> "moviemate@demo";
            case CARD -> "CARD •••• 4242";
            case NET_BANKING -> "Demo Bank NetBanking";
        };
    }

    private String pickFailureReason(PaymentMethod method) {
        return switch (method) {
            case UPI -> "Simulated UPI timeout: demo collect request declined by bank.";
            case CARD -> "Simulated card decline: insufficient demo balance or issuer check failed.";
            case NET_BANKING -> "Simulated net banking failure: session interrupted during demo authorization.";
        };
    }

    private String generateTransactionRef() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        return "DEMO-TXN-" + datePart + "-" + randomCode(6);
    }

    public static String randomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
