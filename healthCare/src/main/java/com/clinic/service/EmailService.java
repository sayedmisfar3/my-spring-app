package com.clinic.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.*;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired 
    private JavaMailSender mailSender;

    public void sendResetEmail(String recipientEmail, String token) {
        // Enforcing HTTPS protocol matching your server port 9090 configuration parameters
        String resetUrl = "https://localhost:9090/reset-password?token=" + token;
        
        String mailSubject = "IJDES Gateway - System Recovery Request";
        String mailBody = "A credential overhaul request was initiated for your staff allocation.\n\n"
                + "Please click the secure gateway link below to set a new cryptographic token:\n"
                + resetUrl + "\n\n"
                + "Note: This link defaults to invalid configuration parameters in 15 minutes.";

        System.out.println("=== LIVE SYSTEM RECOVERY DISPATCH ===");
        System.out.println("Email Dispatched To: " + recipientEmail);
        System.out.println("=====================================");

        // Assembles and pushes the message out through Gmail SMTP networks
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom("jayahariniradhakrishnan@gmail.com");
        email.setTo(recipientEmail);
        email.setSubject(mailSubject);
        email.setText(mailBody);
        
        mailSender.send(email);
    }
}