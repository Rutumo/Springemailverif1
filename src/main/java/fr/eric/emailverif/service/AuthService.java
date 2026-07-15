package fr.eric.emailverif.service;

import fr.eric.emailverif.model.UserApp;
import fr.eric.emailverif.model.VerificationToken;
import fr.eric.emailverif.repository.UserAppRepository;
import fr.eric.emailverif.repository.VerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserAppRepository userRepository;
    private final VerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.base-url}")
    private String urlBase;

    public void register(String email, String password) {
        UserApp user = UserApp.builder()
                .email(email)
                .password(passwordEncoder.encode(password))
                .enabled(false)
                .role("USER")
                .build();

        userRepository.save(user);

        String token = UUID.randomUUID().toString();

        VerificationToken verificationToken = VerificationToken.builder()
                .token(token)
                .user(user)
                .expiryDate(LocalDateTime.now().plusHours(24))
                .build();


        tokenRepository.save(verificationToken);

        String link = urlBase + "/api/auth/verify?token=" + token;

        emailService.sendVerificationEmail(email, link);
    }

    public String veriify(String token) {
        VerificationToken verificationToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Token Invalide"));

        if (verificationToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Token expiré");
        }

        UserApp user = verificationToken.getUser();
        user.setEnabled(true);
        userRepository.save(user);

        return "Compte activé avec succès";
    }
}
