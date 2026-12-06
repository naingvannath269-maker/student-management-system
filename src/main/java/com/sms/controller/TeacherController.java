package com.sms.controller;


import com.sms.dao.TeacherDAO;
import com.sms.model.Score;
import com.sms.model.Teacher;
import com.sms.model.TeacherSubject;
import com.sms.util.IdFormat;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class TeacherController {



    // Navigation & Panes
    @FXML private Button btnNavDashboard, btnNavGrades, btnNavClasses, btnNavProfile;
    @FXML private VBox paneDashboard, paneGrading, paneClasses, paneProfile;

    // Top Header Name Pills (shared across all 4 screens)
    @FXML private Label lblSidebarTeacherName;
    @FXML private Label lblTopTeacherName, lblTopTeacherName2, lblTopTeacherName3, lblTopTeacherName4;

    // Dashboard
    @FXML private Label lblCardTeacherName, lblAvatar, lblEmail, lblPhone;
    @FXML private Label lblStatSubjects, lblStatStudents, lblStatGraded;
    @FXML private TableView<TeacherSubject> tblSubjects;
    @FXML private TableColumn<TeacherSubject, String> colSubject, colMajor, colYear, colSemester, colGraded;
    @FXML private TableColumn<TeacherSubject, Number> colCredits;
    @FXML private TableColumn<TeacherSubject, Void> colAction;

    // Enter Grades (Inline Editable Table)
    @FXML private ComboBox<TeacherSubject> cbGradingSubject;
    @FXML private Label lblTagMajor, lblTagYear, lblTagSem, lblGradingHeader, lblGradeStatus;
    @FXML private TableView<GradeEntryRow> tblClassScores;
    @FXML private TableColumn<GradeEntryRow, Number> colNo;
    @FXML private TableColumn<GradeEntryRow, String> colStId, colStName, colTotal, colGrade, colResult;
    @FXML private TableColumn<GradeEntryRow, Double> colAtt, colQuiz, colAssign, colFinal;

    // My Classes
    @FXML private TextField txtSearchClass;
    @FXML private ComboBox<String> cbFilterYear;
    @FXML private FlowPane flowClasses;

    // Profile
    @FXML private Label lblProfAvatar, lblProfCardName, lblProfTeacherId, lblProfUserId, lblProfileStatus;
    @FXML private TextField txtProfName, txtProfEmail, txtProfPhone;

    @FXML private PasswordField txtCurrentPass, txtNewPass, txtConfirmPass;
    @FXML private Label lblPassStatus;

    
    private Teacher currentTeacher;
    private TeacherSubject activeSubject;
    private final ObservableList<TeacherSubject> subjectList = FXCollections.observableArrayList();
    private final ObservableList<GradeEntryRow> gradeRows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // 1. Dashboard Subject Table
        colSubject.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSubjectName()));
        colMajor.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMajorName()));
        colCredits.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getCredits()));
        colYear.setCellValueFactory(d -> new SimpleStringProperty("Year " + d.getValue().getYear()));
        colSemester.setCellValueFactory(d -> new SimpleStringProperty("Semester " + d.getValue().getSemester()));
        colGraded.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGradedRatio()));

        colAction.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Enter grades");
            {
                btn.getStyleClass().add("primary-btn");
                btn.setOnAction(e -> {
					try {
						openGradingFor(getTableView().getItems().get(getIndex()));
					} catch (SQLException e1) {
						// TODO Auto-generated catch block
						e1.printStackTrace();
					}
				});
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
        tblSubjects.setItems(subjectList);
        cbGradingSubject.setItems(subjectList);

        // 2. Enter Grades Inline Editable Table
        colNo.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().rowNum));
        colStId.setCellValueFactory(d -> new SimpleStringProperty(IdFormat.student(d.getValue().studentId)));
        colStName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().studentName));

        // Inside initialize():
        colAtt.setCellFactory(c -> createScoreInputCell("Attendance", 10.0, r -> r.att, (r, v) -> r.att = v));
        colQuiz.setCellFactory(c -> createScoreInputCell("Quiz", 15.0, r -> r.quiz, (r, v) -> r.quiz = v));
        colAssign.setCellFactory(c -> createScoreInputCell("Assignment", 25.0, r -> r.assign, (r, v) -> r.assign = v));
        colFinal.setCellFactory(c -> createScoreInputCell("Final Exam", 50.0, r -> r.fin, (r, v) -> r.fin = v));


        colTotal.setCellValueFactory(d -> d.getValue().totalText);
        colGrade.setCellValueFactory(d -> d.getValue().gradeText);

        colResult.setCellValueFactory(d -> d.getValue().resultText);
        colResult.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            @Override protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    badge.setText(status);
                    badge.getStyleClass().setAll(
                        status.equals("Pass") ? "badge-pass" :
                        status.equals("Fail") ? "badge-fail" : "badge-warn"
                    );
                    setGraphic(badge);
                }
            }
        });
        tblClassScores.setItems(gradeRows);

        // 3. My Classes Filters
        cbFilterYear.setItems(FXCollections.observableArrayList("All years", "Year 1", "Year 2", "Year 3", "Year 4"));
        cbFilterYear.getSelectionModel().selectFirst();
        cbFilterYear.setOnAction(e -> renderClassCards());
        txtSearchClass.textProperty().addListener((obs, o, n) -> renderClassCards());
    }

    
    // Helper for inline editable score boxes in the table
    private TableCell<GradeEntryRow, Double> createScoreInputCell(
            String label,
            double maxVal,
            Function<GradeEntryRow, Double> getter,
            BiConsumer<GradeEntryRow, Double> setter) {
        return new TableCell<>() {
            private final TextField tf = new TextField();
            private String lastValidText = "";
            private boolean isReverting = false;

            {
                tf.setPrefWidth(68);
                tf.getStyleClass().add("score-input");

                tf.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
                    if (isFocused) {
                        tf.selectAll();
                    } else {
                        validateAndCommit();
                    }
                });

                tf.setOnAction(e -> validateAndCommit());

                tf.textProperty().addListener((obs, oldV, newV) -> {
                    if (isReverting || getTableRow() == null || getTableRow().getItem() == null) return;
                    String trimmed = newV == null ? "" : newV.trim();
                    if (trimmed.isEmpty()) {
                        lastValidText = "";
                        setter.accept(getTableRow().getItem(), null);
                        getTableRow().getItem().recalculate();
                        return;
                    }
                    // Immediately pop up an alert if letters or a negative sign are typed
                    if (!trimmed.matches("\\d*(\\.\\d*)?")) {
                        showInvalidAlert(label, maxVal, trimmed);
                        revertField();
                    }
                });
            }

            private void validateAndCommit() {
                if (isReverting || getTableRow() == null || getTableRow().getItem() == null) return;
                GradeEntryRow row = getTableRow().getItem();
                String trimmed = tf.getText() == null ? "" : tf.getText().trim();

                if (trimmed.isEmpty()) {
                    lastValidText = "";
                    setter.accept(row, null);
                    row.recalculate();
                    return;
                }

                try {
                    double val = Double.parseDouble(trimmed);
                    if (val < 0.0 || val > maxVal) {
                        showInvalidAlert(label, maxVal, trimmed);
                        revertField();
                    } else {
                        lastValidText = (val % 1 == 0) ? String.valueOf((int) val) : String.valueOf(val);
                        setter.accept(row, val);
                        row.recalculate();
                    }
                } catch (NumberFormatException e) {
                    showInvalidAlert(label, maxVal, trimmed);
                    revertField();
                }
            }

            private void revertField() {
                isReverting = true;
                tf.setText(lastValidText);
                isReverting = false;
            }

            private void showInvalidAlert(String fieldName, double max, String badValue) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Invalid Score");
                alert.setHeaderText("Invalid " + fieldName + " score: \"" + badValue + "\"");
                alert.setContentText("Please enter a valid number between 0 and " + (int) max + ".");
                alert.showAndWait();
            }

            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    Double val = getter.apply(getTableRow().getItem());
                    lastValidText = (val == null) ? "" : (val % 1 == 0 ? String.valueOf(val.intValue()) : String.valueOf(val));
                    isReverting = true;
                    tf.setText(lastValidText);
                    isReverting = false;
                    setGraphic(tf);
                }
            }
        };
    }



    public void initTeacher(int userId) {
        try {
            currentTeacher = TeacherDAO.getTeacherByUserId(userId);
            if (lblSidebarTeacherName != null) {
                String name = currentTeacher.getFullName();
                lblTopTeacherName.setText(name);
                lblTopTeacherName2.setText(name);
                lblTopTeacherName3.setText(name);
                lblTopTeacherName4.setText(name);

                lblCardTeacherName.setText(name);
                lblEmail.setText(currentTeacher.getEmail());
                lblPhone.setText(currentTeacher.getPhone());
                lblAvatar.setText(getInitials(name));

                lblProfAvatar.setText(getInitials(name));
                lblProfCardName.setText(name);
                lblProfTeacherId.setText(IdFormat.teacher(currentTeacher.getTeacherId()));
                lblProfUserId.setText(String.valueOf(currentTeacher.getUserId()));
                handleResetProfile();

                loadDashboardData();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadDashboardData() {
        if (currentTeacher == null) return;
        try {
            List<TeacherSubject> list = TeacherDAO.getTeacherSubject(currentTeacher.getTeacherId());
            subjectList.setAll(list);

            int totalSt = list.stream().mapToInt(TeacherSubject::getTotalStudents).sum();
            int totalGr = list.stream().mapToInt(TeacherSubject::getGradedStudents).sum();

            lblStatSubjects.setText(String.valueOf(subjectList.size()));
            lblStatStudents.setText(String.valueOf(totalSt));
            lblStatGraded.setText(totalGr + " / " + totalSt);
            renderClassCards();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Builds the 3-column class cards shown in Screen 3 ("My Classes")
    private void renderClassCards() {
        flowClasses.getChildren().clear();
        String keyword = txtSearchClass.getText() == null ? "" : txtSearchClass.getText().trim().toLowerCase();
        String yearFilter = cbFilterYear.getValue();

        for (TeacherSubject s : subjectList) {
            boolean matchesText = keyword.isEmpty()
                    || s.getSubjectName().toLowerCase().contains(keyword)
                    || s.getMajorName().toLowerCase().contains(keyword);
            boolean matchesYear = yearFilter == null || yearFilter.equals("All years")
                    || yearFilter.equals("Year " + s.getYear());
            if (!matchesText || !matchesYear) continue;

            int total = s.getTotalStudents();
            int graded = s.getGradedStudents();
            double pct = (total == 0) ? 0.0 : (double) graded / total;
            int pctInt = (int) Math.round(pct * 100);

            String statusText = (total > 0 && graded == total) ? "Complete" : (graded > 0) ? "In progress" : "Not started";
            String badgeStyle = statusText.equals("Complete") ? "badge-pass" : statusText.equals("In progress") ? "badge-warn" : "badge-fail";

            VBox card = new VBox(12);
            card.setPrefWidth(275);
            card.setPadding(new Insets(18));
            card.getStyleClass().add("card-panel");

            // Title + Status Pill
            HBox top = new HBox(8);
            top.setAlignment(Pos.TOP_LEFT);
            VBox titles = new VBox(2, new Label(s.getSubjectName()), new Label(s.getMajorName()));
            titles.getChildren().get(0).getStyleClass().add("section-title");
            titles.getChildren().get(1).getStyleClass().add("muted-small");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label badge = new Label(statusText);
            badge.getStyleClass().add(badgeStyle);
            top.getChildren().addAll(titles, sp, badge);

            // Metadata tags
            HBox tags = new HBox(6,
                makeTag("Year " + s.getYear()),
                makeTag("Semester " + s.getSemester()),
                makeTag(s.getCredits() + " credits")
            );

            // Progress Bar
            HBox progHeader = new HBox(new Label(graded + " of " + total + " students graded"), new Region(), new Label(pctInt + "%"));
            ((Label) progHeader.getChildren().get(0)).getStyleClass().add("muted-small");
            ((Label) progHeader.getChildren().get(2)).getStyleClass().add("field-value");
            HBox.setHgrow(progHeader.getChildren().get(1), Priority.ALWAYS);

            ProgressBar bar = new ProgressBar(pct);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setPrefHeight(7);
            bar.getStyleClass().add(statusText.equals("Complete") ? "progress-bar-green" : "progress-bar-blue");

            // Action Button
            Button btn = new Button(statusText.equals("Complete") ? "Review grades" : "Enter grades");
            btn.getStyleClass().add(statusText.equals("Complete") ? "secondary-btn" : "primary-btn");
            btn.setOnAction(e -> {
				try {
					openGradingFor(s);
				} catch (SQLException e1) {
					// TODO Auto-generated catch block
					e1.printStackTrace();
				}
			});

            card.getChildren().addAll(top, tags, progHeader, bar, btn);
            flowClasses.getChildren().add(card);
        }
    }

    private Label makeTag(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("badge-neutral");
        return l;
    }

    private void switchPage(VBox target, Button activeBtn) {
        paneDashboard.setVisible(target == paneDashboard);
        paneGrading.setVisible(target == paneGrading);
        paneClasses.setVisible(target == paneClasses);
        paneProfile.setVisible(target == paneProfile);

        for (Button b : List.of(btnNavDashboard, btnNavGrades, btnNavClasses, btnNavProfile)) {
            b.getStyleClass().remove("nav-btn-active");
        }
        activeBtn.getStyleClass().add("nav-btn-active");
    }

    @FXML private void handleShowDashboard() { switchPage(paneDashboard, btnNavDashboard); loadDashboardData(); }
    @FXML private void handleOpenEnterGrades() throws SQLException {
        if (!subjectList.isEmpty()) openGradingFor(subjectList.get(0));
        else switchPage(paneGrading, btnNavGrades);
    }
    @FXML private void handleShowClasses() { switchPage(paneClasses, btnNavClasses); loadDashboardData(); }
    @FXML private void handleShowProfile() { switchPage(paneProfile, btnNavProfile); }

    private void openGradingFor(TeacherSubject subj) throws SQLException {
        activeSubject = subj;
        cbGradingSubject.setValue(subj);
        switchPage(paneGrading, btnNavGrades);

        lblTagMajor.setText(subj.getMajorName());
        lblTagYear.setText("Year " + subj.getYear());
        lblTagSem.setText("Semester " + subj.getSemester());
        lblGradingHeader.setText(subj.getSubjectName() + " · " + subj.getMajorName());
        lblGradeStatus.setText("");

        List<Score> scores = TeacherDAO.getClassScores(
		    subj.getSubjectId(), subj.getMajorName(), subj.getYear(), subj.getSemester()
		);
		gradeRows.clear();
		int idx = 1;
		for (Score sc : scores) {
		    boolean hasAny = sc.getTotalScore() > 0 || sc.getAttendance() > 0 || sc.getQuiz() > 0;
		    gradeRows.add(new GradeEntryRow(
		        idx++, sc.getStudentId(), sc.getStudentName(),
		        hasAny ? sc.getAttendance() : null,
		        hasAny ? sc.getQuiz() : null,
		        hasAny ? sc.getAssignment() : null,
		        hasAny ? sc.getFinalExam() : null
		    ));
		}
    }

    @FXML
    private void handleSelectGradingSubject() throws SQLException {
        TeacherSubject s = cbGradingSubject.getValue();
        if (s != null) openGradingFor(s);
    }

    @FXML
    private void handleSaveAllGrades() {
        if (activeSubject == null || currentTeacher == null) return;
//        int saved = 0;
        
        for (GradeEntryRow row : gradeRows) {
            if (row.hasInvalidInput
                    || (row.att != null && (row.att < 0 || row.att > 10))
                    || (row.quiz != null && (row.quiz < 0 || row.quiz > 15))
                    || (row.assign != null && (row.assign < 0 || row.assign > 25))
                    || (row.fin != null && (row.fin < 0 || row.fin > 50))) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Invalid Score Input");
                alert.setHeaderText("Cannot save grades for " + row.studentName);
                alert.setContentText("Please enter valid numbers within range:\n• Attendance: 0 – 10\n• Quiz: 0 – 15\n• Assignment: 0 – 25\n• Final Exam: 0 – 50");
                alert.showAndWait();
                return;
            }
        }
        try {
            int saved = 0;
            for (GradeEntryRow row : gradeRows) {
                if (row.att == null && row.quiz == null && row.assign == null && row.fin == null) continue;
                double att   = row.att    != null ? row.att    : 0.0;
                double quiz  = row.quiz   != null ? row.quiz   : 0.0;
                double assgn = row.assign != null ? row.assign : 0.0;
                double fin   = row.fin    != null ? row.fin    : 0.0;

                TeacherDAO.saveOrUpdateScore(
                        row.studentId,
                        activeSubject.getSubjectId(),
                        currentTeacher.getTeacherId(),
                        activeSubject.getYear(),
                        activeSubject.getSemester(),
                        att, quiz, assgn, fin
                );
                saved++;
            }
            loadDashboardData();
            Alert ok = new Alert(Alert.AlertType.INFORMATION);
            ok.setTitle("Grades Saved");
            ok.setHeaderText(null);
            ok.setContentText("Saved " + saved + " student grade(s) and updated Semester Average, GPA, and Promotion status!");
            ok.showAndWait();
        } catch (SQLException e) {
            e.printStackTrace();
            Alert err = new Alert(Alert.AlertType.ERROR);
            err.setTitle("Database Error");
            err.setHeaderText("Failed to save grades");
            err.setContentText(e.getMessage());
            err.showAndWait();
        
        } catch (Exception e) {
            lblGradeStatus.setText("Save failed: " + e.getMessage());
        }
    }

    @FXML
    private void handleResetProfile() {
        if (currentTeacher == null) return;
        txtProfName.setText(currentTeacher.getFullName());
        txtProfEmail.setText(currentTeacher.getEmail());
        txtProfPhone.setText(currentTeacher.getPhone());
        lblProfileStatus.setText("");
    }

    @FXML
    private void handleUpdateProfile() {
        if (currentTeacher == null) return;
        try {
            TeacherDAO.updateTeacherContact(currentTeacher.getTeacherId(), txtProfPhone.getText().trim(), txtProfEmail.getText().trim());
            lblEmail.setText(txtProfEmail.getText().trim());
            lblPhone.setText(txtProfPhone.getText().trim());
            lblProfileStatus.setText("Changes saved!");
        } catch (SQLException e) {
            lblProfileStatus.setText("Error: " + e.getMessage());
        }
    }

    @FXML
    private void handleLogout() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/login.fxml"));
            Stage stage = (Stage) tblSubjects.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getInitials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
        return fullName.substring(0, Math.min(2, fullName.length())).toUpperCase();
    }

    // Row Model for Live Auto-Calculating Gradebook (Image 2 & 5)
    public static class GradeEntryRow {
        protected boolean hasInvalidInput;
		final int rowNum;
        final String studentId;
        final String studentName;
        Double att, quiz, assign, fin;

        final SimpleStringProperty totalText = new SimpleStringProperty("—");
        final SimpleStringProperty gradeText = new SimpleStringProperty("—");
        final SimpleStringProperty resultText = new SimpleStringProperty("Incomplete");

        public GradeEntryRow(int rowNum, String id, String name, Double att, Double quiz, Double assign, Double fin) {
            this.rowNum = rowNum;
            this.studentId = id;
            this.studentName = name;
            this.att = att;
            this.quiz = quiz;
            this.assign = assign;
            this.fin = fin;
            recalculate();
        }

        public boolean isComplete() {
            return att != null && quiz != null && assign != null && fin != null;
        }

        public void recalculate() {
            if (att == null && quiz == null && assign == null && fin == null) {
                totalText.set("-");
                gradeText.set("-");
                resultText.set("Pending");
                return;
            }
            double total = (att != null ? att : 0.0)
                         + (quiz != null ? quiz : 0.0)
                         + (assign != null ? assign : 0.0)
                         + (fin != null ? fin : 0.0);
            total = Math.round(total * 100.0) / 100.0;

            String grade = (total >= 85.0) ? "A" : (total >= 80.0) ? "B+" : (total >= 70.0) ? "B" :
                           (total >= 65.0) ? "C+" : (total >= 60.0) ? "C" : (total >= 50.0) ? "D" : "F";

            totalText.set(String.format("%.1f", total));
            gradeText.set(grade);
            resultText.set(total >= 50.0 ? "Pass" : "Fail");
        }
    }
    
    @FXML
    private void handleChangePassword() {
        if (currentTeacher == null) return;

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
            TeacherDAO dao = new TeacherDAO();
            boolean updated = dao.changePassword(currentTeacher.getUserId(), current, next);
            if (updated) {
                txtCurrentPass.clear();
                txtNewPass.clear();
                txtConfirmPass.clear();
                showPassMessage("Password updated successfully.", false);
            } else {
                showPassMessage("Current password is incorrect.", true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showPassMessage("Database error while updating password.", true);
        }
    }

    private void showPassMessage(String msg, boolean isError) {
        lblPassStatus.setText(msg);
        lblPassStatus.setStyle(isError ? "-fx-text-fill: #dc2626;" : "-fx-text-fill: #16a34a;");
    }

    
    @FXML private StackPane modalOverlay;

    @FXML
    public void openChangePasswordModal() {
        if (txtCurrentPass != null) txtCurrentPass.clear();
        if (txtNewPass != null) txtNewPass.clear();
        if (txtConfirmPass != null) txtConfirmPass.clear();
        if (lblPassStatus != null) lblPassStatus.setText("");

        if (modalOverlay != null) {
            modalOverlay.setVisible(true);
            modalOverlay.setManaged(true);
            modalOverlay.toFront();
        }
    }

    @FXML
    public void closeChangePasswordModal() {
        if (modalOverlay != null) {
            modalOverlay.setVisible(false);
            modalOverlay.setManaged(false);
        }
    }

}
