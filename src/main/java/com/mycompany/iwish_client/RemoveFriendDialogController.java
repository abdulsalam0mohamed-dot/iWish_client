package com.mycompany.iwish_client;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.BoxBlur;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Effect;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

public class RemoveFriendDialogController {

    @FXML private Label messageLabel;
    @FXML private Button removeButton;
    @FXML private Button cancelButton;

    private boolean confirmed = false;

    @FXML
    private void initialize() {
        removeButton.setOnAction(e -> close(true));
        cancelButton.setOnAction(e -> close(false));
    }

    private void close(boolean result) {
        confirmed = result;
        ((Stage) removeButton.getScene().getWindow()).close();
    }

  
    public static boolean confirm(Window owner, String friendName) {
        Parent ownerRoot = owner.getScene().getRoot();
        Effect oldEffect = ownerRoot.getEffect();

        try {
            FXMLLoader loader = new FXMLLoader(
                    RemoveFriendDialogController.class.getResource("removeFriendDialog.fxml"));
            Parent root = loader.load();
            RemoveFriendDialogController c = loader.getController();
            c.messageLabel.setText("Are you sure you want to remove " + friendName + "?");

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);

            Stage stage = new Stage();
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);  
            stage.initStyle(StageStyle.TRANSPARENT);     
            stage.setScene(scene);

          
            stage.setOnShown(ev -> {
                stage.setX(owner.getX() + (owner.getWidth() - stage.getWidth()) / 2);
                stage.setY(owner.getY() + (owner.getHeight() - stage.getHeight()) / 2);
            });

           
            ColorAdjust dim = new ColorAdjust();
            dim.setBrightness(-0.25);
            dim.setInput(new BoxBlur(10, 10, 3));
            ownerRoot.setEffect(dim);

            stage.showAndWait();
            return c.confirmed;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } finally {
            ownerRoot.setEffect(oldEffect);   
        }
    }
}