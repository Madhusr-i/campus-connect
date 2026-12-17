package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.campusconnect.entity.EmailOtp;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.repository.EmailOtpRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class OtpService {

    public static final String PURPOSE_REGISTRATION = "REGISTRATION";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final EmailOtpRepository emailOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AppProperties appProperties;

    public OtpService(
            EmailOtpRepository emailOtpRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            AppProperties appProperties
    ) {
        this.emailOtpRepository = emailOtpRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.appProperties = appProperties;
    }

    @Transactional
    public void generateAndSendOtp(String email, String recipientName, String purpose) {
        // Invalidate previous active OTPs for this email and purpose
        List<EmailOtp> activeOtps = emailOtpRepository.findByEmailIgnoreCaseAndPurposeAndUsedFalse(email, purpose);
        for (EmailOtp existing : activeOtps) {
            existing.setUsed(true);
        }
        emailOtpRepository.saveAll(activeOtps);

        String otpCode = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        EmailOtp otp = new EmailOtp();
        otp.setEmail(email.trim().toLowerCase());
        otp.setOtpHash(passwordEncoder.encode(otpCode));
        otp.setPurpose(purpose);
        otp.setExpiresAt(Instant.now().plus(appProperties.getOtp().getExpirationMinutes(), ChronoUnit.MINUTES));
        otp.setUsed(false);
        otp.setAttempts(0);
        emailOtpRepository.save(otp);

        emailService.sendOtpEmail(email, recipientName, otpCode);
    }

    @Transactional
    public void verifyOtp(String email, String otpCode, String purpose) {
        EmailOtp otp = emailOtpRepository
                .findTopByEmailIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(email.trim(), purpose)
                .orElseThrow(() -> new BadRequestException("No active OTP found for this email. Please request a new OTP."));

        if (otp.getExpiresAt().isBefore(Instant.now())) {
            otp.setUsed(true);
            emailOtpRepository.save(otp);
            throw new BadRequestException("OTP has expired. Please request a new OTP.");
        }

        if (otp.getAttempts() >= appProperties.getOtp().getMaxAttempts()) {
            otp.setUsed(true);
            emailOtpRepository.save(otp);
            throw new BadRequestException("Maximum OTP verification attempts exceeded. Please request a new OTP.");
        }

        if (!passwordEncoder.matches(otpCode, otp.getOtpHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            emailOtpRepository.save(otp);
            throw new BadRequestException("Invalid OTP code. Please try again.");
        }

        otp.setUsed(true);
        emailOtpRepository.save(otp);
    }
}
