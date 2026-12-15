package com.localpro.localproandroid.views;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.localpro.localproandroid.R;
import com.localpro.localproandroid.api.RetrofitClient;
import com.localpro.localproandroid.models.AuthResponse;
import com.localpro.localproandroid.models.ProviderProfile;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VerificationPendingActivity extends AppCompatActivity {

    private TextView tvStatusBadge;
    private TextView tvVerificationTitle;
    private TextView tvVerificationMessage;
    private ProgressBar pbRefreshing;
    private Button btnRefreshStatus;
    private Button btnResubmitDocs;
    private Button btnPendingLogout;

    private SharedPreferences sharedPreferences;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verification_pending);

        sharedPreferences = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
        userId = sharedPreferences.getString("user_id", "");

        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvVerificationTitle = findViewById(R.id.tvVerificationTitle);
        tvVerificationMessage = findViewById(R.id.tvVerificationMessage);
        pbRefreshing = findViewById(R.id.pbRefreshing);
        btnRefreshStatus = findViewById(R.id.btnRefreshStatus);
        btnResubmitDocs = findViewById(R.id.btnResubmitDocs);
        btnPendingLogout = findViewById(R.id.btnPendingLogout);

        String cachedStatus = sharedPreferences.getString("verification_status_" + userId, "PENDING");
        renderStatus(cachedStatus);

        btnRefreshStatus.setOnClickListener(v -> refreshStatus(true));

        btnResubmitDocs.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProviderOnboardingActivity.class);
            intent.putExtra("USER_ID", userId);
            startActivity(intent);
            finish();
        });

        btnPendingLogout.setOnClickListener(v -> logoutUser());

        refreshStatus(false);
    }

    private void renderStatus(String status) {
        if ("REJECTED".equalsIgnoreCase(status)) {
            tvStatusBadge.setText("REJECTED");
            tvStatusBadge.setTextColor(Color.parseColor("#FCA5A5"));
            tvVerificationTitle.setText("Verification Rejected");
            tvVerificationMessage.setText(
                    "Your verification submission was rejected. Please review your ID document photos and details, then resubmit for review."
            );
            btnResubmitDocs.setVisibility(View.VISIBLE);
        } else {
            tvStatusBadge.setText("PENDING");
            tvStatusBadge.setTextColor(Color.parseColor("#FBBF24"));
            tvVerificationTitle.setText("Verification Pending");
            tvVerificationMessage.setText(
                    "Your ID and profile details have been submitted. An admin will review your verification shortly. You will be able to access your provider dashboard and accept jobs once approved."
            );
            btnResubmitDocs.setVisibility(View.GONE);
        }
    }

    private void refreshStatus(boolean showFeedback) {
        String token = sharedPreferences.getString("auth_token", null);
        if (token == null || token.trim().isEmpty()) {
            logoutUser();
            return;
        }

        pbRefreshing.setVisibility(View.VISIBLE);
        btnRefreshStatus.setEnabled(false);

        RetrofitClient.getApiService().getProfile("Bearer " + token).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                pbRefreshing.setVisibility(View.GONE);
                btnRefreshStatus.setEnabled(true);

                if (response.isSuccessful() && response.body() != null && response.body().getUser() != null) {
                    ProviderProfile profile = response.body().getUser().getProviderProfile();
                    String status = profile != null && profile.getVerificationStatus() != null
                            ? profile.getVerificationStatus()
                            : "PENDING";

                    sharedPreferences.edit()
                            .putString("verification_status_" + userId, status)
                            .apply();

                    if ("APPROVED".equalsIgnoreCase(status)) {
                        if (showFeedback) {
                            Toast.makeText(VerificationPendingActivity.this, "Account approved!", Toast.LENGTH_SHORT).show();
                        }
                        Intent intent = new Intent(VerificationPendingActivity.this, ProviderDashboardActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                        return;
                    }

                    renderStatus(status);
                    if (showFeedback) {
                        String msg = "REJECTED".equalsIgnoreCase(status)
                                ? "Verification was rejected. Please resubmit your documents."
                                : "Still pending admin approval.";
                        Toast.makeText(VerificationPendingActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                } else if (response.code() == 401 || response.code() == 403) {
                    Toast.makeText(VerificationPendingActivity.this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show();
                    logoutUser();
                } else if (showFeedback) {
                    Toast.makeText(VerificationPendingActivity.this, "Could not refresh status (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                pbRefreshing.setVisibility(View.GONE);
                btnRefreshStatus.setEnabled(true);
                if (showFeedback) {
                    Toast.makeText(VerificationPendingActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void logoutUser() {
        sharedPreferences.edit()
                .remove("auth_token")
                .remove("user_role")
                .remove("user_id")
                .remove("provider_email")
                .remove("provider_name")
                .apply();

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
