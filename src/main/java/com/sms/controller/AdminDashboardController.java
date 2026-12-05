package com.sms.controller;

import com.sms.dao.AdminDAO;
import com.sms.util.IdFormat;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class AdminDashboardController {

    private static final String[] PROGRESS_ACCENTS = {
            "major-progress-blue", "major-progress-purple", "major-progress-amber", "major-progress-green"
    };

    private final AdminDAO adminDAO = new AdminDAO();

    @FXML private Label lblKpiStudents, lblKpiTeachers, lblKpiSubjects, lblKpiPromote;
    @FXML private VBox boxMajorStats;
    @FXML private TableView<Map<String, Object>> tblRecentEnrollments;
    @FXML private TableColumn<Map<String, Object>, String> colRecId, colRecName, colRecMajor, colRecYS;

    @FXML
    public void initialize() {
        colRecId.setCellValueFactory(d -> new SimpleStringProperty(IdFormat.student(String.valueOf(d.getValue().get("student_id")))));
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
        List<Map<String, Object>> majors = adminDAO.getStudentsPerMajor();
        int index = 0;
        for (Map<String, Object> m : majors) {
            String name = String.valueOf(m.get("major_name"));
            int count = (int) m.get("total");
            double ratio = totalStudents > 0 ? (double) count / totalStudents : 0;

            Label nameLabel = new Label(name);
            nameLabel.getStyleClass().add("major-name");

            String studentWord = count == 1 ? "student" : "students";
            Label countLabel = new Label(count + " " + studentWord + " · " + Math.round(ratio * 100) + "%");
            countLabel.getStyleClass().add("major-count");

            HBox header = new HBox(nameLabel, new Region(), countLabel);
            HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);

            ProgressBar bar = new ProgressBar(ratio);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add(PROGRESS_ACCENTS[index % PROGRESS_ACCENTS.length]);

            boxMajorStats.getChildren().add(new VBox(5, header, bar));
            index++;
        }
        if (majors.isEmpty()) {
            Label empty = new Label("No majors have been added yet.");
            empty.getStyleClass().add("muted-small");
            boxMajorStats.getChildren().add(empty);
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
