package com.mycompany.iwish_client;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import java.util.Locale;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.StackPane;

public class WishlistController {

    @FXML
    private VBox content;

    @FXML
    private VBox itemsBox;

    @FXML
    private Label subtitleLabel;

    @FXML
    private Label chipItems;

    @FXML
    private Label chipCollected;

    @FXML
    private Label chipRemaining;

    @FXML
    private Label chipFunded;

    @FXML
    private StackPane addItemOverlay;

    @FXML
    private StackPane rootStack;

    @FXML
    public void initialize() {

        addItemOverlay.setVisible(false);
        Button closeButton = (Button) addItemOverlay.lookup("#closeButton");
        Button cancelButton = (Button) addItemOverlay.lookup("#cancelButton");
        closeButton.setOnAction(e -> closeAddItem());
        cancelButton.setOnAction(e -> closeAddItem());
        Button saveButton = (Button) addItemOverlay.lookup("#saveButton");
        saveButton.setOnAction(e -> saveItem());
        loadWishlist();
    }

    @FXML
    private void openAddItem() {
        content.setEffect(new BoxBlur(8, 8, 3));
        addItemOverlay.setVisible(true);
    }

    private void closeAddItem() {
        hideAddError();
        addItemOverlay.setVisible(false);
        content.setEffect(null);
    }

    private int currentUserId() {
        return App.currentUserId;
    }

    private void loadWishlist() {
        new Thread(() -> {
            String reply = ClientConnection.getUserWishlist(currentUserId());
            Platform.runLater(() -> showWishlist(reply));
        }).start();
    }

        private void showWishlist(String reply) {
        System.out.println("Wishlist reply: " + reply);
        if (!reply.startsWith("USER_WISHLIST_SUCCESS|")) {
            return;
        }

        itemsBox.getChildren().clear();
        String data = reply.substring("USER_WISHLIST_SUCCESS|".length());
        if (data.isEmpty()) {
            updateSummary(0, 0, 0, 0);
            return;
        }

        int count = 0, funded = 0;
        double totalCollected = 0, totalTarget = 0;

        for (String row : data.split(";")) {
            String[] f = row.split(",");
            String name = f[2];
            double target = Double.parseDouble(f[4]);
            double collected = Double.parseDouble(f[5]);
            double progress = target > 0 ? Math.min(1.0, collected / target) : 0;

            count++;
            totalCollected += collected;
            totalTarget += target;
            if (collected >= target) {
                funded++;
            }

            Label nameLabel = new Label(name);
            nameLabel.getStyleClass().add("item-name");

            ProgressBar bar = new ProgressBar(progress);
            bar.setPrefWidth(300);
            bar.setPrefHeight(10);

            Label amount = new Label(money(collected) + " of " + money(target));
            amount.getStyleClass().add("amount");
            Label percent = new Label((int) (progress * 100) + "%");
            percent.getStyleClass().add("percent");

            HBox barRow = new HBox(10, bar, amount, percent);
            barRow.setAlignment(Pos.CENTER_LEFT);

            VBox info = new VBox(4, nameLabel, barRow);
            HBox.setHgrow(info, Priority.ALWAYS);

            final int wishItemId = Integer.parseInt(f[0]);
            Button deleteBtn = new Button("🗑");
            deleteBtn.getStyleClass().add("icon-btn");
            deleteBtn.setOnAction(ev -> deleteItem(wishItemId));

            Button editBtn = new Button("✎");
            editBtn.getStyleClass().add("icon-btn");
            final double currentTarget = target;
            editBtn.setOnAction(ev -> editItem(wishItemId, currentTarget));

            HBox line = new HBox(14, info, editBtn, deleteBtn);
            line.setAlignment(Pos.CENTER_LEFT);
            line.getStyleClass().add("wish-row");
            itemsBox.getChildren().add(line);
        }

        updateSummary(count, totalCollected, totalTarget, funded);
    }
        
        
    private void deleteItem(int wishItemId) {
        new Thread(() -> {
            String reply = ClientConnection.removeWishItem(wishItemId, currentUserId());
            Platform.runLater(() -> {
                System.out.println("Delete reply: " + reply);
                if (reply.startsWith("REMOVE_WISH_ITEM_SUCCESS")) {
                    loadWishlist();
                }
            });
        }).start();
    }

