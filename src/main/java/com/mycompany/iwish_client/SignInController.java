package com.mycompany.iwish_client;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class SignInController implements Initializable {

    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
    }

    @FXML
    private void goToReg() throws IOException {
        App.setRoot("Register");
    }

    @FXML
    private void goToHome() throws IOException {
        String username = txtUsername.getText();
        String password = txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            if (lblError != null) lblError.setText("Please enter username and password.");
            return;
        }

        String response = ClientConnection.login(username, password);

        if (response != null && response.startsWith("LOGIN_SUCCESS")) {
            String[] parts = response.split("\\|");
            int userId = Integer.parseInt(parts[1]);
            String name = parts[2];

            App.currentUserId = userId;
            UserSession.set(userId, name);   

            App.setRoot("friends");
        } else {
            if (lblError != null) lblError.setText("Invalid credentials.");
        }
    }
}