package com.mycompany.iwish_client;

import java.io.IOException;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;

/**
 * Wires the "New gift group" pop-up (newGiftGroup.fxml).
 * The pop-up is included in chats.fxml and secretGiftChat.fxml, so both
 * controllers share this small helper instead of copying the code.
 */
public class NewGiftGroupPopup {

    private final StackPane overlay;   // the dark layer + card (from newGiftGroup.fxml)
    private final Node content;        // the screen behind it (this is the part we blur)

    private final FlowPane selectedChips;
    private final Label selectedCountLabel;
    private final Button createGroupButton;

    public NewGiftGroupPopup(StackPane overlay, Node content) {
        this.overlay = overlay;
        this.content = content;

        selectedChips = (FlowPane) overlay.lookup("#selectedChips");
        selectedCountLabel = (Label) overlay.lookup("#selectedCountLabel");
        createGroupButton = (Button) overlay.lookup("#createGroupButton");

        Button closeButton = (Button) overlay.lookup("#ngCloseButton");
        Button cancelButton = (Button) overlay.lookup("#ngCancelButton");
        closeButton.setOnAction(e -> hide());
        cancelButton.setOnAction(e -> hide());
        createGroupButton.setOnAction(e -> createGroup());

        // every tick / untick updates the chips, the count and the button text
        for (CheckBox box : friendBoxes()) {
            box.selectedProperty().addListener((obs, was, now) -> refreshSelection());
        }
        refreshSelection();

        overlay.setVisible(false);
    }

    public void show() {
        content.setEffect(new BoxBlur(8, 8, 3));
        overlay.setVisible(true);
    }

    public void hide() {
        overlay.setVisible(false);
        content.setEffect(null);
    }

    private java.util.List<CheckBox> friendBoxes() {
        java.util.List<CheckBox> boxes = new java.util.ArrayList<>();
        // the list sits inside a ScrollPane, so ask the ScrollPane for its content
        ScrollPane scroll = (ScrollPane) overlay.lookup("#friendScroll");
        for (Node n : scroll.getContent().lookupAll(".ng-check")) {
            if (n instanceof CheckBox) {
                boxes.add((CheckBox) n);
            }
        }
        return boxes;
    }

    /** Rebuild the green chips from the ticked friends. Clicking a chip unticks that friend. */
    private void refreshSelection() {
        selectedChips.getChildren().clear();
        int count = 0;
        for (CheckBox box : friendBoxes()) {
            if (box.isSelected()) {
                count++;
                String name = String.valueOf(box.getUserData());
                Button chip = new Button(name + "  ✕");
                chip.getStyleClass().add("ng-chip");
                chip.setOnAction(e -> box.setSelected(false));
                selectedChips.getChildren().add(chip);
            }
        }
        selectedCountLabel.setText(count + " SELECTED");
        createGroupButton.setText("Create group (" + count + (count == 1 ? " friend)" : " friends)"));
        createGroupButton.setDisable(count == 0);
    }

    private void createGroup() {
        // TODO: send the new group to the server. For now we just open the secret chat.
        hide();
        try {
            App.setRoot("secretGiftChat", "chats");
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
