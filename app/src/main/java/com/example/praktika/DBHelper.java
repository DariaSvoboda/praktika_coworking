package com.example.praktika;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "coworking.db";
    private static final int DB_VERSION = 5;

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "login TEXT UNIQUE NOT NULL," +
                "password_hash TEXT NOT NULL)");

        db.execSQL("CREATE TABLE tariffs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "price REAL NOT NULL," +
                "hours INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE places (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "room TEXT NOT NULL," +
                "type TEXT NOT NULL)");

        db.execSQL("CREATE TABLE bookings (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "place_id INTEGER NOT NULL," +
                "tariff_id INTEGER NOT NULL," +
                "date TEXT NOT NULL," +
                "time_start TEXT NOT NULL," +
                "time_end TEXT NOT NULL," +
                "status TEXT DEFAULT 'Создано')");

        addTestData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS bookings");
        db.execSQL("DROP TABLE IF EXISTS places");
        db.execSQL("DROP TABLE IF EXISTS tariffs");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    private void addTestData(SQLiteDatabase db) {

        db.execSQL("INSERT INTO tariffs(name, price, hours) VALUES('Базовый', 300.0, 2)");
        db.execSQL("INSERT INTO tariffs(name, price, hours) VALUES('Стандарт', 500.0, 4)");
        db.execSQL("INSERT INTO tariffs(name, price, hours) VALUES('Премиум', 800.0, 8)");

        db.execSQL("INSERT INTO places(name, room, type) VALUES('Стол 1', 'Зал', 'свободное')");
        db.execSQL("INSERT INTO places(name, room, type) VALUES('Стол 2', 'Зал', 'фиксированное')");
        db.execSQL("INSERT INTO places(name, room, type) VALUES('Конференц-стол', 'Переговорная', 'фиксированное')");
        db.execSQL("INSERT INTO places(name, room, type) VALUES('Кабинет VIP', 'Кабинет', 'фиксированное')");

    }

    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return password;
        }
    }

    public static boolean checkPassword(String password, String hash) {
        return hashPassword(password).equals(hash);
    }
}