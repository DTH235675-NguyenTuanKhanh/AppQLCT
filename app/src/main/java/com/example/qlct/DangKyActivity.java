package com.example.qlct;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;

public class DangKyActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dang_ky);
        AppUi.applyWindowInsets(this);

        TextInputLayout nameField = findViewById(R.id.registerNameField);
        TextInputLayout usernameField = findViewById(R.id.registerUsernameField);
        TextInputLayout passwordField = findViewById(R.id.registerPasswordField);
        TextInputLayout confirmField = findViewById(R.id.registerConfirmField);
        TextInputLayout[] fields = {nameField, usernameField, passwordField, confirmField};

        findViewById(R.id.tvQuayLai).setOnClickListener(view -> finish());
        Button register = findViewById(R.id.btnDangKy);
        register.setOnClickListener(view -> {
            EditText firstEmpty = null;
            for (TextInputLayout field : fields) {
                EditText input = field.getEditText();
                boolean isEmpty = input.getText().toString().trim().isEmpty();
                field.setError(isEmpty ? getString(R.string.ql_required) : null);
                if (firstEmpty == null && isEmpty) {
                    firstEmpty = input;
                }
            }
            if (firstEmpty != null) {
                firstEmpty.requestFocus();
                return;
            }

            String name = nameField.getEditText().getText().toString().trim();
            String username = usernameField.getEditText().getText().toString().trim();
            String password = passwordField.getEditText().getText().toString().trim();
            String confirmation = confirmField.getEditText().getText().toString().trim();
            if (password.length() < 6) {
                passwordField.setError(getString(R.string.ql_password_length));
                passwordField.getEditText().requestFocus();
            } else if (!password.equals(confirmation)) {
                confirmField.setError(getString(R.string.ql_password_mismatch));
                confirmField.getEditText().requestFocus();
            } else {
                view.setEnabled(false);
                register.setText(R.string.ql_register_working);
                AppUi.runIo(this, () -> {
                    try (DbHelper database = new DbHelper(this)) {
                        return database.insertUser(username, password, name);
                    }
                }, registered -> {
                    view.setEnabled(true);
                    register.setText(R.string.ql_register_action);
                    if (registered) {
                        Toast.makeText(this, R.string.ql_registration_success, Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        usernameField.setError(getString(R.string.ql_user_exists));
                        usernameField.getEditText().requestFocus();
                    }
                }, error -> {
                    view.setEnabled(true);
                    register.setText(R.string.ql_register_action);
                    Toast.makeText(this, R.string.ql_registration_error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
