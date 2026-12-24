package com.localpro.localproandroid.views;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.OnboardingValidator;
import com.localpro.localproandroid.utils.SessionManager;
import com.localpro.localproandroid.viewmodels.OnboardingViewModel;

public class ProviderOnboardingActivity extends AppCompatActivity {

    private TextView tvStepIndicator;
    private ProgressBar pbSteps;
    private View layoutLoading;
    private ProgressBar pbUploadProgress;
    private TextView tvUploadStatus;

    private OnboardingViewModel viewModel;
    private String userId;
    private int currentStep = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_onboarding);

        View rootView = findViewById(R.id.rootOnboarding);
        final int baseLeft = rootView.getPaddingLeft();
        final int baseTop = rootView.getPaddingTop();
        final int baseRight = rootView.getPaddingRight();
        final int baseBottom = rootView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    baseLeft + systemBars.left,
                    baseTop + systemBars.top,
                    baseRight + systemBars.right,
                    baseBottom + systemBars.bottom
            );
            return WindowInsetsCompat.CONSUMED;
        });

        userId = getIntent().getStringExtra("USER_ID");
        if (userId == null) {
            SharedPreferences sharedPrefs = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
            userId = sharedPrefs.getString("user_id", null);
        }

        if (userId == null) {
            Toast.makeText(this, SessionManager.MESSAGE_SESSION_EXPIRED, Toast.LENGTH_LONG).show();
            SessionManager.logoutAndNavigateToLogin(this);
            finish();
            return;
        }

        View btnOnboardingLogout = findViewById(R.id.btnOnboardingLogout);
        if (btnOnboardingLogout != null) {
            btnOnboardingLogout.setOnClickListener(v -> confirmLogout());
        }

        tvStepIndicator = findViewById(R.id.tvStepIndicator);
        pbSteps = findViewById(R.id.pbSteps);
        layoutLoading = findViewById(R.id.layoutLoading);
        pbUploadProgress = findViewById(R.id.pbUploadProgress);
        tvUploadStatus = findViewById(R.id.tvUploadStatus);

        // Initialize Shared ViewModel scoped to this Activity and load any saved draft
        viewModel = new ViewModelProvider(this).get(OnboardingViewModel.class);
        viewModel.loadDraft(getSharedPreferences("LocalProPrefs", MODE_PRIVATE), userId);

        setupObservers();

        // Load the first step fragment
        goToStep(1);
    }

    private void setupObservers() {
        // Observe loading state
        viewModel.getIsLoading().observe(this, isLoading -> {
            if (isLoading != null) {
                layoutLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
                if (!isLoading && pbUploadProgress != null && tvUploadStatus != null) {
                    pbUploadProgress.setProgress(0);
                    tvUploadStatus.setText("Preparing upload...");
                }
            }
        });

        // Observe upload progress
        viewModel.getUploadProgress().observe(this, progress -> {
            if (progress != null && pbUploadProgress != null && tvUploadStatus != null) {
                pbUploadProgress.setProgress(progress);
                if (progress < 100) {
                    tvUploadStatus.setText("Uploading documents... " + progress + "%");
                } else {
                    tvUploadStatus.setText("Finalizing submission...");
                }
            }
        });

        // Observe errors
        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });

        // Observe API success
        viewModel.getOnboardingResult().observe(this, response -> {
            if (response != null) {
                Toast.makeText(this, response.getMessage(), Toast.LENGTH_LONG).show();

                // Save onboarding state in SharedPreferences
                SharedPreferences sharedPrefs = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
                String savedUserId = sharedPrefs.getString("user_id", userId != null ? userId : "");
                SharedPreferences.Editor editor = sharedPrefs.edit();
                editor.putBoolean("is_onboarded_" + savedUserId, true);
                editor.putString("verification_status_" + savedUserId, "PENDING");

                // Cache categories and bio so Profile screen can display them
                String cat = viewModel.getCategory().getValue();
                String displayCats = OnboardingValidator.formatCategoriesForDisplay(
                        viewModel.getSelectedCategories().getValue(),
                        cat,
                        viewModel.getOtherServiceType().getValue()
                );
                String bio = viewModel.getBio().getValue();
                if (cat != null && !cat.trim().isEmpty()) {
                    editor.putString("provider_category", cat.trim());
                }
                if (displayCats != null && !displayCats.trim().isEmpty()) {
                    editor.putString("provider_categories", displayCats.trim());
                }
                if (bio != null && !bio.trim().isEmpty()) {
                    editor.putString("provider_bio", bio.trim());
                }
                editor.apply();

                // Clear onboarding draft after successful submit
                viewModel.clearDraft(sharedPrefs, userId);

                // Navigate to Verification Pending screen until admin approves
                Intent intent = new Intent(this, VerificationPendingActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    public void goToStep(int step) {
        currentStep = step;
        Fragment fragment;
        String indicatorText;
        int progress;

        switch (step) {
            case 1:
                fragment = new Step1BasicDetailsFragment();
                indicatorText = "Step 1 of 3";
                progress = 33;
                break;
            case 2:
                fragment = new Step2BioFragment();
                indicatorText = "Step 2 of 3";
                progress = 66;
                break;
            case 3:
                fragment = new Step3DocumentsFragment();
                indicatorText = "Step 3 of 3";
                progress = 100;
                break;
            default:
                return;
        }

        tvStepIndicator.setText(indicatorText);
        pbSteps.setProgress(progress);

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    public void submitOnboardingForm() {
        SharedPreferences sharedPrefs = getSharedPreferences("LocalProPrefs", MODE_PRIVATE);
        String token = sharedPrefs.getString("auth_token", null);
        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(this, "Session expired. Please log in again.", Toast.LENGTH_LONG).show();
            return;
        }
        viewModel.submitOnboarding(token, getContentResolver(), getCacheDir());
    }

    private void confirmLogout() {
        DarkDialogHelper.showConfirm(
                this,
                "Log out?",
                "Your onboarding progress is saved as a draft. Are you sure you want to log out?",
                "Log out",
                "Cancel",
                true,
                () -> {
                    SessionManager.logoutAndNavigateToLogin(this);
                    finish();
                }
        );
    }

    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() {
        if (currentStep > 1) {
            goToStep(currentStep - 1);
        } else {
            DarkDialogHelper.showConfirm(
                    this,
                    "Exit onboarding?",
                    "Your progress is saved as a draft. Are you sure you want to exit?",
                    "Exit",
                    "Stay",
                    false,
                    this::finish
            );
        }
    }
}