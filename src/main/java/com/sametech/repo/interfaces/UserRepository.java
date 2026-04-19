package com.sametech.repo.interfaces;

import com.sametech.models.User;
import com.sametech.models.UserResponse;

import java.sql.SQLException;
import java.util.Optional;

public interface UserRepository {
    void save(User user) throws SQLException;
    Optional<UserResponse> findByEmail(String id) throws SQLException;
}
