
package com.sms.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final Dotenv dotenv = Dotenv.load();

    private static final String URL =
            dotenv.get("DB_URL");

    private static final String USER =
            dotenv.get("DB_USERNAME");

    private static final String PASSWORD =
            dotenv.get("DB_PASSWORD");

    // Database Connection
    public static Connection getConnection() {

        Connection conn = null;

        try {
            conn = DriverManager.getConnection(
                    URL,
                    USER,
                    PASSWORD
            );

            System.out.println("Database connected successfully!");

        } catch (SQLException e) {

            System.out.println("Database connection failed!");
            System.out.println("Error: " + e.getMessage());

        }

        return conn;
    }
}
