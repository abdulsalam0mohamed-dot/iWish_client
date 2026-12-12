package com.mycompany.iwish_client;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

public class RegisterController implements Initializable {

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // TODO
    }

    @FXML
    private void goToSignIn() throws IOException {
        App.setRoot("signin");
    }
    
    @FXML
private void goToHome() throws IOException {
    App.setRoot("friends");
}


}