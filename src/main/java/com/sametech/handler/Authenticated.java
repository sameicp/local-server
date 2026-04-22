package com.sametech.handler;

import com.sametech.interfaces.ResponseSender;
import com.sametech.models.*;
import com.sametech.repo.interfaces.UserRepository;
import com.sametech.service.QuoteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public class Authenticated {
    private static final Logger log = LoggerFactory.getLogger(Authenticated.class);
    public final UserRepository userRepository;
    public final QuoteService quoteService;

    public Authenticated(UserRepository userRepository, QuoteService quoteService) {
        this.userRepository = userRepository;
        this.quoteService = quoteService;
    }

    public void handle(UserSession session, String input, ResponseSender responder) {
        switch (input.trim()) {
            case "1" -> {
                try {
                    Optional<UserResponse> byEmail = userRepository.findByEmail(session.tempEmail);
                    if (byEmail.isEmpty()) {
                        responder.send("User not found. Please try again with a valid email: ");
                        return;
                    }

                    UserResponse user = byEmail.get();
                    responder.send(
                            """
                            
                            Profile Section:
                            Name:       %s
                            Email:      %s
                            Phone:      %s
                            Address:    %s
                            Occupation: %s
                            
                            2. Get motivation
                            3. Logout
                            Enter->""".formatted(
                                    user.fullName(),
                                    user.email(),
                                    user.phone(),
                                    user.address(),
                                    user.occupation())
                    );

                } catch (SQLException e) {
                    responder.send(
                            """
                                    
                                    Unable to fetch user profile. Please try again later.
                                    2. Get motivational quote
                                    3. Logout
                                    Enter->"""
                    );
                }
            }
            case "2" -> {
                try {
                    Optional<UserResponse> userOpt = userRepository.findByEmail(session.tempEmail);
                    if (userOpt.isEmpty()) {
                        responder.send("Failed to generate Quote now. Please try again later.\n");
                        return;
                    }
                    UserResponse user = userOpt.get();
                    QuoteContext context = new QuoteContext(
                            user.fullName(),
                            user.occupation(),
                            user.gender(),
                            LocalDateTime.now()
                    );
                    String quote = quoteService.generateQuote(context);
                    responder.send("""
                            
                            Hustle and Motivate
                            __________
                            %s
                            __________
                            """.formatted(quote));
                } catch (Exception e) {
                    log.error("Error generating quote: {}", e.getMessage());
                    responder.send("Failed to generate Quote now. Please try again later.\n");
                }
                responder.send(
                    """
                            
                            1. View profile
                            3. Logout
                            Enter->"""
                    );
            }
            case "3" -> {
                session.state = SessionState.AWAITING_MENU_CHOICE;
                session.tempEmail = "";
                responder.send(
                        """
                                __________                       __________             ._.
                                \\______   \\___.__. ____          \\______   \\___.__. ____| |
                                 |    |  _<   |  |/ __ \\   ______ |    |  _<   |  |/ __ \\ |
                                 |    |   \\\\___  \\  ___/  /_____/ |    |   \\\\___  \\  ___/\\|
                                 |______  // ____|\\___  >         |______  // ____|\\___  >_
                                        \\/ \\/         \\/                 \\/ \\/         \\/\\/
                                
                                You have been logged out.
                                1. Register
                                2. Login
                                Enter->"""
                );
            }
            default -> responder.send(
                    """
                            
                            Authenticated Menu:
                            1. View profile
                            2. Get motivational quote
                            3. Logout
                            Enter->"""
            );
        }
    }
}
