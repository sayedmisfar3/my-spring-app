package com.clinic.service;

import com.clinic.model.User;
import com.clinic.model.PasswordResetToken;
import com.clinic.repository.UserRepository;
import com.clinic.repository.PasswordTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;
import java.util.Optional;

@Service
@Transactional
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordTokenRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ADDED: Look up staff members by their unique login handle
    public Optional<User> findUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> findUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public void createPasswordResetTokenForUser(User user, String token) {
        Optional<PasswordResetToken> existingTokenOpt = tokenRepository.findAll()
                .stream()
                .filter(t -> t.getUser().getId().equals(user.getId()))
                .findFirst();

        if (existingTokenOpt.isPresent()) {
            tokenRepository.delete(existingTokenOpt.get());
            tokenRepository.flush(); 
        }

        PasswordResetToken myToken = new PasswordResetToken(token, user, 15);
        tokenRepository.save(myToken);
    }

    public String validatePasswordResetToken(String token) {
        Optional<PasswordResetToken> passTokenOpt = tokenRepository.findByToken(token);
        
        if (passTokenOpt.isEmpty()) {
            return "invalidToken";
        }
        
        PasswordResetToken passToken = passTokenOpt.get();
        if (passToken.isExpired()) {
            tokenRepository.delete(passToken);
            return "expired";
        }
        
        return null; 
    }

    public void changeUserPassword(String token, String newPassword) {
        PasswordResetToken passToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Token allocation parameter mismatch."));
        
        User user = passToken.getUser();
        String encryptedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encryptedPassword); 
        
        userRepository.save(user);
        tokenRepository.delete(passToken); 
    }
}