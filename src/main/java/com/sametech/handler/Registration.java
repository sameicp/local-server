package com.sametech.handler;

import com.sametech.models.SessionState;
import com.sametech.models.User;
import com.sametech.models.UserSession;
import com.sametech.interfaces.ResponseSender;
import com.sametech.repo.interfaces.UserRepository;
import com.sametech.utils.PasswordUtil;

import java.sql.SQLException;
import java.time.LocalDate;

public class Registration {
    private final UserRepository userRepository;

    public Registration(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void handle(UserSession session, String input, ResponseSender responder) {
       switch (session.state) {
           case AWAITING_REG_FULL_NAME -> {
               session.tempName = input;
               session.state = SessionState.AWAITING_REG_PHONE;
               responder.send("Please enter your phone number: ");
           }
           case AWAITING_REG_PHONE -> {
               session.tempPhone = input;
               session.state = SessionState.AWAITING_REG_DOB;
               responder.send("Please enter your date of birth (YYYY-MM-DD): ");
           }
           case AWAITING_REG_DOB -> {
               try {
                   session.tempDob = LocalDate.parse(input);
                   session.state = SessionState.AWAITING_REG_GENDER;
                   responder.send("Please enter your gender: ");
               } catch (Exception e) {
                   responder.send("Invalid date format. Use (YYYY-MM-DD): ");
               }
           }
           case AWAITING_REG_GENDER -> {
               session.tempGender = input;
               session.state = SessionState.AWAITING_REG_OCCUPATION;
               responder.send("Please enter your occupation: ");
           }
           case AWAITING_REG_OCCUPATION -> {
               session.tempOccupation = input;
               session.state = SessionState.AWAITING_REG_EMAIL;
               responder.send("Please enter your email address: ");
           }
           case AWAITING_REG_EMAIL -> {
               session.tempEmail = input;
               session.state = SessionState.AWAITING_REG_ADDRESS;
               responder.send("Please enter your Address: ");
           }
           case AWAITING_REG_ADDRESS -> {
               session.tempAddress = input;
               session.state = SessionState.AWAITING_REG_PASSWORD;
               responder.send("Please enter your password: ");
           }
           case AWAITING_REG_PASSWORD -> {
               session.tempPassword = input;
               session.state = SessionState.AWAITING_REG_PASSWORD_CONFIRM;
               responder.send("Confirm your password: ");
           }
           case AWAITING_REG_PASSWORD_CONFIRM -> {
               session.tempPasswordConfirm = input;
               if (!session.tempPassword.equals(session.tempPasswordConfirm)) {
                   session.state = SessionState.AWAITING_REG_PASSWORD;
                   responder.send("Passwords do not match. Please try again: ");
                   return;
               }

               try {
                   String passwordHash = PasswordUtil.hash(session.tempPassword);
                   User user = new User(
                           session.tempName,
                           session.tempPhone,
                           session.tempDob,
                           session.tempOccupation,
                           session.tempGender,
                           session.tempAddress,
                           session.tempEmail,
                           passwordHash
                   );
                   userRepository.save(user);
                   clearRegistrationData(session);
                   session.state = SessionState.AWAITING_MENU_CHOICE;
                   responder.send(
                           "Registration successful!\n" +
                                   "Please log in to access your account.\n" +
                                   "1. Register\n2. Login\nSelect an option: "
                   );
               } catch (SQLException e) {
                   responder.send("Registration failed. Please try again later.\n");
               }
           }
           default -> {
               responder.send("Invalid state for registration.");
           }
       }

    }

    private void clearRegistrationData(UserSession session) {
        session.tempName = null;
        session.tempPhone = null;
        session.tempDob = null;
        session.tempOccupation = null;
        session.tempGender = null;
        session.tempAddress = null;
        session.tempEmail = null;
        session.tempPassword = null;
        session.tempPasswordConfirm = null;
    }
}
