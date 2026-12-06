package com.sms.controller;

import com.sms.dao.ScoreDAO;
import com.sms.dao.StudentDAO;
import com.sms.dao.UserDAO;
import com.sms.model.Score;
import com.sms.model.Student;
import com.sms.util.GradeScale;
import com.sms.util.IdFormat;
import com.sms.util.TranscriptPdfExporter;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.StringConverter;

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

    // ---- screens & profile ----
    @FXML private VBox paneGrades, paneProfile;
    @FXML private Label lblTopStudentName, lblProfAvatar, lblProfCardName, lblProfStudentId, lblProfMajor, lblProfTerm;
    @FXML private TextField txtProfName, txtProfGender, txtProfDob, txtProfEmail, txtProfPhone;

    // ---- change password modal ----
    @FXML private StackPane modalOverlay;
    @FXML private PasswordField txtCurrentPass, txtNewPass, txtConfirmPass;
    @FXML private Label lblPassStatus;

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
    private final UserDAO userDAO = new UserDAO();
    private Student currentStudent;
    private boolean updatingTerm = false;

    @FXML
    public void initialize() {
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

        String fullName = student.getFullName();
        studentNameLabel.setText(fullName);
        sidebarIdLabel.setText("ID: " + IdFormat.student(student.getStudentId()));
        studentIdLabel.setText("ID: " + IdFormat.student(student.getStudentId()));
        majorLabel.setText("Major: " + student.getMajorName());
        currentTermLabel.setText("Current: Y" + student.getCurrentYear() + " - S" + student.getCurrentSemester());

        // Populate My Profile screen
        lblTopStudentName.setText(fullName);
        lblProfCardName.setText(fullName);
        lblProfStudentId.setText(IdFormat.student(student.getStudentId()));
        lblProfMajor.setText(student.getMajorName());
        lblProfTerm.setText("Year " + student.getCurrentYear() + ", Sem " + student.getCurrentSemester());

        String[] parts = fullName.trim().split("\\s+");
        String initials = parts.length >= 2
                ? ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase()
                : fullName.substring(0, Math.min(2, fullName.length())).toUpperCase();
        lblProfAvatar.setText(initials);

        txtProfName.setText(fullName);
        txtProfGender.setText(nullToDash(student.getGender()));
        txtProfDob.setText(nullToDash(student.getDateOfBirth()));
        txtProfEmail.setText(nullToDash(student.getEmail()));
        txtProfPhone.setText(nullToDash(student.getPhone()));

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
            int cr = s.getCredits() > 0 ? s.getCredits() : 1;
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

    // ---- sidebar navigation ----
    @FXML
    private void handleShowGrades() {
        paneGrades.setVisible(true);
        paneGrades.setManaged(true);
        paneProfile.setVisible(false);
        paneProfile.setManaged(false);

        if (!gradesButton.getStyleClass().contains("nav-active")) {
            gradesButton.getStyleClass().add("nav-active");
        }
        profileButton.getStyleClass().remove("nav-active");
        loadScores();
    }

    @FXML
    private void handleShowProfile() {
        if (currentStudent == null) return;
        paneGrades.setVisible(false);
        paneGrades.setManaged(false);
        paneProfile.setVisible(true);
        paneProfile.setManaged(true);

        if (!profileButton.getStyleClass().contains("nav-active")) {
            profileButton.getStyleClass().add("nav-active");
        }
        gradesButton.getStyleClass().remove("nav-active");
    }

    // ---- change password modal ----
    @FXML
    public void openChangePasswordModal() {
        txtCurrentPass.clear();
        txtNewPass.clear();
        txtConfirmPass.clear();
        lblPassStatus.setText("");
        modalOverlay.setVisible(true);
        modalOverlay.setManaged(true);
        modalOverlay.toFront();
    }

    @FXML
    public void closeChangePasswordModal() {
        modalOverlay.setVisible(false);
        modalOverlay.setManaged(false);
    }

    @FXML
    private void handleChangePassword() {
    	if (currentStudent == null) return;
    	String current = txtCurrentPass.getText();
    	String next = txtNewPass.getText();
    	String confirm = txtConfirmPass.getText();
    	if (current.isEmpty() || next.isEmpty() || confirm.isEmpty()) {
    	showPassMessage("Please fill in all password fields.", true);
    	return;
    	}
    	if (next.length() < 6) {
    	showPassMessage("New password must be at least 6 characters.", true);
    	return;
    	}
    	if (!next.equals(confirm)) {
    	showPassMessage("New passwords do not match.", true);
    	return;
    	}
    	try {
    		boolean updated = false;
			try {
				updated = StudentDAO.changePassword(currentStudent.getStudentId(), current, next);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

    	if (updated) {
    	txtCurrentPass.clear();
    	txtNewPass.clear();
    	txtConfirmPass.clear();
    	showPassMessage("Password updated successfully.", false);
    	} else {
    	showPassMessage("Current password is incorrect.", true);
    	}
    	} catch (Exception e) {
    	e.printStackTrace();
    	showPassMessage("Database error while updating password.", true);
    	}
    	}
    	private void showPassMessage(String msg, boolean isError) {
    	lblPassStatus.setText(msg);
    	lblPassStatus.setStyle(isError ? "-fx-text-fill: #dc2626;" : "-fx-text-fill: #16a34a;");
    	}
    	@FXML
    	private void handleExportPdf() {
    	if (currentStudent == null) return;
    	List allScores = scoreDAO.getScoresByStudentId(currentStudent.getStudentId());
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
    	chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files (.pdf)", ".pdf"));
    	File file = chooser.showSaveDialog(logoutButton.getScene().getWindow());
    	if (file == null) return;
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
    	        @Override
    	        public String toString(Integer n) {
    	            return n == null ? "" : prefix + n;
    	        }

    	        @Override
    	        public Integer fromString(String s) {
    	            if (s == null || s.isBlank()) return null;
    	            return Integer.parseInt(s.replace(prefix, "").trim());
    	        }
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