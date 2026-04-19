package com.sametech.repo;

import com.sametech.models.User;
import com.sametech.models.UserResponse;
import com.sametech.repo.interfaces.UserRepository;

import java.sql.Date;
import java.sql.SQLException;
import java.util.Optional;

public class PostgresUserRepository implements UserRepository {
    @Override
    public void save(User user) throws SQLException {
        String sql = """
                INSERT INTO users
                (full_name, phone, date_of_birth, occupation, gender, address, email, password_hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""";

        try (var conn = PostgresManager.getConnection();
                var statement = conn.prepareStatement(sql)) {
             statement.setString(1, user.fullName());
             statement.setString(2, user.phone());
             statement.setDate(3, Date.valueOf(user.dateOfBirth()));
             statement.setString(4, user.occupation());
             statement.setString(5, user.gender());
             statement.setString(6, user.address());
             statement.setString(7, user.email());
             statement.setString(8, user.passwordHash());
             statement.executeUpdate();
         }
    }

    public Optional<UserResponse> findByEmail(String email) throws SQLException {
        String sql = """
                SELECT full_name, phone, occupation, gender, address, email, password_hash
                FROM users
                WHERE email = ?""";

        try (var conn = PostgresManager.getConnection();
                var statement = conn.prepareStatement(sql)) {
            statement.setString(1, email);

            try (var resultSet = statement.executeQuery()) {
                if (!resultSet.next()) return Optional.empty();
                return Optional.of(new UserResponse(
                    resultSet.getString("full_name"),
                    resultSet.getString("phone"),
                    resultSet.getString("occupation"),
                    resultSet.getString("gender"),
                    resultSet.getString("address"),
                    resultSet.getString("email"),
                    resultSet.getString("password_hash")
                ));
            }
        }
    }
}
