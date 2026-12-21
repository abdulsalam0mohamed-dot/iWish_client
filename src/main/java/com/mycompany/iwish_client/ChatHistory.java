package com.mycompany.iwish_client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Saves the chats on this computer, one text file per chat:
 * .iwish/user_(my id)/f3.txt is my chat with friend 3, g5.txt is secret group 5.
 * One line per message: senderId|date|text
 */
public class ChatHistory {

    private static Path file(String chat) {
        return Paths.get(System.getProperty("user.home"), ".iwish", "user_" + Inbox.me(), chat + ".txt");
    }

    public static void save(String chat, Inbox.ChatMessage m) {
        if (!Inbox.isLoggedIn()) return;
        try {
            Files.createDirectories(file(chat).getParent());
            Files.write(file(chat), Arrays.asList(m.senderId + "|" + m.date + "|" + m.text),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Could not save the chat: " + e.getMessage());
        }
    }

    public static List<Inbox.ChatMessage> load(String chat) {
        List<Inbox.ChatMessage> messages = new ArrayList<>();
        if (!Inbox.isLoggedIn() || !Files.exists(file(chat))) return messages;
        try {
            for (String line : Files.readAllLines(file(chat))) {
                try {
                    String[] p = line.split("\\|", 3);
                    int senderId = Integer.parseInt(p[0]);
                    messages.add(new Inbox.ChatMessage(senderId, p[2], senderId == Inbox.me(), LocalDateTime.parse(p[1])));
                } catch (RuntimeException e) {
                    // skip a broken line
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read the chat: " + e.getMessage());
        }
        return messages;
    }
}
