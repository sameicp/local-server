package com.sametech.handler;

import com.sametech.models.SessionState;
import com.sametech.models.UserSession;
import com.sametech.interfaces.ResponseSender;
import com.sametech.models.UserResponse;
import com.sametech.repo.interfaces.UserRepository;
import com.sametech.utils.PasswordUtil;

import java.util.Optional;

public class Login {
    private final UserRepository userRepository;

    public Login(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void handle(UserSession session, String input, ResponseSender responder) {
        switch (session.state) {
            case AWAITING_LOGIN_EMAIL -> {
                session.tempEmail = input;
                session.state = SessionState.AWAITING_LOGIN_PASSWORD;
                session.attempts++;
                responder.send("Please enter your password: ");
            }
            case AWAITING_LOGIN_PASSWORD -> {
                try {
                    Optional<UserResponse> maybeUser = userRepository.findByEmail(session.tempEmail);
                     if (maybeUser.isEmpty() || session.attempts > 3) {
                         session.state = SessionState.AWAITING_MENU_CHOICE;
                         responder.send("""
                                 
                                 Account not found.
                                 1. Register
                                 2. Login
                                 Enter-> """);
                         return;
                     }

                    UserResponse userResponse = maybeUser.get();
                    String hashedInput = PasswordUtil.hash(input);
                    if (!userResponse.passwordHash().equals(hashedInput)) {
                        responder.send("Incorrect password. Please try again: ");
                        session.attempts++;
                        return;
                    }

                    session.state = SessionState.AUTHENTICATED;
                    session.tempEmail = userResponse.email();
                    responder.send(
                            """
                                      _________                   ___________           .__    \s
                                     /   _____/____    _____   ___\\__    ___/___   ____ |  |__ \s
                                     \\_____  \\\\__  \\  /     \\_/ __ \\|    |_/ __ \\_/ ___\\|  |  \\\s
                                     /        \\/ __ \\|  Y Y  \\  ___/|    |\\  ___/\\  \\___|   Y  \\
                                    /_______  (____  /__|_|  /\\___  >____| \\___  >\\___  >___|  /
                                            \\/     \\/      \\/     \\/           \\/     \\/     \\/\s
                                            
                                    Welcome %s, Cheers
                                    
                                    1. View profile
                                    2. Get Motivation
                                    3. Logout
                                    Enter->""".formatted(userResponse.fullName())
                    );

                } catch (Exception e) {
                    responder.send("An error occurred during login.\n");
                }
            }
            default -> responder.send("Invalid state for login.\n");
        }
    }
}
