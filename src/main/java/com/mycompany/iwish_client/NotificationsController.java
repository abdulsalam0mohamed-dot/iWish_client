package com.mycompany.iwish_client;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

public class NotificationsController {

    // everything behind the pop-up (this is the part we blur)
    @FXML
    private VBox content;

    @FXML
    private Label summaryLabel;
    @FXML
    private Button markAllReadButton;
    @FXML
    private Label newTag;

    // red "unread" dots next to the new notifications
    @FXML
    private Circle newDot1;
    @FXML
    private Circle newDot2;
    @FXML
    private Circle newDot3;

    @FXML
    private HBox lampBoughtRow;
    @FXML
    private StackPane lampVideoThumb;

    // friend request buttons
    @FXML
    private HBox requestActions;
    @FXML
    private Button acceptButton;
    @FXML
    private Button declineButton;

    // "What you get notified about" switches
    @FXML
    private ToggleButton wishBoughtSwitch;
    @FXML
    private ToggleButton itemCompleteSwitch;
    @FXML
    private ToggleButton friendRequestsSwitch;
    @FXML
    private ToggleButton secretChatsSwitch;

    // the "gift bought" video pop-up (included from giftBought.fxml)
    @FXML
    private StackPane giftBoughtOverlay;

    private GiftVideoPopup giftVideoPopup;

    @FXML
    public void initialize() {
        giftVideoPopup = new GiftVideoPopup(giftBoughtOverlay, content);
    }

    @FXML
    private void openGiftVideo() {
        giftVideoPopup.show();
    }

    @FXML
    private void markAllAsRead() {
        newDot1.setVisible(false);
        newDot2.setVisible(false);
        newDot3.setVisible(false);
        summaryLabel.setText("All caught up - 6 in the last week");
        markAllReadButton.setDisable(true);
    }

    @FXML
    private void acceptRequest() {
        // TODO: tell the server. For now just show the result.
        replaceRequestButtons("You are now friends 🎉");
    }

    @FXML
    private void declineRequest() {
        // TODO: tell the server. For now just show the result.
        replaceRequestButtons("Request declined");
    }

    private void replaceRequestButtons(String text) {
        Label result = new Label(text);
        result.getStyleClass().add("notif-time");
        requestActions.getChildren().setAll(result);
    }
}
