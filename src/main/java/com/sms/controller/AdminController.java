package com.sms.controller;

import com.sms.dao.AdminDAO;
import com.sms.model.Student;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.time.LocalDate;

public class AdminController {
    @FXML private Label studentCountLabel;
    @FXML private Label teacherCountLabel;
    @FXML private Label majorCountLabel;

    @FXML private TableView<Student> studentTable;
    @FXML private TableColumn<Student, String> studentIdColumn;
    @FXML private TableColumn<Student, String> studentNameColumn;
    @FXML private TableColumn<Student, String> studentMajorColumn;
    @FXML private TableColumn<Student, Integer> studentYearColumn;
    @FXML private TableColumn<Student, Integer> studentSemesterColumn;
    @FXML private TextField studentIdField;
    @FXML private TextField studentUsernameField;
    @FXML private TextField studentPasswordField;
    @FXML private TextField studentNameField;
    @FXML private ComboBox<AdminDAO.MajorRecord> studentMajorCombo;
    @FXML private DatePicker studentDobPicker;
    @FXML private ComboBox<String> studentGenderCombo;
    @FXML private TextField studentPhoneField;
    @FXML private TextField studentEmailField;
    @FXML private TextField studentYearField;
    @FXML private TextField studentSemesterField;

    @FXML private TableView<AdminDAO.TeacherRecord> teacherTable;
    @FXML private TableColumn<AdminDAO.TeacherRecord, String> teacherUsernameColumn;
    @FXML private TableColumn<AdminDAO.TeacherRecord, String> teacherNameColumn;
    @FXML private TableColumn<AdminDAO.TeacherRecord, String> teacherPhoneColumn;
    @FXML private TableColumn<AdminDAO.TeacherRecord, String> teacherEmailColumn;
    @FXML private TextField teacherUsernameField;
    @FXML private TextField teacherPasswordField;
    @FXML private TextField teacherNameField;
    @FXML private TextField teacherPhoneField;
    @FXML private TextField teacherEmailField;

    @FXML private TableView<AdminDAO.MajorRecord> majorTable;
    @FXML private TableColumn<AdminDAO.MajorRecord, Integer> majorIdColumn;
    @FXML private TableColumn<AdminDAO.MajorRecord, String> majorNameColumn;
    @FXML private TextField majorNameField;
    @FXML private Button logoutButton;

    private final AdminDAO adminDAO = new AdminDAO();
    private Student selectedStudent;
    private AdminDAO.TeacherRecord selectedTeacher;

