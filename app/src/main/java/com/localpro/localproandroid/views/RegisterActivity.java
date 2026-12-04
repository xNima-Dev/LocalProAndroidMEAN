package com.localpro.localproandroid.views;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputLayout;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.EmailValidator;
import com.localpro.localproandroid.utils.PasswordValidator;
import com.localpro.localproandroid.utils.PhoneValidator;
import com.localpro.localproandroid.viewmodels.RegisterViewModel;

public class RegisterActivity extends AppCompatActivity {

    private static final int COLOR_RULE_UNMET = Color.parseColor("#94A3B8");

    private EditText etRegisterName, etRegisterEmail, etRegisterPassword, etRegisterPhone;
    private TextInputLayout layoutRegisterPhone, layoutRegisterPassword;
    private LinearLayout layoutPasswordChecklist;
    private TextView tvRuleMinLength, tvRuleUppercase, tvRuleLowercase, tvRuleNumber, tvRuleSpecialChar;
    private Spinner spinnerRole;
    private Button btnRegister;
    private TextView tvLoginLink;

    private RegisterViewModel registerViewModel;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etRegisterName = findViewById(R.id.etRegisterName);
        etRegisterEmail = findViewById(R.id.etRegisterEmail);
        etRegisterPassword = findViewById(R.id.etRegisterPassword);
        layoutRegisterPassword = findViewById(R.id.layoutRegisterPassword);
        layoutPasswordChecklist = findViewById(R.id.layoutPasswordChecklist);
        tvRuleMinLength = findViewById(R.id.tvRuleMinLength);
        tvRuleUppercase = findViewById(R.id.tvRuleUppercase);
        tvRuleLowercase = findViewById(R.id.tvRuleLowercase);
        tvRuleNumber = findViewById(R.id.tvRuleNumber);
        tvRuleSpecialChar = findViewById(R.id.tvRuleSpecialChar);
        spinnerRole = findViewById(R.id.spinnerRole);
        btnRegister = findViewById(R.id.btnRegister);
        tvLoginLink = findViewById(R.id.tvLoginLink);
        etRegisterPhone = findViewById(R.id.etRegisterPhone);
        layoutRegisterPhone = findViewById(R.id.layoutRegisterPhone);

        EmailValidator.attach(etRegisterEmail);
        PhoneValidator.attach(etRegisterPhone, layoutRegisterPhone);
        PasswordValidator.attach(etRegisterPassword, layoutRegisterPassword, layoutPasswordChecklist, status -> {
            updateChecklistUI(status);
            btnRegister.setEnabled(status.isAllValid());
        });

        registerViewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        String[] roles = {"customer", "provider"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, roles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRole.setAdapter(adapter);

        setupObservers();

        btnRegister.setOnClickListener(v -> {
            String name = etRegisterName.getText().toString().trim();
            String email = etRegisterEmail.getText().toString().trim();
            String password = etRegisterPassword.getText() != null ? etRegisterPassword.getText().toString() : "";
            String selectedRole = spinnerRole.getSelectedItem().toString();
            String phoneNumber = etRegisterPhone.getText().toString().trim();

            boolean isEmailValid = EmailValidator.validate(etRegisterEmail);
            boolean isPhoneValid = PhoneValidator.validate(etRegisterPhone, layoutRegisterPhone);
            boolean isPasswordValid = PasswordValidator.validate(etRegisterPassword, layoutRegisterPassword);

            if (name.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else if (!isEmailValid) {
                Toast.makeText(this, EmailValidator.getError(email), Toast.LENGTH_SHORT).show();
            } else if (!isPhoneValid) {
                Toast.makeText(this, PhoneValidator.getError(phoneNumber), Toast.LENGTH_SHORT).show();
            } else if (!isPasswordValid) {
                // Error border and inline message are shown on layoutRegisterPassword
            } else {
                String e164Phone = PhoneValidator.toE164(phoneNumber);
                registerViewModel.register(name, email, password, selectedRole, e164Phone);
            }
        });

        tvLoginLink.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void updateChecklistUI(PasswordValidator.RuleStatus status) {
        updateRuleView(tvRuleMinLength, status.minLength, "At least 8 characters");
        updateRuleView(tvRuleUppercase, status.uppercase, "At least 1 uppercase letter (A-Z)");
        updateRuleView(tvRuleLowercase, status.lowercase, "At least 1 lowercase letter (a-z)");
        updateRuleView(tvRuleNumber, status.digit, "At least 1 number (0-9)");
        updateRuleView(tvRuleSpecialChar, status.specialChar, "At least 1 special character (!@#$...)");
    }

    private void updateRuleView(TextView ruleView, boolean passed, String label) {
        if (passed) {
            ruleView.setText("✓ " + label);
            ruleView.setTextColor(ContextCompat.getColor(this, R.color.lp_green));
        } else {
            ruleView.setText("○ " + label);
            ruleView.setTextColor(COLOR_RULE_UNMET);
        }
    }

    private void setupObservers() {
        registerViewModel.getRegisterResult().observe(this, authResponse -> {
            if (authResponse != null) {
                String token = authResponse.getToken();
                String role = authResponse.getUser().getRole();
                String userId = authResponse.getUser() != null ? authResponse.getUser().getId() : null;

                String apiEmail = authResponse.getUser().getEmail();
                String apiName = authResponse.getUser().getName();
                String enteredEmail = apiEmail != null ? apiEmail : (etRegisterEmail.getText() != null ? etRegisterEmail.getText().toString().trim() : "");
                String savedName = apiName != null ? apiName : (etRegisterName.getText() != null ? etRegisterName.getText().toString().trim() : "Provider");

                SharedPreferences sharedPreferences = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString("auth_token", token);
                editor.putString("user_role", role);
                editor.putString("provider_email", enteredEmail);
                editor.putString("provider_name", savedName);
                editor.putString("customer_name", savedName);

                // Save phone from server in E.164 format
                String apiPhone = authResponse.getUser().getPhoneNumber();
                String e164Phone = PhoneValidator.toE164(apiPhone);
                if (e164Phone == null) {
                    String enteredPhone = etRegisterPhone.getText() != null ? etRegisterPhone.getText().toString() : "";
                    e164Phone = PhoneValidator.toE164(enteredPhone);
                }
                if (e164Phone != null) {
                    editor.putString("provider_phone", e164Phone);
                } else if (apiPhone != null && !apiPhone.isEmpty()) {
                    editor.putString("provider_phone", apiPhone);
                }

                if (userId != null) {
                    editor.putString("user_id", userId);
                    if (role != null && role.equalsIgnoreCase("provider")) {
                        editor.putBoolean("is_onboarded_" + userId, false);
                    }
                }
                editor.apply();

                Toast.makeText(RegisterActivity.this, "Registration Successful!", Toast.LENGTH_SHORT).show();

                Intent intent;
                if (role != null && role.equalsIgnoreCase("provider")) {
                    intent = new Intent(RegisterActivity.this, ProviderOnboardingActivity.class);
                    intent.putExtra("USER_ID", userId);
                } else {
                    intent = new Intent(RegisterActivity.this, CustomerDashboardActivity.class);
                }

                startActivity(intent);
                finish();
            }
        });

        registerViewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(RegisterActivity.this, error, Toast.LENGTH_LONG).show();
            }
        });
    }
}