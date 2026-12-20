package com.mycompany.iwish_client;

import java.io.*;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;

public class ClientConnection {
    private static final String SERVER_IP = "192.168.1.22";
    private static final int PORT = 5000;

    private static Socket socket;
    private static PrintWriter out;
    private static BufferedReader in;

    /*
     * The server can send us messages at any time (a new chat, a gift notification...),
     * not only as an answer to our requests. So ONE background thread reads every line:
     *  - lines that start with a "push" word go to the Inbox (on the JavaFX thread)
     *  - every other line is the answer to the request we just sent
     */
    private static final Set<String> PUSH_TYPES = new HashSet<>(Arrays.asList(
            "NEW_CHAT", "NEW_GROUP_CHAT", "GROUP_INVITE",
            "GIFT_RECEIVED", "GIFT_BOUGHT",
            "FRIEND_REQUEST_NOTIFICATION", "FRIEND_REQUEST_ACCEPTED"));

    private static final BlockingQueue<String> responses = new LinkedBlockingQueue<>();
    private static Thread readerThread;

    public static boolean connect() {
        try {
            if (socket == null || socket.isClosed()) {
                socket = new Socket(SERVER_IP, PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                responses.clear();
                startReader(in);
            }
            return true;
        } catch (IOException e) {
            System.out.println("Could not connect to server.");
            return false;
        }
    }

    private static void startReader(BufferedReader reader) {
        readerThread = new Thread(() -> {
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    String type = line.split("\\|", 2)[0];
                    if (PUSH_TYPES.contains(type)) {
                        Inbox.waiting.add(line);
                        Platform.runLater(Inbox::handleWaiting);
                    } else {
                        responses.offer(line);
                    }
                }
            } catch (IOException e) {
                // socket closed (logout / server stopped)
            }
            if (reader == in) {   // not an old connection we already closed
                responses.offer("ERROR|Connection lost");
            }
        }, "server-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public static synchronized String sendRequest(String message) {
        if (!connect() || out == null) {
            return "ERROR|Not connected";
        }
        try {
            out.println(message);
            String answer = responses.poll(10, TimeUnit.SECONDS);
            return answer != null ? answer : "ERROR|No answer from server";
        } catch (InterruptedException e) {
            return "ERROR|Connection lost";
        }
    }

    public static BufferedReader getReader() {
        return in;
    }

    public static void disconnect() {
        try {
            if (socket != null) socket.close();
            socket = null;
            out = null;
            in = null;
        } catch (IOException e) {
            e.printStackTrace();
        }
        Inbox.clear();
    }

    public static String login(String username, String password) {
        connect();
        return sendRequest("LOGIN|" + username + "|" + hashPassword(password));
    }

    public static String signup(String username, String email, String password, String name, String birthday) {
        connect();
        return sendRequest("SIGNUP|" + username + "|" + email + "|" + hashPassword(password) + "|" + name + "|" + birthday);
    }

    public static String logout(int userId) {
        String response = sendRequest("LOGOUT|" + userId);
        disconnect();
        return response;
    }

    public static String getUserData(int userId) {
        return sendRequest("GET_USER_DATA|" + userId);
    }

    public static String getUserWishlist(int userId) {
        return sendRequest("GET_USER_WISHLIST|" + userId);
    }

    public static String addWishItem(int userId, int itemId, double targetAmount) {
        return sendRequest("ADD_WISH_ITEM|" + userId + "|" + itemId + "|" + targetAmount);
    }

    public static String removeWishItem(int wishItemId, int userId) {
        return sendRequest("REMOVE_WISH_ITEM|" + wishItemId + "|" + userId);
    }

    public static String addNewItem(int userId, String name, double price, double target, String category, String note, boolean visible) {
        return sendRequest("ADD_NEW_ITEM|" + userId + "|" + clean(name) + "|" + price + "|" + target
                + "|" + clean(category) + "|" + clean(note) + "|" + (visible ? 1 : 0));
    }

    public static String editWishItem(int wishItemId, int userId, double newTarget) {
        return sendRequest("EDIT_WISH_ITEM|" + wishItemId + "|" + userId + "|" + newTarget);
    }

    public static String contribute(int wishItemId, int contributorId, double amount) {
        return sendRequest("CONTRIBUTE|" + wishItemId + "|" + contributorId + "|" + amount);
    }

