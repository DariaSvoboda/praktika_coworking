package com.example.praktika;

public class AppState {
    public static int currentUserId = -1;
    public static String currentUserLogin = "";

    public static boolean isLoggedIn() {
        return currentUserId != -1;
    }
    public static void logout() {
        currentUserId = -1;
        currentUserLogin = "";
    }
}