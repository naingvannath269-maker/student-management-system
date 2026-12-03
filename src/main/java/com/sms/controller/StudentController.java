package com.sms.controller;

import com.sms.dao.ScoreDAO;
import com.sms.model.Score;
import com.sms.model.Student;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public class StudentController {

    @FXML
    private Label studentNameLabel;

    @FXML
    private Label studentIdLabel;

    @FXML
    private TableView<Score> scoreTable;

    @FXML
    private Button logoutButton;

    private final ScoreDAO scoreDAO = new ScoreDAO();
    private Student currentStudent;

    @FXML
    public void initialize() {
        // Table columns or initial UI setup if needed
    }

    public void setStudent(Student student) {
        this.currentStudent = student;
        if (student == null) {
            return;
        }

        if (studentNameLabel != null) {
            // Adjust getter if your Student/Person model uses getFullName() or getName()
            studentNameLabel.setText(student.getFullName());
        }

        if (studentIdLabel != null) {
            // Adjust getter if your model uses getStudentId() or getId()
            studentIdLabel.setText(String.valueOf(student.getStudentId()));
        }

        loadScores();
    }

    private void loadScores() {
        if (currentStudent == null || scoreTable == null) {
            return;
        }
        try {
            List<Score> scores = scoreDAO.getScoresByStudentId(currentStudent.getStudentId());
            ObservableList<Score> items = FXCollections.observableArrayList(scores);
            scoreTable.setItems(items);
        } catch (Exception e) {
            showError("Failed to load scores", e.getMessage());
        }
    }

    @FXML
    private void handleLogout() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/login.fxml"));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            showError("Navigation Error", "Could not return to login screen: " + e.getMessage());
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
