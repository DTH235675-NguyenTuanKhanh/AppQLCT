package com.example.qlct;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        AppUi.applyWindowInsets(this);

        TextInputLayout usernameField = findViewById(R.id.loginUsernameField);
        TextInputLayout passwordField = findViewById(R.id.loginPasswordField);
        EditText usernameInput = findViewById(R.id.etTenDangNhap);
        EditText passwordInput = findViewById(R.id.etMatKhau);
        Button login = findViewById(R.id.btnDangNhap);
        login.setOnClickListener(view -> {
            usernameField.setError(null);
            passwordField.setError(null);
            String username = usernameInput.getText().toString().trim();
            String password = passwordInput.getText().toString().trim();

            if (username.isEmpty()) {
                usernameField.setError(getString(R.string.ql_required));
                usernameInput.requestFocus();
            } else if (password.isEmpty()) {
                passwordField.setError(getString(R.string.ql_required));
                passwordInput.requestFocus();
            } else {
                login.setEnabled(false);
                login.setText(R.string.ql_login_working);
                AppUi.runIo(this, () -> {
                    try (DbHelper db = new DbHelper(this)) {
                        return db.authenticate(username, password);
                    }
                }, owner -> {
                    login.setEnabled(true);
                    login.setText(R.string.btn_login);
                    if (owner > 0) {
                        AppUi.startSession(this, owner, username);
                        startActivity(new Intent(this, HomeActivity.class));
                        finish();
                    } else {
                        passwordField.setError(getString(R.string.ql_login_invalid));
                        passwordInput.requestFocus();
                    }
                }, error -> {
                    login.setEnabled(true);
                    login.setText(R.string.btn_login);
                    Toast.makeText(this, R.string.ql_operation_failed, Toast.LENGTH_LONG).show();
                });
            }
        });
        passwordInput.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                if (login.isEnabled()) {
                    login.performClick();
                }
                return true;
            }
            return false;
        });
        findViewById(R.id.tvDangKy).setOnClickListener(view ->
                startActivity(new Intent(this, DangKyActivity.class)));
    }
}
