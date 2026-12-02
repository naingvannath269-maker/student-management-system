
package com.sms.controller;

import com.sms.dao.UserDAO;
import com.sms.model.User;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private Label lblMessage;

    private final UserDAO userDAO = new UserDAO();

    @FXML
    private void handleLogin() {

        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        // Validate input
        if (username.isEmpty() || password.isEmpty()) {
            lblMessage.setText("Please enter username and password!");
            return;
        }

        try {

            // Authenticate user
            User user = userDAO.login(username, password);

            if (user == null) {

                lblMessage.setText("Invalid username or password!");
                txtPassword.clear();
                return;
            }

            // Redirect according to database role
            switch (user.getRole().toLowerCase()) {

                case "admin":
                    openDashboard("/view/admin.fxml", "Admin Dashboard");
                    break;

                case "teacher":
                    openDashboard("/view/teacher.fxml", "Teacher Dashboard");
                    break;

                case "student":
                    openDashboard("/view/student.fxml", "Student Dashboard");
                    break;

                default:
                    lblMessage.setText("Invalid user role!");
            }

        } catch (SQLException e) {

            lblMessage.setText("Database connection error!");
            e.printStackTrace();

        } catch (IOException e) {

            lblMessage.setText("Unable to open dashboard!");
            e.printStackTrace();
        }
    }

    private void openDashboard(String fxmlPath, String title)
            throws IOException {

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource(fxmlPath)
        );

        Parent root = loader.load();

        Stage stage = (Stage) txtUsername.getScene().getWindow();

        stage.setScene(new Scene(root));
        stage.setTitle(title);
        stage.centerOnScreen();
        stage.show();
    }

    @FXML
    private void handleClear() {

        txtUsername.clear();
        txtPassword.clear();
        lblMessage.setText("");
    }
}
