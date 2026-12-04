package com.sms.controller;

import com.sms.dao.StudentDAO;
import com.sms.dao.UserDAO;
import com.sms.model.Student;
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
    private final StudentDAO studentDAO = new StudentDAO();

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
                	openTeacherDashboard(user);
                    break;

                case "student":
                    openStudentDashboard(user);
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

    /** Admin / teacher screens (no data needs to be passed in yet). */
    private void openDashboard(String fxmlPath, String title)
            throws IOException {

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource(fxmlPath)
        );

        Parent root = loader.load();
        showScene(root, title);
    }

    /** Student screen: load the student's profile and hand it to StudentController. */
    private void openStudentDashboard(User user) throws IOException {

        Student student = studentDAO.findByUserId(user.getUserId());

        if (student == null) {
            lblMessage.setText("No student profile is linked to this account!");
            return;
        }

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/view/student.fxml")
        );

        Parent root = loader.load();

        StudentController controller = loader.getController();
        controller.setStudent(student);   // fills name, ID and the score table

        showScene(root, "Student Dashboard");
    }
    
    //teacher dashboard
    private void openTeacherDashboard(User user) {
    	 try {
    	        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/teacher.fxml"));
    	        Parent root = loader.load();

    	        TeacherController tc = loader.getController();
    	        tc.initTeacher(user.getUserId());

    	        Stage stage = (Stage) txtUsername.getScene().getWindow();
    	        stage.setScene(new Scene(root, 1120, 680));
    	        stage.setTitle("Teacher Dashboard");
    	        stage.centerOnScreen();
    	    } catch (Exception e) {
    	        lblMessage.setText("Failed to load Teacher Dashboard: " + e.getMessage());
    	        e.printStackTrace();
    	    }
    }

    private void showScene(Parent root, String title) {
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