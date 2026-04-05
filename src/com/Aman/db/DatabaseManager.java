package com.Aman.db;

import java.sql.*;

public class DatabaseManager {
    private static final String URL = "jdbc:sqlite:game.db";

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC Driver not found. Please add it to your classpath.");
            e.printStackTrace();
        }
    }

    public static void initDB() {
        try (Connection conn = DriverManager.getConnection(URL);
                Statement stmt = conn.createStatement()) {

            // Create users table
            String sqlUsers = "CREATE TABLE IF NOT EXISTS users (" +
                    "username TEXT PRIMARY KEY, " +
                    "password TEXT)";
            stmt.execute(sqlUsers);

            // Create scores table
            String sqlScores = "CREATE TABLE IF NOT EXISTS scores (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT, " +
                    "score INTEGER)";
            stmt.execute(sqlScores);

        } catch (SQLException e) {
            System.err.println("Error initializing database.");
            e.printStackTrace();
        }
    }

    /**
     * Checks login credentials.
     * If user does not exist, registers them and returns true.
     * If user exists, checks password.
     */
    public static String loginOrRegister(String username, String password) {
        String sqlCheck = "SELECT password FROM users WHERE username = ?";
        String sqlInsert = "INSERT INTO users(username, password) VALUES(?, ?)";

        try (Connection conn = DriverManager.getConnection(URL);
                PreparedStatement pstmtCheck = conn.prepareStatement(sqlCheck)) {

            pstmtCheck.setString(1, username);
            ResultSet rs = pstmtCheck.executeQuery();

            if (rs.next()) {
                // User exists, check password
                String storedPass = rs.getString("password");
                if (storedPass.equals(password)) {
                    return "Login Successful!";
                } else {
                    return "Wrong Password!";
                }
            } else {
                // User does not exist, register
                try (PreparedStatement pstmtInsert = conn.prepareStatement(sqlInsert)) {
                    pstmtInsert.setString(1, username);
                    pstmtInsert.setString(2, password);
                    pstmtInsert.executeUpdate();
                    return "New User Registered!";
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return "DB Error: " + e.getMessage();
        }
    }

    public static int getGlobalHighScore() {
        String sql = "SELECT MAX(score) FROM scores";
        try (Connection conn = DriverManager.getConnection(URL);
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public static void saveScore(String username, int score) {
        String sql = "INSERT INTO scores(username, score) VALUES(?, ?)";
        try (Connection conn = DriverManager.getConnection(URL);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setInt(2, score);
            pstmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static int getPlayerHighScore(String username) {
        String sql = "SELECT MAX(score) FROM scores WHERE username = ?";
        try (Connection conn = DriverManager.getConnection(URL);
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
