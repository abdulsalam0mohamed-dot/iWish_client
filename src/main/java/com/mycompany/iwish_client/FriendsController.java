package com.mycompany.iwish_client;

import java.io.IOException;
import java.util.ArrayList;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

public class FriendsController {

    @FXML
    private StackPane addOverlay;
    @FXML
    private TextField searchField;
    @FXML
    private VBox resultsBox;

    private String[] names = {
        "Layla Ashraf",
        "Omar Khaled",
        "Adam Fathy"
    };

    private String[] mutuals = {
        "2 mutual friends",
        "no mutual friends",
        "no mutual friends"
    };

    private ArrayList<String> pending = new ArrayList<>();

    @FXML
    private void initialize() {
        resultsBox.setSpacing(12);
        searchField.textProperty().addListener((obs, oldText, newText) -> showResults());
        showResults();
    }

    @FXML
    private void openAddFriend() {
        searchField.clear();
        addOverlay.setVisible(true);
        Platform.runLater(() -> searchField.requestFocus());
    }

    @FXML
    private void closeAddFriend() {
        addOverlay.setVisible(false);
    }

    @FXML
    private void consumeClick(MouseEvent event) {
        event.consume();
    }

    private void showResults() {
        resultsBox.getChildren().clear();

        String text = searchField.getText().trim().toLowerCase();

        for (int i = 0; i < names.length; i++) {
            if (names[i].toLowerCase().contains(text)) {
                resultsBox.getChildren().add(makeRow(names[i], mutuals[i]));
            }
        }

        if (resultsBox.getChildren().isEmpty()) {
            resultsBox.getChildren().add(makeLabel("No one found", "m-empty"));
        }
    }

    private Label makeLabel(String text, String cssClass) {
        Label label = new Label(text);
        label.getStyleClass().add(cssClass);
        return label;
    }

    private String getInitials(String name) {
        String[] parts = name.split(" ");
        return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
    }

    private HBox makeRow(String name, String mutual) {

        Circle circle = new Circle(16);
        circle.getStyleClass().add("avatar-dark");
        StackPane avatar = new StackPane(circle, makeLabel(getInitials(name), "initials"));

        VBox texts = new VBox(2, makeLabel(name, "m-name"));
        texts.setAlignment(Pos.CENTER_LEFT);

        boolean isPending = pending.contains(name);

        if (!isPending) {
            Label sub = makeLabel(mutual, "m-sub");
            if (!mutual.startsWith("no")) {
                sub.getStyleClass().add("m-sub-hot");
            }
            texts.getChildren().add(sub);
        }

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        HBox row = new HBox(10, avatar, texts, space);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("m-row");

        if (isPending) {

            Hyperlink cancel = new Hyperlink("Cancel");
            cancel.getStyleClass().add("m-cancel");
            cancel.setOnAction(e -> {
                pending.remove(name);
                showResults();
            });
            row.getChildren().addAll(makeLabel("PENDING", "status-pill"), cancel);
        } else {
            Button send = new Button("Send request");
            send.getStyleClass().add("btn-accept");
            send.setPrefSize(92, 26);
            send.setOnAction(e -> {
                pending.add(name);
                showResults();
            });
            row.getChildren().add(send);
        }

        return row;
    }
    @FXML
    private void goToFriendWishList() throws IOException {
        App.setRoot("friendWishlist");
    }
    @FXML
    private void logOut() throws IOException {
        App.setRoot("signin");
    }
}
