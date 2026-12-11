package com.localpro.localproandroid.views;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.OnboardingValidator;
import com.localpro.localproandroid.viewmodels.OnboardingViewModel;

public class Step2BioFragment extends Fragment {

    private static final int COLOR_COUNTER_DEFAULT = Color.parseColor("#94A3B8");

    private EditText etBio;
    private TextView tvBioCounter;
    private Button btnBack, btnNext;

    private OnboardingViewModel viewModel;
    private boolean isRestoring = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_step2_bio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(OnboardingViewModel.class);

        etBio = view.findViewById(R.id.etBio);
        tvBioCounter = view.findViewById(R.id.tvBioCounter);
        btnBack = view.findViewById(R.id.btnBackStep2);
        btnNext = view.findViewById(R.id.btnNextStep2);

        restoreState();

        etBio.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (isRestoring) return;
                String trimmed = s != null ? s.toString().trim() : "";
                updateBioCounter(trimmed.length());
                viewModel.setBio(trimmed);
                saveDraft();
            }
        });

        btnBack.setOnClickListener(v -> {
            viewModel.setBio(etBio.getText().toString().trim());
            saveDraft();

            if (getActivity() instanceof ProviderOnboardingActivity) {
                ((ProviderOnboardingActivity) getActivity()).goToStep(1);
            }
        });

        btnNext.setOnClickListener(v -> {
            String bio = etBio.getText().toString().trim();
            viewModel.setBio(bio);
            saveDraft();

            if (validateInput()) {
                if (getActivity() instanceof ProviderOnboardingActivity) {
                    ((ProviderOnboardingActivity) getActivity()).goToStep(3);
                }
            }
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        viewModel.setBio(etBio.getText().toString().trim());
        saveDraft();
    }

    private void restoreState() {
        isRestoring = true;
        String savedBio = viewModel.getBio().getValue();
        if (savedBio != null) {
            etBio.setText(savedBio);
            updateBioCounter(savedBio.trim().length());
        } else {
            updateBioCounter(0);
        }
        isRestoring = false;
    }

    private void updateBioCounter(int length) {
        tvBioCounter.setText(length + " / " + OnboardingValidator.BIO_MAX_LENGTH
                + " (min " + OnboardingValidator.BIO_MIN_LENGTH + ")");
        if (length >= OnboardingValidator.BIO_MIN_LENGTH
                && length <= OnboardingValidator.BIO_MAX_LENGTH) {
            tvBioCounter.setTextColor(ContextCompat.getColor(requireContext(), R.color.lp_green));
        } else if (length > OnboardingValidator.BIO_MAX_LENGTH) {
            tvBioCounter.setTextColor(ContextCompat.getColor(requireContext(), R.color.lp_red));
        } else {
            tvBioCounter.setTextColor(COLOR_COUNTER_DEFAULT);
        }
    }

    private void saveDraft() {
        SharedPreferences prefs = requireContext().getSharedPreferences("LocalProPrefs", Context.MODE_PRIVATE);
        String userId = prefs.getString("user_id", "");
        viewModel.saveDraft(prefs, userId);
    }

    private boolean validateInput() {
        String error = OnboardingValidator.getBioError(etBio.getText().toString());
        if (error != null) {
            etBio.setError(error);
            etBio.requestFocus();
            return false;
        }
        etBio.setError(null);
        return true;
    }
}
