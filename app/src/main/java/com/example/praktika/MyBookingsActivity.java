package com.example.praktika;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;
import java.util.Locale;

public class MyBookingsActivity extends AppCompatActivity {

    private DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_bookings);

        if (AppState.currentUserId == -1) {
            Toast.makeText(this, "Сначала войдите в систему", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        TextView bookingsTextView = findViewById(R.id.Bron);
        EditText idEditText = findViewById(R.id.etId);
        Button cancelButton = findViewById(R.id.btnCancel);
        Button refreshButton = findViewById(R.id.btnRefresh);

        dbHelper = new DBHelper(this);

        updateExpiredBookings();
        loadBookings(bookingsTextView);

        refreshButton.setOnClickListener(v -> {
            updateExpiredBookings();
            loadBookings(bookingsTextView);
        });

        cancelButton.setOnClickListener(v -> {
            String bookingId = idEditText.getText().toString().trim();

            if (bookingId.isEmpty()) {
                Toast.makeText(this, "Введите ID бронирования", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                cancelBooking(Integer.parseInt(bookingId));
                loadBookings(bookingsTextView);
                idEditText.setText("");
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Введите корректный ID", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateExpiredBookings() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH) + 1;
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        String currentDate = String.format(Locale.getDefault(), "%02d.%02d.%04d", day, month, year);
        String currentTime = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);

        String updateQuery =
                "UPDATE bookings SET status = CASE " +
                        "    WHEN date < ? OR (date = ? AND time_end < ?) THEN 'Завершено' " +
                        "    WHEN date = ? AND time_start <= ? AND time_end > ? THEN 'Активно' " +
                        "    ELSE status " +
                        "END " +
                        "WHERE status IN ('Создано', 'Активно')";

        db.execSQL(updateQuery, new String[]{
                currentDate, currentDate, currentTime,
                currentDate, currentTime, currentTime
        });
    }

    private void loadBookings(TextView textView) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String query = "SELECT b.id, p.name, t.name, b.date, b.time_start, b.time_end, b.status, " +
                "p.room, p.type, t.price, t.hours " +
                "FROM bookings b " +
                "JOIN places p ON b.place_id = p.id " +
                "JOIN tariffs t ON b.tariff_id = t.id " +
                "WHERE b.user_id = ? " +
                "ORDER BY b.date DESC, b.time_start DESC";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(AppState.currentUserId)});

        StringBuilder result = new StringBuilder();

        if (cursor.getCount() == 0) {
            result.append("У вас нет бронирований\n");
        } else {
            while (cursor.moveToNext()) {
                result.append("ID: ").append(cursor.getInt(0)).append("\n")
                        .append("Место: ").append(cursor.getString(1))
                        .append(" (").append(cursor.getString(7))
                        .append(", ").append(cursor.getString(8))
                        .append(")\n")
                        .append("Тариф: ").append(cursor.getString(2))
                        .append(" - ").append(cursor.getDouble(9))
                        .append(" руб./").append(cursor.getInt(10))
                        .append("ч\n")
                        .append("Дата: ").append(cursor.getString(3)).append("\n")
                        .append("Время: ").append(cursor.getString(4))
                        .append(" - ").append(cursor.getString(5)).append("\n")
                        .append("Статус: ").append(cursor.getString(6)).append("\n\n");
            }
        }

        textView.setText(result.toString());
        cursor.close();
    }

    private void cancelBooking(int bookingId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT status FROM bookings WHERE id = ? AND user_id = ?",
                new String[]{String.valueOf(bookingId), String.valueOf(AppState.currentUserId)});

        if (cursor.moveToFirst()) {
            String status = cursor.getString(0);

            if (status.equals("Создано") || status.equals("Активно")) {
                db.execSQL("UPDATE bookings SET status = 'Отменено' WHERE id = ?",
                        new String[]{String.valueOf(bookingId)});
                Toast.makeText(this, "Бронирование отменено", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Нельзя отменить бронирование со статусом: " + status,
                        Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Бронирование не найдено", Toast.LENGTH_SHORT).show();
        }

        cursor.close();
    }
}