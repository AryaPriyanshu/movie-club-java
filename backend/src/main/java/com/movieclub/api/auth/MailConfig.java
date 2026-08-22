package com.movieclub.api.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class MailConfig {
    @Bean
    @ConditionalOnProperty(name = "movieclub.mail.enabled", havingValue = "true")
    JavaMailSender movieClubMailSender(
            @Value("${movieclub.mail.smtp-host:}") String host,
            @Value("${movieclub.mail.smtp-port:587}") int port,
            @Value("${movieclub.mail.username:}") String username,
            @Value("${movieclub.mail.password:}") String password,
            @Value("${movieclub.mail.starttls:true}") boolean startTls
    ) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setUsername(username);
        sender.setPassword(password);
        Properties properties = sender.getJavaMailProperties();
        properties.put("mail.smtp.auth", Boolean.toString(username != null && !username.isBlank()));
        properties.put("mail.smtp.starttls.enable", Boolean.toString(startTls));
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");
        return sender;
    }
}
