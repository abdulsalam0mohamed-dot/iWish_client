package com.mycompany.iwish_client;

import java.util.List;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

public class FriendWishlistController {

    private static final int MIN_AMOUNT = 100;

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

    private List<Button> chips;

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
    }

    private void refresh(String text) {
        int amount = text.isEmpty() ? 0 : Integer.parseInt(text);
        if (amount > 0) {
            contributeButton.setText(String.format(Locale.US, "Contribute E£%,d", amount));
        } else {
            contributeButton.setText("Contribute");
        }

        // Minimum contribution is E£100
        contributeButton.setDisable(amount < MIN_AMOUNT);
        for (Button chip : chips) {
            boolean selected = chip.getText().replace(",", "").equals(text);
            chip.getStyleClass().removeAll("chip-amount", "chip-amount-selected");
            chip.getStyleClass().add(selected ? "chip-amount-selected" : "chip-amount");
        }
    }
}