    private void editItem(int wishItemId, double currentTarget) {
        // الخلفية الغامقة
        StackPane scrim = new StackPane();
        scrim.setStyle("-fx-background-color: rgba(20,5,5,0.65);");

        // الكارت
        VBox card = new VBox(12);
        card.setMaxWidth(380);
        card.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        card.setPadding(new javafx.geometry.Insets(24));
        card.setStyle("-fx-background-color: #F6EBD0; -fx-background-radius: 14;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 20, 0.2, 0, 6);");

        Label script = new Label("change of plans,");
        script.setStyle("-fx-font-family: Georgia; -fx-font-style: italic; -fx-text-fill: #8E1B16; -fx-font-size: 15px;");
        Label title = new Label("Edit target amount");
        title.setStyle("-fx-font-family: Georgia; -fx-font-weight: bold; -fx-text-fill: #201B0B; -fx-font-size: 24px;");

        Label fieldLabel = new Label("NEW AMOUNT (E£)");
        fieldLabel.setStyle("-fx-font-family: Consolas; -fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #201B0B;");
        TextField amountField = new TextField(String.valueOf((int) currentTarget));
        amountField.setStyle("-fx-background-color: #FBF0D5; -fx-border-color: #D0C6AC;"
                + "-fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 8 14 8 14;");

        Label error = new Label();
        error.setWrapText(true);
        error.setManaged(false);
        error.setVisible(false);
        error.setMaxWidth(Double.MAX_VALUE);
        error.setStyle("-fx-text-fill: #7A1410; -fx-font-weight: bold; -fx-background-color: #FDECEA;"
                + "-fx-border-color: #D93025; -fx-border-width: 0 0 0 4; -fx-background-radius: 8;"
                + "-fx-padding: 8 12 8 12;");

        Button cancel = new Button("Cancel");
        cancel.setStyle("-fx-background-color: #F6EBD0; -fx-border-color: #D0C6AC; -fx-border-radius: 20;"
                + "-fx-background-radius: 20; -fx-font-weight: bold; -fx-padding: 8 18 8 18; -fx-cursor: hand;");
        Button save = new Button("Save");
        save.setStyle("-fx-background-color: #3E5F2F; -fx-text-fill: #FFF6DC; -fx-background-radius: 20;"
                + "-fx-font-weight: bold; -fx-padding: 8 22 8 22; -fx-cursor: hand;");

        HBox buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(script, title, fieldLabel, amountField, error, buttons);
        scrim.getChildren().add(card);
        rootStack.getChildren().add(scrim);
        content.setEffect(new BoxBlur(8, 8, 3));

        Runnable close = () -> {
            rootStack.getChildren().remove(scrim);
            content.setEffect(null);
        };
        cancel.setOnAction(e -> close.run());

        save.setOnAction(e -> {
            double newTarget;
            try {
                newTarget = Double.parseDouble(amountField.getText().replace(",", "").trim());
            } catch (NumberFormatException ex) {
                error.setText("\u26A0 Please enter a valid amount (numbers only).");
                error.setManaged(true);
                error.setVisible(true);
                return;
            }
            new Thread(() -> {
                String reply = ClientConnection.editWishItem(wishItemId, currentUserId(), newTarget);
                Platform.runLater(() -> {
                    System.out.println("Edit reply: " + reply);
                    if (reply.startsWith("EDIT_WISH_ITEM_SUCCESS")) {
                        close.run();
                        loadWishlist();
                    } else {
                        String msg = reply.contains("|") ? reply.substring(reply.indexOf('|') + 1)
                                : "Could not update the item.";
                        error.setText("\u26A0 " + msg);
                        error.setManaged(true);
                        error.setVisible(true);
                    }
                });
            }).start();
        });
    }

    private void saveItem() {
        TextField nameField = (TextField) addItemOverlay.lookup("#nameField");
        TextField priceField = (TextField) addItemOverlay.lookup("#priceField");
        ComboBox<String> categoryBox = (ComboBox<String>) addItemOverlay.lookup("#categoryBox");
        TextArea noteArea = (TextArea) addItemOverlay.lookup("#noteArea");
        CheckBox visibleCheck = (CheckBox) addItemOverlay.lookup("#visibleCheck");

        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            showAddError("Please enter the item name.");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(priceField.getText().replace(",", "").replace("E£", "").trim());
        } catch (NumberFormatException ex) {
            showAddError("Please enter a valid price (numbers only).");
            return;
        }
        if (price <= 0) {
            showAddError("Price must be greater than zero.");
            return;
        }
        hideAddError();

        String category = categoryBox.getValue() == null ? "" : categoryBox.getValue();
        String note = noteArea.getText() == null ? "" : noteArea.getText();
        boolean visible = visibleCheck.isSelected();

        new Thread(() -> {
            String reply = ClientConnection.addNewItem(currentUserId(), name, price, price,
                    category, note, visible);
            Platform.runLater(() -> {
                System.out.println("Add item reply: " + reply);
                if (reply.startsWith("ADD_NEW_ITEM_SUCCESS")) {
                    nameField.clear();
                    priceField.clear();
                    noteArea.clear();
                    closeAddItem();
                    loadWishlist();
                } else {
                    showAddError(reply.contains("|")
                            ? reply.substring(reply.indexOf('|') + 1)
                            : "Could not save the item.");
                }
            });
        }).start();
    }

    private void showAddError(String msg) {
        Label err = (Label) addItemOverlay.lookup("#errorLabel");
        err.setText("\u26A0 " + msg);
        err.setManaged(true);
        err.setVisible(true);
    }

    private void hideAddError() {
        Label err = (Label) addItemOverlay.lookup("#errorLabel");
        err.setVisible(false);
        err.setManaged(false);
    }

    private String money(double v) {
        return String.format(Locale.US, "E£%,.0f", v);
    }

    private void updateSummary(int count, double totalCollected, double totalTarget, int funded) {
        subtitleLabel.setText(count + " items - " + money(totalCollected) + " of "
                + money(totalTarget) + " funded by friends");
        chipItems.setText(count + " items on your list");
        chipCollected.setText(money(totalCollected) + " collected so far");
        chipRemaining.setText(money(Math.max(0, totalTarget - totalCollected)) + " still to go");
        chipFunded.setText(funded + " of " + count + " fully funded");
    }

}
