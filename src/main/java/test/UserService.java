package test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserService {
    private static final Logger logger = Logger.getLogger(UserService.class.getName());
    private Connection db;

    public ResultSet getUserData(String id) throws SQLException {
        validateUserId(id);

        String sql = "SELECT * FROM users WHERE id = ?";

        try {
            PreparedStatement pstmt = db.prepareStatement(sql);
            pstmt.setString(1, id);
            logger.log(Level.INFO, "Executing query for user ID: {0}", sanitizeForLog(id));
            return pstmt.executeQuery();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Database error while fetching user data", e);
            throw e;
        }
    }

    private void validateUserId(String id) throws IllegalArgumentException {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("User ID cannot be null or empty");
        }

        if (!id.matches("^[a-zA-Z0-9_-]+$")) {
            throw new IllegalArgumentException("User ID contains invalid characters");
        }

        if (id.length() > 50) {
            throw new IllegalArgumentException("User ID exceeds maximum length of 50 characters");
        }
    }

    private String sanitizeForLog(String input) {
        if (input == null) {
            return "null";
        }
        return input.replaceAll("[\\r\\n]", "");
    }
}