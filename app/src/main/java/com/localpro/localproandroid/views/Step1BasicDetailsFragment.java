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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.OnboardingValidator;
import com.localpro.localproandroid.viewmodels.OnboardingViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Step1BasicDetailsFragment extends Fragment {

    private static final int COLOR_TEXT_SELECTED = Color.parseColor("#FFFFFF");
    private static final int COLOR_TEXT_HINT = Color.parseColor("#64748B");

    private View layoutCategorySelector, layoutAreaSelector;
    private TextView tvSelectedCategories, tvCategoryError, tvOtherServiceLabel;
    private TextView tvSelectedAreas, tvAreaError;
    private EditText etOtherServiceType, etExperience, etHourlyRate;
    private Button btnNext;

    private OnboardingViewModel viewModel;
    private final List<String> selectedCategories = new ArrayList<>();
    private final List<String> selectedAreas = new ArrayList<>();
    private boolean isRestoring = false;

    private final List<String> displayCategories = Arrays.asList(
            "AC Repair",
            "Appliance Repair",
            "CCTV Camera",
            "Carpentry",
            "Cleaning",
            "Electrician",
            "Electronic Repair",
            "Gardening",
            "Masonry",
            "Painting",
            "Plumbing",
            "Other"
    );

    private final List<String> categoryIds = Arrays.asList(
            "ac-repair",
            "appliance-repair",
            "cctv-installation",
            "carpentry",
            "cleaning",
            "electrician",
            "electronic-repair",
            "gardening",
            "masonry",
            "painting",
            "plumbing",
            "other"
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_step1_basic_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(OnboardingViewModel.class);

        layoutCategorySelector = view.findViewById(R.id.layoutCategorySelector);
        tvSelectedCategories = view.findViewById(R.id.tvSelectedCategories);
        tvCategoryError = view.findViewById(R.id.tvCategoryError);
        tvOtherServiceLabel = view.findViewById(R.id.tvOtherServiceLabel);
        etOtherServiceType = view.findViewById(R.id.etOtherServiceType);
        layoutAreaSelector = view.findViewById(R.id.layoutAreaSelector);
        tvSelectedAreas = view.findViewById(R.id.tvSelectedAreas);
        tvAreaError = view.findViewById(R.id.tvAreaError);
        etExperience = view.findViewById(R.id.etExperience);
        etHourlyRate = view.findViewById(R.id.etHourlyRate);
        btnNext = view.findViewById(R.id.btnNextStep1);

        restoreState();
        attachDraftWatchers();

        layoutCategorySelector.setOnClickListener(v -> showMultiSelectDialog(
                "Select Service Types",
                displayCategories,
                categoryIds,
                selectedCategories,
                () -> {
                    viewModel.setSelectedCategories(selectedCategories);
                    updateCategorySummaryUI();
                    tvCategoryError.setVisibility(View.GONE);
                    saveDraft();
                }
        ));

        layoutAreaSelector.setOnClickListener(v -> showMultiSelectDialog(
                "Select Service Areas (Districts)",
                OnboardingValidator.SRI_LANKAN_DISTRICTS,
                OnboardingValidator.SRI_LANKAN_DISTRICTS,
                selectedAreas,
                () -> {
                    viewModel.setSelectedAreas(selectedAreas);
                    updateAreaSummaryUI();
                    tvAreaError.setVisibility(View.GONE);
                    saveDraft();
                }
        ));

        btnNext.setOnClickListener(v -> {
            syncTextFieldsToViewModel();
            saveDraft();
            if (validateInput()) {
                if (getActivity() instanceof ProviderOnboardingActivity) {
                    ((ProviderOnboardingActivity) getActivity()).goToStep(2);
                }
            }
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        syncTextFieldsToViewModel();
        saveDraft();
    }

    private void showMultiSelectDialog(String title,
                                       List<String> labels,
                                       List<String> values,
                                       List<String> targetList,
                                       Runnable onApply) {
        boolean[] checked = new boolean[values.size()];
        for (int i = 0; i < values.size(); i++) {
            checked[i] = targetList.contains(values.get(i));
        }

        CharSequence[] items = labels.toArray(new CharSequence[0]);
        new AlertDialog.Builder(requireContext(), R.style.AlertDialogDark)
                .setTitle(title)
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Done", (dialog, which) -> {
                    targetList.clear();
                    for (int i = 0; i < values.size(); i++) {
                        if (checked[i]) {
                            targetList.add(values.get(i));
                        }
                    }
                    onApply.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void restoreState() {
        isRestoring = true;
        selectedCategories.clear();
        List<String> savedCats = viewModel.getSelectedCategories().getValue();
        if (savedCats != null && !savedCats.isEmpty()) {
            selectedCategories.addAll(savedCats);
        } else if (viewModel.getCategory().getValue() != null && !viewModel.getCategory().getValue().isEmpty()) {
            selectedCategories.add(viewModel.getCategory().getValue());
        }

        if (viewModel.getOtherServiceType().getValue() != null) {
            etOtherServiceType.setText(viewModel.getOtherServiceType().getValue());
        }

        selectedAreas.clear();
        List<String> savedAreas = viewModel.getSelectedAreas().getValue();
        if (savedAreas != null && !savedAreas.isEmpty()) {
            selectedAreas.addAll(savedAreas);
        }

        if (viewModel.getExperience().getValue() != null) {
            etExperience.setText(viewModel.getExperience().getValue());
        }
        if (viewModel.getHourlyRate().getValue() != null) {
            etHourlyRate.setText(viewModel.getHourlyRate().getValue());
        }

        updateCategorySummaryUI();
        updateAreaSummaryUI();
        isRestoring = false;
    }

    private void attachDraftWatchers() {
        TextWatcher draftWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (isRestoring) return;
                syncTextFieldsToViewModel();
                saveDraft();
            }
        };

        etOtherServiceType.addTextChangedListener(draftWatcher);
        etExperience.addTextChangedListener(draftWatcher);
        etHourlyRate.addTextChangedListener(draftWatcher);
    }

    private void syncTextFieldsToViewModel() {
        viewModel.setOtherServiceType(etOtherServiceType.getText().toString().trim());
        viewModel.setExperience(etExperience.getText().toString().trim());
        viewModel.setHourlyRate(etHourlyRate.getText().toString().trim());
    }

    private void saveDraft() {
        SharedPreferences prefs = requireContext().getSharedPreferences("LocalProPrefs", Context.MODE_PRIVATE);
        String userId = prefs.getString("user_id", "");
        viewModel.saveDraft(prefs, userId);
    }

    private void updateCategorySummaryUI() {
        boolean hasOther = selectedCategories.contains("other");
        tvOtherServiceLabel.setVisibility(hasOther ? View.VISIBLE : View.GONE);
        etOtherServiceType.setVisibility(hasOther ? View.VISIBLE : View.GONE);
        if (!hasOther) {
            etOtherServiceType.setError(null);
        }

        if (selectedCategories.isEmpty()) {
            tvSelectedCategories.setText("Tap to select service types");
            tvSelectedCategories.setTextColor(COLOR_TEXT_HINT);
            return;
        }

        List<String> labels = new ArrayList<>();
        for (String id : selectedCategories) {
            int idx = categoryIds.indexOf(id);
            labels.add(idx >= 0 ? displayCategories.get(idx) : id);
        }
        tvSelectedCategories.setText(String.join(", ", labels));
        tvSelectedCategories.setTextColor(COLOR_TEXT_SELECTED);
    }

    private void updateAreaSummaryUI() {
        if (selectedAreas.isEmpty()) {
            tvSelectedAreas.setText("Tap to select districts");
            tvSelectedAreas.setTextColor(COLOR_TEXT_HINT);
            return;
        }
        tvSelectedAreas.setText(String.join(", ", selectedAreas));
        tvSelectedAreas.setTextColor(COLOR_TEXT_SELECTED);
    }

    private boolean validateInput() {
        boolean isCatsValid = !selectedCategories.isEmpty();
        tvCategoryError.setVisibility(isCatsValid ? View.GONE : View.VISIBLE);

        boolean isOtherValid = true;
        if (selectedCategories.contains("other")) {
            String otherError = OnboardingValidator.getOtherServiceError(
                    etOtherServiceType.getText().toString());
            etOtherServiceType.setError(otherError);
            isOtherValid = otherError == null;
        } else {
            etOtherServiceType.setError(null);
        }

        boolean isAreasValid = !selectedAreas.isEmpty();
        tvAreaError.setVisibility(isAreasValid ? View.GONE : View.VISIBLE);

        String expError = OnboardingValidator.getExperienceError(etExperience.getText().toString());
        etExperience.setError(expError);
        boolean isExpValid = expError == null;

        String rateError = OnboardingValidator.getHourlyRateError(etHourlyRate.getText().toString());
        etHourlyRate.setError(rateError);
        boolean isRateValid = rateError == null;

        if (isCatsValid && isOtherValid && isAreasValid && isExpValid && isRateValid) {
            return true;
        }

        if (!isCatsValid) {
            layoutCategorySelector.requestFocus();
        } else if (!isOtherValid) {
            etOtherServiceType.requestFocus();
        } else if (!isAreasValid) {
            layoutAreaSelector.requestFocus();
        } else if (!isExpValid) {
            etExperience.requestFocus();
        } else {
            etHourlyRate.requestFocus();
        }
        return false;
    }
}
