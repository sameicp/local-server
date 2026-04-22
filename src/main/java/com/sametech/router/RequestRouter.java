package com.sametech.router;

import com.sametech.handler.Authenticated;
import com.sametech.handler.Login;
import com.sametech.handler.Registration;
import com.sametech.interfaces.ResponseSender;
import com.sametech.models.SessionState;
import com.sametech.models.UserSession;

public class RequestRouter {
    private final Registration registrationHandler;;
    private final Login loginHandler;
    private final Authenticated authenticatedHandler;

    public RequestRouter(Registration registrationHandler, Login loginHandler, Authenticated authenticatedHandler) {
        this.registrationHandler = registrationHandler;
        this.loginHandler = loginHandler;
        this.authenticatedHandler = authenticatedHandler;
    }

    public void route(UserSession session, String input, ResponseSender responder) {
        switch (session.state) {
            case AWAITING_MENU_CHOICE -> handleMenuChoice(session, input, responder);
            case AWAITING_REG_FULL_NAME,
                 AWAITING_REG_EMAIL,
                 AWAITING_REG_ADDRESS,
                 AWAITING_REG_PASSWORD,
                 AWAITING_REG_PASSWORD_CONFIRM,
                 AWAITING_REG_PHONE,
                 AWAITING_REG_DOB,
                 AWAITING_REG_GENDER,
                 AWAITING_REG_OCCUPATION -> registrationHandler.handle(session, input, responder);
            case AWAITING_LOGIN_EMAIL,
                 AWAITING_LOGIN_PASSWORD -> loginHandler.handle(session, input, responder);
            case AUTHENTICATED -> authenticatedHandler.handle(session, input, responder);
            default -> responder.send("Invalid Session State.");
        }
    }

    private void handleMenuChoice(UserSession session, String input, ResponseSender responder) {
        switch (input.trim()) {
            case "1" -> {
                session.state = SessionState.AWAITING_REG_FULL_NAME;
                responder.send("Enter your full name: ");
            }
            case "2" -> {
                session.state = SessionState.AWAITING_LOGIN_EMAIL;
                responder.send("Enter your email: ");
            }
            default -> responder.send(
                    """
                            Invalid choice.
                            1. Register
                            2. Login
                            Enter->"""
            );
        }
    }
}
