package com.sms.controller;

import com.sms.dao.AdminDAO;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class AdminPromotionsController {
    @FXML private ComboBox<String> yearCombo,semesterCombo,statusCombo;
    @FXML private TableView<AdminDAO.StandingRecord> standingTable;
    @FXML private TableColumn<AdminDAO.StandingRecord,String> idColumn,nameColumn,majorColumn,statusColumn,promoteColumn,repeatColumn;
    @FXML private TableColumn<AdminDAO.StandingRecord,Integer> yearColumn,semesterColumn;
    @FXML private TableColumn<AdminDAO.StandingRecord,Double> averageColumn,gpaColumn;
    private final AdminDAO dao=new AdminDAO();

    @FXML private void initialize(){
        idColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));nameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));majorColumn.setCellValueFactory(new PropertyValueFactory<>("majorName"));yearColumn.setCellValueFactory(new PropertyValueFactory<>("year"));semesterColumn.setCellValueFactory(new PropertyValueFactory<>("semester"));averageColumn.setCellValueFactory(new PropertyValueFactory<>("average"));gpaColumn.setCellValueFactory(new PropertyValueFactory<>("gpa"));statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        averageColumn.setCellFactory(c->new TableCell<>(){@Override protected void updateItem(Double n,boolean empty){super.updateItem(n,empty);setText(empty||n==null?"—":String.format("%.2f%%",n));}});
        gpaColumn.setCellFactory(c->new TableCell<>(){@Override protected void updateItem(Double n,boolean empty){super.updateItem(n,empty);setText(empty||n==null?"—":String.format("%.2f",n));}});
        statusColumn.setCellFactory(c->new TableCell<>(){@Override protected void updateItem(String value,boolean empty){super.updateItem(value,empty);setText(empty?null:value);setStyle(empty?"":statusStyle(value));}});
        installAction(promoteColumn,"Promote",this::promote);installAction(repeatColumn,"Repeat",this::repeat);
        yearCombo.setItems(FXCollections.observableArrayList("1","2","3","4"));yearCombo.setValue("1");semesterCombo.setItems(FXCollections.observableArrayList("1","2"));semesterCombo.setValue("1");
        statusCombo.setItems(FXCollections.observableArrayList("All","Eligible / Passed","Failed","In Progress","Promoted","Graduated"));statusCombo.setValue("All");
        yearCombo.valueProperty().addListener((o,a,b)->refresh());semesterCombo.valueProperty().addListener((o,a,b)->refresh());statusCombo.valueProperty().addListener((o,a,b)->refresh());
        refresh();
    }
    public void refresh(){if(standingTable==null)return;try{standingTable.setItems(FXCollections.observableArrayList(dao.getStandings(Integer.parseInt(yearCombo.getValue()),Integer.parseInt(semesterCombo.getValue()),statusValue())));}catch(Exception e){error("Could not load academic standings",e);}}
    @FXML private void handleRefresh(){refresh();}
    private String statusValue(){String s=statusCombo.getValue();if(s==null||s.equals("All"))return "ALL";if(s.equals("Eligible / Passed"))return "PASSED";if(s.equals("In Progress"))return "IN_PROGRESS";return s.toUpperCase();}
    @FXML private void handleBatchPromote(){int y=Integer.parseInt(yearCombo.getValue()),s=Integer.parseInt(semesterCombo.getValue());Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Advance all PASSED students in Year "+y+", Semester "+s+"? Year 4 / Semester 2 students will be marked GRADUATED.");c.setHeaderText("Batch promote eligible students");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{int count=dao.promotePassed(y,s);refresh();info(count+" student(s) promoted.");}catch(Exception e){error("Could not promote students",e);}}
    private void promote(AdminDAO.StandingRecord row){int y=Integer.parseInt(yearCombo.getValue()),s=Integer.parseInt(semesterCombo.getValue());Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Manually advance "+row.getFullName()+" from Year "+y+", Semester "+s+"?");c.setHeaderText("Individual promotion override");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.promoteOne(row.getStudentId(),y,s);refresh();}catch(Exception e){error("Could not promote student",e);}}
    private void repeat(AdminDAO.StandingRecord row){int y=Integer.parseInt(yearCombo.getValue()),s=Integer.parseInt(semesterCombo.getValue());Alert c=new Alert(Alert.AlertType.CONFIRMATION,"Keep "+row.getFullName()+" in Year "+y+", Semester "+s+" to repeat this term?");c.setHeaderText("Repeat term override");if(c.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;try{dao.keepForRepeat(row.getStudentId(),y,s);refresh();}catch(Exception e){error("Could not set repeat term",e);}}
    private void installAction(TableColumn<AdminDAO.StandingRecord,String> col,String title,java.util.function.Consumer<AdminDAO.StandingRecord> action){col.setCellFactory(c->new TableCell<>(){private final Button b=new Button(title);{b.getStyleClass().add(title.equals("Repeat")?"secondary-button":"primary-button");b.setOnAction(e->action.accept(getTableView().getItems().get(getIndex())));}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);setGraphic(empty?null:b);}});}
    private String statusStyle(String s){return switch(s==null?"":s.toUpperCase()){case "PASSED"->"-fx-text-fill:#047857;-fx-font-weight:bold;";case "FAILED"->"-fx-text-fill:#b91c1c;-fx-font-weight:bold;";case "PROMOTED"->"-fx-text-fill:#1d4ed8;-fx-font-weight:bold;";case "GRADUATED"->"-fx-text-fill:#6d28d9;-fx-font-weight:bold;";default->"-fx-text-fill:#b45309;-fx-font-weight:bold;";};}
    private void info(String m){Alert a=new Alert(Alert.AlertType.INFORMATION,m);a.setHeaderText(null);a.showAndWait();}private void error(String m,Exception e){Alert a=new Alert(Alert.AlertType.ERROR,m+"\n"+e.getMessage());a.setHeaderText("Promotion action failed");a.showAndWait();}
}
