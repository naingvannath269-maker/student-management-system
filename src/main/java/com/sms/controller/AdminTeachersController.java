package com.sms.controller;

import com.sms.dao.AdminDAO;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class AdminTeachersController {
    @FXML private TextField usernameField,passwordField,nameField,phoneField,emailField;
    @FXML private ComboBox<AdminDAO.TeacherRecord> teacherCombo;
    @FXML private ComboBox<AdminDAO.SubjectRecord> subjectCombo;
    @FXML private TableView<AdminDAO.TeacherRecord> teacherTable;
    @FXML private TableColumn<AdminDAO.TeacherRecord,Integer> idColumn,assignedColumn;
    @FXML private TableColumn<AdminDAO.TeacherRecord,String> usernameColumn,nameColumn,phoneColumn,emailColumn,editColumn,deleteColumn;
    @FXML private TableView<AdminDAO.CourseAssignmentRecord> assignmentTable;
    @FXML private TableColumn<AdminDAO.CourseAssignmentRecord,String> assignedTeacherColumn,assignedSubjectColumn,assignedMajorColumn,removeColumn;
    @FXML private TableColumn<AdminDAO.CourseAssignmentRecord,Integer> assignedYearColumn,assignedSemesterColumn,assignedCreditsColumn;
    private final AdminDAO dao=new AdminDAO();
    private AdminDAO.TeacherRecord selected;
    private AdminDAO.CourseAssignmentRecord selectedAssignment;

    @FXML private void initialize(){
        idColumn.setCellValueFactory(new PropertyValueFactory<>("teacherId"));usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));nameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));assignedColumn.setCellValueFactory(new PropertyValueFactory<>("assignedCount"));
        installTeacherButton(editColumn,"Edit",this::editTeacher);installTeacherButton(deleteColumn,"Delete",this::deleteTeacher);
        assignedTeacherColumn.setCellValueFactory(new PropertyValueFactory<>("teacherName"));assignedSubjectColumn.setCellValueFactory(new PropertyValueFactory<>("subjectName"));assignedMajorColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));assignedCreditsColumn.setCellValueFactory(new PropertyValueFactory<>("credits"));assignedYearColumn.setCellValueFactory(new PropertyValueFactory<>("year"));assignedSemesterColumn.setCellValueFactory(new PropertyValueFactory<>("semester"));
        installAssignmentButton(removeColumn);
        teacherTable.getSelectionModel().selectedItemProperty().addListener((o,a,t)->{if(t!=null)editTeacher(t);});
        assignmentTable.getSelectionModel().selectedItemProperty().addListener((o,a,x)->{selectedAssignment=x;if(x!=null){teacherCombo.getItems().stream().filter(t->t.getTeacherId()==x.getTeacherId()).findFirst().ifPresent(teacherCombo::setValue);subjectCombo.getItems().stream().filter(s->s.getSubjectId()==x.getSubjectId()).findFirst().ifPresent(subjectCombo::setValue);}});
        refresh();
    }
    public void refresh(){try{selectedAssignment=null;teacherTable.setItems(FXCollections.observableArrayList(dao.getTeachers()));teacherCombo.setItems(FXCollections.observableArrayList(dao.getTeachers()));subjectCombo.setItems(FXCollections.observableArrayList(dao.getSubjects(null,null)));assignmentTable.getSelectionModel().clearSelection();assignmentTable.setItems(FXCollections.observableArrayList(dao.getAssignments()));}catch(Exception e){error("Could not load teacher and assignment data",e);}}
    public void prepareAssignment(){if(!teacherCombo.getItems().isEmpty())teacherCombo.getSelectionModel().selectFirst();subjectCombo.requestFocus();}
    @FXML private void handleAdd(){try{AdminDAO.TeacherRecord t=readForm(0,0);String pw=required(passwordField,"Initial password");dao.addTeacher(t,pw);clearForm();refresh();info("Teacher account created.");}catch(IllegalArgumentException e){warning(e.getMessage());}catch(Exception e){error("Could not create teacher. Username must be unique.",e);}}
    @FXML private void handleSave(){if(selected==null){warning("Choose Edit for a teacher first.");return;}try{dao.updateTeacher(readForm(selected.getTeacherId(),selected.getUserId()),passwordField.getText());clearForm();refresh();info("Teacher record saved.");}catch(IllegalArgumentException e){warning(e.getMessage());}catch(Exception e){error("Could not save teacher. Username must be unique.",e);}}
    @FXML private void handleClear(){clearForm();teacherTable.getSelectionModel().clearSelection();}
    @FXML private void handleAssign(){AdminDAO.TeacherRecord t=teacherCombo.getValue();AdminDAO.SubjectRecord s=subjectCombo.getValue();if(t==null||s==null){warning("Select both a teacher and a subject.");return;}try{dao.assignSubject(t.getTeacherId(),s.getSubjectId());refresh();}catch(Exception e){error("Could not assign subject",e);}}
    @FXML private void handleUpdateAssignment(){AdminDAO.TeacherRecord t=teacherCombo.getValue();AdminDAO.SubjectRecord s=subjectCombo.getValue();if(selectedAssignment==null){warning("Select an assignment row to edit first.");return;}if(t==null||s==null){warning("Choose the teacher and subject for this assignment.");return;}try{dao.updateSubjectAssignment(selectedAssignment.getTeacherId(),selectedAssignment.getSubjectId(),t.getTeacherId(),s.getSubjectId());refresh();info("Teacher subject assignment updated.");}catch(Exception e){error("Could not update assignment. This teacher may already have that subject.",e);}}
    @FXML private void handleUnassign(){AdminDAO.CourseAssignmentRecord a=assignmentTable.getSelectionModel().getSelectedItem();if(a==null){warning("Select an assigned subject to remove.");return;}unassign(a);}
    private void unassign(AdminDAO.CourseAssignmentRecord a){Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Remove "+a.getSubjectName()+" from "+a.getTeacherName()+"?");c.setHeaderText("Remove subject assignment");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.unassignSubject(a.getTeacherId(),a.getSubjectId());refresh();}catch(Exception e){error("Could not remove assignment",e);}}
    private AdminDAO.TeacherRecord readForm(int teacherId,int userId){return new AdminDAO.TeacherRecord(teacherId,userId,required(usernameField,"Username"),required(nameField,"Full name"),phoneField.getText().trim(),emailField.getText().trim(),0);}
    private void editTeacher(AdminDAO.TeacherRecord t){selected=t;usernameField.setText(t.getUsername());passwordField.clear();passwordField.setPromptText("Leave blank to keep current password");nameField.setText(t.getFullName());phoneField.setText(t.getPhone());emailField.setText(t.getEmail());}
    private void deleteTeacher(AdminDAO.TeacherRecord t){Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Delete "+t.getFullName()+"? This also removes the login and assigned subjects.");c.setHeaderText("Delete teacher");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.deleteTeacher(t.getUserId());clearForm();refresh();}catch(Exception e){error("Could not delete teacher. Saved scores may still refer to this teacher.",e);}}
    private void clearForm(){selected=null;usernameField.clear();passwordField.clear();passwordField.setPromptText("Required for new teacher; otherwise optional reset");nameField.clear();phoneField.clear();emailField.clear();}
    private void installTeacherButton(TableColumn<AdminDAO.TeacherRecord,String> col,String title,java.util.function.Consumer<AdminDAO.TeacherRecord> action){col.setCellFactory(c->new TableCell<>(){private final Button b=new Button(title);{b.getStyleClass().add(title.equals("Delete")?"danger-button":"secondary-button");b.setOnAction(e->action.accept(getTableView().getItems().get(getIndex())));}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);setGraphic(empty?null:b);}});}
    private void installAssignmentButton(TableColumn<AdminDAO.CourseAssignmentRecord,String> col){col.setCellFactory(c->new TableCell<>(){private final Button b=new Button("Remove");{b.getStyleClass().add("danger-button");b.setOnAction(e->unassign(getTableView().getItems().get(getIndex())));}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);setGraphic(empty?null:b);}});}
    private String required(TextField f,String n){String x=f.getText()==null?"":f.getText().trim();if(x.isEmpty())throw new IllegalArgumentException(n+" is required.");return x;}
    private void info(String m){Alert a=new Alert(Alert.AlertType.INFORMATION,m);a.setHeaderText(null);a.showAndWait();}private void warning(String m){Alert a=new Alert(Alert.AlertType.WARNING,m);a.setHeaderText("Check the form");a.showAndWait();}private void error(String m,Exception e){Alert a=new Alert(Alert.AlertType.ERROR,m+"\n"+e.getMessage());a.setHeaderText("Teacher action failed");a.showAndWait();}
}
