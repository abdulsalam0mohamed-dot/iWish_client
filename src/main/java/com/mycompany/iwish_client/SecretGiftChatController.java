package com.mycompany.iwish_client;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Secret gift chat: a group chat about one wish item, hidden from the wish list owner.
 * The server never lets the owner join, and only members can post.
 * Not signed in (design preview): the sample group from the FXML stays.
 */
public class SecretGiftChatController {

    private static final String[] DOT_COLORS = {"member-green", "member-red", "member-gold", "member-maroon"};

    // everything behind the pop-up (this is the part we blur)
    @FXML
    private VBox content;

    @FXML
    private Label hintTitle;
    @FXML
    private Label hintText;

    @FXML
    private VBox conversationList;
    @FXML
    private TextField searchField;
    @FXML
    private Button newGroupButton;

    @FXML
    private Label threadName;
    @FXML
    private Label hiddenTag;
    @FXML
    private HBox memberDots;
    @FXML
    private Label membersLabel;
    @FXML
    private Label bannerText;
    @FXML
    private Button itemButton;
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

    @FXML
    private StackPane newGiftGroupOverlay;

    private NewGiftGroupPopup newGiftGroupPopup;

    private List<Inbox.Friend> friends = new ArrayList<>();
    private Inbox.Group group;   // the open group (null = I am in no group yet)

    @FXML
    public void initialize() {
        newGiftGroupPopup = new NewGiftGroupPopup(newGiftGroupOverlay, content);

        if (!Inbox.isLoggedIn()) {
            return;   // design preview: keep the sample group
        }

        friends = Inbox.loadFriends();
        Inbox.loadGroups();
        Inbox.loadHistory(friends);
        group = Inbox.group(ChatViews.openGroupId);
        if (group == null && !Inbox.groups().isEmpty()) {
            group = Inbox.groups().get(0);
        }

        searchField.textProperty().addListener((obs, old, now) -> showList());
        showGroup();

        // something new from the server: redraw
        Inbox.setListener(type -> {
            if (type.equals("NEW_GROUP_CHAT")) {
                showGroup();
            } else {
                showList();
            }
        });
    }

    private void showList() {
        ChatViews.fillConversations(conversationList, friends, searchField.getText(),
                -1, group == null ? -1 : group.id);
    }

    private void showGroup() {
        if (group == null) {
            hintTitle.setText("🔒  Secret gift groups");
            hintText.setText("Plan a gift with friends in a chat the wish list owner can never see.");
            threadName.setText("No secret groups yet");
            hiddenTag.setVisible(false);
            memberDots.getChildren().clear();
            membersLabel.setText("Click \"+ New gift group\" to start one");
            bannerText.setText("The person getting the gift can't see the group, who is in it, or the money.");
            itemButton.setDisable(true);
            messageField.setDisable(true);
            sendButton.setDisable(true);
            ChatViews.fillMessages(messagesBox, messagesScroll, new ArrayList<>(), true,
                    "No secret group open.");
            showList();
            return;
        }

        String owner = group.ownerName;
        String ownerFirst = ChatViews.shortName(owner);
        hintTitle.setText("🔒  Hidden from " + ownerFirst);
        hintText.setText("This chat is not on " + ownerFirst + "'s screen, and the item does not show the money here.");
        threadName.setText("Secret gift - " + group.giftName);
        hiddenTag.setVisible(true);
        hiddenTag.setText("HIDDEN FROM " + owner.toUpperCase());
        bannerText.setText(owner + " cannot see this chat, who is in it, or the extra money collected for "
                + ownerFirst + "'s gift.");

        memberDots.getChildren().clear();
        int i = 0;
        for (Map.Entry<Integer, String> m : group.members.entrySet()) {
            if (i == 4) break;
            String name = m.getKey() == Inbox.me() ? "Me" : m.getValue();
            Label dot = ChatViews.label(ChatViews.initials(name), "member-dot");
            dot.getStyleClass().add(DOT_COLORS[i % DOT_COLORS.length]);
            memberDots.getChildren().add(dot);
            i++;
        }
        int count = group.members.size();
        membersLabel.setText(count + (count == 1 ? " member" : " members") + " - " + group.groupName);

        ChatViews.fillMessages(messagesBox, messagesScroll, group.messages, true,
                "Start planning " + ownerFirst + "'s " + group.giftName + " here.");
        Inbox.markGroupSeen(group);
        showList();
    }

    @FXML
    private void openNewGiftGroup() {
        newGiftGroupPopup.show();
    }

    @FXML
    private void openChats() throws IOException {
        App.setRoot("chats");
    }

    /** Only used by the sample rows of the design preview (real rows open their own group). */
    @FXML
    private void openSecretChat() throws IOException {
        App.setRoot("secretGiftChat", "chats");
    }

    @FXML
    private void openItem() {
        try {
            if (group != null) {
                String birthday = "";
                for (Inbox.Friend f : friends) {
                    if (f.id == group.ownerId) birthday = f.birthday;
                }
                SelectedFriend.set(group.ownerId, group.ownerName, birthday);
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
        if (group == null) {
            return;
        }
        if (Inbox.sendGroupChat(group.id, text)) {
            messageField.clear();
            showGroup();
        } else {
            membersLabel.setText("Message not sent - check your connection");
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
