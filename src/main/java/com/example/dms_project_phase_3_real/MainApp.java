package com.example.dms_project_phase_3_real;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX application entry point.
 *
 * Phase 4 difference:
 *  - No text-file loading here. All data now comes from an SQLite database.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                MainApp.class.getResource("app.fxml")
        );

        Scene scene = new Scene(loader.load());
        stage.setTitle("Runescape Item Database - Phase 4 (SQLite)");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
