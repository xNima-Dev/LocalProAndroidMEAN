package com.localpro.localproandroid.views;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.EmailValidator;
import com.localpro.localproandroid.utils.SessionManager;
import com.localpro.localproandroid.viewmodels.LoginViewModel;

public class MainActivity extends AppCompatActivity {
     private TextInputEditText etEmail, etPassword;
     private MaterialButton btnLogin;
     private LoginViewModel loginViewModel;

    @Override
    protected void onCreate (Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SharedPreferences sharedPreferences = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
        String existingToken = sharedPreferences.getString("auth_token", null);
        String savedRole = sharedPreferences.getString("user_role", null);
        String savedUserId = sharedPreferences.getString("user_id", null);

        if (existingToken != null && !existingToken.trim().isEmpty()) {
            Intent intent;
            if (savedRole != null && savedRole.equalsIgnoreCase("provider")) {
                Log.d("DEBUG_TAG", "Checking onboarding for ID: " + savedUserId);
                boolean isOnboarded = sharedPreferences.getBoolean("is_onboarded_" + savedUserId, false);
                Log.d("DEBUG_TAG", "Is Onboarded: " + isOnboarded);
                if (!isOnboarded) {
                    intent = new Intent(MainActivity.this, ProviderOnboardingActivity.class);
                    intent.putExtra("USER_ID", savedUserId);
                } else {
                    String verificationStatus = sharedPreferences.getString("verification_status_" + savedUserId, "PENDING");
                    if ("APPROVED".equalsIgnoreCase(verificationStatus)) {
                        intent = new Intent(MainActivity.this, ProviderDashboardActivity.class);
                    } else {
                        intent = new Intent(MainActivity.this, VerificationPendingActivity.class);
                    }
                }
            } else {
                intent = new Intent(MainActivity.this, CustomerDashboardActivity.class);
            }
            startActivity(intent);
            finish();
            return;
        }

        // User is on the login form: reset the 401 guard so a subsequent login starts clean
        SessionManager.resetUnauthorizedGuard();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);

        EmailValidator.attach(etEmail);

        loginViewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        setupObservers();

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

            if (!EmailValidator.validate(etEmail)) {
                return;
            }

            if (TextUtils.isEmpty(password)) {
                etPassword.setError("Password is required");
                return;
            }

            loginViewModel.login(email, password);
        });

        TextView tvRegisterLink = findViewById(R.id.tvRegisterLink);
        tvRegisterLink.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void setupObservers() {
        loginViewModel.getLoginResult().observe(this, authResponse -> {
            if (authResponse != null) {
                String token = authResponse.getToken();
                String role = authResponse.getUser().getRole();
                String userId = authResponse.getUser() != null ? authResponse.getUser().getId() : null;

                Toast.makeText(MainActivity.this, "Welcome " + role + "! Login Successful", Toast.LENGTH_LONG).show();

                SharedPreferences sharedPreferences = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString("auth_token", token);
                editor.putString("user_role", role);

                // Save email and name so Provider Dashboard can display them
                String apiEmail = authResponse.getUser().getEmail();
                String apiName = authResponse.getUser().getName();
                String enteredEmail = apiEmail != null ? apiEmail : (etEmail.getText() != null ? etEmail.getText().toString().trim() : "");
                String savedName = apiName != null ? apiName : "Provider";
                
                editor.putString("provider_email", enteredEmail);
                editor.putString("provider_name", savedName);
                editor.putString("customer_name", savedName);

                // Save phone number from server if available
                String apiPhone = authResponse.getUser().getPhoneNumber();
                if (apiPhone != null && !apiPhone.isEmpty()) {
                    editor.putString("provider_phone", apiPhone);
                }

                boolean isOnboardedFromServer = false;
                if (userId != null) {
                    editor.putString("user_id", userId);
                    isOnboardedFromServer = authResponse.getUser().getProviderProfile() != null;
                    if (isOnboardedFromServer) {
                        editor.putBoolean("is_onboarded_" + userId, true);
                        String verificationStatus = authResponse.getUser().getProviderProfile().getVerificationStatus();
                        editor.putString(
                                "verification_status_" + userId,
                                verificationStatus != null ? verificationStatus : "PENDING"
                        );
                        String displayCats = authResponse.getUser().getProviderProfile().getDisplayCategory();
                        if (displayCats != null && !displayCats.trim().isEmpty()) {
                            editor.putString("provider_categories", displayCats);
                        }
                        String legacyCat = authResponse.getUser().getProviderProfile().getServiceCategory();
                        if (legacyCat != null && !legacyCat.trim().isEmpty()) {
                            editor.putString("provider_category", legacyCat);
                        }
                    }
                }
                editor.apply();
                SessionManager.resetUnauthorizedGuard();

                Toast.makeText(MainActivity.this, "Login Successful!", Toast.LENGTH_SHORT).show();

                Intent intent;
                if (role != null && role.equalsIgnoreCase("provider")) {
                    boolean isOnboarded = sharedPreferences.getBoolean("is_onboarded_" + userId, false) || isOnboardedFromServer;
                    if (!isOnboarded) {
                        intent = new Intent(MainActivity.this, ProviderOnboardingActivity.class);
                        intent.putExtra("USER_ID", userId);
                    } else {
                        String serverStatus = authResponse.getUser().getProviderProfile() != null
                                ? authResponse.getUser().getProviderProfile().getVerificationStatus()
                                : null;
                        String verificationStatus = serverStatus != null
                                ? serverStatus
                                : sharedPreferences.getString("verification_status_" + userId, "PENDING");
                        if ("APPROVED".equalsIgnoreCase(verificationStatus)) {
                            intent = new Intent(MainActivity.this, ProviderDashboardActivity.class);
                        } else {
                            intent = new Intent(MainActivity.this, VerificationPendingActivity.class);
                        }
                    }
                } else {
                    intent = new Intent(MainActivity.this, CustomerDashboardActivity.class);
                }
                startActivity(intent);
                finish();
            }
        });

        loginViewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show();
            }
        });
    }
}
