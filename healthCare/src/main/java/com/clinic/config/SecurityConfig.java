package com.clinic.config;

import com.clinic.config.security.JwtCookieAuthenticationFilter;
import com.clinic.config.security.JwtProvider;
import com.clinic.service.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final CustomLoginSuccessHandler successHandler;
    private final JwtProvider jwtProvider; 

    public SecurityConfig(CustomUserDetailsService userDetailsService, 
                          CustomLoginSuccessHandler successHandler, 
                          JwtProvider jwtProvider) {
        this.userDetailsService = userDetailsService;
        this.successHandler = successHandler;
        this.jwtProvider = jwtProvider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Defines the automatic BCrypt hash engine for your entire workspace
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Instantiate the custom execution filter that intercepts the HttpOnly browser authentication cookie
        JwtCookieAuthenticationFilter jwtFilter = new JwtCookieAuthenticationFilter(jwtProvider, userDetailsService);

        http
            // 1. Disable CSRF safely because authentication details are wrapped stateless within cryptographic tokens
            .csrf(csrf -> csrf.disable())
            
            // 2. Force Session state to STATELESS (No raw JSESSIONIDs will be stored on the server memory)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            // 3. Complete Role-Based Access Control Boundaries
            .authorizeHttpRequests(auth -> auth
                // PUBLIC ACCESS: Added /forgot-password and /reset-password to permit anonymous operations
                .requestMatchers(
                    "/", 
                    "/login", 
                    "/login-process", 
                    "/forgot-password", 
                    "/reset-password", 
                    "/css/**", 
                    "/js/**", 
                    "/images/**", 
                    "/error"
                ).permitAll()
                
                // Protect your administrative modules explicitly
                .requestMatchers("/admin/**").hasRole("ADMIN")
                
                // Protect Clinical Operations and Protected Health Information (PHI)
                .requestMatchers("/patientsui/**", "/ui/emr-records/**")
                .hasAnyRole("ADMIN", "PHYSICIAN", "NURSE", "RECEPTIONIST") 
                
                // Protect Nurse Tasks explicitly
                .requestMatchers("/nurse/**", "/nurse/vitals/**").hasRole("NURSE")
                
                // Protect Physician Modules
                .requestMatchers("/provider/**").hasAnyRole("PHYSICIAN", "ADMIN")
                
                // Protect Front Desk Appointments
                .requestMatchers("/receptionist/appointments").hasRole("RECEPTIONIST")
                
                .requestMatchers("/billing", "/billing.html").hasRole("BILLING_CLERK")
                
                // 2. Strict pattern matching for backend billing Rest APIs (if any exist)
                .requestMatchers("/api/billing/**").hasRole("BILLING_CLERK")
                
                // Protect Pharmacy Entry Modules
                .requestMatchers("/ui/pharmacy/**", "/pharmacy/**").hasAnyRole("ADMIN", "PHARMACIST", "PHYSICIAN")
                
                // Any other request requires authentication
                .anyRequest().authenticated()
            )
            
            // 4. Inject our stateless JWT parsing engine right before username/password matching actions execute
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            
            // 5. Keep your existing custom form handling hooks for seamless template UI transitions
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(successHandler)
                .permitAll()
            )
            
            // 6. Modified Logout to sweep away the authentication token from browser storage parameters upon exit
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/?logout")
                .deleteCookies("IJDES_AUTH_TOKEN")
                .invalidateHttpSession(true)
                .permitAll()
            );

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        
        // This line tells Spring Security to check passwords using BCrypt matching rules
        provider.setPasswordEncoder(passwordEncoder()); 
        
        return new ProviderManager(provider);
    }
}