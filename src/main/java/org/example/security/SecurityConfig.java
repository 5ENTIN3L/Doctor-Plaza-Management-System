package org.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/health").permitAll()
                        .requestMatchers("/api/audit/**").hasRole("ADMIN")
                        .requestMatchers("/api/seed").hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers("/api/patients/**").hasAnyRole("RECEPTIONIST", "ADMIN")
                        .requestMatchers("/api/queues/**").hasAnyRole("RECEPTIONIST", "ADMIN")
                        .requestMatchers("/api/records/**").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers("/api/doctors", "/api/receptionists", "/api/receptionists/**").authenticated()
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .formLogin(form -> form.disable());
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        // Demo users: passwords are bcrypt-encoded
        UserDetails admin = User.withUsername("admin").password(encoder.encode("admin123")).roles("ADMIN").build();
        UserDetails doctor1 = User.withUsername("doc1").password(encoder.encode("doc123")).roles("DOCTOR").build();
        UserDetails receptionist1 = User.withUsername("rec1").password(encoder.encode("rec123")).roles("RECEPTIONIST").build();
        UserDetails receptionist2 = User.withUsername("rec2").password(encoder.encode("rec223")).roles("RECEPTIONIST").build();
        return new InMemoryUserDetailsManager(admin, doctor1, receptionist1, receptionist2);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
