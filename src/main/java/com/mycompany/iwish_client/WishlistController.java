package com.mycompany.iwish_client;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class WishlistController {

    // The wish list content (this is the part we blur)
    @FXML
    private VBox content;

    // The dark layer + "Add an item" card (included from addItem.fxml)
    @FXML
    private StackPane addItemOverlay;

    @FXML
    public void initialize() {
        // The card is hidden until the user clicks "+ Add item"
        addItemOverlay.setVisible(false);

        // The X and Cancel buttons live inside addItem.fxml, so we find them by id
        Button closeButton = (Button) addItemOverlay.lookup("#closeButton");
        Button cancelButton = (Button) addItemOverlay.lookup("#cancelButton");
        closeButton.setOnAction(e -> closeAddItem());
        cancelButton.setOnAction(e -> closeAddItem());
    }

    @FXML
    private void openAddItem() {
        content.setEffect(new BoxBlur(8, 8, 3));   // blur the wish list
        addItemOverlay.setVisible(true);           // show the dark layer + card
    }

    private void closeAddItem() {
        addItemOverlay.setVisible(false);
        content.setEffect(null);                   // remove the blur
    }
}