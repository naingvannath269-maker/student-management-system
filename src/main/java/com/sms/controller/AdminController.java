package com.sms.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

public class AdminController {
    @FXML private Button logoutButton;
    @FXML private TabPane adminTabs;
    @FXML private AdminDashboardController dashboardPageController;
    @FXML private AdminStudentsController studentsPageController;
    @FXML private AdminTeachersController teachersPageController;
    @FXML private AdminCurriculumController curriculumPageController;
    @FXML private AdminPromotionsController promotionsPageController;

    @FXML private void initialize() {
        dashboardPageController.setQuickActions(
                () -> { select(1); studentsPageController.prepareNewStudent(); },
                () -> { select(2); teachersPageController.prepareAssignment(); },
                () -> select(4));
    }

    @FXML private void handleRefresh() {
        dashboardPageController.refresh();
        studentsPageController.refresh();
        teachersPageController.refresh();
        curriculumPageController.refresh();
        promotionsPageController.refresh();
    }

    private void select(int index) { adminTabs.getSelectionModel().select(index); }

    @FXML private void handleLogout() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/login.fxml"));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Student Management System");
            stage.centerOnScreen();
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
