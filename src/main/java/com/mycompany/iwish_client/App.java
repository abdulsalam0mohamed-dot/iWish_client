package com.mycompany.iwish_client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;
    private static String currentPage = "";

@Override
public void start(Stage stage) throws IOException {
    currentPage = "signin";
    scene = new Scene(loadFXML("signin"), 1280, 800);
    stage.setTitle("i-Wish");
    stage.setScene(scene);
    stage.setResizable(false);
    stage.centerOnScreen();
    stage.show();
}

    static void setRoot(String fxml) throws IOException {
        setRoot(fxml, fxml);
    }

    // navPage = which sidebar item to highlight (e.g. secretGiftChat -> "chats")
    static void setRoot(String fxml, String navPage) throws IOException {
        currentPage = navPage;
        scene.setRoot(loadFXML(fxml));
    }

    public static String getCurrentPage() {
        return currentPage;
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        launch();
    }

}