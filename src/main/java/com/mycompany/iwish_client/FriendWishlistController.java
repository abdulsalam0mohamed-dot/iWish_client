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
import javafx.geometry.Pos;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class FriendWishlistController {

    private static final int MIN_AMOUNT = 0;

    private String itemName = "";
    private String itemShortName = "";
    private String friendName = "your friend";
    private String friendFirstName = "your friend";
    private int itemPrice = 0;
    private int itemTarget = 0;
    private int itemCollected = 0;
    private int wishItemId = -1;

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
    private Label contributeNote;

    @FXML
    private VBox content;

    @FXML
    private StackPane confirmOverlay;

    @FXML
    private StackPane successOverlay;

    @FXML
    private Label headerName, headerSub, avatarText, receiptTitle;

    // header labels used by Retage's version of the screen
    @FXML private Label friendAvatarText;
    @FXML private Label headerTitle;
    @FXML private Label subtitleLabel;
    @FXML private Label captionLabel;
    @FXML private MenuItem removeFriendItem;

    @FXML
    private Label selName, selSub, tilePrice, tileCollected, tileRemaining;

    @FXML
    private VBox itemsBox;

    private List<Button> chips;
    private Label confirmItem;
    private Label confirmFor;
    private Label confirmAmount;
    private Label confirmRemaining;
    private Button confirmYesButton;
    private Label successMessage;
    private final java.util.List<VBox> rowBoxes = new java.util.ArrayList<>();
    private final java.util.List<String[]> rowData = new java.util.ArrayList<>();

    @FXML
    public void initialize() {
        initFriendHeader();
        initRemoveFriend();

        chips = List.of(chip100, chip250, chip500, chip1000);

        amountField.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,7}") ? change : null));

        chip100.setOnAction(e -> amountField.setText("100"));
        chip250.setOnAction(e -> amountField.setText("250"));
        chip500.setOnAction(e -> amountField.setText("500"));
        chip1000.setOnAction(e -> amountField.setText("1000"));

        amountField.textProperty().addListener((obs, oldText, newText) -> refresh(newText));
        refresh(amountField.getText());

        confirmOverlay.setVisible(false);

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

        loadFriendItem();
    }

    // the logged-in user: App.currentUserId (set at login), or UserSession as a fallback
    private int myId() {
        return App.currentUserId > 0 ? App.currentUserId : UserSession.getUserId();
    }

    private void setLabel(Label label, String text) {
        if (label != null) {
            label.setText(text);
        }
    }

    private void loadFriendItem() {
        final int friendId = SelectedFriend.getId();
        new Thread(() -> {
            String userReply = ClientConnection.getUserData(friendId);
            String listReply = ClientConnection.getUserWishlist(friendId);
            Platform.runLater(() -> applyFriendData(userReply, listReply));
        }).start();
    }

    private void applyFriendData(String userReply, String listReply) {
        System.out.println("User data: " + userReply);
        System.out.println("Friend wishlist: " + listReply);

        if (userReply != null && userReply.startsWith("USER_DATA_SUCCESS")) {
            String[] u = userReply.split("\\|");
            friendName = u[4];
            friendFirstName = friendName.split(" ")[0];
        }
        setLabel(headerName, friendFirstName + "'s Wish List");
        setLabel(headerTitle, friendFirstName + "'s Wish List");
        setLabel(receiptTitle, friendFirstName + "'s Wish List");
        setLabel(avatarText, getInitials(friendName));
        setLabel(friendAvatarText, getInitials(friendName));

        itemsBox.getChildren().clear();
        rowBoxes.clear();
        rowData.clear();

        if (listReply == null || !listReply.startsWith("USER_WISHLIST_SUCCESS|")) {
            return;
        }
        String data = listReply.substring("USER_WISHLIST_SUCCESS|".length());
        if (data.isEmpty()) {
            setLabel(headerSub, "0 items");
            showNoItem(friendFirstName + " has no items yet.");
            return;
        }

        String[] rows = data.split(";");
        setLabel(headerSub, rows.length + " items");
        wishItemId = -1;

        for (String row : rows) {
            String[] f = row.split(",");
            boolean done = f[6].equals("true");
            double target = Double.parseDouble(f[4]);
            double collected = Double.parseDouble(f[5]);
            double progress = target > 0 ? Math.min(1.0, collected / target) : 0;

            Label name = new Label(f[2].toUpperCase());
            name.getStyleClass().add("item-name");
            Label percent = new Label((int) (progress * 100) + "%");
            percent.getStyleClass().add("percent");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox top = new HBox(name, sp, percent);
            top.setAlignment(Pos.CENTER_LEFT);

            Label meta = new Label(money((int) collected) + " OF " + money((int) target)
                    + (done ? " - FULLY FUNDED" : ""));
            meta.getStyleClass().add("item-meta");

            ProgressBar bar = new ProgressBar(progress);
            bar.setPrefWidth(412);
            bar.setPrefHeight(10);

            VBox box = new VBox(3, top, meta, bar);
            box.getStyleClass().add("sara-item");
            itemsBox.getChildren().add(box);

            final int index = rowData.size();
            rowData.add(f);
            rowBoxes.add(box);
            if (!done) {
                box.setStyle("");
                box.setCursor(javafx.scene.Cursor.HAND);
                box.setOnMouseClicked(ev -> selectItem(index));
            }
        }

        int firstOpen = -1;
        for (int i = 0; i < rowData.size(); i++) {
            if (rowData.get(i)[6].equals("false")) {
                firstOpen = i;
                break;
            }
        }

        if (firstOpen == -1) {
            showNoItem("All of " + friendFirstName + "'s items are fully funded.");
        } else {
            selectItem(firstOpen);
        }
        refresh(amountField.getText());
    }

    private void showNoItem(String message) {
        selName.setText("Nothing to fund");
        selSub.setText(message);
        tilePrice.setText("-");
        tileCollected.setText("-");
        tileRemaining.setText("-");
        contributeButton.setDisable(true);
        contributeNote.setText(message);
    }

    private void refresh(String text) {
        contributeNote.setText("Minimum contribution is E£100.");
        contributeNote.setStyle("");
        int amount = text.isEmpty() ? 0 : Integer.parseInt(text);

        if (amount > 0) {
            contributeButton.setText("Contribute " + money(amount));
        } else {
            contributeButton.setText("Contribute");
        }

        contributeButton.setDisable(amount < MIN_AMOUNT || wishItemId == -1);

        for (Button chip : chips) {
            boolean selected = chip.getText().replace(",", "").equals(text);
            chip.getStyleClass().removeAll("chip-amount", "chip-amount-selected");
            chip.getStyleClass().add(selected ? "chip-amount-selected" : "chip-amount");
        }
    }

    private void openConfirm() {
        int amount = Integer.parseInt(amountField.getText());
        int stillNeededAfter = Math.max(0, itemTarget - itemCollected - amount);

        confirmItem.setText(itemName);
        confirmFor.setText(friendName);
        confirmAmount.setText(money(amount));
        confirmRemaining.setText(money(stillNeededAfter));
        confirmYesButton.setText("Yes, chip in " + money(amount));

        content.setEffect(new BoxBlur(8, 8, 3));
        confirmOverlay.setVisible(true);
    }

    private void closeConfirm() {
        confirmOverlay.setVisible(false);
        content.setEffect(null);
    }

    private void confirmContribution() {
        if (wishItemId == -1) {
            return;
        }
        int amount = Integer.parseInt(amountField.getText());

        String reply = ClientConnection.contribute(wishItemId, myId(), amount);
        System.out.println("Server reply: " + reply);

        if (!reply.startsWith("CONTRIBUTE_SUCCESS")) {
            String msg = reply.contains("|") ? reply.substring(reply.indexOf('|') + 1) : reply;
            confirmOverlay.setVisible(false);
            content.setEffect(null);
            contributeNote.setText("\u26A0 " + msg);
            contributeNote.setStyle(
                    "-fx-text-fill: #7A1410;"
                    + "-fx-font-weight: bold;"
                    + "-fx-font-size: 13px;"
                    + "-fx-background-color: #FDECEA;"
                    + "-fx-border-color: #D93025;"
                    + "-fx-border-width: 0 0 0 4;"
                    + "-fx-background-radius: 8;"
                    + "-fx-padding: 10 14 10 14;"
                    + "-fx-max-width: infinity;");
            contributeNote.setWrapText(true);
            return;
        }

        confirmOverlay.setVisible(false);
        successMessage.setText(money(amount) + " added. You joined the secret chat for "
                + friendFirstName + "'s " + itemShortName + ".");
        itemCollected += amount;
        tileCollected.setText(money(itemCollected));
        tileRemaining.setText(money(Math.max(0, itemTarget - itemCollected)));
        successOverlay.setVisible(true);
        loadFriendItem();
    }

    private void closeSuccess() {
        successOverlay.setVisible(false);
        content.setEffect(null);
    }

    private String money(int value) {
        return String.format(Locale.US, "E£%,d", value);
    }

    
    
    @FXML
    private void goTochat() throws IOException {
        ChatViews.openFriendId = SelectedFriend.getId();
        App.setRoot("chats");
    }

    private void selectItem(int index) {
        String[] f = rowData.get(index);
        if (f[6].equals("true")) {
            return;
        }
        wishItemId = Integer.parseInt(f[0]);
        itemName = f[2];
        itemShortName = itemName.split(" ")[0];
        itemPrice = (int) Double.parseDouble(f[3]);
        itemTarget = (int) Double.parseDouble(f[4]);
        itemCollected = (int) Double.parseDouble(f[5]);

        selName.setText(itemName);
        selSub.setText(friendFirstName + "'s wish list");
        tilePrice.setText(money(itemPrice));
        tileCollected.setText(money(itemCollected));
        tileRemaining.setText(money(Math.max(0, itemTarget - itemCollected)));

        for (int i = 0; i < rowBoxes.size(); i++) {
            rowBoxes.get(i).setStyle(i == index
                    ? "-fx-background-color: rgba(62,95,47,0.15); -fx-background-radius: 8;" : "");
        }
        refresh(amountField.getText());
    }

    private void initFriendHeader() {
        friendName = SelectedFriend.getName();
        if (friendName == null || friendName.isBlank()) {
            friendName = "Friend";
        }
        friendFirstName = friendName.trim().split("\\s+")[0];

        String birthdayText = "";
        String captionText = "HAPPY BIRTHDAY " + friendFirstName.toUpperCase();
        try {
            String b = SelectedFriend.getBirthday().trim();
            LocalDate birth = LocalDate.parse(b.substring(0, 10));
            LocalDate today = LocalDate.now();
            LocalDate next = birth.withYear(today.getYear());
            if (next.isBefore(today)) {
                next = next.plusYears(1);
            }
            long days = ChronoUnit.DAYS.between(today, next);
            if (days == 0) {
                birthdayText = "birthday today";
            } else if (days == 1) {
                birthdayText = "birthday tomorrow";
            } else {
                birthdayText = "birthday in " + days + " days";
            }
            captionText += " - " + next.format(
                    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)).toUpperCase();
        } catch (Exception e) {
        }

        setLabel(friendAvatarText, getInitials(friendName));
        setLabel(avatarText, getInitials(friendName));
        setLabel(headerTitle, friendFirstName + "'s Wish List");
        setLabel(headerName, friendFirstName + "'s Wish List");
        setLabel(receiptTitle, friendFirstName + "'s Wish List");
        setLabel(captionLabel, captionText);
        setLabel(subtitleLabel, birthdayText);
    }

    private void initRemoveFriend() {
        if (removeFriendItem != null) {
            removeFriendItem.setOnAction(e -> handleRemoveFriend());
        }
    }

    private void handleRemoveFriend() {
        int myId = myId();
        int friendId = SelectedFriend.getId();
        if (friendId <= 0) {
            return;
        }

        boolean yes = RemoveFriendDialogController.confirm(
                content.getScene().getWindow(), friendName);
        if (!yes) {
            return;
        }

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
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String s = parts[0].substring(0, 1);
        if (parts.length > 1) {
            s += parts[1].substring(0, 1);
        } else if (parts[0].length() > 1) {
            s += parts[0].substring(1, 2);
        }
        return s.toUpperCase();
    }
}