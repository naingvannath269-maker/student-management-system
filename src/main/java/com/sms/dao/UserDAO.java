package com.sms.dao;

import com.sms.config.DatabaseConnection;
import com.sms.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO {
    public User login(String username, String password)
            throws SQLException {

        String sql = """
            SELECT user_id, username, password_hash, role
            FROM users
            WHERE username = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {

                    String storedPassword = rs.getString("password_hash");

                    boolean passwordMatches = storedPassword != null &&
                            (storedPassword.startsWith("$2")
                                    ? BCrypt.checkpw(password, storedPassword)
                                    : storedPassword.equals(password));

                    if (passwordMatches) {

                        return new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("role")
                        );
                    }
                }
            }
        }

        return null;
    }
}