    @FXML
    private void initialize() {
        studentIdColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        studentNameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        studentMajorColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));
        studentYearColumn.setCellValueFactory(new PropertyValueFactory<>("currentYear"));
        studentSemesterColumn.setCellValueFactory(new PropertyValueFactory<>("currentSemester"));
        teacherUsernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        teacherNameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        teacherPhoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        teacherEmailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        majorIdColumn.setCellValueFactory(new PropertyValueFactory<>("majorId"));
        majorNameColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));

        studentGenderCombo.setItems(FXCollections.observableArrayList("Female", "Male", "Other"));
        studentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, student) -> selectStudent(student));
        teacherTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, teacher) -> selectTeacher(teacher));
        majorTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, major) -> {
            if (major != null) majorNameField.setText(major.getMajorName());
        });
        refreshAll();
    }

    @FXML private void handleRefresh() { refreshAll(); }

    private void refreshAll() {
        try {
            studentTable.setItems(FXCollections.observableArrayList(adminDAO.getStudents()));
            teacherTable.setItems(FXCollections.observableArrayList(adminDAO.getTeachers()));
            majorTable.setItems(FXCollections.observableArrayList(adminDAO.getMajors()));
            studentMajorCombo.setItems(FXCollections.observableArrayList(adminDAO.getMajors()));
            studentCountLabel.setText(String.valueOf(adminDAO.countStudents()));
            teacherCountLabel.setText(String.valueOf(adminDAO.countTeachers()));
            majorCountLabel.setText(String.valueOf(adminDAO.countMajors()));
        } catch (SQLException e) {
            showError("Could not load administrator data", e);
        }
    }

    @FXML private void handleAddStudent() {
        try {
            Student student = readStudentForm();
            String username = required(studentUsernameField, "Student username");
            String password = required(studentPasswordField, "Temporary password");
            adminDAO.addStudent(student, username, password);
            clearStudentForm();
            refreshAll();
            showInfo("Student account created.");
        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not create student. Check that the ID and username are unique and the major exists.", e);
        }
    }

    @FXML private void handleUpdateStudent() {
        if (selectedStudent == null) { showWarning("Select a student to update."); return; }
        try {
            Student edited = readStudentForm();
            edited.setStudentId(selectedStudent.getStudentId());
            edited.setUserId(selectedStudent.getUserId());
            adminDAO.updateStudent(edited, studentPasswordField.getText());
            clearStudentForm();
            refreshAll();
            showInfo("Student record updated.");
        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not update student.", e);
        }
    }

    @FXML private void handleDeleteStudent() {
        if (selectedStudent == null) { showWarning("Select a student to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete " + selectedStudent.getFullName() + "? Their login and saved scores will also be deleted.");
        confirm.setHeaderText("Delete student record");
        if (confirm.showAndWait().orElse(null) != javafx.scene.control.ButtonType.OK) return;
        try {
            adminDAO.deleteStudent(selectedStudent.getStudentId());
            clearStudentForm();
            refreshAll();
        } catch (SQLException e) {
            showError("Could not delete student.", e);
        }
    }

    @FXML private void handleClearStudent() { clearStudentForm(); }

    private Student readStudentForm() {
        String id = required(studentIdField, "Student ID");
        String name = required(studentNameField, "Full name");
        AdminDAO.MajorRecord major = studentMajorCombo.getValue();
        if (major == null) throw new IllegalArgumentException("Create or select a major first.");
        int year = positiveNumber(studentYearField, "Year");
        int semester = positiveNumber(studentSemesterField, "Semester");
        if (semester > 2) throw new IllegalArgumentException("Semester must be 1 or 2.");
        Student student = new Student();
        student.setStudentId(id);
        student.setFullName(name);
        student.setMajorId(major.getMajorId());
        student.setMajorName(major.getMajorName());
        student.setDateOfBirth(studentDobPicker.getValue());
        student.setGender(studentGenderCombo.getValue());
        student.setPhone(studentPhoneField.getText().trim());
        student.setEmail(studentEmailField.getText().trim());
        student.setCurrentYear(year);
        student.setCurrentSemester(semester);
        return student;
    }

    private void selectStudent(Student student) {
        selectedStudent = student;
        if (student == null) return;
        studentIdField.setText(student.getStudentId());
        studentIdField.setDisable(true);
        studentUsernameField.setDisable(true);
        studentUsernameField.clear();
        studentPasswordField.clear();
        studentPasswordField.setPromptText("Leave blank to keep current password");
        studentNameField.setText(student.getFullName());
        studentMajorCombo.getItems().stream().filter(m -> m.getMajorId() == student.getMajorId()).findFirst()
                .ifPresent(studentMajorCombo::setValue);
        studentDobPicker.setValue(student.getDateOfBirth());
        studentGenderCombo.setValue(student.getGender());
        studentPhoneField.setText(student.getPhone());
        studentEmailField.setText(student.getEmail());
        studentYearField.setText(String.valueOf(student.getCurrentYear()));
        studentSemesterField.setText(String.valueOf(student.getCurrentSemester()));
    }

    private void clearStudentForm() {
        selectedStudent = null;
        studentTable.getSelectionModel().clearSelection();
        studentIdField.clear(); studentIdField.setDisable(false);
        studentUsernameField.clear(); studentUsernameField.setDisable(false);
        studentPasswordField.clear(); studentPasswordField.setPromptText("Required for new account");
        studentNameField.clear(); studentMajorCombo.getSelectionModel().clearSelection(); studentDobPicker.setValue(null);
        studentGenderCombo.getSelectionModel().clearSelection(); studentPhoneField.clear(); studentEmailField.clear();
        studentYearField.setText("1"); studentSemesterField.setText("1");
    }

    @FXML private void handleAddTeacher() {
        try {
            AdminDAO.TeacherRecord teacher = readTeacherForm();
            adminDAO.addTeacher(teacher, required(teacherPasswordField, "Temporary password"));
            clearTeacherForm(); refreshAll(); showInfo("Teacher account created.");
        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not create teacher. The username may already be in use.", e);
        }
    }

    @FXML private void handleUpdateTeacher() {
        if (selectedTeacher == null) { showWarning("Select a teacher to update."); return; }
        try {
            AdminDAO.TeacherRecord form = readTeacherForm();
            AdminDAO.TeacherRecord edited = new AdminDAO.TeacherRecord(selectedTeacher.getTeacherId(),
                    selectedTeacher.getUserId(), form.getUsername(), form.getFullName(), form.getPhone(), form.getEmail());
            adminDAO.updateTeacher(edited, teacherPasswordField.getText());
            clearTeacherForm(); refreshAll(); showInfo("Teacher record updated.");
        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not update teacher. The username may already be in use.", e);
        }
    }

    @FXML private void handleDeleteTeacher() {
        if (selectedTeacher == null) { showWarning("Select a teacher to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete " + selectedTeacher.getFullName() + "? Their login and subject assignments will also be deleted.");
        confirm.setHeaderText("Delete teacher record");
        if (confirm.showAndWait().orElse(null) != javafx.scene.control.ButtonType.OK) return;
        try {
            adminDAO.deleteTeacher(selectedTeacher.getUserId());
            clearTeacherForm(); refreshAll();
        } catch (SQLException e) {
            showError("Could not delete this teacher. A saved score may still reference this teacher.", e);
        }
    }

    @FXML private void handleClearTeacher() { clearTeacherForm(); }

    private AdminDAO.TeacherRecord readTeacherForm() {
        return new AdminDAO.TeacherRecord(0, 0, required(teacherUsernameField, "Username"),
                required(teacherNameField, "Full name"), teacherPhoneField.getText().trim(), teacherEmailField.getText().trim());
    }

    private void selectTeacher(AdminDAO.TeacherRecord teacher) {
        selectedTeacher = teacher;
        if (teacher == null) return;
        teacherUsernameField.setText(teacher.getUsername());
        teacherPasswordField.clear();
        teacherPasswordField.setPromptText("Leave blank to keep current password");
        teacherNameField.setText(teacher.getFullName());
        teacherPhoneField.setText(teacher.getPhone());
        teacherEmailField.setText(teacher.getEmail());
    }

    private void clearTeacherForm() {
        selectedTeacher = null; teacherTable.getSelectionModel().clearSelection();
        teacherUsernameField.clear(); teacherPasswordField.clear();
        teacherPasswordField.setPromptText("Required for new account");
        teacherNameField.clear(); teacherPhoneField.clear(); teacherEmailField.clear();
    }

    @FXML private void handleAddMajor() {
        try {
            String name = required(majorNameField, "Major name");
            adminDAO.addMajor(name);
            majorNameField.clear(); refreshAll();
        } catch (IllegalArgumentException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not add major. Major names must be unique.", e);
        }
    }

    @FXML private void handleDeleteMajor() {
        AdminDAO.MajorRecord major = majorTable.getSelectionModel().getSelectedItem();
        if (major == null) { showWarning("Select a major to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete “" + major.getMajorName() + "”? It cannot be deleted while students or subjects use it.");
        confirm.setHeaderText("Delete major");
        if (confirm.showAndWait().orElse(null) != javafx.scene.control.ButtonType.OK) return;
        try {
            adminDAO.deleteMajor(major.getMajorId());
            majorNameField.clear(); refreshAll();
        } catch (SQLException e) {
            showError("This major is in use. Reassign its students and subjects before deleting it.", e);
        }
    }

    @FXML private void handleLogout() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/login.fxml"));
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Login");
            stage.centerOnScreen();
            stage.show();
        } catch (Exception e) {
            showError("Could not return to login.", e);
        }
    }

    private String required(TextField field, String name) {
        String value = field.getText() == null ? "" : field.getText().trim();
        if (value.isEmpty()) throw new IllegalArgumentException(name + " is required.");
        return value;
    }

    private int positiveNumber(TextField field, String name) {
        try {
            int value = Integer.parseInt(field.getText().trim());
            if (value < 1) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a positive whole number.");
        }
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setHeaderText(null); alert.showAndWait();
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setHeaderText("Check the form"); alert.showAndWait();
    }

    private void showError(String message, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message + "\n\n" + e.getMessage());
        alert.setHeaderText("Administrator action failed"); alert.showAndWait();
    }
}
