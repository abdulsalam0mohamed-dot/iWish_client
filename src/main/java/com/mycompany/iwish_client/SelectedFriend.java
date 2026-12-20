package com.mycompany.iwish_client;

public class SelectedFriend {
    private static int id;
    private static String name;
    private static String birthday;

    public static void set(int i, String n, String b) {
        id = i;
        name = n;
        birthday = b;
    }

    public static int getId() { return id; }
    public static String getName() { return name; }
    public static String getBirthday() { return birthday; }
}