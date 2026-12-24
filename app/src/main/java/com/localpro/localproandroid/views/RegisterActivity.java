package com.localpro.localproandroid.views;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputLayout;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.EmailValidator;
import com.localpro.localproandroid.utils.PasswordValidator;
import com.localpro.localproandroid.utils.PhoneValidator;
import com.localpro.localproandroid.utils.SessionManager;
import com.localpro.localproandroid.viewmodels.RegisterViewModel;

public class RegisterActivity extends AppCompatActivity {

    private static final String ROLE_CUSTOMER = "customer";
    private static final String ROLE_PROVIDER = "provider";

    private static final int COLOR_RULE_UNMET = Color.parseColor("#94A3B8");
    private static final int COLOR_CYAN = Color.parseColor("#00D2FF");
    private static final int COLOR_BORDER_UNSELECTED = Color.parseColor("#64748B");
    private static final int COLOR_ICON_UNSELECTED = Color.parseColor("#CBD5E1");

    private ScrollView scrollRegister;
    private EditText etRegisterName, etRegisterEmail, etRegisterPassword, etRegisterPhone;
    private TextInputLayout layoutRegisterPhone, layoutRegisterPassword;
    private LinearLayout layoutPasswordChecklist;
    private TextView tvRuleMinLength, tvRuleUppercase, tvRuleLowercase, tvRuleNumber, tvRuleSpecialChar;
    private MaterialCardView cardRoleCustomer, cardRoleProvider;
    private ImageView ivRoleCustomerIcon, ivRoleProviderIcon, ivRoleCustomerCheck, ivRoleProviderCheck;
    private TextView tvRoleError;
    private Button btnRegister;
    private TextView tvLoginLink;

    private String selectedRole = null;
    private RegisterViewModel registerViewModel;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        scrollRegister = findViewById(R.id.scrollRegister);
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
        cardRoleCustomer = findViewById(R.id.cardRoleCustomer);
        cardRoleProvider = findViewById(R.id.cardRoleProvider);
        ivRoleCustomerIcon = findViewById(R.id.ivRoleCustomerIcon);
        ivRoleProviderIcon = findViewById(R.id.ivRoleProviderIcon);
        ivRoleCustomerCheck = findViewById(R.id.ivRoleCustomerCheck);
        ivRoleProviderCheck = findViewById(R.id.ivRoleProviderCheck);
        tvRoleError = findViewById(R.id.tvRoleError);
        btnRegister = findViewById(R.id.btnRegister);
        tvLoginLink = findViewById(R.id.tvLoginLink);
        etRegisterPhone = findViewById(R.id.etRegisterPhone);
        layoutRegisterPhone = findViewById(R.id.layoutRegisterPhone);

        EmailValidator.attach(etRegisterEmail);
        PhoneValidator.attach(etRegisterPhone, layoutRegisterPhone);
        PasswordValidator.attach(etRegisterPassword, layoutRegisterPassword, layoutPasswordChecklist,
                this::updateChecklistUI);

        registerViewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        cardRoleCustomer.setOnClickListener(v -> selectRole(ROLE_CUSTOMER));
        cardRoleProvider.setOnClickListener(v -> selectRole(ROLE_PROVIDER));

        setupObservers();

        btnRegister.setOnClickListener(v -> {
            String name = etRegisterName.getText().toString().trim();
            String email = etRegisterEmail.getText().toString().trim();
            String password = etRegisterPassword.getText() != null ? etRegisterPassword.getText().toString() : "";
            String phoneNumber = etRegisterPhone.getText().toString().trim();

            boolean isNameValid = !name.isEmpty();
            etRegisterName.setError(isNameValid ? null : "Full name is required");

            boolean isEmailValid = EmailValidator.validate(etRegisterEmail);
            boolean isPhoneValid = PhoneValidator.validate(etRegisterPhone, layoutRegisterPhone);
            boolean isPasswordValid = PasswordValidator.validate(etRegisterPassword, layoutRegisterPassword);
            boolean isRoleValid = selectedRole != null;
            tvRoleError.setVisibility(isRoleValid ? View.GONE : View.VISIBLE);

            if (isNameValid && isEmailValid && isPhoneValid && isPasswordValid && isRoleValid) {
                String e164Phone = PhoneValidator.toE164(phoneNumber);
                registerViewModel.register(name, email, password, selectedRole, e164Phone);
                return;
            }

            // Focus the first invalid field (or scroll to the role error if earlier fields are valid).
            if (!isNameValid) {
                etRegisterName.requestFocus();
            } else if (!isEmailValid) {
                etRegisterEmail.requestFocus();
            } else if (!isPhoneValid) {
                etRegisterPhone.requestFocus();
            } else if (!isPasswordValid) {
                etRegisterPassword.requestFocus();
            } else {
                scrollToViewIfNotVisible(tvRoleError);
            }
        });

        tvLoginLink.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void selectRole(String role) {
        selectedRole = role;
        tvRoleError.setVisibility(View.GONE);
        updateRoleCard(cardRoleCustomer, ivRoleCustomerIcon, ivRoleCustomerCheck, ROLE_CUSTOMER.equals(role));
        updateRoleCard(cardRoleProvider, ivRoleProviderIcon, ivRoleProviderCheck, ROLE_PROVIDER.equals(role));
    }

    private void updateRoleCard(MaterialCardView card, ImageView icon, ImageView check, boolean selected) {
        card.setSelected(selected);
        card.setStrokeColor(selected ? COLOR_CYAN : COLOR_BORDER_UNSELECTED);
        card.setStrokeWidth(dpToPx(selected ? 2f : 1.5f));
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(selected ? COLOR_CYAN : COLOR_ICON_UNSELECTED));
        check.setVisibility(selected ? View.VISIBLE : View.GONE);
    }

    private int dpToPx(float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()));
    }

    private void scrollToViewIfNotVisible(View target) {
        scrollRegister.post(() -> {
            Rect targetRect = new Rect(0, 0, target.getWidth(), target.getHeight());
            target.requestRectangleOnScreen(targetRect, false);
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
                SessionManager.resetUnauthorizedGuard();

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