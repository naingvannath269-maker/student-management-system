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

import java.util.Map;

public class AdminPromotionsController {

    private final AdminDAO adminDAO = new AdminDAO();

    @FXML private StackPane modalOverlay;
    @FXML private VBox modalBatchPromote;
    @FXML private ComboBox<String> cbPromYear, cbPromSem, cbPromStatus, cbPromMajor;
    @FXML private Label lblPromPassed, lblPromFailed, lblPromProgress, lblEligibleCount, lblBatchTitle;

    @FXML private TableView<Map<String, Object>> tblPromotion;
    @FXML private TableColumn<Map<String, Object>, String> colPromId, colPromName, colPromMajor, colPromTerm, colPromAvg, colPromGpa, colPromStatus;
    @FXML private TableColumn<Map<String, Object>, Void> colPromAction;

    @FXML
    public void initialize() {
        cbPromYear.setItems(FXCollections.observableArrayList("1", "2", "3", "4"));
        cbPromYear.setValue("1");
        cbPromSem.setItems(FXCollections.observableArrayList("1", "2"));
        cbPromSem.setValue("1");
        cbPromStatus.setItems(FXCollections.observableArrayList("All", "Passed", "Failed", "Promoted", "Graduated", "In Progress"));
        cbPromStatus.setValue("All");
        cbPromMajor.setItems(FXCollections.observableArrayList(adminDAO.getMajorMap().keySet()));

        colPromId.setCellValueFactory(d -> new SimpleStringProperty(IdFormat.student(String.valueOf(d.getValue().get("student_id")))));
        colPromName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("full_name"))));
        colPromMajor.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("major_name"))));
        colPromTerm.setCellValueFactory(d -> new SimpleStringProperty("Y" + d.getValue().get("year") + "S" + d.getValue().get("semester")));
        colPromAvg.setCellValueFactory(d -> new SimpleStringProperty(String.format("%.1f%%", d.getValue().get("semester_avg"))));
        colPromGpa.setCellValueFactory(d -> new SimpleStringProperty(String.format("%.2f", d.getValue().get("gpa"))));
        colPromStatus.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("promotion_status")).toUpperCase()));

        // Colored, readable status badge
        colPromStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                String normalized = status.trim().toUpperCase();
                String badgeStyle = switch (normalized) {
                    case "PASSED" -> "status-passed";
                    case "FAILED" -> "status-failed";
                    case "PROMOTED" -> "status-promoted";
                    case "GRADUATED" -> "status-graduated";
                    default -> "status-in-progress";
                };
                Label badge = new Label(normalized);
                badge.getStyleClass().addAll("status-badge", badgeStyle);
                setGraphic(badge);
                setText(null);
                setAlignment(Pos.CENTER);
            }
        });

        // Dynamic Action Column: [Promote] for PASSED, [Repeat] for FAILED, "—" otherwise
        colPromAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnPromote = new Button("Promote");
            private final Button btnRepeat  = new Button("Repeat");
            private final Label lblDash     = new Label("—");

            {
                btnPromote.getStyleClass().add("table-action-btn");
                btnPromote.setMinWidth(Button.USE_PREF_SIZE);
                btnPromote.setOnAction(e -> {
                    Map<String, Object> row = getTableView().getItems().get(getIndex());
                    adminDAO.promoteSingleStudent(
                            String.valueOf(row.get("student_id")),
                            (int) row.get("year"),
                            (int) row.get("semester")
                    );
                    applyFilter();
                });

                btnRepeat.getStyleClass().add("table-danger-btn");
                btnRepeat.setMinWidth(Button.USE_PREF_SIZE);
                btnRepeat.setOnAction(e -> {
                    Map<String, Object> row = getTableView().getItems().get(getIndex());
                    adminDAO.repeatSingleStudent(
                            String.valueOf(row.get("student_id")),
                            (int) row.get("year"),
                            (int) row.get("semester")
                    );
                    applyFilter();
                });

                lblDash.setStyle("-fx-text-fill: #94a3b8; -fx-font-weight: 700;");
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                Map<String, Object> row = getTableView().getItems().get(getIndex());
                String status = String.valueOf(row.get("promotion_status")).toUpperCase();

                HBox box = new HBox();
                box.setAlignment(Pos.CENTER);
                if ("PASSED".equals(status)) {
                    box.getChildren().add(btnPromote);
                } else if ("FAILED".equals(status)) {
                    box.getChildren().add(btnRepeat);
                } else {
                    box.getChildren().add(lblDash);
                }
                setGraphic(box);
            }
        });

        applyFilter();
    }

    @FXML
    private void applyFilter() {
        Integer year = cbPromYear.getValue() != null ? Integer.parseInt(cbPromYear.getValue()) : null;
        Integer sem = cbPromSem.getValue() != null ? Integer.parseInt(cbPromSem.getValue()) : null;
        String status = cbPromStatus.getValue();
        String major = cbPromMajor.getValue();

        ObservableList<Map<String, Object>> rows = adminDAO.getSemesterResults(year, sem, status);
        if (major != null && !major.isEmpty()) {
            rows = rows.filtered(r -> major.equals(String.valueOf(r.get("major_name"))));
        }

        long passed = rows.stream().filter(r -> "PASSED".equalsIgnoreCase(String.valueOf(r.get("promotion_status")))).count();
        long failed = rows.stream().filter(r -> "FAILED".equalsIgnoreCase(String.valueOf(r.get("promotion_status")))).count();
        long prog   = rows.stream().filter(r -> "IN PROGRESS".equalsIgnoreCase(String.valueOf(r.get("promotion_status")))).count();

        if (lblPromPassed != null) {
            lblPromPassed.setText(String.valueOf(passed));
        }
        if (lblPromFailed != null) {
            lblPromFailed.setText(String.valueOf(failed));
        }
        if (lblPromProgress != null) {
            lblPromProgress.setText(String.valueOf(prog));
        }
        if (lblEligibleCount != null) {
            lblEligibleCount.setText(passed + " students eligible for promotion");
        }
        if (lblBatchTitle != null) {
            lblBatchTitle.setText("Promote " + passed + " students?");
        }
        tblPromotion.setItems(rows);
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
    public void openBatchPromoteModal() {
        showModal(modalBatchPromote);
    }

    @FXML
    private void confirmBatchPromote() {
        int year = Integer.parseInt(cbPromYear.getValue());
        int sem = Integer.parseInt(cbPromSem.getValue());
        adminDAO.batchPromoteEligibleStudents(year, sem);
        applyFilter();
        closeModals();
    }
}
