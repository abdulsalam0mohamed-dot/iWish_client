package com.mycompany.iwish_client;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.scene.layout.Pane;

public class FriendsController {

    @FXML
    private StackPane addOverlay;
    @FXML
    private TextField searchField;      // search inside "Add friend" popup
    @FXML
    private TextField friendsSearch;    // search inside my friends list
    @FXML
    private VBox resultsBox;
    @FXML
    private FlowPane friendsContainer;
    @FXML private StackPane emptyState;
    @FXML private Label emptyTitle;
    @FXML private Label emptySub;
    @FXML private Button emptyAddBtn;

    @FXML private HBox bannerBox;
    @FXML private Label bannerTitle;
    @FXML private Button bannerChip;

    private final AtomicInteger searchVersion = new AtomicInteger();
    private final List<FriendInfo> allFriends = new ArrayList<>();

    private final PauseTransition searchDebounce = new PauseTransition(Duration.millis(250));

    private static class FriendInfo {

        final String id, name, birthday;
        int itemsCount = 0;
        volatile double target = 0;
        volatile double collected = 0;
        volatile boolean wishLoaded = false;
        volatile String itemName = "";
        volatile boolean funded = false;
        

        FriendInfo(String id, String name, String birthday) {
            this.id = id;
            this.name = name;
            this.birthday = birthday;
        }
    }

    @FXML
    private void initialize() {
        resultsBox.setSpacing(12);

        // popup search: debounced server search
        searchDebounce.setOnFinished(e -> searchUsers());
        searchField.textProperty().addListener((obs, o, n) -> searchDebounce.playFromStart());

        // friends list search: local filter, instant
        friendsSearch.textProperty().addListener((obs, o, n) -> applyFriendsFilter());

        loadFriends();
    }

    private void background(Runnable task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }
    private void loadFriends() {
        int myId = UserSession.getUserId();
        background(() -> {
            String response = ClientConnection.getFriends(myId);
            Platform.runLater(() -> showFriends(response));
        });
    }

    private void showFriends(String response) {
        allFriends.clear();

        if (response != null) {
            String[] parts = response.split("\\|", 2);

            if (parts.length == 2 && parts[0].equals("FRIENDS_SUCCESS")) {
                Map<String, FriendInfo> friends = new LinkedHashMap<>();

                for (String row : parts[1].split(";")) {
                    String[] f = row.split(",");

                    if (f.length < 4) {
                        continue;
                    }

                    // user already exists
                    if (!friends.containsKey(f[0])) {
                        friends.put(f[0], new FriendInfo(f[0], f[1], f[2]));
                    }

                    FriendInfo info = friends.get(f[0]);

                    if (!f[3].equals("NONE")) {
                        info.itemsCount++;
                    }
                }

                allFriends.addAll(friends.values());
                allFriends.sort(Comparator.comparing(fr -> fr.name.toLowerCase()));
            }
        }

        updateBanner();
        applyFriendsFilter();
           loadProgress();
    }

        private void loadProgress() {
        final List<FriendInfo> snapshot = new ArrayList<>(allFriends);
        background(() -> {
            String prefix = "USER_WISHLIST_SUCCESS|";
            for (FriendInfo fr : snapshot) {
                String r = ClientConnection.getUserWishlist(Integer.parseInt(fr.id));

                int count = 0;
                String[] firstRow = null;   // first item overall
                String[] openRow = null;    // first item that is not funded yet

                if (r != null && r.startsWith(prefix)) {
                    String data = r.substring(prefix.length());
                    if (!data.isBlank()) {
                        for (String row : data.split(";")) {
                            String[] f = row.split(",");
                            if (f.length < 7) {
                                continue;
                            }
                            count++;
                            if (firstRow == null) {
                                firstRow = f;
                            }
                            if (openRow == null && f[6].equals("false")) {
                                openRow = f;
                            }
                        }
                    }
                }

                // prefer the first unfunded item, otherwise show the first one (funded)
                String[] chosen = openRow != null ? openRow : firstRow;
                String itemName = "";
                double target = 0, collected = 0;
                if (chosen != null) {
                    try {
                        itemName = chosen[2];
                        target = Double.parseDouble(chosen[4]);
                        collected = Double.parseDouble(chosen[5]);
                    } catch (NumberFormatException ignored) {
                    }
                }

                fr.itemName = itemName;
                fr.target = target;
                fr.collected = collected;
                fr.funded = chosen != null && openRow == null;   // all items are funded
                fr.itemsCount = count;
                fr.wishLoaded = true;
            }
            Platform.runLater(this::applyFriendsFilter);
        });
    }
    
