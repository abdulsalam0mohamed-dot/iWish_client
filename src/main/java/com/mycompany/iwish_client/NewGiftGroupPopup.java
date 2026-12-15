package com.mycompany.iwish_client;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Wires the "New gift group" pop-up (newGiftGroup.fxml).
 * The pop-up is included in chats.fxml and secretGiftChat.fxml, so both
 * controllers share this small helper instead of copying the code.
 *
 * Signed in: "Gift for" lists my friends' wish list items, the friend list is my real friends,
 * the gift owner is shown but can't be picked, and Create sends the group to the server.
 * Not signed in (Scene Builder / design preview): the sample people from the FXML stay.
 */
public class NewGiftGroupPopup {

    /** One choice in "Gift for": a friend and one item on their wish list. */
    private static class GiftChoice {
        final Inbox.Friend owner;
        final String gift;

        GiftChoice(Inbox.Friend owner, String gift) {
            this.owner = owner;
            this.gift = gift;
        }

        @Override
        public String toString() {
            return owner.name + " · " + gift;
        }
    }

    private final StackPane overlay;   // the dark layer + card (from newGiftGroup.fxml)
    private final Node content;        // the screen behind it (this is the part we blur)

    private final FlowPane selectedChips;
    private final Label selectedCountLabel;
    private final Button createGroupButton;
    private final Label note;
    private final VBox friendList;
    private final TextField groupNameField;
    private final TextField friendSearchField;
    private final ComboBox<Object> giftForBox;

    private List<Inbox.Friend> friends = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public NewGiftGroupPopup(StackPane overlay, Node content) {
        this.overlay = overlay;
        this.content = content;

        selectedChips = (FlowPane) overlay.lookup("#selectedChips");
        selectedCountLabel = (Label) overlay.lookup("#selectedCountLabel");
        createGroupButton = (Button) overlay.lookup("#createGroupButton");
        note = (Label) overlay.lookup("#ngNote");
        groupNameField = (TextField) overlay.lookup("#groupNameField");
        friendSearchField = (TextField) overlay.lookup("#friendSearchField");
        giftForBox = (ComboBox<Object>) overlay.lookup("#giftForBox");
        ScrollPane scroll = (ScrollPane) overlay.lookup("#friendScroll");
        friendList = (VBox) scroll.getContent();

        Button closeButton = (Button) overlay.lookup("#ngCloseButton");
        Button cancelButton = (Button) overlay.lookup("#ngCancelButton");
        closeButton.setOnAction(e -> hide());
        cancelButton.setOnAction(e -> hide());
        createGroupButton.setOnAction(e -> createGroup());

        // sample rows from the FXML: every tick / untick updates the chips, the count and the button
        for (CheckBox box : friendBoxes()) {
            box.selectedProperty().addListener((obs, was, now) -> refreshSelection());
        }
        refreshSelection();

        overlay.setVisible(false);
    }

    public void show() {
        if (Inbox.isLoggedIn()) {
            loadRealData();
        }
        content.setEffect(new BoxBlur(8, 8, 3));
        overlay.setVisible(true);
    }

    public void hide() {
        overlay.setVisible(false);
        content.setEffect(null);
    }

    // ---------------- real data ----------------

    private boolean listenersAdded = false;

    private void loadRealData() {
        friends = Inbox.loadFriends();

        List<Object> choices = new ArrayList<>();
        for (Inbox.Friend f : friends) {
            if (f.giftIdeas.isEmpty()) {
                choices.add(new GiftChoice(f, "Birthday gift"));
            }
            for (String gift : f.giftIdeas) {
                choices.add(new GiftChoice(f, gift));
            }
        }
        if (!listenersAdded) {
            listenersAdded = true;
            giftForBox.setOnAction(e -> {
                buildFriendRows();
                GiftChoice c = selectedChoice();
                if (c != null) {
                    groupNameField.setText(ChatViews.shortName(c.owner.name) + "'s " + c.gift);
                }
            });
            friendSearchField.textProperty().addListener((obs, old, now) -> filterRows(now));
        }

        giftForBox.getItems().setAll(choices);   // (fires onAction, which rebuilds the rows)
        if (choices.isEmpty()) {
            giftForBox.setValue(null);
            giftForBox.setPromptText("Add friends first");
            groupNameField.clear();
        } else {
            giftForBox.setValue(choices.get(0));
        }
        friendSearchField.clear();
        buildFriendRows();
        GiftChoice c = selectedChoice();
        if (c != null) {
            groupNameField.setText(ChatViews.shortName(c.owner.name) + "'s " + c.gift);
        }
    }

