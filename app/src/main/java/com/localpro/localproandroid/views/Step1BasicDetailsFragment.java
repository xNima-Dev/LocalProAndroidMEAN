package com.localpro.localproandroid.views;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.OnboardingValidator;
import com.localpro.localproandroid.utils.ServiceCategoryIconHelper;
import com.localpro.localproandroid.viewmodels.OnboardingViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Step1BasicDetailsFragment extends Fragment {

    private static final int COLOR_TEXT_SELECTED = Color.parseColor("#FFFFFF");
    private static final int COLOR_TEXT_HINT = Color.parseColor("#64748B");
    private static final int COLOR_CHIP_BG = Color.parseColor("#1E293B");
    private static final int COLOR_CHIP_STROKE = Color.parseColor("#00D2FF");
    private static final int COLOR_CHIP_CLOSE = Color.parseColor("#94A3B8");
    private static final float CHIP_ICON_SIZE_DP = 18f;

    private ScrollView scrollStep1;
    private View layoutCategorySelector, layoutAreaSelector;
    private TextView tvSelectedCategories, tvCategoryError, tvOtherServiceLabel;
    private TextView tvSelectedAreas, tvAreaError;
    private ChipGroup cgSelectedCategories, cgSelectedAreas;
    private EditText etOtherServiceType, etExperience, etHourlyRate;
    private Button btnExperienceMinus, btnExperiencePlus, btnNext;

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

        scrollStep1 = view.findViewById(R.id.scrollStep1);
        layoutCategorySelector = view.findViewById(R.id.layoutCategorySelector);
        tvSelectedCategories = view.findViewById(R.id.tvSelectedCategories);
        tvCategoryError = view.findViewById(R.id.tvCategoryError);
        cgSelectedCategories = view.findViewById(R.id.cgSelectedCategories);
        tvOtherServiceLabel = view.findViewById(R.id.tvOtherServiceLabel);
        etOtherServiceType = view.findViewById(R.id.etOtherServiceType);
        layoutAreaSelector = view.findViewById(R.id.layoutAreaSelector);
        tvSelectedAreas = view.findViewById(R.id.tvSelectedAreas);
        tvAreaError = view.findViewById(R.id.tvAreaError);
        cgSelectedAreas = view.findViewById(R.id.cgSelectedAreas);
        btnExperienceMinus = view.findViewById(R.id.btnExperienceMinus);
        etExperience = view.findViewById(R.id.etExperience);
        btnExperiencePlus = view.findViewById(R.id.btnExperiencePlus);
        etHourlyRate = view.findViewById(R.id.etHourlyRate);
        btnNext = view.findViewById(R.id.btnNextStep1);

        applyDigitFilters();
        restoreState();
        attachWatchersAndValidation();

        layoutCategorySelector.setOnClickListener(v -> showCategorySheet());
        layoutAreaSelector.setOnClickListener(v -> showAreaSheet());

        btnExperienceMinus.setOnClickListener(v -> adjustExperience(-1));
        btnExperiencePlus.setOnClickListener(v -> adjustExperience(1));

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

    private void applyDigitFilters() {
        InputFilter digitsOnly = OnboardingValidator.createDigitsOnlyFilter();
        etExperience.setFilters(new InputFilter[]{
                digitsOnly,
                new InputFilter.LengthFilter(2)
        });
        etHourlyRate.setFilters(new InputFilter[]{digitsOnly});
    }

    private void showCategorySheet() {
        List<MultiSelectBottomSheet.OptionItem> options = new ArrayList<>();
        for (int i = 0; i < categoryIds.size(); i++) {
            String id = categoryIds.get(i);
            options.add(new MultiSelectBottomSheet.OptionItem(
                    id,
                    displayCategories.get(i),
                    ServiceCategoryIconHelper.getIconRes(id)
            ));
        }

        MultiSelectBottomSheet.show(
                requireContext(),
                "Select Service Types",
                "Choose all services you offer",
                "Search services...",
                options,
                selectedCategories,
                chosen -> {
                    selectedCategories.clear();
                    selectedCategories.addAll(chosen);
                    viewModel.setSelectedCategories(selectedCategories);
                    updateCategorySummaryUI();
                    tvCategoryError.setVisibility(selectedCategories.isEmpty() ? View.VISIBLE : View.GONE);
                    saveDraft();
                }
        );
    }

    private void showAreaSheet() {
        List<MultiSelectBottomSheet.OptionItem> options = new ArrayList<>();
        for (String district : OnboardingValidator.SRI_LANKAN_DISTRICTS) {
            options.add(new MultiSelectBottomSheet.OptionItem(district, district, 0));
        }

        MultiSelectBottomSheet.show(
                requireContext(),
                "Select Service Areas",
                "Choose districts where you accept jobs",
                "Search districts...",
                options,
                selectedAreas,
                chosen -> {
                    selectedAreas.clear();
                    selectedAreas.addAll(chosen);
                    viewModel.setSelectedAreas(selectedAreas);
                    updateAreaSummaryUI();
                    tvAreaError.setVisibility(selectedAreas.isEmpty() ? View.VISIBLE : View.GONE);
                    saveDraft();
                }
        );
    }

    private void adjustExperience(int delta) {
        String current = etExperience.getText() != null ? etExperience.getText().toString() : "";
        int next = OnboardingValidator.stepExperience(current, delta);
        String nextText = String.valueOf(next);
        etExperience.setText(nextText);
        etExperience.setSelection(nextText.length());
        OnboardingValidator.validateField(etExperience, OnboardingValidator::getExperienceError);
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
            etExperience.setText(OnboardingValidator.filterDigitsOnly(viewModel.getExperience().getValue()));
        }
        if (viewModel.getHourlyRate().getValue() != null) {
            etHourlyRate.setText(OnboardingValidator.filterDigitsOnly(viewModel.getHourlyRate().getValue()));
        }

        updateCategorySummaryUI();
        updateAreaSummaryUI();
        isRestoring = false;
    }

    private void attachWatchersAndValidation() {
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

        OnboardingValidator.attachFieldValidation(
                etOtherServiceType, OnboardingValidator::getOtherServiceError);
        OnboardingValidator.attachFieldValidation(
                etExperience, OnboardingValidator::getExperienceError);
        OnboardingValidator.attachFieldValidation(
                etHourlyRate, OnboardingValidator::getHourlyRateError);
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

        cgSelectedCategories.removeAllViews();
        if (selectedCategories.isEmpty()) {
            tvSelectedCategories.setText("Tap to select service types");
            tvSelectedCategories.setTextColor(COLOR_TEXT_HINT);
            cgSelectedCategories.setVisibility(View.GONE);
            return;
        }

        int count = selectedCategories.size();
        tvSelectedCategories.setText(count + (count == 1 ? " service selected" : " services selected"));
        tvSelectedCategories.setTextColor(COLOR_TEXT_SELECTED);
        cgSelectedCategories.setVisibility(View.VISIBLE);

        float density = getResources().getDisplayMetrics().density;
        for (String id : new ArrayList<>(selectedCategories)) {
            int idx = categoryIds.indexOf(id);
            String label = idx >= 0 ? displayCategories.get(idx) : id;
            Chip chip = buildSelectionChip(label, ServiceCategoryIconHelper.getIconRes(id), density);
            chip.setOnCloseIconClickListener(v -> {
                selectedCategories.remove(id);
                viewModel.setSelectedCategories(selectedCategories);
                updateCategorySummaryUI();
                tvCategoryError.setVisibility(selectedCategories.isEmpty() ? View.VISIBLE : View.GONE);
                saveDraft();
            });
            cgSelectedCategories.addView(chip);
        }
    }

    private void updateAreaSummaryUI() {
        cgSelectedAreas.removeAllViews();
        if (selectedAreas.isEmpty()) {
            tvSelectedAreas.setText("Tap to select districts");
            tvSelectedAreas.setTextColor(COLOR_TEXT_HINT);
            cgSelectedAreas.setVisibility(View.GONE);
            return;
        }

        int count = selectedAreas.size();
        tvSelectedAreas.setText(count + (count == 1 ? " district selected" : " districts selected"));
        tvSelectedAreas.setTextColor(COLOR_TEXT_SELECTED);
        cgSelectedAreas.setVisibility(View.VISIBLE);

        float density = getResources().getDisplayMetrics().density;
        for (String area : new ArrayList<>(selectedAreas)) {
            Chip chip = buildSelectionChip(area, 0, density);
            chip.setOnCloseIconClickListener(v -> {
                selectedAreas.remove(area);
                viewModel.setSelectedAreas(selectedAreas);
                updateAreaSummaryUI();
                tvAreaError.setVisibility(selectedAreas.isEmpty() ? View.VISIBLE : View.GONE);
                saveDraft();
            });
            cgSelectedAreas.addView(chip);
        }
    }

    private Chip buildSelectionChip(String label, int iconResId, float density) {
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setTextColor(COLOR_TEXT_SELECTED);
        chip.setChipBackgroundColor(ColorStateList.valueOf(COLOR_CHIP_BG));
        chip.setChipStrokeColor(ColorStateList.valueOf(COLOR_CHIP_STROKE));
        chip.setChipStrokeWidth(1f * density);
        chip.setChipCornerRadius(10f * density);
        chip.setCloseIconVisible(true);
        chip.setCloseIconTint(ColorStateList.valueOf(COLOR_CHIP_CLOSE));
        chip.setCheckable(false);
        chip.setEnsureMinTouchTargetSize(false);

        if (iconResId != 0) {
            chip.setChipIconResource(iconResId);
            chip.setChipIconVisible(true);
            chip.setChipIconSize(CHIP_ICON_SIZE_DP * density);
            ServiceCategoryIconHelper.applyChipIconTint(chip, true);
        } else {
            chip.setChipIconVisible(false);
        }
        return chip;
    }

    private boolean validateInput() {
        boolean isCatsValid = !selectedCategories.isEmpty();
        tvCategoryError.setVisibility(isCatsValid ? View.GONE : View.VISIBLE);

        boolean isOtherValid = true;
        if (selectedCategories.contains("other")) {
            isOtherValid = OnboardingValidator.validateField(
                    etOtherServiceType, OnboardingValidator::getOtherServiceError);
        } else {
            etOtherServiceType.setError(null);
        }

        boolean isAreasValid = !selectedAreas.isEmpty();
        tvAreaError.setVisibility(isAreasValid ? View.GONE : View.VISIBLE);

        boolean isExpValid = OnboardingValidator.validateField(
                etExperience, OnboardingValidator::getExperienceError);

        boolean isRateValid = OnboardingValidator.validateField(
                etHourlyRate, OnboardingValidator::getHourlyRateError);

        if (isCatsValid && isOtherValid && isAreasValid && isExpValid && isRateValid) {
            return true;
        }

        View firstInvalid = !isCatsValid ? layoutCategorySelector
                : !isOtherValid ? etOtherServiceType
                : !isAreasValid ? layoutAreaSelector
                : !isExpValid ? etExperience
                : etHourlyRate;

        scrollToAndFocus(firstInvalid);
        return false;
    }

    private void scrollToAndFocus(View target) {
        if (target == null) return;
        scrollStep1.post(() -> {
            int targetY = Math.max(0, target.getTop() - 32);
            scrollStep1.smoothScrollTo(0, targetY);
            target.requestFocus();
        });
    }
}
