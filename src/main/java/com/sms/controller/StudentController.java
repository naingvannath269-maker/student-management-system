package com.sms.controller;

import com.sms.dao.ScoreDAO;
import com.sms.util.IdFormat;
import com.sms.model.Score;
import com.sms.model.Student;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import com.sms.util.GradeScale;
import com.sms.util.TranscriptPdfExporter;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class StudentController {

    // ---- sidebar ----
    @FXML private Label studentNameLabel;
    @FXML private Label sidebarIdLabel;
    @FXML private Button gradesButton;
    @FXML private Button profileButton;
    @FXML private Button logoutButton;

    // ---- info bar + term selector ----
    @FXML private Label studentIdLabel;
    @FXML private Label majorLabel;
    @FXML private Label currentTermLabel;
    @FXML private ComboBox<Integer> yearCombo;
    @FXML private ComboBox<Integer> semesterCombo;

    // ---- summary cards ----
    @FXML private Label avgLabel;
    @FXML private Label gpaLabel;
    @FXML private Label statusLabel;

    // ---- table ----
    @FXML private TableView<Score> scoreTable;
    @FXML private TableColumn<Score, String> subjectColumn;
    @FXML private TableColumn<Score, Integer> creditsColumn;
    @FXML private TableColumn<Score, Double> attColumn;
    @FXML private TableColumn<Score, Double> quizColumn;
    @FXML private TableColumn<Score, Double> asgnColumn;
    @FXML private TableColumn<Score, Double> semesterScoreColumn;
    @FXML private TableColumn<Score, Double> finalColumn;
    @FXML private TableColumn<Score, Double> totalColumn;
    @FXML private TableColumn<Score, String> gradeColumn;

    // ---- footer ----
    @FXML private Label totalCreditsLabel;
    @FXML private Label footerStatusLabel;

    private final ScoreDAO scoreDAO = new ScoreDAO();
    private Student currentStudent;
    private boolean updatingTerm = false;   // stops combo listeners firing while we set values

    @FXML
    public void initialize() {
        // table columns -> getters in Score.java
        subjectColumn.setCellValueFactory(new PropertyValueFactory<>("subjectName"));
        creditsColumn.setCellValueFactory(new PropertyValueFactory<>("credits"));
        attColumn.setCellValueFactory(new PropertyValueFactory<>("attendance"));
        quizColumn.setCellValueFactory(new PropertyValueFactory<>("quiz"));
        asgnColumn.setCellValueFactory(new PropertyValueFactory<>("assignment"));
        semesterScoreColumn.setCellValueFactory(new PropertyValueFactory<>("semesterScore"));
        finalColumn.setCellValueFactory(new PropertyValueFactory<>("finalExam"));
        totalColumn.setCellValueFactory(new PropertyValueFactory<>("totalScore"));
        gradeColumn.setCellValueFactory(new PropertyValueFactory<>("letterGrade"));

        for (TableColumn<Score, Double> col : List.of(attColumn, quizColumn, asgnColumn, semesterScoreColumn, finalColumn, totalColumn)) {
            formatNumber(col);
        }
        scoreTable.setPlaceholder(new Label("No scores have been entered for this term yet."));

        // term selectors show "Year 1" / "Semester 1"
        yearCombo.setItems(FXCollections.observableArrayList(1, 2, 3, 4));
        semesterCombo.setItems(FXCollections.observableArrayList(1, 2));
        yearCombo.setConverter(labelConverter("Year "));
        semesterCombo.setConverter(labelConverter("Semester "));
        yearCombo.valueProperty().addListener((obs, o, n) -> { if (!updatingTerm) loadScores(); });
        semesterCombo.valueProperty().addListener((obs, o, n) -> { if (!updatingTerm) loadScores(); });
    }

    /** Called by LoginController right after the FXML is loaded. */
    public void setStudent(Student student) {
        this.currentStudent = student;
        if (student == null) {
            return;
        }

        studentNameLabel.setText(student.getFullName());
        sidebarIdLabel.setText("ID: " + IdFormat.student(student.getStudentId()));
        studentIdLabel.setText("ID: " + IdFormat.student(student.getStudentId()));
        majorLabel.setText("Major: " + student.getMajorName());
        currentTermLabel.setText("Current: Y" + student.getCurrentYear() + " - S" + student.getCurrentSemester());

        updatingTerm = true;
        yearCombo.setValue(student.getCurrentYear());
        semesterCombo.setValue(student.getCurrentSemester());
        updatingTerm = false;

        loadScores();
    }

    private void loadScores() {
        if (currentStudent == null || yearCombo.getValue() == null || semesterCombo.getValue() == null) {
            return;
        }
        try {
            List<Score> scores = scoreDAO.getScoresByStudentAndTerm(
                    currentStudent.getStudentId(), yearCombo.getValue(), semesterCombo.getValue());
            scoreTable.setItems(FXCollections.observableArrayList(scores));
            updateSummary(scores);
        } catch (Exception e) {
            showError("Failed to load scores", e.getMessage());
        }
    }

    /** Credit-weighted average and GPA for the selected term. */
    private void updateSummary(List<Score> scores) {
        statusLabel.getStyleClass().removeAll("status-pass", "status-fail", "status-pending");

        if (scores.isEmpty()) {
            avgLabel.setText("-");
            gpaLabel.setText("-");
            statusLabel.setText("NO SCORES");
            statusLabel.getStyleClass().add("status-pending");
            totalCreditsLabel.setText("Total Credits: 0");
            footerStatusLabel.setText("Status: -");
            return;
        }

        double credits = 0, weightedScore = 0, weightedPoints = 0;
        boolean allPassed = true;
        for (Score s : scores) {
            int cr = s.getCredits() > 0 ? s.getCredits() : 1;   // fall back to 1 if credits are missing
            credits += cr;
            weightedScore += s.getTotalScore() * cr;
            weightedPoints += GradeScale.gradePoint(s.getLetterGrade()) * cr;
            if (!"PASS".equalsIgnoreCase(s.getResult())) {
                allPassed = false;
            }
        }

        avgLabel.setText(String.format("%.2f%%", weightedScore / credits));
        gpaLabel.setText(String.format("%.2f / 4.00", weightedPoints / credits));
        statusLabel.setText(allPassed ? "PASSED" : "FAILED");
        statusLabel.getStyleClass().add(allPassed ? "status-pass" : "status-fail");
        totalCreditsLabel.setText("Total Credits: " + (int) credits);
        footerStatusLabel.setText("Status: " + (allPassed ? "PASS" : "FAIL"));
    }

    // ---- sidebar actions ----
    @FXML
    private void handleShowGrades() {
        loadScores();
    }

    @FXML
    private void handleShowProfile() {
        if (currentStudent == null) return;
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("My Profile");
        alert.setHeaderText(currentStudent.getFullName());
        alert.setContentText(
                "Student ID: " + IdFormat.student(currentStudent.getStudentId())
                + "\nMajor: " + currentStudent.getMajorName()
                + "\nCurrent term: Year " + currentStudent.getCurrentYear()
                + ", Semester " + currentStudent.getCurrentSemester()
                + "\nGender: " + nullToDash(currentStudent.getGender())
                + "\nDate of birth: " + nullToDash(currentStudent.getDateOfBirth())
                + "\nPhone: " + nullToDash(currentStudent.getPhone())
                + "\nEmail: " + nullToDash(currentStudent.getEmail()));
        alert.showAndWait();
    }

    @FXML
    private void handleExportPdf() {
        if (currentStudent == null) return;

        List<Score> allScores = scoreDAO.getScoresByStudentId(currentStudent.getStudentId());
        if (allScores.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION);
            info.setTitle("Nothing to export");
            info.setHeaderText(null);
            info.setContentText("There are no scores to put in a transcript yet.");
            info.showAndWait();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Transcript as PDF");
        chooser.setInitialFileName("Transcript_" + IdFormat.student(currentStudent.getStudentId()) + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files (*.pdf)", "*.pdf"));
        File file = chooser.showSaveDialog(logoutButton.getScene().getWindow());
        if (file == null) return;   // user cancelled

        if (!file.getName().toLowerCase().endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }

        try {
            TranscriptPdfExporter.export(currentStudent, allScores, file);
            Alert done = new Alert(Alert.AlertType.INFORMATION);
            done.setTitle("Transcript saved");
            done.setHeaderText(null);
            done.setContentText("Saved to:\n" + file.getAbsolutePath());
            done.showAndWait();
        } catch (Exception e) {
            showError("Could not save PDF", e.getMessage());
        }
    }

    @FXML
    private void handleLogout() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/login.fxml"));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Login");
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            showError("Navigation Error", "Could not return to login screen: " + e.getMessage());
        }
    }

    // ---- helpers ----
    private static String nullToDash(Object value) {
        return value == null ? "-" : value.toString();
    }

    private static StringConverter<Integer> labelConverter(String prefix) {
        return new StringConverter<Integer>() {
            @Override public String toString(Integer n) { return n == null ? "" : prefix + n; }
            @Override public Integer fromString(String s) { return Integer.parseInt(s.replace(prefix, "").trim()); }
        };
    }

    /** Show 85 instead of 85.0, and 84.5 as 84.5. */
    private static void formatNumber(TableColumn<Score, Double> column) {
        column.setCellFactory(col -> new TableCell<Score, Double>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                } else if (value == Math.floor(value)) {
                    setText(String.valueOf(value.intValue()));
                } else {
                    setText(String.format("%.1f", value));
                }
            }
        });
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
