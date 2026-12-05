package com.sms.controller;

import com.sms.dao.ScoreDAO;
import com.sms.dao.ScoreDAO.TeacherScoreRecord;
import com.sms.dao.ScoreDAO.TeachingSubject;
import com.sms.model.Grade;
import com.sms.model.Score;
import com.sms.model.User;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.text.DecimalFormat;
import java.util.List;

public class TeacherController {
    @FXML private Button logoutButton;
    @FXML private Label teacherNameLabel, classInfoLabel, selectedStudentLabel, previewLabel, messageLabel;
    @FXML private ComboBox<TeachingSubject> subjectCombo;
    @FXML private TextField attendanceField, quizField, assignmentField, semesterScoreField, finalExamField;
    @FXML private TableView<TeacherScoreRecord> classTable;
    @FXML private TableColumn<TeacherScoreRecord,String> studentIdColumn,studentNameColumn,gradeColumn,resultColumn;
    @FXML private TableColumn<TeacherScoreRecord,Double> attendanceColumn,quizColumn,assignmentColumn,semesterScoreColumn,finalExamColumn,totalColumn;

    private final ScoreDAO scoreDAO=new ScoreDAO();
    private User currentUser;
    private int teacherId=-1;
    private TeachingSubject selectedSubject;
    private TeacherScoreRecord selectedStudent;
    private boolean loading;

    @FXML private void initialize(){
        studentIdColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        studentNameColumn.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        attendanceColumn.setCellValueFactory(new PropertyValueFactory<>("attendance"));
        quizColumn.setCellValueFactory(new PropertyValueFactory<>("quiz"));
        assignmentColumn.setCellValueFactory(new PropertyValueFactory<>("assignment"));
        semesterScoreColumn.setCellValueFactory(new PropertyValueFactory<>("semesterScore"));
        finalExamColumn.setCellValueFactory(new PropertyValueFactory<>("finalExam"));
        totalColumn.setCellValueFactory(new PropertyValueFactory<>("total"));
        gradeColumn.setCellValueFactory(new PropertyValueFactory<>("letterGrade"));
        resultColumn.setCellValueFactory(new PropertyValueFactory<>("result"));
        for(TableColumn<TeacherScoreRecord,Double> column:List.of(attendanceColumn,quizColumn,assignmentColumn,semesterScoreColumn,finalExamColumn,totalColumn)){
            column.setCellFactory(c->new TableCell<>(){@Override protected void updateItem(Double n,boolean empty){super.updateItem(n,empty);setText(empty||n==null?"—":String.format("%.2f",n));}});
        }
        subjectCombo.valueProperty().addListener((o,oldValue,newValue)->{if(!loading){selectedSubject=newValue;loadClass();clearEntry();}});
        classTable.getSelectionModel().selectedItemProperty().addListener((o,oldValue,row)->{if(row!=null)selectStudent(row);});
        for(TextField field:List.of(attendanceField,quizField,assignmentField,semesterScoreField,finalExamField))field.textProperty().addListener((o,a,b)->updatePreview());
    }

    /** Called by LoginController immediately after the teacher FXML is loaded. */
    public void setTeacher(User user){
        currentUser=user;
        teacherNameLabel.setText(user==null?"Teacher":user.getUsername());
        try{
            if(user==null)throw new IllegalArgumentException("No teacher account was supplied.");
            teacherId=scoreDAO.getTeacherIdByUserId(user.getUserId());
            if(teacherId<0)throw new IllegalStateException("This login has no teacher profile. Ask an administrator to link one.");
            loading=true;subjectCombo.setItems(FXCollections.observableArrayList(scoreDAO.getAssignedSubjects(teacherId)));loading=false;
            if(subjectCombo.getItems().isEmpty()){
                classInfoLabel.setText("No subjects have been assigned to this teacher yet.");
                messageLabel.setText("Ask an administrator to assign your subjects.");
            }else subjectCombo.getSelectionModel().selectFirst();
        }catch(Exception e){loading=false;showError("Could not load teacher classes",e.getMessage());}
    }

    private void loadClass(){
        if(selectedSubject==null)return;
        classInfoLabel.setText(selectedSubject.getMajorName()+" — Year "+selectedSubject.getYear()+", Semester "+selectedSubject.getSemester());
        try{classTable.setItems(FXCollections.observableArrayList(scoreDAO.getClassScores(selectedSubject)));messageLabel.setText(classTable.getItems().isEmpty()?"No students are currently enrolled in this class.":"Select a student to enter or update scores.");}
        catch(Exception e){showError("Could not load class roster",e.getMessage());}
    }

