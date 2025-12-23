package com.example.praktika;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class BookingActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        if (AppState.currentUserId == -1) {
            Toast.makeText(this, "Сначала войдите в систему", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Spinner placesSpinner = findViewById(R.id.spinnerPlaces);
        Spinner tariffsSpinner = findViewById(R.id.spinnerTariffs);
        EditText dateEditText = findViewById(R.id.editDate);
        EditText startTimeEditText = findViewById(R.id.editStartTime);
        EditText endTimeEditText = findViewById(R.id.editEndTime);
        Button saveButton = findViewById(R.id.btnSave);

        DBHelper dbHelper = new DBHelper(this);

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor placesCursor = db.rawQuery("SELECT id, name, room, type FROM places", null);

        if (placesCursor.getCount() == 0) {
            Toast.makeText(this, "Нет доступных мест", Toast.LENGTH_SHORT).show();
            placesCursor.close();
            finish();
            return;
        }

        String[] placeNames = new String[placesCursor.getCount()];
        final int[] placeIds = new int[placesCursor.getCount()];

        int i = 0;
        while (placesCursor.moveToNext()) {
            placeIds[i] = placesCursor.getInt(0);
            String name = placesCursor.getString(1);
            String room = placesCursor.getString(2);
            String type = placesCursor.getString(3);

            placeNames[i] = name + " (" + room + ", " + type + ")";
            i++;
        }
        placesCursor.close();

        ArrayAdapter<String> placesAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                placeNames
        );
        placesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        placesSpinner.setAdapter(placesAdapter);

        Cursor tariffsCursor = db.rawQuery("SELECT id, name, price, hours FROM tariffs", null);

        if (tariffsCursor.getCount() == 0) {
            Toast.makeText(this, "Нет доступных тарифов", Toast.LENGTH_SHORT).show();
            tariffsCursor.close();
            finish();
            return;
        }

        String[] tariffNames = new String[tariffsCursor.getCount()];
        final int[] tariffIds = new int[tariffsCursor.getCount()];

        i = 0;
        while (tariffsCursor.moveToNext()) {
            tariffIds[i] = tariffsCursor.getInt(0);
            String name = tariffsCursor.getString(1);
            double price = tariffsCursor.getDouble(2);
            int hours = tariffsCursor.getInt(3);

            tariffNames[i] = name + " - " + (int)price + " руб./" + hours + "ч";
            i++;
        }
        tariffsCursor.close();

        ArrayAdapter<String> tariffsAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                tariffNames
        );
        tariffsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        tariffsSpinner.setAdapter(tariffsAdapter);

        saveButton.setOnClickListener(v -> {
            try {
                String date = dateEditText.getText().toString().trim();
                String startTime = startTimeEditText.getText().toString().trim();
                String endTime = endTimeEditText.getText().toString().trim();

                int placePos = placesSpinner.getSelectedItemPosition();
                int tariffPos = tariffsSpinner.getSelectedItemPosition();

                if (placePos < 0 || tariffPos < 0) {
                    Toast.makeText(this, "Выберите место и тариф", Toast.LENGTH_SHORT).show();
                    return;
                }

                int placeId = placeIds[placePos];
                int tariffId = tariffIds[tariffPos];

                if (date.isEmpty()) {
                    Toast.makeText(this, "Введите дату", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (startTime.isEmpty() || endTime.isEmpty()) {
                    Toast.makeText(this, "Введите время", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!date.matches("\\d{2}\\.\\d{2}\\.\\d{4}")) {
                    Toast.makeText(this, "Дата: ДД.ММ.ГГГГ", Toast.LENGTH_SHORT).show();
                    return;
                }
                SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                Date selectedDate = sdf.parse(date);
                Date today = new Date();
                Calendar todayCal = Calendar.getInstance();
                todayCal.setTime(today);
                todayCal.set(Calendar.HOUR_OF_DAY, 0);
                todayCal.set(Calendar.MINUTE, 0);
                todayCal.set(Calendar.SECOND, 0);
                todayCal.set(Calendar.MILLISECOND, 0);

                Calendar selectedCal = Calendar.getInstance();
                selectedCal.setTime(selectedDate);
                selectedCal.set(Calendar.HOUR_OF_DAY, 0);
                selectedCal.set(Calendar.MINUTE, 0);
                selectedCal.set(Calendar.SECOND, 0);
                selectedCal.set(Calendar.MILLISECOND, 0);

                if (selectedCal.before(todayCal)) {
                    Toast.makeText(this, "Нельзя бронировать на прошедшую дату", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!startTime.matches("\\d{2}:\\d{2}") || !endTime.matches("\\d{2}:\\d{2}")) {
                    Toast.makeText(this, "Время: ЧЧ:ММ", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (endTime.compareTo(startTime) <= 0) {
                    Toast.makeText(this, "Конец должен быть позже начала", Toast.LENGTH_SHORT).show();
                    return;
                }

                String conflictCheckQuery =
                        "SELECT COUNT(*) FROM bookings " +
                                "WHERE place_id = ? AND date = ? " +
                                "AND NOT (time_end <= ? OR time_start >= ?) " +
                                "AND status IN ('Создано', 'Активно')";

                Cursor conflictCursor = db.rawQuery(conflictCheckQuery,
                        new String[]{String.valueOf(placeId), date, startTime, endTime});

                if (conflictCursor.moveToFirst() && conflictCursor.getInt(0) > 0) {
                    Toast.makeText(this, "Место уже занято на это время", Toast.LENGTH_SHORT).show();
                    conflictCursor.close();
                    return;
                }
                conflictCursor.close();

                SQLiteDatabase dbWrite = dbHelper.getWritableDatabase();
                dbWrite.execSQL(
                        "INSERT INTO bookings(user_id, place_id, tariff_id, date, time_start, time_end) VALUES(?,?,?,?,?,?)",
                        new Object[]{AppState.currentUserId, placeId, tariffId, date, startTime, endTime}
                );

                Toast.makeText(this, "Бронирование создано!", Toast.LENGTH_SHORT).show();
                finish();

            } catch (Exception e) {
                Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                e.printStackTrace();
            }
        });
    }
}