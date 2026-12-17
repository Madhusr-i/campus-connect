package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;
    private final String smtpPassword;

    public EmailService(
            JavaMailSender mailSender,
            AppProperties appProperties,
            @Value("${spring.mail.password:}") String smtpPassword
    ) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
        this.smtpPassword = smtpPassword;
    }

    public void sendOtpEmail(String toEmail, String recipientName, String otpCode) {
        String subject = "CampusConnect - Verify Your Email Address (OTP)";
        String htmlBody = """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px;">
                  <h2 style="color: #1e3a8a; margin-top: 0;">CampusConnect Verification</h2>
                  <p>Hello %s,</p>
                  <p>Use the following 6-digit One-Time Password (OTP) to verify your email and complete your CampusConnect registration:</p>
                  <div style="font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #0f172a; background: #f1f5f9; padding: 16px; text-align: center; border-radius: 8px; margin: 20px 0;">
                    %s
                  </div>
                  <p style="color: #475569; font-size: 14px;">This OTP expires in %d minutes. Never share this code with anyone.</p>
                </div>
                """.formatted(escapeHtml(recipientName), otpCode, appProperties.getOtp().getExpirationMinutes());

        sendEmail(toEmail, subject, htmlBody);
    }

    public void sendApplicationStatusEmail(
            String toEmail,
            String studentName,
            String jobTitle,
            String companyName,
            String newStatus,
            String remarks
    ) {
        String subject = "CampusConnect: Application Update for " + jobTitle;
        String safeRemarks = StringUtils.hasText(remarks) ? escapeHtml(remarks) : "Check your CampusConnect dashboard for full timeline details.";
        String htmlBody = """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px;">
                  <h2 style="color: #1e3a8a; margin-top: 0;">Application Status Updated</h2>
                  <p>Hello %s,</p>
                  <p>Your application for <strong>%s</strong> at <strong>%s</strong> has been updated.</p>
                  <p><strong>New Status:</strong> <span style="color: #2563eb; font-weight: bold;">%s</span></p>
                  <p><strong>Recruiter Note:</strong> %s</p>
                  <p style="color: #64748b; font-size: 13px; margin-top: 24px;">Log in to CampusConnect to view your application timeline and next steps.</p>
                </div>
                """.formatted(escapeHtml(studentName), escapeHtml(jobTitle), escapeHtml(companyName), escapeHtml(newStatus), safeRemarks);

        sendEmail(toEmail, subject, htmlBody);
    }

    public void sendInterviewScheduledEmail(
            String toEmail,
            String studentName,
            String title,
            String companyName,
            String scheduledWhen,
            String mode,
            String locationOrLink
    ) {
        String subject = "CampusConnect: Interview / Drive Scheduled - " + title;
        String htmlBody = """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 12px;">
                  <h2 style="color: #1e3a8a; margin-top: 0;">Interview &amp; Placement Drive Update</h2>
                  <p>Hello %s,</p>
                  <p><strong>%s</strong> has scheduled: <strong>%s</strong></p>
                  <ul>
                    <li><strong>Date &amp; Time:</strong> %s</li>
                    <li><strong>Mode:</strong> %s</li>
                    <li><strong>Location / Link:</strong> %s</li>
                  </ul>
                  <p style="color: #64748b; font-size: 13px;">Check your CampusConnect dashboard for full instructions.</p>
                </div>
                """.formatted(
                escapeHtml(studentName),
                escapeHtml(companyName),
                escapeHtml(title),
                escapeHtml(scheduledWhen),
                escapeHtml(mode),
                escapeHtml(locationOrLink)
        );

        sendEmail(toEmail, subject, htmlBody);
    }

    private void sendEmail(String toEmail, String subject, String htmlBody) {
        if (!StringUtils.hasText(smtpPassword)) {
            if (appProperties.getMail().isDevFallback()) {
                log.info("[DEV EMAIL FALLBACK] Email not sent because SMTP credentials are not configured.");
                return;
            }
            throw new IllegalStateException("SMTP credentials are not configured for sending email.");
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(appProperties.getMail().getFrom(), appProperties.getMail().getFromName());
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent via SMTP.");
        } catch (Exception ex) {
            if (appProperties.getMail().isDevFallback()) {
                log.warn("[DEV EMAIL FALLBACK] SMTP delivery failed; email was not sent ({}).", ex.getClass().getSimpleName());
            } else {
                log.error("Failed to send email ({}).", ex.getClass().getSimpleName());
                throw new IllegalStateException("Unable to send email right now. Please try again later.");
            }
        }
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
