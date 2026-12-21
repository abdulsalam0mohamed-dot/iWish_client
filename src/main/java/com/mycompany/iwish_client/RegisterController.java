package com.mycompany.iwish_client;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class RegisterController implements Initializable {

    @FXML private TextField txtUsername;
    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtConfirmPassword;
    @FXML private TextField txtName;
    @FXML private DatePicker dpBirthday;
    @FXML private Label lblMessage;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
    }

    @FXML
    private void goToSignIn() throws IOException {
        App.setRoot("signin");
    }
    
    @FXML
    private void goToHome() throws IOException {
        String username = txtUsername.getText();
        String email = txtEmail.getText();
        String password = txtPassword.getText();
        String confirmPassword=txtConfirmPassword.getText();
        String name = txtName.getText();
        String birthday = (dpBirthday.getValue() != null) ? dpBirthday.getValue().toString() : "";

        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || name.isEmpty() || birthday.isEmpty()) {
            if (lblMessage != null) lblMessage.setText("Please fill all fields.");
            return;
        }
        if(password.length()<8){
        if (lblMessage != null) lblMessage.setText("Please enter 8 or more digits password .");
        return;
        }
        if(!password.equals(confirmPassword)){
        if (lblMessage != null) lblMessage.setText("password and confirmation are mismatched .");
        return;
        }

        String response = ClientConnection.signup(username, email, password, name, birthday);

        if (response != null && response.startsWith("SIGNUP_SUCCESS")) {
            if (lblMessage != null) lblMessage.setText("Signup successful! Please sign in.");
            App.setRoot("signin");
        } else {
            if (lblMessage != null) lblMessage.setText("Username or Email already exists.");
        }
    }
}