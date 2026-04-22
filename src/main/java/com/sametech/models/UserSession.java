package com.sametech.models;

import java.nio.ByteBuffer;
import java.time.LocalDate;

public class UserSession {
    public SessionState state = SessionState.IDLE;
    public String tempName;
    public String tempPhone;
    public LocalDate tempDob;
    public String tempOccupation;
    public String tempGender;
    public String tempAddress;
    public String tempEmail;
    public String tempPassword;
    public String tempPasswordConfirm;

    public int attempts = 0;

    public ByteBuffer pendingWrite;
    public final ByteBuffer readBuffer = ByteBuffer.allocate(512);
}