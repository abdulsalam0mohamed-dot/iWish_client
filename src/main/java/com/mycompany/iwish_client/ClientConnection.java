package com.mycompany.iwish_client;

import java.io.*;
import java.net.Socket;
import java.security.MessageDigest;
import java.net.SocketTimeoutException;

public class ClientConnection {

    private static final String SERVER_IP = "127.0.0.1";
    private static final int PORT = 5000;

    private static Socket socket;
    private static PrintWriter out;
    private static BufferedReader in;

    public static boolean connect() {
        try {
            if (socket == null || socket.isClosed()) {
                socket = new Socket(SERVER_IP, PORT);
                 socket.setSoTimeout(10000);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            }
            return true;
        } catch (IOException e) {
            System.out.println("Could not connect to server.");
            return false;
        }
    }

    // messages the server pushes by itself (not replies to our requests)
    public static final java.util.concurrent.ConcurrentLinkedQueue<String> pushes
            = new java.util.concurrent.ConcurrentLinkedQueue<>();

    private static boolean isPush(String line) {
        return line != null && (line.startsWith("GIFT_RECEIVED|")
                || line.startsWith("GIFT_BOUGHT|")
                || line.startsWith("NEW_CHAT|")
                || line.startsWith("NEW_GROUP_CHAT|"));
    }

    public static synchronized String sendRequest(String message) {
        if (!connect() || out == null) {
            return "ERROR|Not connected";
        }
        try {
            out.println(message);
            String line = in.readLine();
            while (isPush(line)) {          // keep it aside and read the real reply
                System.out.println("Server push: " + line);
                pushes.add(line);
                line = in.readLine();
            }
            return line;
        } catch (SocketTimeoutException e) {
            return "ERROR|Timeout";
        } catch (IOException e) {
            return "ERROR|Connection lost";
        }
    }

    /* public static BufferedReader getReader() {
        return in;
    }*/
    public static void disconnect() {
        try {
            if (socket != null) {
                socket.close();
            }
            socket = null;
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String login(String username, String password) {
        //connect();
        return sendRequest("LOGIN|" + username + "|" + hashPassword(password));
    }

    public static String signup(String username, String email, String password, String name, String birthday) {
//        connect();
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
        name = name.replace("|", " ");
        category = category.replace("|", " ");
        note = note.replace("|", " ").replace("\n", " ");
        return sendRequest("ADD_NEW_ITEM|" + userId + "|" + name + "|" + price + "|" + target
                + "|" + category + "|" + note + "|" + (visible ? 1 : 0));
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
        return sendRequest("SEARCH_USERS|" + myId + "|" + text.replace("|", " "));
    }

    public static String declineFriendRequest(int requestId) {
        return sendRequest("DECLINE_REQUEST|" + requestId);
    }

    public static String cancelFriendRequest(int senderId, int receiverId) {
        return sendRequest("CANCEL_REQUEST|" + senderId + "|" + receiverId);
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
        return sendRequest("SEND_CHAT|" + senderId + "|" + receiverId + "|" + message);
    }

    public static String createGroup(int creatorId, String userIdsCommaSeparated) {
        return sendRequest("CREATE_GROUP|" + creatorId + "|" + userIdsCommaSeparated);
    }

    public static String sendGroupChat(int senderId, int groupId, String message) {
        return sendRequest("SEND_GROUP_CHAT|" + senderId + "|" + groupId + "|" + message);
    }

    public static String getSentFriendRequests(int userId) {
        return sendRequest("GET_SENT_REQUESTS|" + userId);
    }

    public static String removeFriend(int userId, int friendId) {
        return sendRequest("REMOVE_FRIEND|" + userId + "|" + friendId);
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