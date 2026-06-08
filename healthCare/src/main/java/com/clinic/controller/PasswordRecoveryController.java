package com.clinic.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Optional;
import java.util.UUID;
import com.clinic.service.*;
import com.clinic.model.*;

@Controller
public class PasswordRecoveryController {

    @Autowired
    private UserService userService; 

    @Autowired
    private EmailService emailService; 

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "forgot-password";
    }

    // CHANGED: Processing Username instead of Email
    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam("username") String username, Model model) {
        // 1. Look up user by their username handle
        Optional<User> userOpt = userService.findUserByUsername(username);
        
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String token = UUID.randomUUID().toString();
            userService.createPasswordResetTokenForUser(user, token);
            
            // 2. Automatically grab the email registered to this profile record!
            emailService.sendResetEmail(user.getEmail(), token);
        }
        
        // Always display generic success to mask real profile existence from scanners
        model.addAttribute("successMessage", "If the profile handle matches our database, an automated recovery routing link has been sent to your registered clinic email inbox.");
        return "forgot-password";
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam("token") String token, Model model) {
        String validationResult = userService.validatePasswordResetToken(token);
        if (validationResult != null) {
            model.addAttribute("errorMessage", "Token has expired or is invalid.");
            return "forgot-password"; 
        }
        model.addAttribute("token", token);
        return "reset-password"; 
    }
    
    @PostMapping("/reset-password")
    public String handlePasswordReset(@RequestParam("token") String token, 
                                      @RequestParam("password") String newPassword, 
                                      Model model) {
        
        String validationResult = userService.validatePasswordResetToken(token);
        if (validationResult != null) {
            model.addAttribute("errorMessage", "Your recovery token configuration session expired.");
            return "forgot-password";
        }

        try {
            userService.changeUserPassword(token, newPassword);
            return "redirect:/login?resetSuccess=true";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Cryptographic update failure. Please try again.");
            model.addAttribute("token", token);
            return "reset-password";
        }
    }
}