       private void updateBanner() {
        FriendInfo next = null;
        long best = 9999;

        for (FriendInfo fr : allFriends) {
            long days = daysLeft(fr.birthday);
            if (days < best) {
                best = days;
                next = fr;
            }
        }

        // no friends: hide the green bar
        if (next == null) {
            bannerBox.setVisible(false);
            bannerBox.setManaged(false);
            friendsContainer.setLayoutY(150);
            return;
        }

        // show the green bar and put the cards under it
        bannerBox.setVisible(true);
        bannerBox.setManaged(true);
        friendsContainer.setLayoutY(282);

        String when;
        if (best == 0) {
            when = "today";
        } else if (best == 1) {
            when = "tomorrow";
        } else {
            when = "in " + best + " days";
        }
        bannerTitle.setText(next.name + "'s birthday is " + when);

        FriendInfo target = next;
        bannerChip.setOnAction(e -> {
            SelectedFriend.set(Integer.parseInt(target.id), target.name, target.birthday);
            try {
                goToFriendWishList();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
    }

    // how many days are left until the next birthday
    private long daysLeft(String birthday) {
        try {
            LocalDate today = LocalDate.now();
            LocalDate birth = LocalDate.parse(birthday.substring(0, 10));

            LocalDate next = birth.withYear(today.getYear());   
            if (next.isBefore(today)) {
                next = next.plusYears(1);                       
            }
            return ChronoUnit.DAYS.between(today, next);
        } catch (Exception e) {
            return 0;   
        }
    }

    private void applyFriendsFilter() {
        String search = friendsSearch.getText().toLowerCase().trim();

        friendsContainer.getChildren().clear();

        for (FriendInfo fr : allFriends) {
            if (fr.name.toLowerCase().contains(search)
                    || fr.birthday.toLowerCase().contains(search)) {
                friendsContainer.getChildren().add(createFriendCard(fr));
            }
        }

        boolean noCards = friendsContainer.getChildren().isEmpty();
        boolean noFriendsAtAll = allFriends.isEmpty();

        // card empty
        emptyState.setVisible(noCards);
        emptyState.setManaged(noCards);

        if (noCards) {
            if (noFriendsAtAll) {
                emptyTitle.setText("No friends yet");
                emptySub.setText("Press “Add friend” to find people by name or email, then you can see their wish lists and chip in on their gifts.");
            } else {
                emptyTitle.setText("No matches");
                emptySub.setText("We couldn't find a friend with that name. Try another one.");
            }
            emptyAddBtn.setVisible(noFriendsAtAll);
            emptyAddBtn.setManaged(noFriendsAtAll);
        }
    }

private VBox createFriendCard(FriendInfo fr) {
        Label name = new Label(fr.name.toUpperCase());
        name.getStyleClass().add("card-name");
        Label date = new Label("B-DAY " + shortDate(fr.birthday));
        date.getStyleClass().add("card-date");
        Region sp1 = new Region();
        HBox.setHgrow(sp1, Priority.ALWAYS);
        HBox top = new HBox(name, sp1, date);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10);
        card.setPrefHeight(185);
        card.getStyleClass().add("friend-card");
        card.getChildren().add(top);

        boolean hasItems = fr.wishLoaded && fr.itemsCount > 0;
        if (hasItems) {
            Label item = new Label(fr.itemName);
            item.getStyleClass().add("card-item");
            item.setMaxWidth(Double.MAX_VALUE);

            Label amounts = new Label(money(fr.collected) + " of " + money(fr.target));
            amounts.getStyleClass().add("card-amounts");

            double progress = fr.target > 0 ? Math.min(1.0, fr.collected / fr.target) : 0;
            card.getChildren().addAll(item, amounts, createProgress(progress));

            if (fr.funded) {
                Label funded = new Label("\u2713 FULLY FUNDED");
                funded.getStyleClass().add("card-funded");
                card.getChildren().add(funded);
            }
        } else {
            Label none = new Label(fr.wishLoaded ? "No wishes yet" : "Loading...");
            none.getStyleClass().add("no-wishes");
            none.setMaxWidth(Double.MAX_VALUE);
            none.setMaxHeight(Double.MAX_VALUE);
            none.setAlignment(Pos.CENTER);
            VBox.setVgrow(none, Priority.ALWAYS);
            VBox.setMargin(none, new Insets(15, 10, 15, 10));  
            card.getChildren().add(none);
        }

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);

        Label foot = new Label(fr.itemsCount + (fr.itemsCount == 1 ? " WISH" : " WISHES"));
        foot.getStyleClass().add("card-foot");
        Hyperlink view = new Hyperlink("VIEW LIST");
        view.getStyleClass().add("card-link");
        view.setOnAction(e -> {
            SelectedFriend.set(Integer.parseInt(fr.id), fr.name, fr.birthday);
            try {
                goToFriendWishList();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        HBox bottom = new HBox(foot, sp2, view);
        bottom.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(grow, bottom);

        SVGPath zigzag = new SVGPath();
        StringBuilder p = new StringBuilder("M0,0 ");
        int teeth = 70;
        double step = 311.0 / teeth;
        for (int i = 1; i <= teeth; i++) {
            p.append("L").append(step * i).append(",").append(i % 2 == 1 ? 8 : 0).append(" ");
        }
        p.append("Z");
        zigzag.setContent(p.toString());
        zigzag.getStyleClass().add("zigzag");

        VBox wrap = new VBox(card, zigzag);
        wrap.setMaxWidth(311);
        wrap.setPrefWidth(311);
        wrap.getStyleClass().add("card-wrap");
        return wrap;
    }

    private Pane createProgress(double progress) {
        Region track = new Region();
        track.getStyleClass().add("pg-track");
        Region fill = new Region();
        fill.getStyleClass().add("pg-fill");
        track.setManaged(false);
        fill.setManaged(false);
        Circle knob = new Circle(8);
        knob.getStyleClass().add("pg-knob");

        Pane box = new Pane(track, fill, knob);
        box.setMinHeight(16);
        box.setPrefHeight(16);
        box.setMaxHeight(16);

        box.widthProperty().addListener((obs, o, w) -> {
            double width = w.doubleValue();
            double filled = width * progress;
            track.resizeRelocate(0, 4, width, 8);
            fill.resizeRelocate(0, 4, filled, 8);
            knob.setCenterX(Math.max(8, Math.min(filled, width - 8)));
            knob.setCenterY(8);
        });
        return box;
    }

    private String money(double value) {
        return String.format(Locale.US, "E\u00A3%,d", (long) value);
    }

    private String shortDate(String birthday) {
        try {
            return LocalDate.parse(birthday.substring(0, 10))
                    .format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)).toUpperCase();
        } catch (Exception e) {
            return birthday;
        }
    }

    // ---------------- Add friend overlay ----------------
    @FXML
    private void openAddFriend() {
        searchField.clear();
        searchDebounce.stop();          // clear() triggers the debounce, we search right away instead
        addOverlay.setVisible(true);
        searchUsers();
        Platform.runLater(() -> searchField.requestFocus());
    }

    @FXML
    private void closeAddFriend() {
        searchDebounce.stop();
        addOverlay.setVisible(false);
        loadFriends();
        if (RequestsController.instance != null) {
            RequestsController.instance.refresh();
        }
    }

    @FXML
    private void consumeClick(MouseEvent event) {
        event.consume();
    }

    private void searchUsers() {
        String text = searchField.getText() == null ? "" : searchField.getText().trim();
        int version = searchVersion.incrementAndGet();
        int myId = UserSession.getUserId();

        background(() -> {
            String response = ClientConnection.searchUsers(myId, text);
            Platform.runLater(() -> {
                if (version == searchVersion.get()) {   // ignore outdated responses
                    showSearchResults(response);
                }
            });
        });
    }

    private void showSearchResults(String response) {
        resultsBox.getChildren().clear();

        String[] top = response == null ? new String[0] : response.split("\\|", 2);
        if (top.length < 2 || !top[0].equals("SEARCH_SUCCESS") || top[1].isBlank()) {
            resultsBox.getChildren().add(makeLabel("No one found", "m-empty"));
            return;
        }

        for (String row : top[1].split(";")) {
            if (row.isBlank()) {
                continue;
            }
            String[] f = row.split(",");   // id, name, email, status (PENDING / NONE)
            if (f.length < 3) {
                continue;
            }
            boolean pending = f.length > 3 && f[3].equals("PENDING");
            resultsBox.getChildren().add(makeRow(Integer.parseInt(f[0]), f[1], f[2], pending));
        }
    }

    private Label makeLabel(String text, String cssClass) {
        Label label = new Label(text);
        label.getStyleClass().add(cssClass);
        return label;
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

    // row in the Add friend popup
    private HBox makeRow(int userId, String name, String email, boolean pending) {
        Circle circle = new Circle(16);
        circle.getStyleClass().add("avatar-dark");
        StackPane avatar = new StackPane(circle, makeLabel(getInitials(name), "initials"));

        VBox texts = new VBox(2, makeLabel(name, "m-name"), makeLabel(email, "m-sub"));
        texts.setAlignment(Pos.CENTER_LEFT);

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        // right side: either [Send request] or [PENDING  Cancel]
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(10, avatar, texts, space, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("m-row");

        if (pending) {
            showPending(userId, actions);
        } else {
            showSend(userId, actions);
        }
        return row;
    }

    private void showSend(int userId, HBox actions) {
        Button send = new Button("Send request");
        send.getStyleClass().add("btn-accept");
        send.setPrefSize(92, 26);
        send.setOnAction(e -> sendFriendRequest(userId, send, actions));
        actions.getChildren().setAll(send);
    }

    private void showPending(int userId, HBox actions) {
        Hyperlink cancel = new Hyperlink("Cancel");
        cancel.getStyleClass().add("m-cancel");
        cancel.setStyle("-fx-text-fill: #8b1a0f; -fx-underline: true; -fx-cursor: hand;");
        cancel.setMinWidth(Region.USE_PREF_SIZE);
        cancel.setOnAction(e -> cancelFriendRequest(userId, cancel, actions));
        actions.getChildren().setAll(makeLabel("PENDING", "status-pill"), cancel);
    }

    private void sendFriendRequest(int receiverId, Button btn, HBox actions) {
        btn.setDisable(true);
        int myId = UserSession.getUserId();
        background(() -> {
            String res = ClientConnection.sendFriendRequest(myId, receiverId);
            Platform.runLater(() -> {
                // PENDING only when the server really saved it (or says it is already pending)
                if (res != null && (res.startsWith("REQUEST_SUCCESS")
                        || res.equals("REQUEST_ERROR|Request already sent"))) {
                    showPending(receiverId, actions);
                } else {
                    System.out.println("Send request failed: " + res);
                    btn.setText("Try again");
                    btn.setDisable(false);
                }
            });
        });
    }

    private void cancelFriendRequest(int receiverId, Hyperlink link, HBox actions) {
        link.setDisable(true);
        int myId = UserSession.getUserId();
        background(() -> {
            String res = ClientConnection.cancelFriendRequest(myId, receiverId);
            Platform.runLater(() -> {
                if (res != null && res.startsWith("CANCEL_SUCCESS")) {
                    showSend(receiverId, actions);
                } else {
                    // the other person already answered, reload to show the real state
                    searchUsers();
                }
            });
        });
    }

    // ---------------- Navigation ----------------
    @FXML
    private void goToFriendWishList() throws IOException {
        App.setRoot("friendWishlist");
    }

    @FXML
    private void logOut() throws IOException {
        ClientConnection.logout(UserSession.getUserId());
        UserSession.clear();
        App.setRoot("signin");
    }
}