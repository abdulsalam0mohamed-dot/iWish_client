package com.mycompany.iwish_client;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * 1-to-1 chat.
 * Signed in: the list shows my secret gift groups and my real friends, messages go through the server
 * and new ones appear live. Not signed in (design preview): the sample chat from the FXML stays.
 */
public class ChatsController {

    // everything behind the pop-up (this is the part we blur)
    @FXML
    private VBox content;

    // conversation list on the left
    @FXML
    private VBox conversationList;
    @FXML
    private TextField searchField;
    @FXML
    private Button newGroupButton;

    // the open chat on the right
    @FXML
    private Label threadName;
    @FXML
    private Label threadAvatarText;
    @FXML
    private Label threadSub;
    @FXML
    private Button viewWishListButton;
    @FXML
    private Button moreButton;
    @FXML
    private ScrollPane messagesScroll;
    @FXML
    private VBox messagesBox;
    @FXML
    private TextField messageField;
    @FXML
    private Button attachButton;
    @FXML
    private Button emojiButton;
    @FXML
    private Button sendButton;

    // the "New gift group" pop-up (included from newGiftGroup.fxml)
    @FXML
    private StackPane newGiftGroupOverlay;

    private NewGiftGroupPopup newGiftGroupPopup;

    private List<Inbox.Friend> friends = new ArrayList<>();
    private Inbox.Friend openFriend;   // null = no friend to chat with

    @FXML
    public void initialize() {
        newGiftGroupPopup = new NewGiftGroupPopup(newGiftGroupOverlay, content);

        if (!Inbox.isLoggedIn()) {
            return;   // design preview: keep the sample chat
        }

        friends = Inbox.loadFriends();
        Inbox.loadGroups();
        Inbox.loadHistory(friends);
        for (Inbox.Friend f : friends) {
            if (f.id == ChatViews.openFriendId) openFriend = f;
        }
        if (openFriend == null && !friends.isEmpty()) {
            openFriend = friends.get(0);
        }

        searchField.textProperty().addListener((obs, old, now) -> showList());
        showThread();

        // something new from the server: redraw
        Inbox.setListener(type -> {
            if (type.equals("NEW_CHAT")) {
                showThread();
            } else {
                showList();
            }
        });
    }

    private void showList() {
        ChatViews.fillConversations(conversationList, friends, searchField.getText(),
                openFriend == null ? -1 : openFriend.id, -1);
    }

    private void showThread() {
        if (openFriend == null) {
            threadName.setText("No chats yet");
            threadAvatarText.setText("?");
            threadSub.setText("Add friends to start chatting");
            viewWishListButton.setDisable(true);
            messageField.setDisable(true);
            sendButton.setDisable(true);
            ChatViews.fillMessages(messagesBox, messagesScroll, new ArrayList<>(), false,
                    "When you have friends, your chats show up here.");
        } else {
            threadName.setText(openFriend.name);
            threadAvatarText.setText(ChatViews.initials(openFriend.name));
            threadSub.setText("Friend");
            ChatViews.fillMessages(messagesBox, messagesScroll, Inbox.chatWith(openFriend.id), false,
                    "No messages yet. Say hi to " + ChatViews.shortName(openFriend.name) + "!");
            Inbox.markChatSeen(openFriend.id);
        }
        showList();
    }

    @FXML
    private void openNewGiftGroup() {
        newGiftGroupPopup.show();
    }

    /** Only used by the sample rows of the design preview (real rows open their own chat). */
    @FXML
    private void openSecretChat() throws IOException {
        // keep "Chats" highlighted in the sidebar
        App.setRoot("secretGiftChat", "chats");
    }

    @FXML
    private void openFriendWishList() {
        try {
            if (openFriend != null) {
                SelectedFriend.set(openFriend.id, openFriend.name, openFriend.birthday);
            }
            App.setRoot("friendWishlist", "friends");
        } catch (Exception ex) {
            System.out.println("friendWishlist screen could not open");
        }
    }

    @FXML
    private void sendMessage() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        if (!Inbox.isLoggedIn()) {
            addSampleBubble(text);   // design preview
            messageField.clear();
            return;
        }
        if (openFriend == null) {
            return;
        }
        if (Inbox.sendChat(openFriend.id, text)) {
            messageField.clear();
            showThread();
        } else {
            threadSub.setText("Message not sent - check your connection");
        }
    }

    /** Design preview only: adds my message as a green bubble on the right. */
    private void addSampleBubble(String text) {
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.setMaxWidth(420);
        bubble.getStyleClass().add("bubble-me");

        Label time = new Label(LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")));
        time.getStyleClass().add("msg-time");

        VBox message = new VBox(4, bubble, time);
        message.setAlignment(Pos.CENTER_RIGHT);
        messagesBox.getChildren().add(message);

        messagesScroll.layout();
        messagesScroll.setVvalue(1.0);
    }
}
