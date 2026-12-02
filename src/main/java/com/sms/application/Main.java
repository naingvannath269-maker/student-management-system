package com.sms.application;

import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {

        primaryStage.setTitle("Student Management System");
        primaryStage.setWidth(1000);
        primaryStage.setHeight(700);

        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}