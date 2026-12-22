package com.mycompany.iwish_client;

import java.io.IOException;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Builds the pieces both chat screens share, with the same style classes as chats.fxml:
 * the conversation list on the left and the message bubbles.
 */
public class ChatViews {

    /** Which chat is open: a friend id for Chats, a group id for the secret chat. -1 = the first one. */
    static int openFriendId = -1;
    static int openGroupId = -1;

    /**
     * Fills the conversation list: secret gift groups first, then friends.
     * selectedFriend / selectedGroup mark the open row (-1 for none).
     */
    static void fillConversations(VBox list, List<Inbox.Friend> friends, String search,
                                  int selectedFriend, int selectedGroup) {
        list.getChildren().clear();
        String s = search == null ? "" : search.trim().toLowerCase();

        for (Inbox.Group g : Inbox.groups()) {
            String title = "Secret gift - " + g.giftName;
            if (!s.isEmpty() && !title.toLowerCase().contains(s) && !g.groupName.toLowerCase().contains(s)) continue;
            String preview = g.messages.isEmpty() ? g.groupName
                    : shortName(Inbox.nameOf(last(g.messages).senderId)) + ": " + last(g.messages).text;
            HBox row = row(lockAvatar(), title, preview, Inbox.unreadGroup(g),
                    g.messages.isEmpty() ? "" : last(g.messages).time, g.id == selectedGroup);
            row.setOnMouseClicked(e -> openGroup(g.id));
            list.getChildren().add(row);
        }

        for (Inbox.Friend f : friends) {
            if (!s.isEmpty() && !f.name.toLowerCase().contains(s)) continue;
            List<Inbox.ChatMessage> msgs = Inbox.chatWith(f.id);
            String preview = msgs.isEmpty() ? "Say hi to " + shortName(f.name)
                    : (last(msgs).mine ? "You: " : "") + last(msgs).text;
            boolean selected = f.id == selectedFriend;
            HBox row = row(initialsAvatar(f.name, selected), f.name, preview, Inbox.unreadChat(f.id),
                    msgs.isEmpty() ? "" : last(msgs).time, selected);
            row.setOnMouseClicked(e -> openFriend(f.id));
            list.getChildren().add(row);
        }

        if (list.getChildren().isEmpty()) {
            Label empty = new Label(friends.isEmpty() && Inbox.groups().isEmpty()
                    ? "No friends yet. Add friends to start chatting." : "No chats match your search.");
            empty.getStyleClass().add("conv-preview");
            empty.setWrapText(true);
            list.getChildren().add(empty);
        }
    }

    static void openFriend(int friendId) {
        openFriendId = friendId;
        go("chats");
    }

    static void openGroup(int groupId) {
        openGroupId = groupId;
        go("secretGiftChat");
    }

    private static void go(String fxml) {
        try {
            App.setRoot(fxml, "chats");   // keep "Chats" highlighted in the sidebar
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    // ---------------- conversation rows ----------------

    private static HBox row(Node avatar, String name, String preview, int unread, String time, boolean selected) {
        Label nameLabel = label(name, "conv-name");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox top = new HBox(nameLabel, space);
        top.setAlignment(Pos.CENTER_LEFT);
        if (unread > 0) {
            top.getChildren().add(label(String.valueOf(unread), "unread-badge"));
        } else if (!time.isEmpty()) {
            top.getChildren().add(label(time, "conv-time"));
        }

        Label previewLabel = label(preview, "conv-preview");
        VBox texts = new VBox(3, top, previewLabel);
        HBox.setHgrow(texts, Priority.ALWAYS);

        HBox row = new HBox(10, avatar, texts);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("conv-row");
        if (selected) row.getStyleClass().add("conv-row-selected");
        return row;
    }

    private static StackPane lockAvatar() {
        StackPane avatar = new StackPane(label("🔒", "lock-icon"));
        avatar.getStyleClass().addAll("avatar", "avatar-gold");
        return avatar;
    }

    static StackPane initialsAvatar(String name, boolean green) {
        StackPane avatar = new StackPane(label(initials(name), green ? "avatar-text-light" : "avatar-text-dark"));
        avatar.getStyleClass().addAll("avatar", green ? "avatar-green" : "avatar-beige");
        return avatar;
    }

    // ---------------- messages ----------------

    /** One bubble. withSender = group chat (shows the name above friends' bubbles). */
    static VBox bubble(Inbox.ChatMessage m, boolean withSender) {
        Label text = label(m.text, "bubble-me");
        text.getStyleClass().setAll(m.mine ? "bubble-me" : "bubble-friend");
        text.setWrapText(true);
        text.setMaxWidth(420);

        VBox box = new VBox(4);
        box.setAlignment(m.mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        if (withSender && !m.mine) {
            box.getChildren().add(label(Inbox.nameOf(m.senderId), "sender-name"));
            text.getStyleClass().add("bubble-friend-top");
        }
        box.getChildren().addAll(text, label(m.time, "msg-time"));
        return box;
    }

    static void fillMessages(VBox box, ScrollPane scroll, List<Inbox.ChatMessage> messages,
                             boolean withSender, String emptyText) {
        box.getChildren().clear();
        if (messages.isEmpty()) {
            Label empty = label(emptyText, "msg-time");
            empty.setWrapText(true);
            HBox center = new HBox(empty);
            center.setAlignment(Pos.CENTER);
            box.getChildren().add(center);
        }
        for (Inbox.ChatMessage m : messages) {
            box.getChildren().add(bubble(m, withSender));
        }
        scroll.layout();
        scroll.setVvalue(1.0);
    }

    // ---------------- small helpers ----------------

    static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String s = parts[0].isEmpty() ? "?" : parts[0].substring(0, 1);
        if (parts.length > 1 && !parts[1].isEmpty()) s += parts[1].substring(0, 1);
        return s.toUpperCase();
    }

    static String shortName(String name) {
        return name.trim().split("\\s+")[0];
    }

    private static <T> T last(List<T> list) {
        return list.get(list.size() - 1);
    }
}
