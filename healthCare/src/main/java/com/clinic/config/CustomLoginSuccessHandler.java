package com.clinic.config;

import com.clinic.config.security.JwtProvider;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtProvider jwtProvider;

    // Inject our newly generated JWT system component
    public CustomLoginSuccessHandler(JwtProvider jwtProvider) {
        this.jwtProvider = jwtProvider;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, 
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        
        String username = authentication.getName();
        
        // Extract the user's role assigned from the database record (e.g., ROLE_ADMIN)
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ROLE_USER");

        // 1. Generate the unique, encrypted JWT string token
        String token = jwtProvider.generateToken(username, role);

        // 2. Wrap that token inside a secure, HttpOnly browser cookie wrapper
        Cookie jwtCookie = new Cookie("IJDES_AUTH_TOKEN", token);
        jwtCookie.setHttpOnly(true);   // Protects against malicious XSS scripts stealing keys
        jwtCookie.setSecure(true);     // Forces cookie to be transmitted strictly over HTTPS
        jwtCookie.setPath("/");        // Makes token accessible across your entire app domain
        jwtCookie.setMaxAge(86400);    // Set expiration timer to match 24 hours (in seconds)

        // 3. Hand the secure cookie back to the browser response window
        response.addCookie(jwtCookie);

        // 4. Handle clean page routing based on the user's login authority tier
       
        if (role.equals("ROLE_ADMIN")) {
            response.sendRedirect("/admin/dashboard");
        } else if (role.equals("ROLE_RECEPTIONIST")) {
            response.sendRedirect("/patientsui/list"); // Routes receptionist directly to the unified workspace panel
        }
        else if (role.equals("ROLE_NURSE")) {
        
            response.sendRedirect("/nurse/desk");
        
        }
        else if (role.equals("ROLE_PHYSICIAN")) {
            
            response.sendRedirect("/provider/desk"); 
        }
        // =============== NEEDED FOR PHARMACIST LOGIN REDIRECT ===============
        else if (role.equals("ROLE_PHARMACIST")) {
            response.sendRedirect("/ui/pharmacy");
        }
        else if (role.equals("ROLE_BILLING_CLERK")) {
            response.sendRedirect("/billing"); // Securely navigates the billing clerk directly to the financial workspace
        }
//     
        else {
            response.sendRedirect("/");
        }
    }
}