    private GiftChoice selectedChoice() {
        Object v = giftForBox.getValue();
        return v instanceof GiftChoice ? (GiftChoice) v : null;
    }

    /** Friend rows: the gift owner is greyed out with no checkbox, everyone else can be ticked. */
    private void buildFriendRows() {
        friendList.getChildren().clear();
        GiftChoice choice = selectedChoice();

        if (choice != null) {
            friendList.getChildren().add(ownerRow(choice.owner));
            note.setText("🔒 " + ChatViews.shortName(choice.owner.name).toUpperCase() + " CAN'T SEE THIS GROUP OR WHO IS IN IT.");
        }
        for (Inbox.Friend f : friends) {
            if (choice != null && f.id == choice.owner.id) continue;
            friendList.getChildren().add(friendRow(f));
        }
        if (friends.size() < 2) {
            Label empty = new Label("You need at least 2 friends: one gets the gift, the others plan it with you.");
            empty.getStyleClass().add("ng-name-muted");
            empty.setWrapText(true);
            friendList.getChildren().add(empty);
        }
        filterRows(friendSearchField.getText());
        refreshSelection();
    }

    private HBox ownerRow(Inbox.Friend owner) {
        HBox row = new HBox(10, avatar(owner.name, false), label(owner.name, "ng-name-muted"), spacer(),
                label("🔒 GIFT OWNER · CANNOT JOIN", "ng-owner-tag"));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("ng-row", "ng-row-owner");
        return row;
    }

    private HBox friendRow(Inbox.Friend f) {
        CheckBox box = new CheckBox();
        box.getStyleClass().add("ng-check");
        box.setUserData(f);
        box.selectedProperty().addListener((obs, was, now) -> refreshSelection());

        HBox row = new HBox(10, avatar(f.name, true), label(f.name, "ng-name"), spacer(), box);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("ng-row");
        row.setUserData(f.name.toLowerCase());
        return row;
    }

    private void filterRows(String text) {
        String s = text == null ? "" : text.trim().toLowerCase();
        for (Node n : friendList.getChildren()) {
            if (n.getUserData() instanceof String) {   // friend rows keep their name in userData
                boolean show = s.isEmpty() || ((String) n.getUserData()).contains(s);
                n.setVisible(show);
                n.setManaged(show);
            }
        }
    }

    // ---------------- selection ----------------

    private List<CheckBox> friendBoxes() {
        List<CheckBox> boxes = new ArrayList<>();
        for (Node n : friendList.lookupAll(".ng-check")) {
            if (n instanceof CheckBox) {
                boxes.add((CheckBox) n);
            }
        }
        return boxes;
    }

    private static String chipName(Object userData) {
        if (userData instanceof Inbox.Friend) {
            return ChatViews.shortName(((Inbox.Friend) userData).name);
        }
        return String.valueOf(userData);
    }

    /** Rebuild the green chips from the ticked friends. Clicking a chip unticks that friend. */
    private void refreshSelection() {
        selectedChips.getChildren().clear();
        int count = 0;
        for (CheckBox box : friendBoxes()) {
            if (box.isSelected()) {
                count++;
                Button chip = new Button(chipName(box.getUserData()) + "  ✕");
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
        if (!Inbox.isLoggedIn()) {
            // design preview: just show the secret chat screen
            hide();
            ChatViews.openGroup(-1);
            return;
        }
        GiftChoice choice = selectedChoice();
        if (choice == null) {
            note.setText("Choose whose gift this group is for.");
            return;
        }
        List<Inbox.Friend> members = new ArrayList<>();
        for (CheckBox box : friendBoxes()) {
            if (box.isSelected() && box.getUserData() instanceof Inbox.Friend) {
                members.add((Inbox.Friend) box.getUserData());
            }
        }
        String name = groupNameField.getText().trim();
        if (name.isEmpty()) {
            name = ChatViews.shortName(choice.owner.name) + "'s gift";
        }

        String[] error = new String[1];
        int groupId = Inbox.createGiftGroup(choice.owner, choice.gift, name, members, error);
        if (groupId == -1) {
            note.setText("Could not create the group: " + error[0]);
            return;
        }
        hide();
        ChatViews.openGroup(groupId);
    }

    // ---------------- small helpers ----------------

    private static StackPane avatar(String name, boolean green) {
        StackPane a = new StackPane(label(ChatViews.initials(name), green ? "ng-avatar-text-light" : "ng-avatar-text-dark"));
        a.getStyleClass().addAll("ng-avatar", green ? "ng-avatar-green" : "ng-avatar-beige");
        return a;
    }

    private static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
