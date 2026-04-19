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
                responder.send("Please enter your password: ");
            }
            case AWAITING_LOGIN_PASSWORD -> {
                try {
                    Optional<UserResponse> maybeUser = userRepository.findByEmail(session.tempEmail);
                     if (maybeUser.isEmpty()) {
                         session.state = SessionState.AWAITING_LOGIN_EMAIL;
                         responder.send("User not found. Please try again with a valid email: ");
                         return;
                     }

                    UserResponse userResponse = maybeUser.get();
                    String hashedInput = PasswordUtil.hash(input);

                    if (!userResponse.passwordHash().equals(hashedInput)) {
                        responder.send("Incorrect password. Please try again: ");
                        return;
                    }

                    session.state = SessionState.AUTHENTICATED;
                    responder.send("\n\nLogin successful! Welcome, " + userResponse.fullName() + ".\n\n");

                } catch (Exception e) {
                    responder.send("An error occurred during login.\n");
                }
            }
            default -> responder.send("Invalid state for login.\n");
        }
    }
}
