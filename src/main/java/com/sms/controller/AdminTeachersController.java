package com.sms.controller;

import com.sms.dao.AdminDAO;
import com.sms.util.IdFormat;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class AdminTeachersController {

    private final AdminDAO adminDAO = new AdminDAO();

    @FXML private Button btnTabTeachers, btnTabAssignments;
    @FXML private VBox tabTeachers, tabAssignments;
    @FXML private StackPane modalOverlay;
    @FXML private VBox modalTeacherForm, modalTeacherResetPass, modalAssignSubject, modalTeacherDeleteConfirm;
    @FXML private Label lblTeacherModalTitle, lblTchResetTarget, lblTchDeleteTitle, lblTchDeleteMsg;

    @FXML private TableView<Map<String, Object>> tblTeachers;
    @FXML private TableColumn<Map<String, Object>, String> colTchId, colTchUser, colTchName, colTchPhone, colTchEmail, colTchClass;
    @FXML private TableColumn<Map<String, Object>, Void> colTchAction;

    @FXML private TableView<Map<String, Object>> tblAssignments;
    @FXML private TableColumn<Map<String, Object>, String> colAsgTeacher, colAsgSubject, colAsgMajor, colAsgYear, colAsgSem;
    @FXML private TableColumn<Map<String, Object>, Void> colAsgAction;

    @FXML private TextField txtModalTchUser, txtModalTchName, txtModalTchPhone, txtModalTchEmail;
    @FXML private PasswordField txtModalTchPass, txtTchNewPass, txtTchConfirmPass;
    @FXML private ComboBox<String> cbModalAssignTeacher, cbModalAssignSubject;
    @FXML private ComboBox<String> cbAssignFilterTch, cbAssignFilterMajor, cbAssignFilterYear;

    @FXML private Label lblTchDeleteSubTitle; // The subtitle under "Delete Teacher"
    @FXML private Button btnConfirmTchDelete; // The red "Remove" / "Delete" button

    private boolean isDeletingTeacher = false;

    
    private ObservableList<Map<String, Object>> allAssignments = FXCollections.observableArrayList();
    private Map<String, Object> selectedTeacher;
    private Map<String, Object> selectedAssignment;
    private boolean isEditMode = false;

    @FXML
    public void initialize() {
        setupTeachersTable();
        setupAssignmentsTable();
        loadTeachersData();
        loadAssignmentsData();

        cbAssignFilterTch.setOnAction(e -> applyAssignmentFilters());
        cbAssignFilterMajor.setOnAction(e -> applyAssignmentFilters());
        cbAssignFilterYear.setOnAction(e -> applyAssignmentFilters());
    }

    private void setupTeachersTable() {
        colTchId.setCellValueFactory(d -> new SimpleStringProperty(IdFormat.teacher((int) d.getValue().get("teacher_id"))));
        colTchUser.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("username"))));
        colTchName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("full_name"))));
        colTchPhone.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("phone"))));
        colTchEmail.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("email"))));
        colTchClass.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("class_count"))));

        colTchAction.setPrefWidth(215);
        colTchAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnKey  = new Button("Reset");
            private final Button btnDel = new Button("Delete");
            private final HBox box = new HBox(6, btnEdit, btnKey,btnDel);
