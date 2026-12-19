package com.mycompany.iwish_client;

import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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
    private VBox requestsBox;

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

    // unread dots of the friend requests
    private final List<Circle> requestDots = new ArrayList<>();

    @FXML
    public void initialize() {
        giftVideoPopup = new GiftVideoPopup(giftBoughtOverlay, content);
        updateSummary();
        loadFriendRequests();
    }

    private void background(Runnable task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }


    private void loadFriendRequests() {
        int myId = UserSession.getUserId();
        background(() -> {
            String response = ClientConnection.getFriendRequests(myId);
            Platform.runLater(() -> showRequests(response));
        });
    }

    private void showRequests(String response) {
        requestsBox.getChildren().clear();
        requestDots.clear();

        String[] top = response == null ? new String[0] : response.split("\\|", 2);
        if (top.length == 2 && top[0].equals("REQUESTS_SUCCESS") && !top[1].isBlank()) {
            for (String row : top[1].split(";")) {
                if (row.isBlank()) continue;
                String[] f = row.split(",");   // requestId, senderId, senderName
                requestsBox.getChildren().add(buildRequestRow(Integer.parseInt(f[0]), f[2]));
            }
        }

        boolean any = !requestsBox.getChildren().isEmpty();
        requestsBox.setVisible(any);
        requestsBox.setManaged(any);
        updateSummary();
    }

    private HBox buildRequestRow(int requestId, String senderName) {
        Label iconText = new Label("👤");
        iconText.getStyleClass().add("notif-icon-text");
        StackPane icon = new StackPane(iconText);
        icon.getStyleClass().addAll("notif-icon", "icon-red");

        Label title = new Label(senderName + " sent you a friend request");
        title.getStyleClass().add("notif-title");
        Circle dot = new Circle(4);
        dot.getStyleClass().add("new-dot");
        requestDots.add(dot);
        HBox titleRow = new HBox(8, title, dot);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label text = new Label("wants to be your friend");
        text.getStyleClass().add("notif-text");

        VBox texts = new VBox(4, titleRow, text);
        HBox.setHgrow(texts, Priority.ALWAYS);

        Button accept = new Button("Accept");
        accept.getStyleClass().add("btn-accept");
        Button decline = new Button("Decline");
        decline.getStyleClass().add("btn-decline");
        HBox actions = new HBox(6, accept, decline);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(12, icon, texts, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("notif-row");

        accept.setOnAction(e -> answerRequest(requestId, true, actions, dot));
        decline.setOnAction(e -> answerRequest(requestId, false, actions, dot));
        return row;
    }

    private void answerRequest(int requestId, boolean accept, HBox actions, Circle dot) {
        actions.setDisable(true);
        background(() -> {
            String res = accept
                    ? ClientConnection.acceptFriendRequest(requestId)
                    : ClientConnection.declineFriendRequest(requestId);
            boolean ok = res != null
                    && (res.startsWith("ACCEPT_SUCCESS") || res.startsWith("DECLINE_SUCCESS"));
            Platform.runLater(() -> {
                if (ok) {
                    Label result = new Label(accept ? "You are now friends 🎉" : "Request declined");
                    result.getStyleClass().add("notif-time");
                    actions.getChildren().setAll(result);
                    actions.setDisable(false);
                    dot.setVisible(false);
                    updateSummary();
                    SidebarController.refreshBadge();
                } else {
                    actions.setDisable(false);
                }
            });
        });
    }

    private void updateSummary() {
        int unread = 0;
        if (newDot1.isVisible()) unread++;
        if (newDot2.isVisible()) unread++;
        for (Circle d : requestDots) {
            if (d.isVisible()) unread++;
        }
        int total = 5 + requestDots.size();

        if (unread == 0) {
            summaryLabel.setText("All caught up - " + total + " in the last week");
        } else {
            summaryLabel.setText(unread + " new - " + total + " in the last week");
        }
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
}