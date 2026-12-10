
package com.mycompany.iwish_client;

import javafx.fxml.FXML;
import javafx.scene.layout.HBox;
import java.io.IOException;

public class SidebarController {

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
