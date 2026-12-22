package com.mycompany.iwish_client;

import java.util.ArrayList;
import java.util.List;

public class UserSession {

    private static int userId;
    private static String name;
    public static final List<String> sentRequests = new ArrayList<>();

    public static void set(int id, String n) {
        userId = id;
        name = n;
    }

    public static int getUserId() {
        return userId;
    }

    public static String getName() {
        return name;
    }

    public static void clear() {
        userId = 0;
        name = null;
    }
}
