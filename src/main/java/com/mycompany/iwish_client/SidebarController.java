package com.mycompany.iwish_client;

import java.io.IOException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

public class SidebarController {

    @FXML
    private Label avatarText;

    @FXML
    private Label userName;

    @FXML
    private Label userMail;

    @FXML
    private Label requestsBadge;

    @FXML
    private Label chatsBadge;

    @FXML
    private Label notificationsBadge;

    @FXML
    private HBox friendsItem;

    @FXML
    private HBox requestsItem;

    @FXML
    private HBox wishlistItem;

    @FXML
    private HBox chatsItem;

    @FXML
    private HBox notificationsItem;

    private static SidebarController current;
    private static Timeline badgePoller;  

    @FXML
    public void initialize() {

        if (App.getCurrentPage().equals("friends")) {
            friendsItem.getStyleClass().add("nav-active");
        }

        if (App.getCurrentPage().equals("requests")) {
            requestsItem.getStyleClass().add("nav-active");
        }

        if (App.getCurrentPage().equals("wishlist")) {
            wishlistItem.getStyleClass().add("nav-active");
        }

        if (App.getCurrentPage().equals("chats")) {
            chatsItem.getStyleClass().add("nav-active");
        }

        if (App.getCurrentPage().equals("notifications")) {
            notificationsItem.getStyleClass().add("nav-active");
        }

        String name = UserSession.getName();
        if (name == null) {
            name = "";
        }
        userName.setText(name);

        String[] w = name.trim().split("\\s+");
        String initials = w.length > 1
                ? "" + w[0].charAt(0) + w[1].charAt(0)
                : name.substring(0, Math.min(2, name.length()));
        avatarText.setText(initials.toUpperCase());

        userMail.setText("");
        Thread t = new Thread(() -> {
            String r = ClientConnection.getUserData(UserSession.getUserId());
            String[] d = r == null ? new String[0] : r.split("\\|");
            if (d.length > 3 && d[0].equals("USER_DATA_SUCCESS")) {
                Platform.runLater(() -> userMail.setText(d[3]));
            }
        });
        t.setDaemon(true);
        t.start();

        current = this;
        loadRequestsBadge();
        if (Inbox.isLoggedIn()) {
            Inbox.loadNotifications();
        }
        showCounts();
        if (badgePoller != null) {
            badgePoller.stop();
        }
        badgePoller = new Timeline(new KeyFrame(Duration.seconds(3), e -> loadRequestsBadge()));
        badgePoller.setCycleCount(Timeline.INDEFINITE);
        badgePoller.play();
    }

    // Called by Inbox when a message or notification arrives, or when one is read
    public static void refreshCounts() {
        if (current != null) {
            current.showCounts();
        }
    }

    private void showCounts() {
        setBadge(chatsBadge, Inbox.unreadMessages());
        setBadge(notificationsBadge, Inbox.unreadCount());
    }

    private void setBadge(Label badge, int n) {
        badge.setText(n > 99 ? "99+" : String.valueOf(n));
        badge.setVisible(n > 0);
        badge.setManaged(n > 0);
    }

    // Called from other screens (e.g. after Accept / Decline) to update the number
    public static void refreshBadge() {
        if (current != null) {
            current.loadRequestsBadge();
        }
    }

    private void loadRequestsBadge() {
        int myId = UserSession.getUserId();
        Thread t = new Thread(() -> {
            String r = ClientConnection.getFriendRequests(myId);
            int count = 0;
            String[] top = r == null ? new String[0] : r.split("\\|", 2);
            if (top.length == 2 && top[0].equals("REQUESTS_SUCCESS") && !top[1].isBlank()) {
                for (String row : top[1].split(";")) {
                    if (!row.isBlank()) {
                        count++;
                    }
                }
            }
            final int n = count;
            Platform.runLater(() -> {
                requestsBadge.setText(String.valueOf(n));
                requestsBadge.setVisible(n > 0);
                requestsBadge.setManaged(n > 0);
            });
        });
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void openFriends() throws IOException {
        App.setRoot("friends");
    }

    @FXML
    private void openRequests() throws IOException {
        App.setRoot("requests");
    }

    @FXML
    private void openWishlist() throws IOException {
        App.setRoot("wishlist");
    }

    @FXML
    private void openChats() throws IOException {
        App.setRoot("chats");
    }

    @FXML
    private void openNotifications() throws IOException {
        App.setRoot("notifications");
    }
}
