package com.movieclub.api.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AccountEmailService {
    private static final Logger log = LoggerFactory.getLogger(AccountEmailService.class);

    public record Delivery(boolean sent, String devUrl) {}

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final boolean consoleFallback;
    private final String from;
    private final String publicBaseUrl;
    private final long verificationHours;

    public AccountEmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${movieclub.mail.enabled:false}") boolean enabled,
            @Value("${movieclub.mail.console-fallback:true}") boolean consoleFallback,
            @Value("${movieclub.mail.from:}") String from,
            @Value("${movieclub.public-base-url:http://localhost:3000}") String publicBaseUrl,
            @Value("${movieclub.mail.verification-hours:24}") long verificationHours
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.consoleFallback = consoleFallback;
        this.from = from;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/$", "");
        this.verificationHours = Math.max(1, verificationHours);
    }

    public Delivery sendVerification(User user, String rawToken) {
        String url = publicBaseUrl + "/verify-email?token=" + rawToken;
        boolean sent = false;
        if (enabled) {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender != null && StringUtils.hasText(from)) {
                try {
                    SimpleMailMessage message = new SimpleMailMessage();
                    message.setFrom(from);
                    message.setTo(user.getEmail());
                    message.setSubject("Verify your Movie Club email");
                    message.setText("Hi " + user.getUsername() + ",\n\nVerify your Movie Club email by opening this link:\n" + url +
                            "\n\nThis link expires in " + verificationHours + " hours. If you did not create this account, you can ignore this email.\n\nMovie Club");
                    sender.send(message);
                    sent = true;
                } catch (Exception ex) {
                    log.warn("Could not send verification email to {}: {}", user.getEmail(), ex.getMessage());
                }
            }
        }
        if (!sent && consoleFallback) {
            log.info("LOCAL DEV email verification link for {}: {}", user.getEmail(), url);
            return new Delivery(false, url);
        }
        return new Delivery(sent, null);
    }
}
