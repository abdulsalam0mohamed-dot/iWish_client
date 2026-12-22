package com.mycompany.iwish_client;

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

/**
 * Notifications.
 * Signed in: pending friend requests come from the server (Accept works), and everything the server
 * pushes while the app is open (gift bought + video, gift complete, friend accepted, added to a
 * secret group) is listed live. When my wish is bought, the video pop-up opens right away.
 * Not signed in (design preview): the sample notifications from the FXML stay.
 */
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
    @FXML
    private VBox noticeList;

    // red "unread" dots next to the sample notifications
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

    // sample friend request buttons
    @FXML
    private HBox requestActions;
    @FXML
    private Button acceptButton;
    @FXML
    private Button declineButton;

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

    @FXML
    public void initialize() {
        giftVideoPopup = new GiftVideoPopup(giftBoughtOverlay, content);

        // the switches decide which notifications are kept
        wishBoughtSwitch.setSelected(Inbox.notifyWishBought);
        itemCompleteSwitch.setSelected(Inbox.notifyItemComplete);
        friendRequestsSwitch.setSelected(Inbox.notifyFriendRequests);
        secretChatsSwitch.setSelected(Inbox.notifySecretChats);
        wishBoughtSwitch.selectedProperty().addListener((o, a, on) -> Inbox.notifyWishBought = on);
        itemCompleteSwitch.selectedProperty().addListener((o, a, on) -> Inbox.notifyItemComplete = on);
        friendRequestsSwitch.selectedProperty().addListener((o, a, on) -> {
            Inbox.notifyFriendRequests = on;
            if (Inbox.isLoggedIn()) showNotices();
        });
        secretChatsSwitch.selectedProperty().addListener((o, a, on) -> Inbox.notifySecretChats = on);

        if (!Inbox.isLoggedIn()) {
            return;   // design preview: keep the sample notifications
        }

        Inbox.loadNotifications();
        showNotices();
        Inbox.setListener(type -> {
            showNotices();
            if (type.equals("GIFT_RECEIVED") && Inbox.notifyWishBought && !Inbox.notices().isEmpty()) {
                openVideo(Inbox.notices().get(0));   // my wish was just bought: show the video now
            }
        });
        if (Inbox.giftToShow != null) {
            openVideo(Inbox.giftToShow);   // came here because a wish was just bought
            Inbox.giftToShow = null;
        }
    }

    // ---------------- the list ----------------

    private void showNotices() {
        noticeList.getChildren().clear();
        int pending = 0;

        if (Inbox.notifyFriendRequests) {
            // REQUESTS_SUCCESS|requestId,senderId,senderName;...
            String answer = ClientConnection.getFriendRequests(Inbox.me());
            if (answer != null && answer.startsWith("REQUESTS_SUCCESS|")) {
                for (String row : answer.substring("REQUESTS_SUCCESS|".length()).split(";")) {
                    String[] r = row.split(",");
                    if (r.length < 3) continue;
                    try {
                        noticeList.getChildren().add(requestRow(Integer.parseInt(r[0].trim()), r[2]));
                        pending++;
                    } catch (NumberFormatException e) {
                        // skip a broken row
                    }
                }
            }
        }

        boolean earlierShown = false;
        for (Inbox.Notice n : Inbox.notices()) {
            if (n.type.equals("FRIEND_REQUEST")) continue;   // already listed above, with Accept
            if (!n.unread && !earlierShown) {
                noticeList.getChildren().add(sectionTag("EARLIER"));
                earlierShown = true;
            }
            noticeList.getChildren().add(noticeRow(n));
        }

        int unread = Inbox.unreadCount() + pending;
        if (noticeList.getChildren().isEmpty()) {
            Label empty = new Label("No notifications yet. When friends buy your wishes, chip in, or add you to a secret group, you'll see it here.");
            empty.getStyleClass().add("notif-text");
            empty.setWrapText(true);
            noticeList.getChildren().add(empty);
        } else if (!(noticeList.getChildren().get(0) instanceof VBox)) {
            noticeList.getChildren().add(0, sectionTag(unread > 0 ? "NEW" : "EARLIER"));
        }

        int total = Inbox.notices().size() + pending;
        summaryLabel.setText(unread > 0 ? unread + " new - " + total + " in total"
                : total == 0 ? "Nothing new" : "All caught up - " + total + " in total");
        markAllReadButton.setDisable(Inbox.unreadCount() == 0);
    }

    private VBox sectionTag(String text) {
        VBox box = new VBox(ChatViews.label(text, "section-tag"));
        if (text.equals("EARLIER")) box.getStyleClass().add("earlier-line");
        return box;
    }

    /** A pending friend request with Accept / Decline. */
    private HBox requestRow(int requestId, String senderName) {
        Button accept = new Button("Accept");
        accept.getStyleClass().add("btn-accept");
        Button decline = new Button("Decline");
        decline.getStyleClass().add("btn-decline");
        HBox actions = new HBox(6, accept, decline);
        actions.setAlignment(Pos.CENTER_RIGHT);

        accept.setOnAction(e -> {
            String answer = ClientConnection.acceptFriendRequest(requestId);
            boolean ok = answer != null && answer.startsWith("ACCEPT_SUCCESS");
            actions.getChildren().setAll(ChatViews.label(ok ? "You are now friends 🎉" : "Could not accept, try again", "notif-time"));
            SidebarController.refreshBadge();
        });
        decline.setOnAction(e -> {
            String answer = ClientConnection.declineFriendRequest(requestId);
            boolean ok = answer != null && answer.startsWith("DECLINE_SUCCESS");
            actions.getChildren().setAll(ChatViews.label(ok ? "Request declined" : "Could not decline, try again", "notif-time"));
            SidebarController.refreshBadge();
        });

        HBox row = baseRow("👤", "icon-red", senderName + " sent you a friend request",
                "Accept to see each other's wish lists.", true, null);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().add(actions);
        return row;
    }

    private HBox noticeRow(Inbox.Notice n) {
        switch (n.type) {
            case "GIFT_RECEIVED": {
                HBox row = baseRow("🎁", "icon-green", n.title, n.text, n.unread, n.time);
                StackPane thumb = new StackPane(ChatViews.label("▶", "play-circle"));
                thumb.getStyleClass().add("video-thumb");
                thumb.setMinSize(96, 64);
                thumb.setPrefSize(96, 64);
                thumb.setOnMouseClicked(e -> openVideo(n));
                row.getChildren().add(thumb);
                return row;
            }
            case "GIFT_BOUGHT":
                return baseRow("✔", "icon-gold", n.title, n.text, n.unread, n.time);
            case "FRIEND_ACCEPTED":
                return baseRow("🤝", "icon-green", n.title, n.text, n.unread, n.time);
            case "GROUP_INVITE": {
                HBox row = baseRow("🔒", "icon-gold", n.title, n.text, n.unread, n.time);
                row.setOnMouseClicked(e -> {
                    Inbox.Group g = Inbox.parseGroup(n.data[1]);
                    if (g != null) ChatViews.openGroup(g.id);
                });
                return row;
            }
            default:
                return baseRow("🔔", "icon-gold", n.title, n.text, n.unread, n.time);
        }
    }

    /** Same layout as the rows in notifications.fxml: icon, title (+ unread dot), text, time. */
    private HBox baseRow(String icon, String iconColor, String title, String text, boolean unread, String time) {
        StackPane iconBox = new StackPane(ChatViews.label(icon, "notif-icon-text"));
        iconBox.getStyleClass().addAll("notif-icon", iconColor);

        HBox titleLine = new HBox(8, ChatViews.label(title, "notif-title"));
        titleLine.setAlignment(Pos.CENTER_LEFT);
        if (unread) {
            Circle dot = new Circle(4);
            dot.getStyleClass().add("new-dot");
            titleLine.getChildren().add(dot);
        }

        Label textLabel = ChatViews.label(text, "notif-text");
        textLabel.setWrapText(true);
        VBox texts = new VBox(4, titleLine, textLabel);
        if (time != null) {
            texts.getChildren().add(ChatViews.label(time.toUpperCase(), "notif-time"));
        }
        HBox.setHgrow(texts, Priority.ALWAYS);

        HBox row = new HBox(12, iconBox, texts);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("notif-row");
        return row;
    }

    // ---------------- actions ----------------

    /** GIFT_RECEIVED|item|BUYERS|price|count|videoPath */
    private void openVideo(Inbox.Notice n) {
        String item = part(n.data, 1);
        int count = 0;
        try {
            count = Integer.parseInt(part(n.data, 4).trim());
        } catch (NumberFormatException e) {
            // keep 0
        }
        giftVideoPopup.showGift("Your " + item + " is on its way!", part(n.data, 2),
                Inbox.money(part(n.data, 3)) + " collected from " + count + (count == 1 ? " friend" : " friends"),
                part(n.data, 5));
        n.unread = false;
        showNotices();
        SidebarController.refreshCounts();
    }

    /** Sample video of the design preview. */
    @FXML
    private void openGiftVideo() {
        giftVideoPopup.show();
    }

    @FXML
    private void markAllAsRead() {
        if (Inbox.isLoggedIn()) {
            Inbox.markAllRead();
            showNotices();
            return;
        }
        newDot1.setVisible(false);
        newDot2.setVisible(false);
        newDot3.setVisible(false);
        summaryLabel.setText("All caught up - 6 in the last week");
        markAllReadButton.setDisable(true);
    }

    /** Sample request of the design preview. */
    @FXML
    private void acceptRequest() {
        replaceRequestButtons("You are now friends 🎉");
    }

    @FXML
    private void declineRequest() {
        replaceRequestButtons("Request declined");
    }

    private void replaceRequestButtons(String text) {
        Label result = new Label(text);
        result.getStyleClass().add("notif-time");
        requestActions.getChildren().setAll(result);
    }

    private static String part(String[] p, int i) {
        return p != null && i < p.length ? p[i] : "";
    }
}