    public static String getFriends(int userId) {
        return sendRequest("GET_FRIENDS|" + userId);
    }

    public static String searchUsers(int myId, String text) {
        return sendRequest("SEARCH_USERS|" + myId + "|" + clean(text));
    }

    public static String declineFriendRequest(int requestId) {
        return sendRequest("DECLINE_REQUEST|" + requestId);
    }

    public static String cancelFriendRequest(int senderId, int receiverId) {
        return sendRequest("CANCEL_REQUEST|" + senderId + "|" + receiverId);
    }

    public static String getSentFriendRequests(int userId) {
        return sendRequest("GET_SENT_REQUESTS|" + userId);
    }

    public static String removeFriend(int userId, int friendId) {
        return sendRequest("REMOVE_FRIEND|" + userId + "|" + friendId);
    }

    public static String sendFriendRequest(int senderId, int receiverId) {
        return sendRequest("SEND_REQUEST|" + senderId + "|" + receiverId);
    }

    public static String acceptFriendRequest(int requestId) {
        return sendRequest("ACCEPT_REQUEST|" + requestId);
    }

    public static String getFriendRequests(int userId) {
        return sendRequest("GET_REQUESTS|" + userId);
    }

    public static String sendChat(int senderId, int receiverId, String message) {
        return sendRequest("SEND_CHAT|" + senderId + "|" + receiverId + "|" + clean(message));
    }

    public static String createGroup(int creatorId, String userIdsCommaSeparated) {
        return sendRequest("CREATE_GROUP|" + creatorId + "|" + userIdsCommaSeparated);
    }

    public static String sendGroupChat(int senderId, int groupId, String message) {
        return sendRequest("SEND_GROUP_CHAT|" + senderId + "|" + groupId + "|" + clean(message));
    }

    /** Secret gift group: the gift owner is never a member. Answer: GROUP_CREATED|groupId */
    public static String createGiftGroup(int creatorId, int ownerId, String giftName, String groupName, String memberIdsCommaSeparated) {
        return sendRequest("CREATE_GIFT_GROUP|" + creatorId + "|" + ownerId + "|" + cleanName(giftName) + "|"
                + cleanName(groupName) + "|" + memberIdsCommaSeparated);
    }

    /** Saved messages between me and a friend. Answer: CHAT_HISTORY|senderId~time~text;... */
    public static String getChatHistory(int myId, int friendId) {
        return sendRequest("GET_CHAT_HISTORY|" + myId + "|" + friendId);
    }

    /** Saved messages of a gift group. Answer: GROUP_HISTORY|senderId~time~text;... */
    public static String getGroupHistory(int groupId, int myId) {
        return sendRequest("GET_GROUP_HISTORY|" + groupId + "|" + myId);
    }

    /** My saved notifications, oldest first. Answer: NOTIFICATIONS|time~read~line;... */
    public static String getNotifications(int userId) {
        return sendRequest("GET_NOTIFICATIONS|" + userId);
    }

    public static String markNotificationsRead(int userId) {
        return sendRequest("MARK_NOTIFICATIONS_READ|" + userId);
    }

    /** How many messages of a chat I have read ("f12" = friend 12, "g3" = group 3). */
    public static String markSeen(int userId, String chatKey, int count) {
        return sendRequest("MARK_SEEN|" + userId + "|" + chatKey + "|" + count);
    }

    /** Answer: SEEN|f12~5;g3~2; */
    public static String getSeen(int userId) {
        return sendRequest("GET_SEEN|" + userId);
    }

    /** The secret gift groups I am in. Answer: MY_GROUPS_SUCCESS|group;group;... */
    public static String getMyGroups(int userId) {
        return sendRequest("GET_MY_GROUPS|" + userId);
    }

    /** "|" separates fields and a new line ends a message, so they can't be inside the text. */
    private static String clean(String text) {
        return text == null ? "" : text.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }

    /** Group and gift names also travel inside lists, so these list separators can't be in them either. */
    private static String cleanName(String text) {
        return clean(text).replace(';', ',').replace('~', '-').replace(':', ' ');
    }

   private static String hashPassword(String password) {
    try {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hash = md.digest(password.getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    } catch (Exception e) {
        throw new RuntimeException(e);
    }
}
}
