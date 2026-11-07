package edu.augustana.nextup.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String mode;
    private final String from;
    private final boolean production;

    public EmailService(ObjectProvider<JavaMailSender> mailSenders,
                        @Value("${nextup.email.mode:console}") String mode,
                        @Value("${nextup.email.from:}") String from,
                        Environment environment) {
        this.mailSenders = mailSenders;
        this.mode = mode;
        this.from = from;
        this.production = environment.acceptsProfiles(Profiles.of("prod"));
    }

    public void sendOtpEmail(String email, String code) {
        if ("console".equalsIgnoreCase(mode)) {
            if (production) {
                throw new IllegalStateException("Console OTP delivery is disabled in the production profile.");
            }
            log.info("[DEV ONLY] OTP for {} is {}", email, code);
            return;
        }

        JavaMailSender sender = mailSenders.getIfAvailable();
        if (sender == null || from.isBlank()) {
            throw new IllegalStateException("Email delivery is not configured. Set SMTP settings and NEXTUP_EMAIL_FROM.");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Your NextUp sign-in code");
        message.setText("Your NextUp sign-in code is " + code + ". It expires in 10 minutes. If you did not request this, you can ignore this email.");
        sender.send(message);
    }
}
