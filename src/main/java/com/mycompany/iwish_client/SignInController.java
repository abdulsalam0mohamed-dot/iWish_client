package com.mycompany.iwish_client;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

public class SignInController implements Initializable {

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // TODO
    }

    @FXML
    private void goToReg() throws IOException {
        App.setRoot("Register");
    }
    @FXML
    private void goToHome() throws IOException {
        App.setRoot("friends");
    }
}