package com.mycompany.iwish_client;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ChatsController {

    // everything behind the pop-up (this is the part we blur)
    @FXML
    private VBox content;

    // conversation list on the left
    @FXML
    private VBox conversationList;
    @FXML
    private TextField searchField;
    @FXML
    private Button newGroupButton;

    // the open chat on the right
    @FXML
    private Label threadName;
    @FXML
    private Button viewWishListButton;
    @FXML
    private Button moreButton;
    @FXML
    private ScrollPane messagesScroll;
    @FXML
    private VBox messagesBox;
    @FXML
    private TextField messageField;
    @FXML
    private Button attachButton;
    @FXML
    private Button emojiButton;
    @FXML
    private Button sendButton;

    // the "New gift group" pop-up (included from newGiftGroup.fxml)
    @FXML
    private StackPane newGiftGroupOverlay;

    private NewGiftGroupPopup newGiftGroupPopup;

    @FXML
    public void initialize() {
        newGiftGroupPopup = new NewGiftGroupPopup(newGiftGroupOverlay, content);
    }

    @FXML
    private void openNewGiftGroup() {
        newGiftGroupPopup.show();
    }

    @FXML
    private void openSecretChat() throws IOException {
        // keep "Chats" highlighted in the sidebar
        App.setRoot("secretGiftChat", "chats");
    }

    @FXML
    private void openFriendWishList() {
        try {
            App.setRoot("friendWishlist", "friends");
        } catch (Exception ex) {
            // friendWishlist.fxml lives on another branch until we merge
            System.out.println("friendWishlist screen is not available yet");
        }
    }

    /** Adds my message as a green bubble on the right (server sending comes later). */
    @FXML
    private void sendMessage() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.setMaxWidth(420);
        bubble.getStyleClass().add("bubble-me");

        Label time = new Label(LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")));
        time.getStyleClass().add("msg-time");

        VBox message = new VBox(4, bubble, time);
        message.setAlignment(Pos.CENTER_RIGHT);
        messagesBox.getChildren().add(message);

        messageField.clear();
        messagesScroll.layout();
        messagesScroll.setVvalue(1.0);
    }
}
