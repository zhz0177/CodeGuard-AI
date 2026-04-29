package test;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private Connection mockConnection;

    @Mock
    private PreparedStatement mockPreparedStatement;

    @Mock
    private ResultSet mockResultSet;

    private UserService userService;

    @BeforeEach
    void setUp() throws Exception {
        userService = new UserService();
        java.lang.reflect.Field dbField = UserService.class.getDeclaredField("db");
        dbField.setAccessible(true);
        dbField.set(userService, mockConnection);
    }

    @Test
    void testGetUserData_ValidInput_Success() throws SQLException {
        String validUserId = "user123";
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeQuery()).thenReturn(mockResultSet);

        ResultSet result = userService.getUserData(validUserId);

        assertNotNull(result);
        verify(mockConnection).prepareStatement("SELECT * FROM users WHERE id = ?");
        verify(mockPreparedStatement).setString(1, validUserId);
        verify(mockPreparedStatement).executeQuery();
    }

    @Test
    void testGetUserData_AlphanumericWithDashUnderscore_Success() throws SQLException {
        String validUserId = "user_123-test";
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeQuery()).thenReturn(mockResultSet);

        ResultSet result = userService.getUserData(validUserId);

        assertNotNull(result);
        verify(mockPreparedStatement).setString(1, validUserId);
    }

    @Test
    void testGetUserData_SQLInjectionAttempt_ThrowsException() {
        String sqlInjectionPayload = "1' OR '1'='1";

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData(sqlInjectionPayload)
        );

        assertEquals("User ID contains invalid characters", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_SQLInjectionWithUnion_ThrowsException() {
        String sqlInjectionPayload = "1' UNION SELECT * FROM passwords--";

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData(sqlInjectionPayload)
        );

        assertEquals("User ID contains invalid characters", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_SQLInjectionWithDrop_ThrowsException() {
        String sqlInjectionPayload = "1'; DROP TABLE users--";

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData(sqlInjectionPayload)
        );

        assertEquals("User ID contains invalid characters", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_NullInput_ThrowsException() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData(null)
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_EmptyString_ThrowsException() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData("")
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_WhitespaceOnly_ThrowsException() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData("   ")
        );

        assertEquals("User ID cannot be null or empty", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_SpecialCharacters_ThrowsException() {
        String[] invalidInputs = {
            "user@123",
            "user#123",
            "user$123",
            "user%123",
            "user&123",
            "user*123",
            "user(123)",
            "user;123"
        };

        for (String invalidInput : invalidInputs) {
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.getUserData(invalidInput),
                "Should reject input: " + invalidInput
            );

            assertEquals("User ID contains invalid characters", exception.getMessage());
        }

        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_ExceedsMaxLength_ThrowsException() {
        String tooLongUserId = "a".repeat(51);

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> userService.getUserData(tooLongUserId)
        );

        assertEquals("User ID exceeds maximum length of 50 characters", exception.getMessage());
        verifyNoInteractions(mockConnection);
    }

    @Test
    void testGetUserData_MaxLengthBoundary_Success() throws SQLException {
        String maxLengthUserId = "a".repeat(50);
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeQuery()).thenReturn(mockResultSet);

        ResultSet result = userService.getUserData(maxLengthUserId);

        assertNotNull(result);
        verify(mockPreparedStatement).setString(1, maxLengthUserId);
    }

    @Test
    void testGetUserData_DatabaseError_PropagatesException() throws SQLException {
        String validUserId = "user123";
        SQLException sqlException = new SQLException("Database connection failed");
        when(mockConnection.prepareStatement(anyString())).thenThrow(sqlException);

        SQLException exception = assertThrows(
            SQLException.class,
            () -> userService.getUserData(validUserId)
        );

        assertEquals("Database connection failed", exception.getMessage());
    }

    @Test
    void testGetUserData_PreparedStatementUsed_NotStatement() throws SQLException {
        String validUserId = "user123";
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeQuery()).thenReturn(mockResultSet);

        userService.getUserData(validUserId);

        verify(mockConnection).prepareStatement("SELECT * FROM users WHERE id = ?");
        verify(mockConnection, never()).createStatement();
    }

    @Test
    void testGetUserData_ParameterizedQuery_PreventsConcatenation() throws SQLException {
        String userId = "test123";
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeQuery()).thenReturn(mockResultSet);

        userService.getUserData(userId);

        verify(mockPreparedStatement).setString(1, userId);
        verify(mockConnection).prepareStatement(argThat(sql ->
            sql.contains("?") && !sql.contains("'" + userId + "'")
        ));
    }
}
