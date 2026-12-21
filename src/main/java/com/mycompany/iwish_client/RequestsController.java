package com.mycompany.iwish_client;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

public class RequestsController {

    public static RequestsController instance;

    @FXML
    private VBox incomingList;
    @FXML
    private VBox sentList;
    @FXML
    private Label incomingCount;
    @FXML
    private Label sentCount;
    @FXML
    private Label subHead;

    private int pendingCount = 0;
    private int sentPendingCount = 0;
    private static Timeline refresher;

    @FXML
    public void initialize() {
        instance = this;
        updateCounts();
        loadRequests();

        if (refresher != null) {
            refresher.stop();
        }
        refresher = new Timeline(new KeyFrame(Duration.seconds(3), e -> loadRequests()));
        refresher.setCycleCount(Timeline.INDEFINITE);
        refresher.play();
    }

    public void refresh() {
        loadRequests();
    }

    private void background(Runnable task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private void loadRequests() {
        int myId = UserSession.getUserId();
        background(() -> {
            String incomingResp = ClientConnection.getFriendRequests(myId);
            String sentResp = ClientConnection.getSentFriendRequests(myId);
            Platform.runLater(() -> showRequests(incomingResp, sentResp));
        });
    }

    private void showRequests(String incomingResp, String sentResp) {
        incomingList.getChildren().clear();
        sentList.getChildren().clear();
        pendingCount = 0;
        sentPendingCount = 0;

        // ===== Incoming =====
        String[] topIn = incomingResp == null ? new String[0] : incomingResp.split("\\|", 2);
        if (topIn.length >= 2 && topIn[0].equals("REQUESTS_SUCCESS") && !topIn[1].isEmpty()) {
            for (String row : topIn[1].split(";")) {
                if (row.isEmpty()) {
                    continue;
                }
                String[] f = row.split(","); // requestId, senderId, senderName
                incomingList.getChildren().add(createRequestItem(Integer.parseInt(f[0]), f[2]));
                pendingCount++;
            }
        }

        // ===== Sent / Pending =====
        String[] topOut = sentResp == null ? new String[0] : sentResp.split("\\|", 2);
        if (topOut.length >= 2 && topOut[0].equals("SENT_REQUESTS_SUCCESS") && !topOut[1].isEmpty()) {
            for (String row : topOut[1].split(";")) {
                if (row.isEmpty()) {
                    continue;
                }
                String[] f = row.split(","); // senderId, receiverId, receiverName
                int receiverId = Integer.parseInt(f[1]);
                sentList.getChildren().add(createSentItem(receiverId, f[2]));
                sentPendingCount++;
            }
        }

        updateCounts();
    }

    private void updateCounts() {
        incomingCount.setText(String.valueOf(pendingCount));
        sentCount.setText(String.valueOf(sentPendingCount));

        if (pendingCount == 0) {
            subHead.setText("No new requests right now");
            if (incomingList.getChildren().isEmpty()) {
                Label empty = new Label("No pending requests");
                empty.getStyleClass().add("row-sub");
                empty.setPadding(new Insets(10, 0, 10, 0));
                incomingList.getChildren().add(empty);
            }
        } else {
            subHead.setText(pendingCount + (pendingCount == 1 ? " person wants" : " people want") + " to add you");
        }

        if (sentPendingCount == 0 && sentList.getChildren().isEmpty()) {
            Label empty = new Label("You have no pending requests");
            empty.getStyleClass().add("row-sub");
            empty.setPadding(new Insets(10, 0, 10, 0));
            sentList.getChildren().add(empty);
        }
    }

    private VBox createRequestItem(int requestId, String senderName) {
        Circle circle = new Circle(18);
        circle.getStyleClass().add("avatar-dark");
        Label initials = new Label(getInitials(senderName));
        initials.getStyleClass().add("initials");
        StackPane avatar = new StackPane(circle, initials);
        avatar.setMinSize(36, 36);
        avatar.setMaxSize(36, 36);
        avatar.setPrefSize(36, 36);

        Label name = new Label(senderName);
        name.getStyleClass().add("row-name");
        Label sub = new Label("wants to be your friend");
        sub.getStyleClass().add("row-sub");
        VBox texts = new VBox(2, name, sub);
        texts.setAlignment(Pos.CENTER_LEFT);

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        Button accept = new Button("Accept");
        accept.getStyleClass().add("btn-accept");
        accept.setPrefSize(58, 28);

        Button decline = new Button("Decline");
        decline.getStyleClass().add("btn-decline");
        decline.setPrefSize(62, 28);

        HBox row = new HBox(12, avatar, texts, space, accept, decline);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 0, 10, 0));

        Separator sep = new Separator();
        sep.getStyleClass().add("row-sep");

        VBox item = new VBox(row, sep);
        accept.setOnAction(e -> answerRequest(requestId, true, item));
        decline.setOnAction(e -> answerRequest(requestId, false, item));
        return item;
    }

    private VBox createSentItem(int receiverId, String receiverName) {
        Circle circle = new Circle(18);
        circle.getStyleClass().add("avatar-dark");
        Label initials = new Label(getInitials(receiverName));
        initials.getStyleClass().add("initials");
        StackPane avatar = new StackPane(circle, initials);
        avatar.setMinSize(36, 36);
        avatar.setMaxSize(36, 36);
        avatar.setPrefSize(36, 36);

        Label name = new Label(receiverName);
        name.getStyleClass().add("row-name");
        Label sub = new Label("request sent · awaiting reply");
        sub.getStyleClass().add("row-sub");
        VBox texts = new VBox(2, name, sub);
        texts.setAlignment(Pos.CENTER_LEFT);

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("btn-decline");
        cancel.setPrefSize(62, 28);

        HBox row = new HBox(12, avatar, texts, space, cancel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 0, 10, 0));

        Separator sep = new Separator();
        sep.getStyleClass().add("row-sep");

        VBox item = new VBox(row, sep);
        cancel.setOnAction(e -> cancelSent(receiverId, item));
        return item;
    }

    private void cancelSent(int receiverId, VBox item) {
        item.setDisable(true);
        int myId = UserSession.getUserId();
        background(() -> {
            String res = ClientConnection.cancelFriendRequest(myId, receiverId);
            boolean ok = res != null && res.startsWith("CANCEL_SUCCESS");
            Platform.runLater(() -> {
                if (ok) {
                    sentList.getChildren().remove(item);
                    sentPendingCount--;
                    updateCounts();
                } else {
                    item.setDisable(false);
                }
            });
        });
    }

    private void answerRequest(int requestId, boolean accept, VBox item) {
        item.setDisable(true);
        background(() -> {
            String res = accept
                    ? ClientConnection.acceptFriendRequest(requestId)
                    : ClientConnection.declineFriendRequest(requestId);
            boolean ok = res != null
                    && (res.startsWith("ACCEPT_SUCCESS") || res.startsWith("DECLINE_SUCCESS"));
            Platform.runLater(() -> {
                if (ok) {
                    incomingList.getChildren().remove(item);
                    pendingCount--;
                    updateCounts();
                    SidebarController.refreshBadge();
                } else {
                    item.setDisable(false);
                }
            });
        });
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
