package com.mycompany.iwish_client;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/**
 * Keeps everything the server sends us while the app is open:
 * 1-to-1 chats, secret gift groups (and their messages) and notifications.
 *
 * Messages arrive even when the user is on another screen, so they are stored here
 * and every screen draws itself from this store when it opens.
 * The screen that is open now registers a listener to redraw when something new arrives.
 *
 * Note: the server keeps chats and groups in memory only, so they are gone after a server restart.
 */
public class Inbox {

    // ---------------- data classes ----------------

    public static class ChatMessage {
        public final int senderId;
        public final String text;
        public final boolean mine;
        public final String time;

        ChatMessage(int senderId, String text, boolean mine) {
            this(senderId, text, mine, now());
        }

        ChatMessage(int senderId, String text, boolean mine, String time) {
            this.senderId = senderId;
            this.text = text;
            this.mine = mine;
            this.time = time;
        }
    }

    public static class Group {
        public int id, ownerId, creatorId;
        public String ownerName = "", giftName = "", groupName = "";
        public final Map<Integer, String> members = new LinkedHashMap<>();
        public final List<ChatMessage> messages = new ArrayList<>();
    }

    public static class Friend {
        public final int id;
        public final String name;
        public String birthday = "";
        public final List<String> giftIdeas = new ArrayList<>();   // items on the friend's wish list that still need money

