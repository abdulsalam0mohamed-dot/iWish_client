package com.mycompany.iwish_client;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class FriendWishlistController {

    private static final int MIN_AMOUNT = 100;
    private static final String ITEM_NAME = "Kindle Paperwhite";
    private static final String ITEM_SHORT_NAME = "Kindle";
    private static final String FRIEND_NAME = "Sara Adel";
    private static final String FRIEND_FIRST_NAME = "Sara";
    private static final int ITEM_PRICE = 6200;
    private static final int ITEM_COLLECTED = 4100;

    @FXML
    private TextField amountField;

    @FXML
    private Button chip100;
    @FXML
    private Button chip250;
    @FXML
    private Button chip500;
    @FXML
    private Button chip1000;

    @FXML
    private Button contributeButton;

    @FXML
    private VBox content;

    @FXML
    private StackPane confirmOverlay;

    @FXML
    private StackPane successOverlay;

    private List<Button> chips;

    // Nodes inside the confirm card (found by id in initialize)
    private Label confirmItem;
    private Label confirmFor;
    private Label confirmAmount;
    private Label confirmRemaining;
    private Button confirmYesButton;
    private Label successMessage;

    @FXML
    public void initialize() {
        initFriendHeader();       
        initRemoveFriend();       

        chips = List.of(chip100, chip250, chip500, chip1000);

        amountField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,7}") ? change : null));

        chip100.setOnAction(e -> amountField.setText("100"));
        chip250.setOnAction(e -> amountField.setText("250"));
        chip500.setOnAction(e -> amountField.setText("500"));
        chip1000.setOnAction(e -> amountField.setText("1000"));


        amountField.textProperty().addListener((obs, oldText, newText) -> refresh(newText));
        refresh(amountField.getText());

        confirmOverlay.setVisible(false);   // hidden until "Contribute" is clicked

        confirmItem = (Label) confirmOverlay.lookup("#confirmItem");
        confirmFor = (Label) confirmOverlay.lookup("#confirmFor");
        confirmAmount = (Label) confirmOverlay.lookup("#confirmAmount");
        confirmRemaining = (Label) confirmOverlay.lookup("#confirmRemaining");
        confirmYesButton = (Button) confirmOverlay.lookup("#confirmYesButton");
        Button backButton = (Button) confirmOverlay.lookup("#backButton");

        contributeButton.setOnAction(e -> openConfirm());
        backButton.setOnAction(e -> closeConfirm());
        confirmYesButton.setOnAction(e -> confirmContribution());


        successOverlay.setVisible(false);   // hidden until the contribution is confirmed

        successMessage = (Label) successOverlay.lookup("#successMessage");
        Button openChatButton = (Button) successOverlay.lookup("#openChatButton");
        Button backToListButton = (Button) successOverlay.lookup("#backToListButton");

openChatButton.setOnAction(e -> {
    closeSuccess();
    try {
        App.setRoot("secretGiftChat");
    } catch (IOException ex) {
        ex.printStackTrace();
    }
});
        backToListButton.setOnAction(e -> closeSuccess());
    }

    private void refresh(String text) {
        int amount = text.isEmpty() ? 0 : Integer.parseInt(text);

        if (amount > 0) {
            contributeButton.setText("Contribute " + money(amount));
        } else {
            contributeButton.setText("Contribute");
        }


        contributeButton.setDisable(amount < MIN_AMOUNT);

        for (Button chip : chips) {
            boolean selected = chip.getText().replace(",", "").equals(text);
            chip.getStyleClass().removeAll("chip-amount", "chip-amount-selected");
            chip.getStyleClass().add(selected ? "chip-amount-selected" : "chip-amount");
        }
    }

    private void openConfirm() {
        int amount = Integer.parseInt(amountField.getText());
        int stillNeededAfter = Math.max(0, ITEM_PRICE - ITEM_COLLECTED - amount);

        confirmItem.setText(ITEM_NAME);
        confirmFor.setText(FRIEND_NAME);
        confirmAmount.setText(money(amount));
        confirmRemaining.setText(money(stillNeededAfter));
        confirmYesButton.setText("Yes, chip in " + money(amount));

        content.setEffect(new BoxBlur(8, 8, 3));   // blur the screen behind
        confirmOverlay.setVisible(true);           // show the dark layer + card
    }

    private void closeConfirm() {
        confirmOverlay.setVisible(false);
        content.setEffect(null);                   // remove the blur
    }

    private void confirmContribution() {
        int amount = Integer.parseInt(amountField.getText());


        confirmOverlay.setVisible(false);          // hide the confirm card (blur stays)
        successMessage.setText(money(amount) + " added. You joined the secret chat for "
                + FRIEND_FIRST_NAME + "'s " + ITEM_SHORT_NAME + ".");
        successOverlay.setVisible(true);           // show the "You are in!" card
    }

    private void closeSuccess() {
        successOverlay.setVisible(false);
        content.setEffect(null);                   // remove the blur
    }

    private String money(int value) {
        return String.format(Locale.US, "E£%,d", value);
    }

        @FXML
