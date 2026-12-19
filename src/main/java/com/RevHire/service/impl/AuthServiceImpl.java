package com.RevHire.service.impl;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.RevHire.entity.User;
import com.RevHire.repository.UserRepository;
import com.RevHire.service.AuthService;

@Service
/*@ non_null_by_default @*/
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Logger logger = LogManager.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    //@ private invariant userRepository != null;
    //@ private invariant passwordEncoder != null;

    public User registerUser(User user) {
        logger.info("Attempting to register user with email: {}", user.getEmail());

        if (userRepository.existsByEmail(user.getEmail())) {
            logger.warn("Registration failed - Email already registered: {}", user.getEmail());
            throw new RuntimeException("Email already registered");
        }

        String hashedPassword = passwordEncoder.encode(user.getPasswordHash());
        user.setPasswordHash(hashedPassword);

        User savedUser = userRepository.save(user);
        logger.info("User registered successfully with id: {}", savedUser.getUserId());

        return savedUser;
    }

    @Override
    public User login(String email, String password) {
        String safeEmail = email != null ? email.replaceAll("[\\r\\n\\t]", "_") : "null";
        logger.info("Login attempt for email: {}", safeEmail);

        Optional<User> optionalUser = userRepository.findByEmail(email);

        if (optionalUser.isEmpty()) {
            logger.warn("Login failed - User not found for email: {}", safeEmail);
            throw new RuntimeException("Invalid credentials");
        }

        User user = optionalUser.get();
        String storedPassword = user.getPasswordHash();

        if (storedPassword.startsWith("$2a") || storedPassword.startsWith("$2b")) {
            if (passwordEncoder.matches(password, storedPassword)) {
                logger.info("Login successful (hashed) for email: {}", safeEmail);
                return user;
            }
        }
        else if (storedPassword.equals(password)) {
            logger.warn("Plain text password detected for email: {}. Upgrading to hashed.", safeEmail);

            String newHashedPassword = passwordEncoder.encode(password);
            user.setPasswordHash(newHashedPassword);
            userRepository.save(user);

            logger.info("Password upgraded to BCrypt for email: {}", safeEmail);
            return user;
        }

        logger.error("Login failed - Invalid password for email: {}", safeEmail);
        throw new RuntimeException("Invalid credentials");
    }


    /*@ also
      @ public behavior
      @   requires email != null;
      @   requires securityAnswer != null;
      @   requires newPassword != null;
      @   assignable \everything;
      @   ensures \result != null;
      @   ensures \result.equals("Password updated successfully");
      @   signals_only RuntimeException;
      @*/
    @Override
    public String resetPassword(String email, String securityAnswer, String newPassword) {
        String safeEmail = email != null ? email.replaceAll("[\\r\\n\\t]", "_") : "null";
        logger.info("Password reset attempt for email: {}", safeEmail);

        User user = userRepository.findByEmail(email).orElseThrow(() -> {
            logger.error("Password reset failed - User not found: {}", safeEmail);
            return new RuntimeException("User not found");
        });

        if(user.getSecurityAnswerHash().equals(securityAnswer)) {
            user.setPasswordHash(passwordEncoder.encode(newPassword));
            //@ assert user.getPasswordHash() != null && !user.getPasswordHash().equals(newPassword);
            userRepository.save(user);
            logger.info("Password reset successful for user: {}", safeEmail);
            return "Password updated successfully";
        }

        logger.warn("Password reset failed - Security answer incorrect for email: {}", safeEmail);
        throw new RuntimeException("Security answer incorrect");
    }

    /*@ also
      @ public behavior
      @   requires userId != null;
      @   requires currentPassword != null;
      @   requires newPassword != null;
      @   assignable \everything;
      @   signals_only RuntimeException;
      @*/
    @Override
    public void updatePassword(Long userId, String currentPassword, String newPassword) {
        logger.info("Password update requested for userId: {}", userId);

        User user = userRepository.findById(userId).orElseThrow(() -> {
                    logger.error("Password update failed - User not found: {}", userId);
                    return new RuntimeException("User session expired or user not found");
                });

        String storedPassword = user.getPasswordHash();
        boolean currentPasswordMatches =
                storedPassword.startsWith("$2a") || storedPassword.startsWith("$2b") || storedPassword.startsWith("$2y")
                        ? passwordEncoder.matches(currentPassword, storedPassword)
                        : storedPassword.equals(currentPassword);
        if (!currentPasswordMatches) {
            logger.warn("Password update failed - Incorrect current password for userId: {}", userId);
            throw new RuntimeException("The current password you entered is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        //@ assert user.getPasswordHash() != null && !user.getPasswordHash().equals(newPassword);
        userRepository.save(user);
        logger.info("Password updated successfully for userId: {}", userId);
    }

    public void deleteUser(Long userId) {
        logger.info("Delete user request for userId: {}", userId);

        if (userRepository.existsById(userId)) {
            userRepository.deleteById(userId);
            logger.info("User deleted successfully for userId: {}", userId);
        } else {
            logger.error("Delete user failed - User not found for userId: {}", userId);
            throw new RuntimeException("User not found");
        }
    }
}