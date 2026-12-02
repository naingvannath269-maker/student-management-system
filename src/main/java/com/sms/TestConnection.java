
package com.sms;

import com.sms.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.SQLException;

public class TestConnection {

    public static void main(String[] args) {

        System.out.println("Testing Database Connection...");

        try (Connection conn = DatabaseConnection.getConnection()) {

            if (conn != null && !conn.isClosed()) {

                System.out.println("================================");
                System.out.println("Database Connected Successfully!");
                System.out.println("Database: " +
                        conn.getMetaData().getDatabaseProductName());
                System.out.println("Version: " +
                        conn.getMetaData().getDatabaseProductVersion());
                System.out.println("================================");

            }

        } catch (SQLException e) {

            System.out.println("Database Connection Failed!");
            System.out.println("Error: " + e.getMessage());

        }
    }
}
