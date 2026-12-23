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
import com.localpro.localproandroid.models.ServiceCitySelection;
import com.localpro.localproandroid.utils.OnboardingValidator;
import com.localpro.localproandroid.utils.ServiceCategoryIconHelper;
import com.localpro.localproandroid.utils.SriLankaLocationHelper;
import com.localpro.localproandroid.viewmodels.OnboardingViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class Step1BasicDetailsFragment extends Fragment {

    private static final int COLOR_TEXT_SELECTED = Color.parseColor("#FFFFFF");
    private static final int COLOR_TEXT_HINT = Color.parseColor("#64748B");
    private static final int COLOR_TEXT_MUTED_LIGHT = Color.parseColor("#94A3B8");
    private static final int COLOR_CHIP_BG = Color.parseColor("#1E293B");
    private static final int COLOR_CHIP_STROKE = Color.parseColor("#00D2FF");
    private static final int COLOR_CHIP_CLOSE = Color.parseColor("#94A3B8");
    private static final float CHIP_ICON_SIZE_DP = 18f;

    private ScrollView scrollStep1;
    private View layoutCategorySelector, cardServiceMap, layoutCitySection, layoutCitySelector;
    private View btnResetMapZoom;
    private SriLankaDistrictMapView districtMapView;
    private TextView tvSelectedCategories, tvCategoryError, tvOtherServiceLabel;
    private TextView tvSelectedAreas, tvAreaError, tvSelectedCities, tvCityError;
    private ChipGroup cgSelectedCategories, cgSelectedAreas, cgSelectedCities;
    private EditText etOtherServiceType, etExperience, etHourlyRate;
    private Button btnChooseAreasFromList, btnExperienceMinus, btnExperiencePlus, btnNext;

    private OnboardingViewModel viewModel;
    private final List<String> selectedCategories = new ArrayList<>();
    private final List<String> selectedAreas = new ArrayList<>();
    private final List<ServiceCitySelection> selectedCities = new ArrayList<>();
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
        btnChooseAreasFromList = view.findViewById(R.id.btnChooseAreasFromList);
        cardServiceMap = view.findViewById(R.id.cardServiceMap);
        districtMapView = view.findViewById(R.id.districtMapView);
        btnResetMapZoom = view.findViewById(R.id.btnResetMapZoom);
        tvSelectedAreas = view.findViewById(R.id.tvSelectedAreas);
        tvAreaError = view.findViewById(R.id.tvAreaError);
        cgSelectedAreas = view.findViewById(R.id.cgSelectedAreas);
        layoutCitySection = view.findViewById(R.id.layoutCitySection);
        layoutCitySelector = view.findViewById(R.id.layoutCitySelector);
        tvSelectedCities = view.findViewById(R.id.tvSelectedCities);
        tvCityError = view.findViewById(R.id.tvCityError);
        cgSelectedCities = view.findViewById(R.id.cgSelectedCities);
        btnExperienceMinus = view.findViewById(R.id.btnExperienceMinus);
        etExperience = view.findViewById(R.id.etExperience);
        btnExperiencePlus = view.findViewById(R.id.btnExperiencePlus);
        etHourlyRate = view.findViewById(R.id.etHourlyRate);
        btnNext = view.findViewById(R.id.btnNextStep1);

        applyDigitFilters();
        restoreState();
        attachWatchersAndValidation();

        layoutCategorySelector.setOnClickListener(v -> showCategorySheet());
        btnChooseAreasFromList.setOnClickListener(v -> showAreaSheet());
        layoutCitySelector.setOnClickListener(v -> showCitySheet());

        districtMapView.setOnDistrictTapListener(this::showDistrictCitiesSheet);
        districtMapView.setOnZoomStateChangedListener(active ->
                btnResetMapZoom.setVisibility(active ? View.VISIBLE : View.GONE));
        btnResetMapZoom.setOnClickListener(v -> districtMapView.resetZoom());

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
                    syncCitiesWithSelectedAreas();
                    updateAreaSummaryUI();
                    updateCitySummaryUI();
                    tvAreaError.setVisibility(selectedAreas.isEmpty() ? View.VISIBLE : View.GONE);
                    if (selectedAreas.isEmpty()) {
                        tvCityError.setVisibility(View.GONE);
                    } else if (SriLankaLocationHelper.hasCompleteCoverage(selectedAreas, selectedCities)) {
                        tvCityError.setVisibility(View.GONE);
                    }
                    saveDraft();
                }
        );
    }

    /**
     * Opens the reusable MultiSelectBottomSheet scoped to a single district tapped on the map,
     * showing "Whole district (<District>)" first followed by all cities in that district.
     */
    private void showDistrictCitiesSheet(String district) {
        if (district == null || district.trim().isEmpty()) {
            return;
        }
        Map<String, List<String>> citiesByDistrict = SriLankaLocationHelper.getCitiesByDistrict(requireContext());
        List<MultiSelectBottomSheet.OptionItem> options = new ArrayList<>();
        options.add(new MultiSelectBottomSheet.OptionItem(
                SriLankaLocationHelper.encodeWholeDistrictValue(district),
                "Whole district (" + district + ")",
                0
        ));
        List<String> cities = citiesByDistrict.get(district);
        if (cities != null) {
            for (String city : cities) {
                options.add(new MultiSelectBottomSheet.OptionItem(
                        SriLankaLocationHelper.encodeCityValue(district, city),
                        city,
                        0
                ));
            }
        }

        List<String> initialKeys = Collections.emptyList();
        for (ServiceCitySelection existing : selectedCities) {
            if (district.equalsIgnoreCase(existing.getDistrict())) {
                initialKeys = SriLankaLocationHelper.toOptionValues(Collections.singletonList(existing));
                break;
            }
        }

        boolean alreadySelected = containsIgnoreCase(selectedAreas, district);
        String clearText = alreadySelected ? "Unselect all" : null;

        MultiSelectBottomSheet.show(
                requireContext(),
                district + " District",
                "Select Whole district or specific cities",
                "Search cities in " + district + "...",
                options,
                initialKeys,
                createWholeDistrictRule(),
                clearText,
                chosenKeys -> {
                    List<ServiceCitySelection> parsed = SriLankaLocationHelper.fromOptionValues(
                            Collections.singletonList(district), chosenKeys);

                    if (parsed.isEmpty()) {
                        // Either "Unselect all" was clicked or user deselected all cities
                        removeDistrictFromAreas(district);
                    } else {
                        if (!containsIgnoreCase(selectedAreas, district)) {
                            selectedAreas.add(district);
                            viewModel.setSelectedAreas(selectedAreas);
                        }
                        upsertDistrictCities(district, parsed.get(0));
                    }

                    updateAreaSummaryUI();
                    updateCitySummaryUI();
                    tvAreaError.setVisibility(selectedAreas.isEmpty() ? View.VISIBLE : View.GONE);
                    boolean complete = SriLankaLocationHelper.hasCompleteCoverage(selectedAreas, selectedCities);
                    tvCityError.setVisibility(!selectedAreas.isEmpty() && !complete ? View.VISIBLE : View.GONE);
                    saveDraft();
                },
                () -> districtMapView.clearFocusHighlight(false)
        );
    }

    private void showCitySheet() {
        if (selectedAreas.isEmpty()) {
            return;
        }
        Map<String, List<String>> citiesByDistrict = SriLankaLocationHelper.getCitiesByDistrict(requireContext());
        List<MultiSelectBottomSheet.OptionItem> options = new ArrayList<>();

        for (String district : selectedAreas) {
            options.add(MultiSelectBottomSheet.OptionItem.header(district + " District"));
            options.add(new MultiSelectBottomSheet.OptionItem(
                    SriLankaLocationHelper.encodeWholeDistrictValue(district),
                    "Whole district (" + district + ")",
                    0
            ));
            List<String> cities = citiesByDistrict.get(district);
            if (cities != null) {
                for (String city : cities) {
                    options.add(new MultiSelectBottomSheet.OptionItem(
                            SriLankaLocationHelper.encodeCityValue(district, city),
                            city + " (" + district + ")",
                            0
                    ));
                }
            }
        }

        List<String> initialKeys = SriLankaLocationHelper.toOptionValues(selectedCities);
        MultiSelectBottomSheet.show(
                requireContext(),
                "Select Cities / Towns",
                "Pick Whole district or specific cities per district",
                "Search cities or districts...",
                options,
                initialKeys,
                createWholeDistrictRule(),
                chosenKeys -> {
                    selectedCities.clear();
                    selectedCities.addAll(SriLankaLocationHelper.fromOptionValues(selectedAreas, chosenKeys));
                    viewModel.setSelectedCities(selectedCities);
                    updateCitySummaryUI();
                    boolean complete = SriLankaLocationHelper.hasCompleteCoverage(selectedAreas, selectedCities);
                    tvCityError.setVisibility(complete ? View.GONE : View.VISIBLE);
                    saveDraft();
                }
        );
    }

    private MultiSelectBottomSheet.SelectionChangeRule createWholeDistrictRule() {
        return (toggledItem, nowSelected, workingSelection) -> {
            if (!nowSelected) {
                return false;
            }
            if (toggledItem.value.startsWith(SriLankaLocationHelper.PREFIX_WHOLE)) {
                String district = toggledItem.value.substring(SriLankaLocationHelper.PREFIX_WHOLE.length());
                String cityPrefix = SriLankaLocationHelper.PREFIX_CITY + district + "::";
                boolean removedAny = false;
                Iterator<String> it = workingSelection.iterator();
                while (it.hasNext()) {
                    if (it.next().startsWith(cityPrefix)) {
                        it.remove();
                        removedAny = true;
                    }
                }
                return removedAny;
            }
            if (toggledItem.value.startsWith(SriLankaLocationHelper.PREFIX_CITY)) {
                String remainder = toggledItem.value.substring(SriLankaLocationHelper.PREFIX_CITY.length());
                int sep = remainder.indexOf("::");
                if (sep > 0) {
                    String district = remainder.substring(0, sep);
                    String wholeKey = SriLankaLocationHelper.encodeWholeDistrictValue(district);
                    return workingSelection.remove(wholeKey);
                }
            }
            return false;
        };
    }

    private boolean containsIgnoreCase(List<String> list, String target) {
        for (String item : list) {
            if (item != null && item.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private void removeDistrictFromAreas(String district) {
        Iterator<String> it = selectedAreas.iterator();
        while (it.hasNext()) {
            if (it.next().equalsIgnoreCase(district)) {
                it.remove();
            }
        }
        viewModel.setSelectedAreas(selectedAreas);
        syncCitiesWithSelectedAreas();
    }

    private void upsertDistrictCities(String district, ServiceCitySelection updated) {
        Iterator<ServiceCitySelection> it = selectedCities.iterator();
        while (it.hasNext()) {
            if (it.next().getDistrict().equalsIgnoreCase(district)) {
                it.remove();
            }
        }
        selectedCities.add(updated);
        viewModel.setSelectedCities(selectedCities);
    }

    private void syncCitiesWithSelectedAreas() {
        List<ServiceCitySelection> synced = SriLankaLocationHelper.syncWithDistricts(selectedAreas, selectedCities);
        selectedCities.clear();
        selectedCities.addAll(synced);
        viewModel.setSelectedCities(selectedCities);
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

        selectedCities.clear();
        List<ServiceCitySelection> savedCities = viewModel.getSelectedCities().getValue();
        if (savedCities != null && !savedCities.isEmpty()) {
            selectedCities.addAll(SriLankaLocationHelper.syncWithDistricts(selectedAreas, savedCities));
        }

        if (viewModel.getExperience().getValue() != null) {
            etExperience.setText(OnboardingValidator.filterDigitsOnly(viewModel.getExperience().getValue()));
        }
        if (viewModel.getHourlyRate().getValue() != null) {
            etHourlyRate.setText(OnboardingValidator.filterDigitsOnly(viewModel.getHourlyRate().getValue()));
        }

        updateCategorySummaryUI();
        updateAreaSummaryUI();
        updateCitySummaryUI();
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
        districtMapView.setSelectedDistricts(selectedAreas);
        cgSelectedAreas.removeAllViews();
        if (selectedAreas.isEmpty()) {
            tvSelectedAreas.setText("Tap a district on the map (pinch to zoom)");
            tvSelectedAreas.setTextColor(COLOR_TEXT_MUTED_LIGHT);
            cgSelectedAreas.setVisibility(View.GONE);
            return;
        }

        int count = selectedAreas.size();
        tvSelectedAreas.setText(count + (count == 1 ? " district selected — tap map to edit cities"
                : " districts selected — tap map to edit cities"));
        tvSelectedAreas.setTextColor(COLOR_TEXT_SELECTED);
        cgSelectedAreas.setVisibility(View.VISIBLE);

        float density = getResources().getDisplayMetrics().density;
        for (String area : new ArrayList<>(selectedAreas)) {
            Chip chip = buildSelectionChip(area, 0, density);
            chip.setOnCloseIconClickListener(v -> {
                removeDistrictFromAreas(area);
                updateAreaSummaryUI();
                updateCitySummaryUI();
                tvAreaError.setVisibility(selectedAreas.isEmpty() ? View.VISIBLE : View.GONE);
                if (selectedAreas.isEmpty()) {
                    tvCityError.setVisibility(View.GONE);
                }
                saveDraft();
            });
            cgSelectedAreas.addView(chip);
        }
    }

    private void updateCitySummaryUI() {
        cgSelectedCities.removeAllViews();
        if (selectedAreas.isEmpty()) {
            layoutCitySection.setVisibility(View.GONE);
            tvCityError.setVisibility(View.GONE);
            return;
        }

        layoutCitySection.setVisibility(View.VISIBLE);
        if (selectedCities.isEmpty()) {
            tvSelectedCities.setText("Tap to select cities or Whole district");
            tvSelectedCities.setTextColor(COLOR_TEXT_HINT);
            cgSelectedCities.setVisibility(View.GONE);
            return;
        }

        int wholeCount = 0;
        int cityCount = 0;
        float density = getResources().getDisplayMetrics().density;

        for (ServiceCitySelection item : new ArrayList<>(selectedCities)) {
            if (item.isWholeDistrict()) {
                wholeCount++;
                Chip chip = buildSelectionChip(item.getDistrict() + " (Whole district)", 0, density);
                chip.setOnCloseIconClickListener(v -> {
                    selectedCities.remove(item);
                    viewModel.setSelectedCities(selectedCities);
                    updateCitySummaryUI();
                    boolean complete = SriLankaLocationHelper.hasCompleteCoverage(selectedAreas, selectedCities);
                    tvCityError.setVisibility(complete ? View.GONE : View.VISIBLE);
                    saveDraft();
                });
                cgSelectedCities.addView(chip);
            } else {
                for (String city : new ArrayList<>(item.getCities())) {
                    cityCount++;
                    Chip chip = buildSelectionChip(city + " (" + item.getDistrict() + ")", 0, density);
                    chip.setOnCloseIconClickListener(v -> {
                        List<String> updated = new ArrayList<>(item.getCities());
                        updated.remove(city);
                        if (updated.isEmpty()) {
                            selectedCities.remove(item);
                        } else {
                            item.setCities(updated);
                        }
                        viewModel.setSelectedCities(selectedCities);
                        updateCitySummaryUI();
                        boolean complete = SriLankaLocationHelper.hasCompleteCoverage(selectedAreas, selectedCities);
                        tvCityError.setVisibility(complete ? View.GONE : View.VISIBLE);
                        saveDraft();
                    });
                    cgSelectedCities.addView(chip);
                }
            }
        }

        StringBuilder summary = new StringBuilder();
        if (wholeCount > 0) {
            summary.append(wholeCount).append(wholeCount == 1 ? " whole district" : " whole districts");
        }
        if (cityCount > 0) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(cityCount).append(cityCount == 1 ? " city" : " cities");
        }
        tvSelectedCities.setText(summary.length() > 0 ? summary.toString() + " selected" : "Tap to select cities or Whole district");
        tvSelectedCities.setTextColor(summary.length() > 0 ? COLOR_TEXT_SELECTED : COLOR_TEXT_HINT);
        cgSelectedCities.setVisibility(cgSelectedCities.getChildCount() > 0 ? View.VISIBLE : View.GONE);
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

        boolean isCitiesValid = isAreasValid
                && SriLankaLocationHelper.hasCompleteCoverage(selectedAreas, selectedCities);
        tvCityError.setVisibility(!isAreasValid || isCitiesValid ? View.GONE : View.VISIBLE);

        boolean isExpValid = OnboardingValidator.validateField(
                etExperience, OnboardingValidator::getExperienceError);

        boolean isRateValid = OnboardingValidator.validateField(
                etHourlyRate, OnboardingValidator::getHourlyRateError);

        if (isCatsValid && isOtherValid && isAreasValid && isCitiesValid && isExpValid && isRateValid) {
            return true;
        }

        View firstInvalid = !isCatsValid ? layoutCategorySelector
                : !isOtherValid ? etOtherServiceType
                : !isAreasValid ? cardServiceMap
                : !isCitiesValid ? layoutCitySelector
                : !isExpValid ? etExperience
                : etHourlyRate;

        scrollToAndFocus(firstInvalid);
        return false;
    }

    private void scrollToAndFocus(View target) {
        if (target == null) return;
        scrollStep1.post(() -> {
            View scrollContent = scrollStep1.getChildCount() > 0 ? scrollStep1.getChildAt(0) : null;
            int y = 0;
            View current = target;
            while (current != null && current != scrollContent) {
                y += current.getTop();
                if (current.getParent() instanceof View) {
                    current = (View) current.getParent();
                } else {
                    break;
                }
            }
            int targetY = Math.max(0, y - 32);
            scrollStep1.smoothScrollTo(0, targetY);
            target.requestFocus();
        });
    }
}
