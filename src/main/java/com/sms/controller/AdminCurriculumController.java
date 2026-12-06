package com.sms.controller;

import com.sms.dao.AdminDAO;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminCurriculumController {

    private final AdminDAO adminDAO = new AdminDAO();
    private Map<String, Integer> majorMap;
    private ObservableList<Map<String, Object>> allSubjects;
    private Map<String, Object> selectedSubject;
    private boolean isEditSubject = false;
    private boolean isEditMajor = false;

    @FXML private StackPane modalOverlay;
    @FXML private VBox modalSubjectForm, modalAddSubject, modalMajorForm, modalCurriculumDelete;
    @FXML private Label lblSubjectModalTitle, lblMajorModalTitle, lblCurDeleteTitle, lblCurDeleteMsg;
    @FXML private ListView<String> listMajors;

    @FXML private TableView<Map<String, Object>> tblCurriculum;
    @FXML private TableColumn<Map<String, Object>, String> colCurId, colCurName, colCurMajors, colCurCred, colCurYear, colCurSem;
    @FXML private TableColumn<Map<String, Object>, Void> colCurAction;

    @FXML private ComboBox<String> cbSubFilterMajor, cbSubFilterYear, cbModalSubCredits, cbModalSubYear, cbModalSubSem;
    @FXML private VBox majorCheckboxes;
    @FXML private TextField txtSearchSubject, txtModalSubName, txtModalMajorName;
    private final List<CheckBox> subjectMajorChecks = new ArrayList<>();

    @FXML
    public void initialize() {
        cbSubFilterYear.setItems(FXCollections.observableArrayList("All", "1", "2", "3", "4"));
        if (cbModalSubCredits != null) cbModalSubCredits.setItems(FXCollections.observableArrayList("1", "2", "3", "4", "5", "6"));
        if (cbModalSubYear != null) cbModalSubYear.setItems(FXCollections.observableArrayList("1", "2", "3", "4"));
        if (cbModalSubSem != null) cbModalSubSem.setItems(FXCollections.observableArrayList("1", "2"));

        colCurId.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setText(null);
                } else {
                    setText(String.valueOf(getIndex() + 1));
                }
            }
        });

        colCurName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("subject_name"))));
        colCurMajors.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("major_name"))));
        colCurCred.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("credits"))));
        colCurYear.setCellValueFactory(d -> new SimpleStringProperty("Y" + d.getValue().get("year")));
        colCurSem.setCellValueFactory(d -> new SimpleStringProperty("S" + d.getValue().get("semester")));

        colCurAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("Edit");
            private final Button btnDel  = new Button("Delete");
            private final HBox box = new HBox(6, btnEdit, btnDel);
            {
                btnEdit.getStyleClass().add("table-action-btn");
                btnDel.getStyleClass().add("table-danger-btn");

                btnEdit.setOnAction(e -> {
                    selectedSubject = getTableView().getItems().get(getIndex());
                    openEditSubjectModal();
                });
                
                btnDel.setOnAction(e -> {
                    selectedSubject = getTableView().getItems().get(getIndex());
                    openDeleteSubjectModal();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        listMajors.getSelectionModel().selectedItemProperty().addListener((obs, o, newVal) -> {
            if (newVal != null) {
                cbSubFilterMajor.setValue(newVal);
                filterCurriculum();
            }
        });
        cbSubFilterMajor.setOnAction(e -> filterCurriculum());
        cbSubFilterYear.setOnAction(e -> filterCurriculum());
        txtSearchSubject.textProperty().addListener((obs, o, n) -> filterCurriculum());

        loadMajorsAndSubjects();
    }

    private void loadMajorsAndSubjects() {
        majorMap = adminDAO.getMajorMap();
        ObservableList<String> majors = FXCollections.observableArrayList(majorMap.keySet());
        listMajors.setItems(majors);
        cbSubFilterMajor.setItems(majors);
        populateMajorCheckboxes(List.of());

        try {
            allSubjects = adminDAO.getAllSubjects();
        } catch (SQLException e) {
            allSubjects = FXCollections.observableArrayList();
            showDatabaseError("Could not load subjects. If this is an existing database, run the subject-major migration.", e);
        }
        filterCurriculum();
    }

    private void filterCurriculum() {
        String maj = cbSubFilterMajor.getValue();
        String yr = cbSubFilterYear.getValue();
        String q = txtSearchSubject.getText() == null ? "" : txtSearchSubject.getText().toLowerCase().trim();

        tblCurriculum.setItems(allSubjects.filtered(s -> {
            String majorId = maj == null ? null : String.valueOf(majorMap.get(maj));
            String subjectMajorIds = String.valueOf(s.get("major_ids"));
            boolean matchM = majorId == null || List.of(subjectMajorIds.split(",")).contains(majorId);
            boolean matchY = yr == null || yr.equals("All") || yr.equals(String.valueOf(s.get("year")));
            boolean matchQ = q.isEmpty() || String.valueOf(s.get("subject_name")).toLowerCase().contains(q);
            return matchM && matchY && matchQ;
        }));
    }

    private VBox getSubjectModalBox() {
        return modalSubjectForm != null ? modalSubjectForm : modalAddSubject;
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
    public void openAddSubjectModal() {
        isEditSubject = false;
        if (lblSubjectModalTitle != null) lblSubjectModalTitle.setText("Add Subject");
        if (txtModalSubName != null) txtModalSubName.clear();
        String selectedMajor = listMajors.getSelectionModel().getSelectedItem();
        Integer selectedMajorId = selectedMajor == null ? null : majorMap.get(selectedMajor);
        populateMajorCheckboxes(selectedMajorId == null ? List.of() : List.of(selectedMajorId));
        if (cbModalSubCredits != null) cbModalSubCredits.setValue("3");
        if (cbModalSubYear != null) cbModalSubYear.setValue("1");
        if (cbModalSubSem != null) cbModalSubSem.setValue("1");
        showModal(getSubjectModalBox());
    }

    public void openEditSubjectModal() {
        isEditSubject = true;
        if (lblSubjectModalTitle != null) lblSubjectModalTitle.setText("Edit Subject");
        if (txtModalSubName != null) txtModalSubName.setText(String.valueOf(selectedSubject.get("subject_name")));
        List<Integer> selectedMajorIds = new ArrayList<>();
        String storedMajorIds = String.valueOf(selectedSubject.get("major_ids"));
        for (String id : storedMajorIds.split(",")) {
            try { selectedMajorIds.add(Integer.parseInt(id)); }
            catch (NumberFormatException ignored) { }
        }
        populateMajorCheckboxes(selectedMajorIds);
        if (cbModalSubCredits != null) cbModalSubCredits.setValue(String.valueOf(selectedSubject.get("credits")));
        if (cbModalSubYear != null) cbModalSubYear.setValue(String.valueOf(selectedSubject.get("year")));
        if (cbModalSubSem != null) cbModalSubSem.setValue(String.valueOf(selectedSubject.get("semester")));
        showModal(getSubjectModalBox());
    }

    @FXML
    public void openAddMajorModal() {
        isEditMajor = false;
        if (lblMajorModalTitle != null) lblMajorModalTitle.setText("Add Major");
        if (txtModalMajorName != null) txtModalMajorName.clear();
        showModal(modalMajorForm);
    }

    @FXML
    public void openEditMajorModal() {
        String selected = listMajors.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        isEditMajor = true;
        if (lblMajorModalTitle != null) lblMajorModalTitle.setText("Rename Major");
        if (txtModalMajorName != null) txtModalMajorName.setText(selected);
        showModal(modalMajorForm);
    }

    @FXML
    public void openDeleteMajorModal() {
        showModal(modalCurriculumDelete);
    }

    @FXML
    private void saveSubject() {
        List<Integer> majorIds = getSelectedSubjectMajorIds();
        if (majorIds.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Select at least one major for this subject.");
            alert.setHeaderText("Choose a major");
            alert.showAndWait();
            return;
        }
        if (txtModalSubName.getText().isBlank()) return;
        int credits = Integer.parseInt(cbModalSubCredits.getValue());
        int year = Integer.parseInt(cbModalSubYear.getValue());
        int sem = Integer.parseInt(cbModalSubSem.getValue());

        try {
            boolean saved = isEditSubject && selectedSubject != null
                    ? adminDAO.updateSubject((int) selectedSubject.get("subject_id"), majorIds, txtModalSubName.getText().trim(), credits, year, sem)
                    : adminDAO.insertSubject(majorIds, txtModalSubName.getText().trim(), credits, year, sem);
            if (!saved) {
                showDatabaseError("The subject was not saved. Check that at least one major is selected and that the database is up to date.", null);
                return;
            }
        } catch (SQLException e) {
            showDatabaseError("Could not save the subject. Existing databases need sql/migrate_subjects_to_multiple_majors.sql.", e);
            return;
        }
        loadMajorsAndSubjects();
        closeModals();
    }

    private void showDatabaseError(String message, SQLException cause) {
        String detail = cause == null ? "" : "\n\n" + cause.getMessage();
        Alert alert = new Alert(Alert.AlertType.ERROR, message + detail);
        alert.setHeaderText("Database save failed");
        alert.showAndWait();
    }

    private void populateMajorCheckboxes(List<Integer> selectedIds) {
        if (majorCheckboxes == null) return;
        majorCheckboxes.getChildren().clear();
        subjectMajorChecks.clear();
        majorMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    CheckBox checkBox = new CheckBox(entry.getKey());
                    checkBox.setUserData(entry.getValue());
                    checkBox.setSelected(selectedIds.contains(entry.getValue()));
                    subjectMajorChecks.add(checkBox);
                    majorCheckboxes.getChildren().add(checkBox);
                });
    }

    private List<Integer> getSelectedSubjectMajorIds() {
        return subjectMajorChecks.stream()
                .filter(CheckBox::isSelected)
                .map(checkBox -> (Integer) checkBox.getUserData())
                .toList();
    }

    @FXML
    private void saveMajor() {
        String name = txtModalMajorName.getText().trim();
        if (name.isEmpty()) return;
        if (isEditMajor) {
            String oldName = listMajors.getSelectionModel().getSelectedItem();
            if (oldName != null) adminDAO.renameMajor(majorMap.get(oldName), name);
        } else {
            adminDAO.insertMajor(name);
        }
        loadMajorsAndSubjects();
        closeModals();
    }

    public void openDeleteSubjectModal() {
        if (selectedSubject == null) return;
        String subjectName = String.valueOf(selectedSubject.get("subject_name"));
        if (lblCurDeleteTitle != null) lblCurDeleteTitle.setText("Delete Subject");
        if (lblCurDeleteMsg != null) {
            lblCurDeleteMsg.setText("Are you sure you want to delete \"" + subjectName + "\"? This action cannot be undone.");
        }
        showModal(modalCurriculumDelete);
    }

    @FXML
    private void confirmDeleteCurriculum() {
        if (selectedSubject != null) {
            int subjectId = (int) selectedSubject.get("subject_id");
            boolean deleted = adminDAO.deleteSubject(subjectId);
            if (!deleted) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Cannot Delete Subject");
                alert.setHeaderText("Subject is currently in use");
                alert.setContentText("This subject cannot be deleted because it has existing student scores or teacher assignments.");
                alert.showAndWait();
            } else {
                selectedSubject = null;
                loadMajorsAndSubjects();
            }
        }
        closeModals();
    }
}
