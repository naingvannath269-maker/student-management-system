package com.sms.controller;

import com.sms.dao.AdminDAO;
import com.sms.model.Student;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class AdminStudentsController {
    @FXML private TextField searchField, studentIdField, studentPasswordField, studentNameField, studentPhoneField, studentEmailField, studentYearField, studentSemesterField;
    @FXML private ComboBox<AdminDAO.MajorRecord> majorFilter, studentMajorCombo;
    @FXML private ComboBox<String> yearFilter, semesterFilter, studentGenderCombo;
    @FXML private DatePicker studentDobPicker;
    @FXML private TableView<Student> studentTable;
    @FXML private TableColumn<Student,String> idColumn,nameColumn,genderColumn,dobColumn,majorColumn,phoneColumn,emailColumn;
    @FXML private TableColumn<Student,Integer> yearColumn,semesterColumn;
    @FXML private TableColumn<Student,String> editColumn,deleteColumn;

    private final AdminDAO dao=new AdminDAO();
    private Student selected;
    private boolean loading;

    @FXML private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        genderColumn.setCellValueFactory(new PropertyValueFactory<>("gender"));
        dobColumn.setCellValueFactory(cell->new javafx.beans.property.SimpleStringProperty(DateInputSupport.format(cell.getValue().getDateOfBirth())));
        majorColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));
        yearColumn.setCellValueFactory(new PropertyValueFactory<>("currentYear"));
        semesterColumn.setCellValueFactory(new PropertyValueFactory<>("currentSemester"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        installRowButton(editColumn,"Edit",this::editStudent);
        installRowButton(deleteColumn,"Delete",this::deleteStudent);
        DateInputSupport.configure(studentDobPicker);
        studentGenderCombo.setItems(FXCollections.observableArrayList("Female","Male","Other"));
        yearFilter.setItems(FXCollections.observableArrayList("All years","1","2","3","4"));yearFilter.getSelectionModel().selectFirst();
        semesterFilter.setItems(FXCollections.observableArrayList("All semesters","1","2"));semesterFilter.getSelectionModel().selectFirst();
        searchField.textProperty().addListener((o,a,b)->refreshTable());
        majorFilter.valueProperty().addListener((o,a,b)->refreshTable());
        yearFilter.valueProperty().addListener((o,a,b)->refreshTable());
        semesterFilter.valueProperty().addListener((o,a,b)->refreshTable());
        studentTable.getSelectionModel().selectedItemProperty().addListener((o,a,s)->{if(s!=null)editStudent(s);});
        refresh();
    }

    public void refresh() {
        loading=true;
        try {
            var majors=FXCollections.<AdminDAO.MajorRecord>observableArrayList();
            majors.add(new AdminDAO.MajorRecord(0,"All majors"));majors.addAll(dao.getMajors());
            majorFilter.setItems(majors);majorFilter.getSelectionModel().selectFirst();
            studentMajorCombo.setItems(FXCollections.observableArrayList(dao.getMajors()));
        } catch(Exception e){error("Could not load student filters",e);} finally {loading=false;}
        refreshTable();
    }

    private void refreshTable(){if(loading||studentTable==null)return;try{
        AdminDAO.MajorRecord m=majorFilter.getValue();Integer major=m==null||m.getMajorId()==0?null:m.getMajorId();
        studentTable.setItems(FXCollections.observableArrayList(dao.getStudents(searchField.getText(),major,numberFilter(yearFilter.getValue()),numberFilter(semesterFilter.getValue()))));
    }catch(Exception e){error("Could not load student records",e);}}
    private Integer numberFilter(String value){return value==null||value.startsWith("All")?null:Integer.valueOf(value);}

    public void prepareNewStudent(){clearForm();studentIdField.requestFocus();}
    @FXML private void handleAdd(){try{
        Student s=readForm();String password=required(studentPasswordField,"Initial password");dao.addStudent(s,password);clearForm();refreshTable();info("Student account created. Username is the student ID.");
    }catch(IllegalArgumentException e){warning(e.getMessage());}catch(Exception e){error("Could not create student. Check the student ID, password, and selected major.",e);}}
    @FXML private void handleSave(){if(selected==null){warning("Choose Edit for a student first.");return;}try{
        Student s=readForm();s.setStudentId(selected.getStudentId());s.setUserId(selected.getUserId());dao.updateStudent(s,studentPasswordField.getText());clearForm();refreshTable();info("Student record saved.");
    }catch(IllegalArgumentException e){warning(e.getMessage());}catch(Exception e){error("Could not save student record.",e);}}
    @FXML private void handleClear(){clearForm();studentTable.getSelectionModel().clearSelection();}

    private Student readForm(){String id=required(studentIdField,"Student ID"),name=required(studentNameField,"Full name");
        AdminDAO.MajorRecord major=studentMajorCombo.getValue();if(major==null)throw new IllegalArgumentException("Select a major.");
        int year=number(studentYearField,"Year",1,4),sem=number(studentSemesterField,"Semester",1,2);LocalDate dob;
        try{dob=DateInputSupport.read(studentDobPicker);}catch(DateTimeParseException e){throw new IllegalArgumentException("Enter a valid date as dd/MM/yyyy, such as 21/03/2005.");}
        Student s=new Student();s.setStudentId(id);s.setFullName(name);s.setMajorId(major.getMajorId());s.setMajorName(major.getMajorName());s.setDateOfBirth(dob);s.setGender(studentGenderCombo.getValue());s.setPhone(studentPhoneField.getText().trim());s.setEmail(studentEmailField.getText().trim());s.setCurrentYear(year);s.setCurrentSemester(sem);return s;
    }
    private void editStudent(Student s){selected=s;studentIdField.setText(s.getStudentId());studentIdField.setDisable(true);studentPasswordField.clear();studentPasswordField.setPromptText("Leave blank to keep password");studentNameField.setText(s.getFullName());studentMajorCombo.getItems().stream().filter(m->m.getMajorId()==s.getMajorId()).findFirst().ifPresent(studentMajorCombo::setValue);studentDobPicker.setValue(s.getDateOfBirth());studentGenderCombo.setValue(s.getGender());studentPhoneField.setText(s.getPhone());studentEmailField.setText(s.getEmail());studentYearField.setText(String.valueOf(s.getCurrentYear()));studentSemesterField.setText(String.valueOf(s.getCurrentSemester()));}
    private void deleteStudent(Student s){Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Delete "+s.getFullName()+"? Their login, scores, and semester results will also be deleted.");confirm.setHeaderText("Delete student");if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.deleteStudent(s.getStudentId());if(selected==s)clearForm();refreshTable();}catch(Exception e){error("Could not delete student",e);}}
    private void clearForm(){selected=null;studentTable.getSelectionModel().clearSelection();studentIdField.clear();studentIdField.setDisable(false);studentPasswordField.clear();studentPasswordField.setPromptText("Required for new student; otherwise optional reset");studentNameField.clear();studentMajorCombo.getSelectionModel().clearSelection();studentDobPicker.setValue(null);studentGenderCombo.getSelectionModel().clearSelection();studentPhoneField.clear();studentEmailField.clear();studentYearField.setText("1");studentSemesterField.setText("1");}
    private void installRowButton(TableColumn<Student,String> col,String title,java.util.function.Consumer<Student> action){col.setCellFactory(c->new TableCell<>(){private final Button b=new Button(title);{b.getStyleClass().add(title.equals("Delete")?"danger-button":"secondary-button");b.setOnAction(e->{Student s=getTableView().getItems().get(getIndex());action.accept(s);});}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);setGraphic(empty?null:b);}});}
    private int number(TextField f,String label,int min,int max){try{int n=Integer.parseInt(f.getText().trim());if(n<min||n>max)throw new NumberFormatException();return n;}catch(Exception e){throw new IllegalArgumentException(label+" must be between "+min+" and "+max+".");}}
    private String required(TextField f,String name){String s=f.getText()==null?"":f.getText().trim();if(s.isEmpty())throw new IllegalArgumentException(name+" is required.");return s;}
    private void info(String m){Alert a=new Alert(Alert.AlertType.INFORMATION,m);a.setHeaderText(null);a.showAndWait();}
    private void warning(String m){Alert a=new Alert(Alert.AlertType.WARNING,m);a.setHeaderText("Check the form");a.showAndWait();}
    private void error(String m,Exception e){Alert a=new Alert(Alert.AlertType.ERROR,m+"\n"+e.getMessage());a.setHeaderText("Student action failed");a.showAndWait();}
}
