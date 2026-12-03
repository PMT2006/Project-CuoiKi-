package com.example.projectcuoikiltdd;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/** Quên mật khẩu: gửi email -> dán liên kết -> nhập mật khẩu mới + xác nhận. */
public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etEmail, etResetLink, etNewPass, etConfirmPass;
    private TextView btnSend, btnConfirmReset, tvResult;
    private View cardReset;
    private final Account account = new Account();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        etEmail = findViewById(R.id.edtForgotEmail);
        btnSend = findViewById(R.id.btnSendReset);
        tvResult = findViewById(R.id.tvResult);
        cardReset = findViewById(R.id.cardReset);
        etResetLink = findViewById(R.id.edtResetLink);
        etNewPass = findViewById(R.id.edtNewPass);
        etConfirmPass = findViewById(R.id.edtConfirmPass);
        btnConfirmReset = findViewById(R.id.btnConfirmReset);

        String email = getIntent().getStringExtra("email");
        if (email != null && !email.isEmpty()) {
            etEmail.setText(email);
            etEmail.setSelection(email.length());
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvBackToLogin).setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendReset());
        btnConfirmReset.setOnClickListener(v -> confirmReset());
    }

    private void sendReset() {
        String email = etEmail.getText().toString().trim();

        if (email.isEmpty()) {
            etEmail.setError("Vui lòng nhập email");
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Email không hợp lệ");
            etEmail.requestFocus();
            return;
        }

        tvResult.setVisibility(View.GONE);
        btnSend.setEnabled(false);
        account.resetPassword(email, new Account.Callback() {
            @Override
            public void onSuccess() {
                if (isFinishing() || isDestroyed()) return;
                btnSend.setEnabled(true);
                tvResult.setText("Nếu " + email + " đã được đăng ký, bạn sẽ nhận được email. "
                        + "Hãy sao chép liên kết trong email (kể cả thư rác), quay lại đây "
                        + "và nhập mật khẩu mới.");
                tvResult.setVisibility(View.VISIBLE);
                cardReset.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                btnSend.setEnabled(true);
                Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmReset() {
        String link = etResetLink.getText().toString().trim();
        String newPass = etNewPass.getText().toString();
        String confirm = etConfirmPass.getText().toString();

        String oobCode = extractOobCode(link);
        if (oobCode == null) {
            etResetLink.setError("Liên kết không hợp lệ (phải chứa oobCode)");
            etResetLink.requestFocus();
            return;
        }
        if (newPass.length() < 8) {
            etNewPass.setError("Mật khẩu tối thiểu 8 ký tự");
            etNewPass.requestFocus();
            return;
        }
        if (!newPass.equals(confirm)) {
            etConfirmPass.setError("Mật khẩu xác nhận không khớp");
            etConfirmPass.requestFocus();
            return;
        }

        btnConfirmReset.setEnabled(false);
        account.confirmReset(oobCode, newPass, new Account.Callback() {
            @Override
            public void onSuccess() {
                if (isFinishing() || isDestroyed()) return;
                btnConfirmReset.setEnabled(true);
                cardReset.setVisibility(View.GONE);
                etResetLink.setText("");
                etNewPass.setText("");
                etConfirmPass.setText("");
                tvResult.setText("Đã đặt lại mật khẩu thành công. Bạn có thể bấm Đăng nhập bên dưới.");
                tvResult.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                btnConfirmReset.setEnabled(true);
                Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Lấy oobCode từ liên kết dán vào; nếu người dùng dán thẳng mã thì dùng luôn. */
    private String extractOobCode(String input) {
        if (input.isEmpty()) return null;
        if (input.startsWith("http")) {
            String code = Uri.parse(input).getQueryParameter("oobCode");
            return (code == null || code.isEmpty()) ? null : code;
        }
        return input;
    }

    /** Quay lại app sau khi copy liên kết trong email: tự điền vào ô liên kết. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || cardReset.getVisibility() != View.VISIBLE) return;
        if (etResetLink.getText().length() > 0) return;

        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return;
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;

        CharSequence text = clip.getItemAt(0).getText();
        if (text != null && text.toString().contains("oobCode=")) {
            etResetLink.setText(text.toString().trim());
            Toast.makeText(this, "Đã dán liên kết từ email", Toast.LENGTH_SHORT).show();
        }
    }
}