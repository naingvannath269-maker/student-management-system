package com.sms.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public class AdminController {

    @FXML private StackPane contentArea;
    @FXML private Button btnNavDashboard, btnNavStudents, btnNavTeachers, btnNavSubjects, btnNavPromotion;

    @FXML
    public void initialize() {
        showDashboard();
    }

    public void loadPage(String fxmlPath, Button activeBtn) {
        try {
            Parent view = FXMLLoader.load(getClass().getResource(fxmlPath));
            contentArea.getChildren().setAll(view);

            for (Button b : List.of(btnNavDashboard, btnNavStudents, btnNavTeachers, btnNavSubjects, btnNavPromotion)) {
                b.getStyleClass().remove("nav-btn-active");
            }
            if (activeBtn != null) {
                activeBtn.getStyleClass().add("nav-btn-active");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML public void showDashboard()  { loadPage("/view/admin-dashboard.fxml", btnNavDashboard); }
    @FXML public void showStudents()   { loadPage("/view/admin-students.fxml", btnNavStudents); }
    @FXML public void showTeachers()   { loadPage("/view/admin-teachers.fxml", btnNavTeachers); }
    @FXML public void showCurriculum() { loadPage("/view/admin-curriculum.fxml", btnNavSubjects); }
    @FXML public void showPromotions() { loadPage("/view/admin-promotions.fxml", btnNavPromotion); }

    @FXML
    private void handleLogout() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/login.fxml"));
            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