private void goTochat() throws IOException {
    App.setRoot("chats");
}

    
    @FXML private Label friendAvatarText;
    @FXML private Label headerTitle;
    @FXML private Label subtitleLabel;
    @FXML private Label receiptTitle;
    @FXML private Label captionLabel;
    @FXML private MenuItem removeFriendItem;

    private String friendName;
    private String friendFirstName;

    private void initFriendHeader() {
        friendName = SelectedFriend.getName();
        if (friendName == null || friendName.isBlank()) friendName = "Friend";
        friendFirstName = friendName.trim().split("\\s+")[0];

        String birthdayText = "";
        String captionText = "HAPPY BIRTHDAY " + friendFirstName.toUpperCase();
        try {
            String b = SelectedFriend.getBirthday().trim();
            LocalDate birth = LocalDate.parse(b.substring(0, 10));
            LocalDate today = LocalDate.now();
            LocalDate next = birth.withYear(today.getYear());
            if (next.isBefore(today)) next = next.plusYears(1);
            long days = ChronoUnit.DAYS.between(today, next);
            if (days == 0) birthdayText = "birthday today";
            else if (days == 1) birthdayText = "birthday tomorrow";
            else birthdayText = "birthday in " + days + " days";
            captionText += " - " + next.format(
                    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)).toUpperCase();
        } catch (Exception e) {
        }

        if (friendAvatarText != null) friendAvatarText.setText(getInitials(friendName));
        if (headerTitle != null) headerTitle.setText(friendFirstName + "'s Wish List");
        if (receiptTitle != null) receiptTitle.setText(friendFirstName + "'s Wish List");
        if (captionLabel != null) captionLabel.setText(captionText);
        if (subtitleLabel != null) subtitleLabel.setText(birthdayText);
    }

    private void initRemoveFriend() {
        if (removeFriendItem != null) {
            removeFriendItem.setOnAction(e -> handleRemoveFriend());
        }
    }

    private void handleRemoveFriend() {
        int myId = UserSession.getUserId();
        int friendId = SelectedFriend.getId();
        if (friendId <= 0) return;

        boolean yes = RemoveFriendDialogController.confirm(
                content.getScene().getWindow(), friendName);
        if (!yes) return;

        Thread t = new Thread(() -> {
            String res = ClientConnection.removeFriend(myId, friendId);
            boolean ok = res != null && res.startsWith("REMOVE_FRIEND_SUCCESS");
            Platform.runLater(() -> {
                if (ok) {
                    try {
                        App.setRoot("friends");
                    } catch (IOException ex) {
                        ex.printStackTrace();
                    }
                } else {
                    Alert err = new Alert(Alert.AlertType.ERROR);
                    err.setTitle("Remove friend");
                    err.setHeaderText(null);
                    err.setContentText("Could not remove friend. Try again.");
                    err.getDialogPane().getStylesheets().add(
                            getClass().getResource("friends.css").toExternalForm());
                    err.showAndWait();
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }

    private String getInitials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        String s = parts[0].substring(0, 1);
        if (parts.length > 1) s += parts[1].substring(0, 1);
        else if (parts[0].length() > 1) s += parts[0].substring(1, 2);
        return s.toUpperCase();
    }
}