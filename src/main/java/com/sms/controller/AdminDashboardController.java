package com.sms.controller;

import com.sms.dao.AdminDAO;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.util.Map;

public class AdminDashboardController {

    private final AdminDAO adminDAO = new AdminDAO();

    @FXML private Label lblKpiStudents, lblKpiTeachers, lblKpiSubjects, lblKpiPromote;
    @FXML private VBox boxMajorStats;
    @FXML private TableView<Map<String, Object>> tblRecentEnrollments;
    @FXML private TableColumn<Map<String, Object>, String> colRecId, colRecName, colRecMajor, colRecYS;

    @FXML
    public void initialize() {
        colRecId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("student_id"))));
        colRecName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("full_name"))));
        colRecMajor.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("major_name"))));
        colRecYS.setCellValueFactory(d -> new SimpleStringProperty("Y" + d.getValue().get("current_year") + " S" + d.getValue().get("current_semester")));

        handleRefresh();
    }

    @FXML
    private void handleRefresh() {
        int totalStudents = adminDAO.getStudentCount();
        lblKpiStudents.setText(String.valueOf(totalStudents));
        lblKpiTeachers.setText(String.valueOf(adminDAO.getTeacherCount()));
        lblKpiSubjects.setText(String.valueOf(adminDAO.getSubjectCount()));
        lblKpiPromote.setText(String.valueOf(adminDAO.getEligibleCount()));

        // Populate Students per Major progress bars
        boxMajorStats.getChildren().clear();
        for (Map<String, Object> m : adminDAO.getStudentsPerMajor()) {
            String name = String.valueOf(m.get("major_name"));
            int count = (int) m.get("total");
            double ratio = totalStudents > 0 ? (double) count / totalStudents : 0;

            HBox header = new HBox(new Label(name), new Region(), new Label(count + " students"));
            HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
            ProgressBar bar = new ProgressBar(ratio);
            bar.setMaxWidth(Double.MAX_VALUE);

            boxMajorStats.getChildren().add(new VBox(4, header, bar));
        }

        // Load latest 8 students into Recent Enrollments
        ObservableList<Map<String, Object>> all = adminDAO.getAllStudents();
        int start = Math.max(0, all.size() - 8);
        tblRecentEnrollments.setItems(FXCollections.observableArrayList(all.subList(start, all.size())));
    }

    private void navigateTo(String fxmlPath) {
        try {
            StackPane contentArea = (StackPane) lblKpiStudents.getScene().lookup("#contentArea");
            if (contentArea != null) {
                Parent view = FXMLLoader.load(getClass().getResource(fxmlPath));
                contentArea.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML private void goToStudents()   { navigateTo("/view/admin-students.fxml"); }
    @FXML private void goToTeachers()   { navigateTo("/view/admin-teachers.fxml"); }
    @FXML private void goToPromotions() { navigateTo("/view/admin-promotions.fxml"); }
}
