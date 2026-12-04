package com.sms.controller;

import com.sms.dao.AdminDAO;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class AdminCurriculumController {
    @FXML private TableView<AdminDAO.MajorRecord> majorTable;
    @FXML private TableColumn<AdminDAO.MajorRecord,Integer> majorIdColumn;
    @FXML private TableColumn<AdminDAO.MajorRecord,String> majorNameColumn;
    @FXML private TextField majorNameField;
    @FXML private ComboBox<AdminDAO.MajorRecord> subjectMajorCombo,majorFilter;
    @FXML private ComboBox<String> subjectYearFilter,subjectSemesterCombo;
    @FXML private TextField subjectNameField,subjectCreditsField,subjectYearField;
    @FXML private TableView<AdminDAO.SubjectRecord> subjectTable;
    @FXML private TableColumn<AdminDAO.SubjectRecord,Integer> subjectIdColumn,creditsColumn,yearColumn,semesterColumn;
    @FXML private TableColumn<AdminDAO.SubjectRecord,String> subjectNameColumn,subjectMajorColumn,editColumn,deleteColumn;
    private final AdminDAO dao=new AdminDAO();
    private AdminDAO.MajorRecord selectedMajor;
    private AdminDAO.SubjectRecord selectedSubject;
    private boolean loading;

    @FXML private void initialize(){
        majorIdColumn.setCellValueFactory(new PropertyValueFactory<>("majorId"));majorNameColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));
        subjectIdColumn.setCellValueFactory(new PropertyValueFactory<>("subjectId"));subjectNameColumn.setCellValueFactory(new PropertyValueFactory<>("subjectName"));subjectMajorColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));creditsColumn.setCellValueFactory(new PropertyValueFactory<>("credits"));yearColumn.setCellValueFactory(new PropertyValueFactory<>("year"));semesterColumn.setCellValueFactory(new PropertyValueFactory<>("semester"));
        installSubjectButton(editColumn,"Edit",this::editSubject);installSubjectButton(deleteColumn,"Delete",this::deleteSubject);
        majorTable.getSelectionModel().selectedItemProperty().addListener((o,a,m)->{if(m!=null){selectedMajor=m;majorNameField.setText(m.getMajorName());}});
        subjectTable.getSelectionModel().selectedItemProperty().addListener((o,a,s)->{if(s!=null)editSubject(s);});
        majorFilter.valueProperty().addListener((o,a,b)->refreshSubjects());subjectYearFilter.valueProperty().addListener((o,a,b)->refreshSubjects());
        subjectYearFilter.setItems(FXCollections.observableArrayList("All years","1","2","3","4"));subjectYearFilter.getSelectionModel().selectFirst();
        subjectSemesterCombo.setItems(FXCollections.observableArrayList("1","2"));subjectSemesterCombo.getSelectionModel().selectFirst();
        refresh();
    }
    public void refresh(){loading=true;try{var majors=FXCollections.<AdminDAO.MajorRecord>observableArrayList();majors.add(new AdminDAO.MajorRecord(0,"All majors"));majors.addAll(dao.getMajors());majorFilter.setItems(majors);majorFilter.getSelectionModel().selectFirst();subjectMajorCombo.setItems(FXCollections.observableArrayList(dao.getMajors()));majorTable.setItems(FXCollections.observableArrayList(dao.getMajors()));}catch(Exception e){error("Could not load curriculum",e);}finally{loading=false;}refreshSubjects();}
    private void refreshSubjects(){if(loading||subjectTable==null)return;AdminDAO.MajorRecord m=majorFilter.getValue();Integer mid=m==null||m.getMajorId()==0?null:m.getMajorId();String y=subjectYearFilter.getValue();try{subjectTable.setItems(FXCollections.observableArrayList(dao.getSubjects(mid,y==null||y.startsWith("All")?null:Integer.valueOf(y))));}catch(Exception e){error("Could not load subjects",e);}}
    @FXML private void handleAddMajor(){try{dao.addMajor(required(majorNameField,"Major name"));clearMajor();refresh();}catch(Exception e){error("Could not add major. Names must be unique.",e);}}
    @FXML private void handleUpdateMajor(){if(selectedMajor==null){warning("Select a major to rename.");return;}try{dao.updateMajor(selectedMajor.getMajorId(),required(majorNameField,"Major name"));clearMajor();refresh();}catch(Exception e){error("Could not rename major. Names must be unique.",e);}}
    @FXML private void handleDeleteMajor(){if(selectedMajor==null){warning("Select a major to delete.");return;}Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Delete "+selectedMajor.getMajorName()+"? A major used by students or subjects cannot be deleted.");c.setHeaderText("Delete major");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.deleteMajor(selectedMajor.getMajorId());clearMajor();refresh();}catch(Exception e){error("Reassign its students and subjects before deleting this major.",e);}}
    @FXML private void handleClearMajor(){clearMajor();}
    private void clearMajor(){selectedMajor=null;majorNameField.clear();majorTable.getSelectionModel().clearSelection();}

    @FXML private void handleAddSubject(){try{dao.addSubject(readSubject(0));clearSubject();refreshSubjects();}catch(IllegalArgumentException e){warning(e.getMessage());}catch(Exception e){error("Could not add subject.",e);}}
    @FXML private void handleSaveSubject(){if(selectedSubject==null){warning("Choose Edit for a subject first.");return;}try{dao.updateSubject(readSubject(selectedSubject.getSubjectId()));clearSubject();refreshSubjects();}catch(IllegalArgumentException e){warning(e.getMessage());}catch(Exception e){error("Could not save subject.",e);}}
    @FXML private void handleClearSubject(){clearSubject();}
    private AdminDAO.SubjectRecord readSubject(int id){AdminDAO.MajorRecord m=subjectMajorCombo.getValue();if(m==null)throw new IllegalArgumentException("Select a major.");return new AdminDAO.SubjectRecord(id,required(subjectNameField,"Subject name"),m.getMajorId(),m.getMajorName(),number(subjectCreditsField,"Credits",1,6),number(subjectYearField,"Year",1,4),number(subjectSemesterCombo.getValue(),"Semester",1,2));}
    private void editSubject(AdminDAO.SubjectRecord s){selectedSubject=s;subjectNameField.setText(s.getSubjectName());subjectMajorCombo.getItems().stream().filter(m->m.getMajorId()==s.getMajorId()).findFirst().ifPresent(subjectMajorCombo::setValue);subjectCreditsField.setText(String.valueOf(s.getCredits()));subjectYearField.setText(String.valueOf(s.getYear()));subjectSemesterCombo.setValue(String.valueOf(s.getSemester()));}
    private void deleteSubject(AdminDAO.SubjectRecord s){Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Delete "+s.getSubjectName()+"? This also removes teacher assignments and saved scores for this subject.");c.setHeaderText("Delete subject");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.deleteSubject(s.getSubjectId());if(selectedSubject==s)clearSubject();refreshSubjects();}catch(Exception e){error("Could not delete subject",e);}}
    private void clearSubject(){selectedSubject=null;subjectTable.getSelectionModel().clearSelection();subjectNameField.clear();subjectMajorCombo.getSelectionModel().clearSelection();subjectCreditsField.clear();subjectYearField.setText("1");subjectSemesterCombo.setValue("1");}
    private int number(TextField f,String name,int min,int max){return number(f.getText(),name,min,max);}private int number(String text,String name,int min,int max){try{int n=Integer.parseInt(text.trim());if(n<min||n>max)throw new NumberFormatException();return n;}catch(Exception e){throw new IllegalArgumentException(name+" must be from "+min+" to "+max+".");}}
    private String required(TextField f,String name){String v=f.getText()==null?"":f.getText().trim();if(v.isEmpty())throw new IllegalArgumentException(name+" is required.");return v;}
    private void installSubjectButton(TableColumn<AdminDAO.SubjectRecord,String> col,String text,java.util.function.Consumer<AdminDAO.SubjectRecord> action){col.setCellFactory(c->new TableCell<>(){private final Button b=new Button(text);{b.getStyleClass().add(text.equals("Delete")?"danger-button":"secondary-button");b.setOnAction(e->action.accept(getTableView().getItems().get(getIndex())));}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);setGraphic(empty?null:b);}});}
    private void warning(String m){Alert a=new Alert(Alert.AlertType.WARNING,m);a.setHeaderText("Check the form");a.showAndWait();}private void error(String m,Exception e){Alert a=new Alert(Alert.AlertType.ERROR,m+"\n"+e.getMessage());a.setHeaderText("Curriculum action failed");a.showAndWait();}
}
