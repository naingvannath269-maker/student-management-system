package com.sms.controller;

import com.sms.dao.AdminDAO;
import com.sms.model.Student;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

public class AdminDashboardController {
    @FXML private Label studentCountLabel;
    @FXML private Label teacherCountLabel;
    @FXML private Label subjectCountLabel;
    @FXML private Label readyCountLabel;
    @FXML private TableView<AdminDAO.MajorSummary> departmentTable;
    @FXML private TableColumn<AdminDAO.MajorSummary,String> departmentColumn;
    @FXML private TableColumn<AdminDAO.MajorSummary,Integer> departmentCountColumn;
    @FXML private TableView<Student> recentTable;
    @FXML private TableColumn<Student,String> recentIdColumn;
    @FXML private TableColumn<Student,String> recentNameColumn;
    @FXML private TableColumn<Student,String> recentMajorColumn;
    @FXML private TableColumn<Student,String> recentTermColumn;

    private final AdminDAO dao = new AdminDAO();
    private Runnable addStudentAction = () -> {};
    private Runnable assignTeacherAction = () -> {};
    private Runnable reviewPromotionsAction = () -> {};

    @FXML private void initialize() {
        departmentColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));
        departmentCountColumn.setCellValueFactory(new PropertyValueFactory<>("studentCount"));
        recentIdColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        recentNameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        recentMajorColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));
        recentTermColumn.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                "Year " + cell.getValue().getCurrentYear() + " / Semester " + cell.getValue().getCurrentSemester()));
        refresh();
    }

    public void setQuickActions(Runnable addStudent, Runnable assignTeacher, Runnable reviewPromotions) {
        addStudentAction = addStudent; assignTeacherAction = assignTeacher; reviewPromotionsAction = reviewPromotions;
    }
    public void refresh() {
        try {
            AdminDAO.DashboardSummary s=dao.getDashboardSummary();
            studentCountLabel.setText(String.valueOf(s.getStudents()));
            teacherCountLabel.setText(String.valueOf(s.getTeachers()));
            subjectCountLabel.setText(String.valueOf(s.getSubjects()));
            readyCountLabel.setText(String.valueOf(s.getReady()));
            departmentTable.setItems(FXCollections.observableArrayList(dao.getDepartmentBreakdown()));
            recentTable.setItems(FXCollections.observableArrayList(dao.getRecentStudents(8)));
        } catch (Exception e) { showError("Could not refresh dashboard",e); }
    }
    @FXML private void handleAddStudent(){addStudentAction.run();}
    @FXML private void handleAssignTeacher(){assignTeacherAction.run();}
    @FXML private void handleReviewPromotions(){reviewPromotionsAction.run();}
    private void showError(String message,Exception e){Alert a=new Alert(Alert.AlertType.ERROR,message+"\n"+e.getMessage());a.setHeaderText("Dashboard error");a.showAndWait();}
}