        Friend(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static class Notice {
        public final String type;     // GIFT_RECEIVED, GIFT_BOUGHT, FRIEND_REQUEST, FRIEND_ACCEPTED, GROUP_INVITE
        public final String title;
        public final String text;
        public String time;
        public final String[] data;   // the raw message parts (the video notice needs them)
        public boolean unread = true;

        Notice(String type, String title, String text, String[] data) {
            this.type = type;
            this.title = title;
            this.text = text;
            this.data = data;
            this.time = now();
        }
    }

    // ---------------- the store ----------------

    private static final Map<Integer, String> names = new LinkedHashMap<>();
    private static final Map<Integer, List<ChatMessage>> chats = new LinkedHashMap<>();
    private static final Map<Integer, Group> groups = new LinkedHashMap<>();
    private static final List<Notice> notices = new ArrayList<>();

    /** Notification settings (the switches on the Notifications screen). */
    public static boolean notifyWishBought = true;
    public static boolean notifyItemComplete = true;
    public static boolean notifyFriendRequests = true;
    public static boolean notifySecretChats = true;

    /** The open screen's "something new arrived" callback (gets the message type). */
    private static Consumer<String> listener;
    private static String listenerPage;

    /** Called by a screen when it opens. Only that screen is redrawn, and only while it is open. */
    public static void setListener(Consumer<String> l) {
        listener = l;
        listenerPage = App.getCurrentPage();
    }

    public static boolean isLoggedIn() {
        return App.currentUserId != -1;
    }

    public static int me() {
        return App.currentUserId;
    }

    /** Called on the JavaFX thread for every message the server pushes to us. */
    // pushed lines from the server that the screen thread has not handled yet
    static final ConcurrentLinkedQueue<String> waiting = new ConcurrentLinkedQueue<>();

    public static void handleWaiting() {
        String line;
        while ((line = waiting.poll()) != null) {
            onPush(line);
        }
    }

    public static void onPush(String line) {
        String[] p = line.split("\\|", -1);
        String type = p[0];
        try {
            switch (type) {
                case "NEW_CHAT": {                       // NEW_CHAT|senderId|message
                    int from = Integer.parseInt(p[1]);
                    chatWith(from).add(new ChatMessage(from, p[2], false));
                    break;
                }
                case "NEW_GROUP_CHAT": {                 // NEW_GROUP_CHAT|groupId|senderId|message
                    int groupId = Integer.parseInt(p[1]);
                    if (!groups.containsKey(groupId)) {
                        loadGroups();
                    }
                    Group g = groups.get(groupId);
                    if (g != null) {
                        g.messages.add(new ChatMessage(Integer.parseInt(p[2]), p[3], false));
                    }
                    break;
                }
                case "GROUP_INVITE": {                   // GROUP_INVITE|<group>
                    Group g = parseGroup(p[1]);
                    if (g != null) {
                        groups.putIfAbsent(g.id, g);
                        if (notifySecretChats) {
                            String by = g.members.getOrDefault(g.creatorId, "A friend");
                            notices.add(0, new Notice("GROUP_INVITE", "You were added to \"" + g.groupName + "\"",
                                    by + " started a secret gift group for " + g.ownerName + "'s " + g.giftName
                                    + ". " + g.ownerName + " can't see it.", p));
                        }
                    }
                    break;
                }
                case "GIFT_RECEIVED": {                  // GIFT_RECEIVED|item|BUYERS|price|count|video
                    if (notifyWishBought) {
                        String item = part(p, 1);
                        notices.add(0, new Notice("GIFT_RECEIVED", "Your " + item + " was bought",
                                titleCase(part(p, 2)) + " bought your " + item + ". " + money(part(p, 3))
                                + " was collected from " + part(p, 4) + (part(p, 4).equals("1") ? " friend." : " friends."), p));
                    }
                    break;
                }
                case "GIFT_BOUGHT":                      // GIFT_BOUGHT|text
                    if (notifyItemComplete) {
                        notices.add(0, new Notice("GIFT_BOUGHT", "A gift you chipped in for is complete", part(p, 1), p));
                    }
                    break;
                case "FRIEND_REQUEST_NOTIFICATION":      // FRIEND_REQUEST_NOTIFICATION|text
                    if (notifyFriendRequests) {
                        notices.add(0, new Notice("FRIEND_REQUEST", "New friend request", part(p, 1), p));
                    }
                    break;
                case "FRIEND_REQUEST_ACCEPTED":          // FRIEND_REQUEST_ACCEPTED|text
                    if (notifyFriendRequests) {
                        notices.add(0, new Notice("FRIEND_ACCEPTED", "Friend request accepted", part(p, 1), p));
                    }
                    break;
                default:
                    return;
            }
        } catch (RuntimeException e) {
            System.out.println("Could not read server message: " + line);
            return;
        }
        if (!loadingSaved && listener != null && App.getCurrentPage().equals(listenerPage)) {
            listener.accept(type);
        }
    }

    /** Forget everything (logout). */
    public static void clear() {
        names.clear();
        chats.clear();
        groups.clear();
        notices.clear();
        seen.clear();
        historyLoaded.clear();
        waiting.clear();
        listener = null;
    }

    // ---------------- unread counts ----------------

    // how many messages of each chat the user has already looked at ("f12" = friend 12, "g3" = group 3)
    private static final Map<String, Integer> seen = new LinkedHashMap<>();

    public static int unreadChat(int friendId) {
        return Math.max(0, chatWith(friendId).size() - seen.getOrDefault("f" + friendId, 0));
    }

    public static int unreadGroup(Group g) {
        return Math.max(0, g.messages.size() - seen.getOrDefault("g" + g.id, 0));
    }

    public static void markChatSeen(int friendId) {
        saveSeen("f" + friendId, chatWith(friendId).size());
    }

    public static void markGroupSeen(Group g) {
        saveSeen("g" + g.id, g.messages.size());
    }

    // remembers it on the server too, so the badges are right after the next login
    private static void saveSeen(String key, int count) {
        if (seen.getOrDefault(key, -1) != count) {
            seen.put(key, count);
            ClientConnection.markSeen(me(), key, count);
        }
    }

    // ---------------- chats ----------------

    public static List<ChatMessage> chatWith(int friendId) {
        return chats.computeIfAbsent(friendId, k -> new ArrayList<>());
    }

    /** Sends a 1-to-1 message and keeps it. Returns false if the server did not take it. */
    public static boolean sendChat(int friendId, String text) {
        String answer = ClientConnection.sendChat(me(), friendId, text);
        if (answer != null && answer.startsWith("CHAT_SENT_SUCCESS")) {
            chatWith(friendId).add(new ChatMessage(me(), text, true));
            return true;
        }
        return false;
    }

    public static boolean sendGroupChat(int groupId, String text) {
        Group g = groups.get(groupId);
        String answer = ClientConnection.sendGroupChat(me(), groupId, text);
        if (g != null && answer != null && answer.startsWith("GROUP_CHAT_SENT_SUCCESS")) {
            g.messages.add(new ChatMessage(me(), text, true));
            return true;
        }
        return false;
    }

    // ---------------- saved messages ----------------

    // chats whose old messages we already got from the server since login ("f12", "g3")
    private static final Set<String> historyLoaded = new HashSet<>();

    /** Gets the saved messages of my chats and groups once after login (this is how missed messages arrive). */
    public static void loadHistory(List<Friend> friends) {
        if (historyLoaded.add("seen")) {
            String answer = ClientConnection.getSeen(me());   // SEEN|f12~5;g3~2;
            if (answer != null && answer.startsWith("SEEN|")) {
                for (String row : answer.substring("SEEN|".length()).split(";")) {
                    String[] m = row.split("~");
                    if (m.length == 2) seen.put(m[0], Integer.parseInt(m[1]));
                }
            }
        }
        for (Friend f : friends) {
            if (historyLoaded.add("f" + f.id)) {
                List<ChatMessage> old = readHistory(ClientConnection.getChatHistory(me(), f.id), "CHAT_HISTORY|");
                if (old != null) {
                    waiting.removeIf(l -> l.startsWith("NEW_CHAT|" + f.id + "|"));   // already in the history
                    chats.put(f.id, old);
                    seenUntilMyLastMessage("f" + f.id, old);
                }
            }
        }
        for (Group g : groups.values()) {
            if (historyLoaded.add("g" + g.id)) {
                List<ChatMessage> old = readHistory(ClientConnection.getGroupHistory(g.id, me()), "GROUP_HISTORY|");
                if (old != null) {
                    waiting.removeIf(l -> l.startsWith("NEW_GROUP_CHAT|" + g.id + "|"));   // already in the history
                    g.messages.clear();
                    g.messages.addAll(old);
                    seenUntilMyLastMessage("g" + g.id, old);
                }
            }
        }
    }

    // answer looks like: CHAT_HISTORY|senderId~time~text;senderId~time~text;
    private static List<ChatMessage> readHistory(String answer, String start) {
        if (answer == null || !answer.startsWith(start)) return null;
        List<ChatMessage> list = new ArrayList<>();
        for (String row : answer.substring(start.length()).split(";")) {
            String[] m = row.split("~", 3);
            if (m.length < 3) continue;
            try {
                int sender = Integer.parseInt(m[0]);
                list.add(new ChatMessage(sender, m[2], sender == me(), m[1]));
            } catch (NumberFormatException e) {
                // skip a broken row
            }
        }
        return list;
    }

    // messages after my last reply count as new (the ones I missed)
    private static void seenUntilMyLastMessage(String key, List<ChatMessage> list) {
        if (seen.containsKey(key)) return;
        int count = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).mine) count = i + 1;
        }
        seen.put(key, count);
    }

    // ---------------- saved notifications ----------------

    private static boolean loadingSaved = false;

    /** Gets my saved notifications once after login (so the ones sent while I was offline show too). */
    public static void loadNotifications() {
        if (!historyLoaded.add("notifications")) return;
        String answer = ClientConnection.getNotifications(me());   // NOTIFICATIONS|time~read~line;...
        if (answer == null || !answer.startsWith("NOTIFICATIONS|")) return;

        // the saved list already has everything that came live, so start again from it
        notices.removeIf(n -> !n.type.equals("FRIEND_REQUEST"));
        waiting.removeIf(l -> !l.startsWith("NEW_CHAT|") && !l.startsWith("NEW_GROUP_CHAT|")
                && !l.startsWith("FRIEND_REQUEST_NOTIFICATION|"));

        loadingSaved = true;
        for (String row : answer.substring("NOTIFICATIONS|".length()).split(";")) {
            String[] m = row.split("~", 3);
            if (m.length < 3) continue;
            int before = notices.size();
            onPush(m[2]);
            if (notices.size() > before) {
                notices.get(0).time = m[0];
                notices.get(0).unread = !m[1].equals("true");
            }
        }
        loadingSaved = false;
    }

    // ---------------- friends ----------------

    /** My friends from the server (GET_FRIENDS gives one row per wish item, so rows are merged). */
    public static List<Friend> loadFriends() {
        Map<Integer, Friend> byId = new LinkedHashMap<>();
        String answer = ClientConnection.getFriends(me());
        if (answer != null && answer.startsWith("FRIENDS_SUCCESS|")) {
            for (String row : answer.substring("FRIENDS_SUCCESS|".length()).split(";")) {
                String[] f = row.split(",");
                if (f.length < 6) continue;
                try {
                    int id = Integer.parseInt(f[0].trim());
                    Friend friend = byId.computeIfAbsent(id, k -> new Friend(id, f[1]));
                    friend.birthday = f[2];
                    names.put(id, f[1]);
                    boolean hasItem = !f[3].equals("NONE") && !f[3].equals("null");
                    boolean stillOpen = Double.parseDouble(f[4]) < Double.parseDouble(f[5]);
                    if (hasItem && stillOpen && !friend.giftIdeas.contains(f[3])) {
                        friend.giftIdeas.add(f[3]);
                    }
                } catch (NumberFormatException e) {
                    // skip a broken row
                }
            }
        }
        return new ArrayList<>(byId.values());
    }

    /** A user's name: from my friends, a group, or (last) from the server. */
    public static String nameOf(int userId) {
        if (userId == me()) return "You";
        String n = names.get(userId);
        if (n != null) return n;
        for (Group g : groups.values()) {
            if (g.members.containsKey(userId)) return g.members.get(userId);
        }
        String answer = ClientConnection.getUserData(userId);   // USER_DATA_SUCCESS|id|username|email|name|...
        if (answer != null && answer.startsWith("USER_DATA_SUCCESS")) {
            String[] p = answer.split("\\|");
            if (p.length > 4) {
                names.put(userId, p[4]);
                return p[4];
            }
        }
        return "Friend";
    }

    // ---------------- groups ----------------

    public static List<Group> groups() {
        return new ArrayList<>(groups.values());
    }

    public static Group group(int id) {
        return groups.get(id);
    }

    /** Ask the server which secret groups I am in (keeps the messages we already have). */
    public static void loadGroups() {
        String answer = ClientConnection.getMyGroups(me());
        if (answer == null || !answer.startsWith("MY_GROUPS_SUCCESS|")) return;
        for (String row : answer.substring("MY_GROUPS_SUCCESS|".length()).split(";")) {
            Group g = parseGroup(row);
            if (g != null && !groups.containsKey(g.id)) {
                groups.put(g.id, g);
            }
        }
    }

    /** Creates a secret gift group. Returns the new group id, or -1 (message in error[0]). */
    public static int createGiftGroup(Friend owner, String giftName, String groupName, List<Friend> members, String[] error) {
        StringBuilder ids = new StringBuilder();
        for (Friend f : members) {
            if (ids.length() > 0) ids.append(",");
            ids.append(f.id);
        }
        String answer = ClientConnection.createGiftGroup(me(), owner.id, giftName, groupName, ids.toString());
        if (answer != null && answer.startsWith("GROUP_CREATED|")) {
            int id = Integer.parseInt(answer.split("\\|")[1].trim());
            Group g = new Group();
            g.id = id;
            g.ownerId = owner.id;
            g.ownerName = owner.name;
            g.creatorId = me();
            g.giftName = giftName;
            g.groupName = groupName;
            g.members.put(me(), "You");
            for (Friend f : members) {
                g.members.put(f.id, f.name);
            }
            groups.put(id, g);
            return id;
        }
        error[0] = answer != null && answer.contains("|") ? answer.substring(answer.indexOf('|') + 1) : "The server did not answer";
        return -1;
    }

    /** id~ownerId~ownerName~giftName~groupName~creatorId~memberId:name,memberId:name */
    static Group parseGroup(String text) {
        String[] f = text.split("~", -1);
        if (f.length < 7) return null;
        try {
            Group g = new Group();
            g.id = Integer.parseInt(f[0].trim());
            g.ownerId = Integer.parseInt(f[1].trim());
            g.ownerName = f[2];
            g.giftName = f[3];
            g.groupName = f[4];
            g.creatorId = Integer.parseInt(f[5].trim());
            for (String m : f[6].split(",")) {
                String[] idName = m.split(":", 2);
                if (idName.length == 2) {
                    g.members.put(Integer.parseInt(idName[0].trim()), idName[1]);
                }
            }
            return g;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------------- notifications ----------------

    public static List<Notice> notices() {
        return notices;
    }

    public static int unreadCount() {
        int n = 0;
        for (Notice x : notices) {
            if (x.unread) n++;
        }
        return n;
    }

    public static void markAllRead() {
        for (Notice x : notices) {
            x.unread = false;
        }
        ClientConnection.markNotificationsRead(me());
    }

    // ---------------- small helpers ----------------

    private static String now() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"));
    }

    private static String part(String[] p, int i) {
        return i < p.length ? p[i] : "";
    }

    /** "SARA ADEL - NOUR" -> "Sara Adel, Nour" */
    static String titleCase(String buyers) {
        StringBuilder sb = new StringBuilder();
        for (String person : buyers.split(" - ")) {
            if (sb.length() > 0) sb.append(", ");
            String[] words = person.trim().toLowerCase().split(" ");
            for (int i = 0; i < words.length; i++) {
                if (words[i].isEmpty()) continue;
                if (i > 0) sb.append(" ");
                String[] pieces = words[i].split("-", -1);   // "el-sayed" -> "El-Sayed"
                for (int j = 0; j < pieces.length; j++) {
                    if (j > 0) sb.append("-");
                    if (!pieces[j].isEmpty()) sb.append(Character.toUpperCase(pieces[j].charAt(0))).append(pieces[j].substring(1));
                }
            }
        }
        return sb.toString();
    }

    /** "850.0" -> "E£850" */
    static String money(String amount) {
        try {
            double d = Double.parseDouble(amount);
            return "E£" + (d == Math.floor(d) ? String.valueOf((long) d) : String.format("%.2f", d));
        } catch (NumberFormatException e) {
            return "E£" + amount;
        }
    }
}
