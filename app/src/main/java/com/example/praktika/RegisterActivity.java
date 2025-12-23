package com.example.praktika;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText login = findViewById(R.id.login);
        EditText password = findViewById(R.id.password);
        Button btnReg = findViewById(R.id.btnReg);

        DBHelper dbHelper = new DBHelper(this);

        btnReg.setOnClickListener(v -> {
            String loginText = login.getText().toString();
            String passwordText = password.getText().toString();

            if (loginText.isEmpty() || passwordText.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
                return;
            }
            if (loginText.length() < 5 || loginText.length() > 30) {
                Toast.makeText(this, "Логин: 5-30 символов", Toast.LENGTH_SHORT).show();
                return;
            }
            if (passwordText.length() < 4 || passwordText.length() > 20) {
                Toast.makeText(this, "Пароль: 4-20 символов", Toast.LENGTH_SHORT).show();
                return;
            }
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            Cursor cursor = db.rawQuery(
                    "SELECT * FROM users WHERE login=?",
                    new String[]{loginText}
            );

            if (cursor.getCount() > 0) {
                Toast.makeText(this, "Логин уже занят", Toast.LENGTH_SHORT).show();
                cursor.close();
                return;
            }
            cursor.close();

            String hashedPassword = DBHelper.hashPassword(passwordText);
            db.execSQL("INSERT INTO users(login, password_hash) VALUES(?,?)",
                    new Object[]{loginText, hashedPassword});

            Toast.makeText(this, "Регистрация успешна", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}