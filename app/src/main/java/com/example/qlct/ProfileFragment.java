package com.example.qlct;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

public class ProfileFragment extends Fragment {
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        SharedPreferences preferences = requireContext().getSharedPreferences(AppUi.USER_PREFS, Context.MODE_PRIVATE);
        String username = preferences.getString(AppUi.USERNAME, "");
        FinanceStore store = AppUi.finance(requireContext());
        DbHelper dbHelper = store.helper;

        TextView nameView = view.findViewById(R.id.tvProfileName);
        TextView usernameView = view.findViewById(R.id.tvProfileUsername);
        String fullName = dbHelper.getHoTen(store.owner);
        nameView.setText(TextUtils.isEmpty(fullName) ? getString(R.string.ql_profile_default) : fullName);
        usernameView.setText(username);
        usernameView.setVisibility(username.isEmpty() ? View.GONE : View.VISIBLE);

        View editName = view.findViewById(R.id.btnEditProfile);
        editName.setOnClickListener(button -> {
            View form = inflater.inflate(R.layout.ql_edit_profile, null);
            TextInputLayout field = form.findViewById(R.id.editNameField);
            EditText nameInput = form.findViewById(R.id.editNameInput);
            nameInput.setText(nameView.getText());
            AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.ql_edit_name)
                    .setView(form)
                    .setNegativeButton(R.string.ql_cancel, null)
                    .setPositiveButton(R.string.ql_save, null)
                    .create();
            dialog.setOnShowListener(ignored ->
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(save -> {
                        String newName = nameInput.getText().toString().trim();
                        if (newName.isEmpty()) {
                            field.setError(getString(R.string.ql_required));
                        } else if (dbHelper.updateHoTen(store.owner, newName)) {
                            nameView.setText(newName);
                            dialog.dismiss();
                        } else {
                            field.setError(getString(R.string.ql_update_name_failed));
                        }
                    }));
            dialog.show();
        });

        view.findViewById(R.id.profileFinanceTools).setOnClickListener(button -> FinanceToolsActivity.open(requireContext()));
        view.findViewById(R.id.btnChangePassword).setOnClickListener(button -> {
            AppCompatActivity activity = (AppCompatActivity) requireActivity();
            FinanceForm form = new FinanceForm(activity);
            EditText current = form.password("Mật khẩu hiện tại");
            EditText next = form.password("Mật khẩu mới");
            EditText confirm = form.password("Nhập lại mật khẩu mới");
            form.show("Đổi mật khẩu", dialog -> {
                String password = next.getText().toString().trim();
                if (password.length() < 6) {
                    throw new IllegalArgumentException(getString(R.string.ql_password_length));
                }
                if (!password.equals(confirm.getText().toString().trim())) {
                    throw new IllegalArgumentException(getString(R.string.ql_password_mismatch));
                }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                String oldPassword = current.getText().toString().trim();
                AppUi.runIo(activity, () -> dbHelper.changePassword(store.owner, oldPassword, password), changed -> {
                    if (changed) {
                        dialog.dismiss();
                        Toast.makeText(activity, "Đã đổi mật khẩu.", Toast.LENGTH_SHORT).show();
                    } else {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                        current.setError("Mật khẩu hiện tại chưa đúng.");
                    }
                }, error -> {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    Toast.makeText(activity, R.string.ql_operation_failed, Toast.LENGTH_LONG).show();
                });
            });
        });

        view.findViewById(R.id.btnLogout).setOnClickListener(button -> {
            preferences.edit().clear().apply();
            Intent intent = new Intent(requireContext(), MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
        return view;
    }
}