//            actions.setAlignment(Pos.CENTER);

            {
            	box.setAlignment(Pos.CENTER);
                btnEdit.getStyleClass().add("table-action-btn");
                btnKey.getStyleClass().add("table-action-btn");
                btnDel.getStyleClass().add("table-danger-btn");

                btnEdit.setOnAction(e -> {
                    selectedTeacher = getTableView().getItems().get(getIndex());
                    openEditTeacherModal(selectedTeacher);
                });
                btnKey.setOnAction(e -> {
                    selectedTeacher = getTableView().getItems().get(getIndex());
                    openResetTeacherPasswordModal(selectedTeacher);
                });
                
                btnDel.setOnAction(e ->{
                	selectedTeacher = getTableView().getItems().get(getIndex());
                	openDeleteTeacherModal(selectedTeacher);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }

			
        });
    }

    private void setupAssignmentsTable() {
        colAsgTeacher.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("teacher_name"))));
        colAsgSubject.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("subject_name"))));
        colAsgMajor.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("major_name"))));
        colAsgYear.setCellValueFactory(d -> new SimpleStringProperty("Y" + d.getValue().get("year")));
        colAsgSem.setCellValueFactory(d -> new SimpleStringProperty("S" + d.getValue().get("semester")));

        colAsgAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnRemove = new Button("Remove");
            {
                btnRemove.getStyleClass().add("table-danger-btn");
                btnRemove.setOnAction(e -> {
                    selectedAssignment = getTableView().getItems().get(getIndex());
                    openRemoveAssignmentModal();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnRemove);
            }
        });
    }

    private void loadTeachersData() {
        tblTeachers.setItems(adminDAO.getAllTeachers());
    }

    private void loadAssignmentsData() {
        String previousTeacher = cbAssignFilterTch.getValue();
        String previousMajor = cbAssignFilterMajor.getValue();
        String previousYear = cbAssignFilterYear.getValue();

        allAssignments = adminDAO.getAllAssignments();

        List<String> teachers = allAssignments.stream()
                .map(r -> String.valueOf(r.get("teacher_name")))
                .filter(name -> !name.isBlank() && !"null".equalsIgnoreCase(name))
                .distinct().sorted().toList();
        List<String> majors = allAssignments.stream()
                .map(r -> String.valueOf(r.get("major_name")))
                .filter(name -> !name.isBlank() && !"null".equalsIgnoreCase(name))
                .distinct().sorted().toList();
        List<String> years = allAssignments.stream()
                .map(r -> "Y" + r.get("year"))
                .distinct().sorted().toList();

        cbAssignFilterTch.setItems(FXCollections.observableArrayList(teachers));
        cbAssignFilterMajor.setItems(FXCollections.observableArrayList(majors));
        cbAssignFilterYear.setItems(FXCollections.observableArrayList(years));

        cbAssignFilterTch.setValue(teachers.contains(previousTeacher) ? previousTeacher : null);
        cbAssignFilterMajor.setValue(majors.contains(previousMajor) ? previousMajor : null);
        cbAssignFilterYear.setValue(years.contains(previousYear) ? previousYear : null);

        applyAssignmentFilters();
    }

    private void applyAssignmentFilters() {
        String teacher = cbAssignFilterTch.getValue();
        String major = cbAssignFilterMajor.getValue();
        String year = cbAssignFilterYear.getValue();

        tblAssignments.setItems(allAssignments.filtered(row -> {
            boolean matchTeacher = teacher == null || teacher.equals(String.valueOf(row.get("teacher_name")));
            boolean matchMajor = major == null || major.equals(String.valueOf(row.get("major_name")));
            boolean matchYear = year == null || year.equals("Y" + row.get("year"));
            return matchTeacher && matchMajor && matchYear;
        }));
    }

    @FXML
    private void clearAssignmentFilters() {
        cbAssignFilterTch.setValue(null);
        cbAssignFilterMajor.setValue(null);
        cbAssignFilterYear.setValue(null);
        applyAssignmentFilters();
    }

    private void showModal(VBox target) {
        if (modalOverlay == null || target == null) return;
        for (Node node : modalOverlay.getChildren()) {
            boolean show = (node == target);
            node.setVisible(show);
            node.setManaged(show);
        }
        modalOverlay.setVisible(true);
        modalOverlay.setManaged(true);
        modalOverlay.toFront();
    }

    @FXML
    public void closeModals() {
        if (modalOverlay == null) return;
        modalOverlay.setVisible(false);
        modalOverlay.setManaged(false);
        for (Node node : modalOverlay.getChildren()) {
            node.setVisible(false);
            node.setManaged(false);
        }
    }

    @FXML
    private void switchTabTeachers() {
        tabTeachers.setVisible(true);
        tabTeachers.setManaged(true);
        tabAssignments.setVisible(false);
        tabAssignments.setManaged(false);
        btnTabTeachers.getStyleClass().add("tab-btn-active");
        btnTabAssignments.getStyleClass().remove("tab-btn-active");
    }

    @FXML
    private void switchTabAssignments() {
        tabTeachers.setVisible(false);
        tabTeachers.setManaged(false);
        tabAssignments.setVisible(true);
        tabAssignments.setManaged(true);
        btnTabAssignments.getStyleClass().add("tab-btn-active");
        btnTabTeachers.getStyleClass().remove("tab-btn-active");
    }

    @FXML
    public void openAddTeacherModal() {
        isEditMode = false;
        if (lblTeacherModalTitle != null) lblTeacherModalTitle.setText("Add Teacher");
        if (txtModalTchUser != null) { txtModalTchUser.clear(); txtModalTchUser.setDisable(false); }
        if (txtModalTchName != null) txtModalTchName.clear();
        if (txtModalTchPhone != null) txtModalTchPhone.clear();
        if (txtModalTchEmail != null) txtModalTchEmail.clear();
        if (txtModalTchPass != null) { txtModalTchPass.clear(); txtModalTchPass.setDisable(false); }
        showModal(modalTeacherForm);
    }

    public void openEditTeacherModal(Map<String, Object> teacher) {
        isEditMode = true;
        if (lblTeacherModalTitle != null) lblTeacherModalTitle.setText("Edit Teacher");
        if (txtModalTchUser != null) { txtModalTchUser.setText(String.valueOf(teacher.get("username"))); txtModalTchUser.setDisable(true); }
        if (txtModalTchName != null) txtModalTchName.setText(String.valueOf(teacher.get("full_name")));
        if (txtModalTchPhone != null) txtModalTchPhone.setText(String.valueOf(teacher.get("phone")));
        if (txtModalTchEmail != null) txtModalTchEmail.setText(String.valueOf(teacher.get("email")));
        if (txtModalTchPass != null) { txtModalTchPass.clear(); txtModalTchPass.setDisable(true); }
        showModal(modalTeacherForm);
    }

    public void openResetTeacherPasswordModal(Map<String, Object> teacher) {
        if (lblTchResetTarget != null) {
            lblTchResetTarget.setText("Teacher: " + teacher.get("full_name") + " (" + teacher.get("username") + ")");
        }
        if (txtTchNewPass != null) txtTchNewPass.clear();
        if (txtTchConfirmPass != null) txtTchConfirmPass.clear();
        showModal(modalTeacherResetPass);
    }

    @FXML
    public void openAssignSubjectModal() {
        try {
            if (cbModalAssignTeacher != null) {
                cbModalAssignTeacher.getItems().clear();
                for (Map<String, Object> t : adminDAO.getAllTeachers()) {
                    cbModalAssignTeacher.getItems().add(IdFormat.teacher((int) t.get("teacher_id")) + " - " + t.get("full_name"));
                }
            }
            if (cbModalAssignSubject != null) {
                cbModalAssignSubject.getItems().clear();
                for (Map<String, Object> s : adminDAO.getAllSubjects()) {
                    cbModalAssignSubject.getItems().add(s.get("subject_id") + " - " + s.get("subject_name") + " (Y" + s.get("year") + " S" + s.get("semester") + ")");
                }
            }
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Could not load subjects. Run sql/migrate_subjects_to_multiple_majors.sql on an existing database.\n\n" + e.getMessage());
            alert.setHeaderText("Database error");
            alert.showAndWait();
            return;
        }
        showModal(modalAssignSubject);
    }

    public void openRemoveAssignmentModal() {
        isDeletingTeacher = false;
        if (lblTchDeleteTitle != null) lblTchDeleteTitle.setText("Remove Assignment?");
        if (lblTchDeleteSubTitle != null) lblTchDeleteSubTitle.setText("The teacher will no longer be linked to this subject.");
        if (lblTchDeleteMsg != null) lblTchDeleteMsg.setText("Are you sure you want to unassign this subject from the teacher?");
        if (btnConfirmTchDelete != null) btnConfirmTchDelete.setText("Remove");
        showModal(modalTeacherDeleteConfirm);
    }

    private void openDeleteTeacherModal(Map<String, Object> teacher) {
        isDeletingTeacher = true;
        String fullName = String.valueOf(teacher.get("full_name"));
        String formattedId = IdFormat.teacher((int) teacher.get("teacher_id"));

        if (lblTchDeleteTitle != null) lblTchDeleteTitle.setText("Delete Teacher");
        if (lblTchDeleteSubTitle != null) lblTchDeleteSubTitle.setText("This will permanently remove the teacher account.");
        if (lblTchDeleteMsg != null) {
            lblTchDeleteMsg.setText("Are you sure you want to delete " + fullName + " (" + formattedId + ")? This action cannot be undone.");
        }
        if (btnConfirmTchDelete != null) btnConfirmTchDelete.setText("Delete");

        showModal(modalTeacherDeleteConfirm);
    }

    @FXML
    private void saveTeacher() {
        if (isEditMode && selectedTeacher != null) {
            int teacherId = (int) selectedTeacher.get("teacher_id");
            adminDAO.updateTeacher(teacherId, txtModalTchName.getText(), txtModalTchPhone.getText(), txtModalTchEmail.getText());
        } else {
            adminDAO.insertTeacher(txtModalTchUser.getText(), txtModalTchPass.getText(),
                    txtModalTchName.getText(), txtModalTchPhone.getText(), txtModalTchEmail.getText());
        }
        loadTeachersData();
        closeModals();
    }

    @FXML
    private void saveTeacherPassword() {
        if (selectedTeacher != null && txtTchNewPass.getText().equals(txtTchConfirmPass.getText())) {
            int userId = (int) selectedTeacher.get("user_id");
            adminDAO.resetUserPassword(userId, txtTchNewPass.getText());
            closeModals();
        }
    }

    @FXML
    private void saveAssignSubject() {
        String tSel = cbModalAssignTeacher.getValue();
        String sSel = cbModalAssignSubject.getValue();
        if (tSel != null && sSel != null) {
            int teacherId = IdFormat.parseTeacher(tSel.split(" - ")[0]);
            int subjectId = Integer.parseInt(sSel.split(" - ")[0]);
            adminDAO.assignSubjectToTeacher(teacherId, subjectId);
            loadAssignmentsData();
            loadTeachersData();
            closeModals();
        }
    }

    @FXML
    private void confirmDeleteTeacherOrAssign() {
        if (isDeletingTeacher && selectedTeacher != null) {
            int teacherId = (int) selectedTeacher.get("teacher_id");
            boolean deleted = adminDAO.deleteTeacher(teacherId);
            if (!deleted) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Cannot Delete Teacher");
                alert.setHeaderText("Teacher has existing records");
                alert.setContentText("This teacher cannot be deleted because they are linked to existing student scores.");
                alert.showAndWait();
            } else {
                selectedTeacher = null;
                loadTeachersData();
                loadAssignmentsData();
            }
        } else if (!isDeletingTeacher && selectedAssignment != null) {
            int teacherId = (int) selectedAssignment.get("teacher_id");
            int subjectId = (int) selectedAssignment.get("subject_id");
            adminDAO.removeTeacherAssignment(teacherId, subjectId);
            selectedAssignment = null;
            loadAssignmentsData();
            loadTeachersData();
        }
        closeModals();
    }

}
