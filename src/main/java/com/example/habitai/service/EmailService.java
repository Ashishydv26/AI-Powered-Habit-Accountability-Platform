package com.example.habitai.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

    public void sendVerificationEmail(com.example.habitai.entity.User user, String token, String appBaseUrl) {
        String subject = "HabitAI Account Verification";
        String verificationLink = appBaseUrl + "/api/auth/verify?token=" + token;
        String text = "Dear " + user.getName() + ",\n\n" +
                      "Thank you for registering with HabitAI. Please click on the link below to verify your account:\n" +
                      verificationLink + "\n\n" +
                      "This link will expire in 24 hours.\n\n" +
                      "Regards,\n" +
                      "The HabitAI Team";
        sendEmail(user.getEmail(), subject, text);
    }
}