    private void selectStudent(TeacherScoreRecord row){
        selectedStudent=row;selectedStudentLabel.setText(row.getStudentName()+" ("+row.getStudentId()+")");
        attendanceField.setText(value(row.getAttendance()));quizField.setText(value(row.getQuiz()));assignmentField.setText(value(row.getAssignment()));semesterScoreField.setText(value(row.getSemesterScore()));finalExamField.setText(value(row.getFinalExam()));
        updatePreview();
    }
    private String value(Double d){return d==null?"":new DecimalFormat("0.##").format(d);}

    @FXML private void handleSaveScore(){
        if(selectedSubject==null){showWarning("Select an assigned subject first.");return;}
        if(selectedStudent==null){showWarning("Select a student from the class list.");return;}
        try{
            Score score=new Score();score.setStudentId(selectedStudent.getStudentId());score.setSubjectId(selectedSubject.getSubjectId());score.setTeacherId(teacherId);score.setYear(selectedSubject.getYear());score.setSemester(selectedSubject.getSemester());
            score.setAttendance(readScore(attendanceField,"Attendance"));score.setQuiz(readScore(quizField,"Quiz"));score.setAssignment(readScore(assignmentField,"Assignment"));score.setSemesterScore(readScore(semesterScoreField,"Semester score"));score.setFinalExam(readScore(finalExamField,"Final exam"));
            double total=Math.round(Grade.calculateWeightedTotal(score.getAttendance(),score.getQuiz(),score.getAssignment(),score.getSemesterScore(),score.getFinalExam())*100.0)/100.0;
            score.setTotalScore(total);score.setLetterGrade(Grade.calculateLetterGrade(total));score.setResult(Grade.calculateResult(total));
            if(!scoreDAO.saveOrUpdateScore(score))throw new IllegalStateException("The database did not save the score.");
            String studentId=selectedStudent.getStudentId();loadClass();classTable.getItems().stream().filter(r->r.getStudentId().equals(studentId)).findFirst().ifPresent(r->classTable.getSelectionModel().select(r));
            messageLabel.setText("Saved. Total: "+String.format("%.2f",score.getTotalScore())+" | "+score.getLetterGrade()+" | "+score.getResult());
        }catch(IllegalArgumentException e){showWarning(e.getMessage());}catch(Exception e){showError("Could not save score",e.getMessage());}
    }
    private double readScore(TextField field,String name){try{double v=Double.parseDouble(field.getText().trim());if(!Double.isFinite(v)||v<0||v>100)throw new NumberFormatException();return v;}catch(Exception e){throw new IllegalArgumentException(name+" must be a number from 0 to 100.");}}
    @FXML private void handleClearEntry(){classTable.getSelectionModel().clearSelection();clearEntry();}
    private void clearEntry(){selectedStudent=null;selectedStudentLabel.setText("No student selected");attendanceField.clear();quizField.clear();assignmentField.clear();semesterScoreField.clear();finalExamField.clear();previewLabel.setText("Enter all five scores to preview the grade.");}
    private void updatePreview(){
        if(attendanceField==null||previewLabel==null)return;
        try{double a=readScore(attendanceField,"Attendance"),q=readScore(quizField,"Quiz"),as=readScore(assignmentField,"Assignment"),sem=readScore(semesterScoreField,"Semester score"),f=readScore(finalExamField,"Final exam");double total=Grade.calculateWeightedTotal(a,q,as,sem,f);previewLabel.setText(String.format("Weighted total %.2f  •  %s  •  %s",total,Grade.calculateLetterGrade(total),Grade.calculateResult(total)));}
        catch(IllegalArgumentException ignored){previewLabel.setText("Enter all five scores (0–100) to preview the grade.");}
    }
    @FXML private void handleRefresh(){loadClass();}
    @FXML private void handleLogout(){try{Parent root=FXMLLoader.load(getClass().getResource("/view/login.fxml"));Stage stage=(Stage)logoutButton.getScene().getWindow();stage.setScene(new Scene(root));stage.setTitle("Student Management System");stage.centerOnScreen();stage.show();}catch(Exception e){showError("Could not return to login",e.getMessage());}}
    private void showWarning(String m){Alert a=new Alert(Alert.AlertType.WARNING,m);a.setHeaderText("Check score entry");a.showAndWait();}
    private void showError(String m,String detail){Alert a=new Alert(Alert.AlertType.ERROR,m+(detail==null?"":"\n\n"+detail));a.setHeaderText("Teacher action failed");a.showAndWait();}
}
