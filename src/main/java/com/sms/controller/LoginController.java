package com.sms.controller;

import com.sms.config.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.Connection;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private Label lblMessage;

    @FXML
    private void handleLogin() {

        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        // Validate input
        if (username.isEmpty() || password.isEmpty()) {
            lblMessage.setText("Please enter username and password!");
            return;
        }

        // Test database connection
        try (Connection conn = DatabaseConnection.getConnection()) {

            if (conn != null && !conn.isClosed()) {
                lblMessage.setStyle("-fx-text-fill: green;");
                lblMessage.setText("Database connected successfully!");

                System.out.println("Login form submitted.");
            }

        } catch (SQLException e) {

            lblMessage.setStyle("-fx-text-fill: red;");
            lblMessage.setText("Database connection failed!");

            e.printStackTrace();
        }
    }

    @FXML
    private void handleClear() {

        txtUsername.clear();
        txtPassword.clear();
        lblMessage.setText("");

    }
}
