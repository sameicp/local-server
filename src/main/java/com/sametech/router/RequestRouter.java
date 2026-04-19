package com.sametech.router;

import com.sametech.handler.Login;
import com.sametech.handler.Registration;
import com.sametech.interfaces.ResponseSender;
import com.sametech.models.SessionState;
import com.sametech.models.UserSession;

public class RequestRouter {
    private final Registration registrationHandler;;
    private final Login loginHandler;

    public RequestRouter(Registration registrationHandler, Login loginHandler) {
        this.registrationHandler = registrationHandler;
        this.loginHandler = loginHandler;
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
            case AUTHENTICATED -> responder.send("You are already logged in.");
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
            default -> responder.send("Invalid choice. 1 for Registration, 2 for Login: ");
        }
    }
}
