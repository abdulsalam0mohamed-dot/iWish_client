package com.mycompany.iwish_client;

import java.util.List;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class FriendWishlistController {

    private static final int MIN_AMOUNT = 100;

    // The selected item (hard-coded for now; later this will come from the server)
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

    // The whole screen content (this is what we blur)
    @FXML
    private VBox content;

    // The dark layer + "Confirm your contribution" card (included from confirmContribution.fxml)
    @FXML
    private StackPane confirmOverlay;

    // The dark layer + "You are in!" card (included from contributionSuccess.fxml)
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
        chips = List.of(chip100, chip250, chip500, chip1000);

        // The amount field accepts digits only (up to 7 digits)
        amountField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,7}") ? change : null));

        // Each chip writes its amount into the field
        chip100.setOnAction(e -> amountField.setText("100"));
        chip250.setOnAction(e -> amountField.setText("250"));
        chip500.setOnAction(e -> amountField.setText("500"));
        chip1000.setOnAction(e -> amountField.setText("1000"));

        // Whenever the amount changes (chip click or typing), refresh the screen
        amountField.textProperty().addListener((obs, oldText, newText) -> refresh(newText));
        refresh(amountField.getText());

        // ----- Confirm card -----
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

        // ----- Success card ("You are in!") -----
        successOverlay.setVisible(false);   // hidden until the contribution is confirmed

        successMessage = (Label) successOverlay.lookup("#successMessage");
        Button openChatButton = (Button) successOverlay.lookup("#openChatButton");
        Button backToListButton = (Button) successOverlay.lookup("#backToListButton");

        openChatButton.setOnAction(e -> {
            // TODO: open the secret chat screen, e.g. App.setRoot("chats");
            closeSuccess();
        });
        backToListButton.setOnAction(e -> closeSuccess());
    }

    private void refresh(String text) {
        int amount = text.isEmpty() ? 0 : Integer.parseInt(text);

        // "Contribute E£500" (Locale.US keeps normal digits and commas)
        if (amount > 0) {
            contributeButton.setText("Contribute " + money(amount));
        } else {
            contributeButton.setText("Contribute");
        }

        // Minimum contribution is E£100
        contributeButton.setDisable(amount < MIN_AMOUNT);

        // Highlight the chip that matches the amount (if any)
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

        // TODO: send the contribution to the server here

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
}