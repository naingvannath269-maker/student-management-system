package com.sms.controller;

import com.sms.dao.AdminDAO;
import com.sms.util.IdFormat;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public class AdminStudentsController {

    private final AdminDAO adminDAO = new AdminDAO();
    private Map<String, Integer> majorMap;
    private ObservableList<Map<String, Object>> allStudents;
    private Map<String, Object> selectedStudent;
    private boolean isEditMode = false;

    @FXML private StackPane modalOverlay;
    @FXML private VBox modalStudentForm, modalResetPassword, modalDeleteConfirm;
    @FXML private Label lblStudentModalTitle, lblResetTarget, lblStuCount;

    @FXML private TableView<Map<String, Object>> tblStudents;
    @FXML private TableColumn<Map<String, Object>, String> colStuId, colStuName, colStuGender, colStuDob, colStuMajor, colStuYear, colStuSem, colStuPhone;
    @FXML private TableColumn<Map<String, Object>, Void> colStuActions;

    @FXML private TextField txtSearchStudent, txtModalStuId, txtModalStuName, txtModalStuPhone, txtModalStuEmail;
    @FXML private ComboBox<String> cbStuMajor, cbStuYear, cbStuSem, cbModalStuGender, cbModalStuMajor, cbModalStuYear, cbModalStuSem;
    @FXML private DatePicker dpModalStuDob;
    @FXML private PasswordField txtModalStuPass, txtNewPass, txtConfirmPass;

    @FXML
    public void initialize() {
        DateInputSupport.configure(dpModalStuDob);

        majorMap = adminDAO.getMajorMap();
        ObservableList<String> majors = FXCollections.observableArrayList(majorMap.keySet());
        cbStuMajor.setItems(majors);
        cbModalStuMajor.setItems(majors);

        cbModalStuGender.setItems(FXCollections.observableArrayList("Male", "Female"));
        cbStuYear.setItems(FXCollections.observableArrayList("1", "2", "3", "4"));
        cbModalStuYear.setItems(FXCollections.observableArrayList("1", "2", "3", "4"));
        cbStuSem.setItems(FXCollections.observableArrayList("1", "2"));
        cbModalStuSem.setItems(FXCollections.observableArrayList("1", "2"));

        colStuId.setCellValueFactory(d -> new SimpleStringProperty(IdFormat.student(String.valueOf(d.getValue().get("student_id")))));
        colStuName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("full_name"))));
        colStuGender.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("gender"))));
        colStuDob.setCellValueFactory(d -> {
            Date dob = (Date) d.getValue().get("date_of_birth");
            return new SimpleStringProperty(DateInputSupport.format(dob == null ? null : dob.toLocalDate()));
        });
        colStuMajor.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("major_name"))));
        colStuYear.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("current_year"))));
        colStuSem.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("current_semester"))));
        colStuPhone.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("phone"))));

        colStuActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnPass = new Button("Reset");
            private final Button btnDel  = new Button("Delete");
            private final HBox box = new HBox(5, btnEdit, btnPass, btnDel);

            {
                btnEdit.getStyleClass().add("table-action-btn");
                btnPass.getStyleClass().add("table-action-btn");
                btnDel.getStyleClass().add("table-danger-btn");

                btnEdit.setOnAction(e -> { selectedStudent = getTableView().getItems().get(getIndex()); openEditStudentModal(); });
                btnPass.setOnAction(e -> { selectedStudent = getTableView().getItems().get(getIndex()); openResetPasswordModal(); });
                btnDel.setOnAction(e ->  { selectedStudent = getTableView().getItems().get(getIndex()); openDeleteConfirmModal(); });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        txtSearchStudent.textProperty().addListener((obs, o, n) -> applyFilters());
        cbStuMajor.setOnAction(e -> applyFilters());
        cbStuYear.setOnAction(e -> applyFilters());
        cbStuSem.setOnAction(e -> applyFilters());

        loadStudentsTable();
    }

    private void loadStudentsTable() {
        allStudents = adminDAO.getAllStudents();
        applyFilters();
    }

    private void applyFilters() {
        String q = txtSearchStudent.getText() == null ? "" : txtSearchStudent.getText().toLowerCase().trim();
        String maj = cbStuMajor.getValue();
        String yr = cbStuYear.getValue();
        String sem = cbStuSem.getValue();

        ObservableList<Map<String, Object>> filtered = allStudents.filtered(s -> {
            boolean matchQ = q.isEmpty()
                    || IdFormat.student(String.valueOf(s.get("student_id"))).toLowerCase().contains(q)
                    || String.valueOf(s.get("full_name")).toLowerCase().contains(q);
            boolean matchM = maj == null || maj.equals(String.valueOf(s.get("major_name")));
            boolean matchY = yr == null || yr.equals(String.valueOf(s.get("current_year")));
            boolean matchS = sem == null || sem.equals(String.valueOf(s.get("current_semester")));
            return matchQ && matchM && matchY && matchS;
        });

        tblStudents.setItems(filtered);
        lblStuCount.setText("Showing " + filtered.size() + " of " + allStudents.size() + " students");
    }

    @FXML
    private void clearFilters() {
        txtSearchStudent.clear();
        cbStuMajor.setValue(null);
        cbStuYear.setValue(null);
        cbStuSem.setValue(null);
        applyFilters();
    }

    private void showModal(VBox target) {
        for (VBox m : List.of(modalStudentForm, modalResetPassword, modalDeleteConfirm)) {
            m.setVisible(m == target);
        }
        modalOverlay.setVisible(true);
    }

    @FXML
    public void closeModals() {
        modalOverlay.setVisible(false);
        for (VBox m : List.of(modalStudentForm, modalResetPassword, modalDeleteConfirm)) {
            m.setVisible(false);
        }
    }

    @FXML
    public void openAddStudentModal() {
        isEditMode = false;
        lblStudentModalTitle.setText("Add Student");
        txtModalStuId.clear();
        txtModalStuId.setPromptText("Assigned automatically when saved");
        txtModalStuId.setEditable(false);
        txtModalStuName.clear();
        txtModalStuPhone.clear();
        txtModalStuEmail.clear();
        txtModalStuPass.clear();
        txtModalStuPass.setDisable(false);
        cbModalStuGender.setValue(null);
        cbModalStuMajor.setValue(null);
        cbModalStuYear.setValue("1");
        cbModalStuSem.setValue("1");
        dpModalStuDob.setValue(null);
        showModal(modalStudentForm);
    }

    public void openEditStudentModal() {
        isEditMode = true;
        lblStudentModalTitle.setText("Edit Student");
        txtModalStuId.setText(IdFormat.student(String.valueOf(selectedStudent.get("student_id"))));
        txtModalStuId.setEditable(false);
        txtModalStuName.setText(String.valueOf(selectedStudent.get("full_name")));
        cbModalStuGender.setValue(String.valueOf(selectedStudent.get("gender")));
        Date dob = (Date) selectedStudent.get("date_of_birth");
        dpModalStuDob.setValue(dob != null ? dob.toLocalDate() : null);
        txtModalStuPhone.setText(String.valueOf(selectedStudent.get("phone")));
        txtModalStuEmail.setText(String.valueOf(selectedStudent.get("email")));
        cbModalStuMajor.setValue(String.valueOf(selectedStudent.get("major_name")));
        cbModalStuYear.setValue(String.valueOf(selectedStudent.get("current_year")));
        cbModalStuSem.setValue(String.valueOf(selectedStudent.get("current_semester")));
        txtModalStuPass.clear();
        txtModalStuPass.setDisable(true);
        showModal(modalStudentForm);
    }

    public void openResetPasswordModal() {
        lblResetTarget.setText("Student: " + IdFormat.student(String.valueOf(selectedStudent.get("student_id"))) + " - " + selectedStudent.get("full_name"));
        txtNewPass.clear();
        txtConfirmPass.clear();
        showModal(modalResetPassword);
    }

    public void openDeleteConfirmModal() {
        showModal(modalDeleteConfirm);
    }

    @FXML
    private void saveStudent() {
        Integer majorId = majorMap.get(cbModalStuMajor.getValue());
        if (majorId == null) return;
        int year = Integer.parseInt(cbModalStuYear.getValue());
        int sem = Integer.parseInt(cbModalStuSem.getValue());
        LocalDate dob;
        try {
            dob = DateInputSupport.read(dpModalStuDob);
        } catch (DateTimeParseException e) {
            Alert alert = new Alert(Alert.AlertType.WARNING,
                    "Enter a valid date of birth in DD/MM/YYYY format, and make sure it is not in the future.");
            alert.setHeaderText("Check the date of birth");
            alert.showAndWait();
            return;
        }

        boolean saved;
        if (isEditMode) {
            saved = adminDAO.updateStudent(String.valueOf(selectedStudent.get("student_id")), txtModalStuName.getText(), cbModalStuGender.getValue(),
                    dob, majorId, year, sem, txtModalStuPhone.getText(), txtModalStuEmail.getText());
        } else {
            try {
                String studentId = adminDAO.getNextStudentId();
                txtModalStuId.setText(studentId);
                saved = adminDAO.insertStudent(studentId, txtModalStuName.getText(), cbModalStuGender.getValue(),
                        dob, majorId, year, sem, txtModalStuPhone.getText(), txtModalStuEmail.getText(), txtModalStuPass.getText());
            } catch (IllegalStateException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
                alert.setHeaderText("Could not create student ID");
                alert.showAndWait();
                return;
            }
        }
        if (!saved) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "The student was not saved. Check the database console for the exact error and verify the student ID sequence migration has been run.");
            alert.setHeaderText("Student save failed");
            alert.showAndWait();
            return;
        }
        loadStudentsTable();
        closeModals();
    }

    @FXML
    private void saveResetPassword() {
        if (selectedStudent != null && txtNewPass.getText().equals(txtConfirmPass.getText())) {
            adminDAO.resetUserPassword((int) selectedStudent.get("user_id"), txtNewPass.getText());
            closeModals();
        }
    }

    @FXML
    private void confirmDeleteStudent() {
        if (selectedStudent != null) {
            adminDAO.deleteStudent(String.valueOf(selectedStudent.get("student_id")), (int) selectedStudent.get("user_id"));
            loadStudentsTable();
        }
        closeModals();
    }
    }
