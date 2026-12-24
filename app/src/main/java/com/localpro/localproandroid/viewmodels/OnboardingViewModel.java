package com.localpro.localproandroid.viewmodels;

import android.content.ContentResolver;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.localpro.localproandroid.api.ApiService;
import com.localpro.localproandroid.api.RetrofitClient;
import com.localpro.localproandroid.models.OnboardingResponse;
import com.localpro.localproandroid.models.ServiceCitySelection;
import com.localpro.localproandroid.utils.ImageUploadHelper;
import com.localpro.localproandroid.utils.SriLankaLocationHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OnboardingViewModel extends ViewModel {

    private static final String DRAFT_PREFIX = "onboarding_draft_";
    public static final String ID_TYPE_NIC = "nic";
    public static final String ID_TYPE_PASSPORT = "passport";

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    // Form data fields
    private final MutableLiveData<String> category = new MutableLiveData<>("");
    private final MutableLiveData<List<String>> selectedCategories = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> otherServiceType = new MutableLiveData<>("");
    private final MutableLiveData<List<String>> selectedAreas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<ServiceCitySelection>> selectedCities = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> experience = new MutableLiveData<>("");
    private final MutableLiveData<String> hourlyRate = new MutableLiveData<>("");
    private final MutableLiveData<String> bio = new MutableLiveData<>("");
    private final MutableLiveData<String> idType = new MutableLiveData<>(ID_TYPE_NIC);
    private final MutableLiveData<Uri> idImageUri = new MutableLiveData<>();
    private final MutableLiveData<Uri> idBackImageUri = new MutableLiveData<>();
    private final MutableLiveData<Uri> certificateImageUri = new MutableLiveData<>();

    private boolean draftLoaded = false;

    // UI State fields
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> uploadProgress = new MutableLiveData<>(0);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<OnboardingResponse> onboardingResult = new MutableLiveData<>();

    // Getters for Form Data
    public MutableLiveData<String> getCategory() { return category; }
    public MutableLiveData<List<String>> getSelectedCategories() { return selectedCategories; }
    public MutableLiveData<String> getOtherServiceType() { return otherServiceType; }
    public MutableLiveData<List<String>> getSelectedAreas() { return selectedAreas; }
    public MutableLiveData<List<ServiceCitySelection>> getSelectedCities() { return selectedCities; }
    public MutableLiveData<String> getExperience() { return experience; }
    public MutableLiveData<String> getHourlyRate() { return hourlyRate; }
    public MutableLiveData<String> getBio() { return bio; }
    public MutableLiveData<String> getIdType() { return idType; }
    public MutableLiveData<Uri> getIdImageUri() { return idImageUri; }
    public MutableLiveData<Uri> getIdBackImageUri() { return idBackImageUri; }
    public MutableLiveData<Uri> getCertificateImageUri() { return certificateImageUri; }

    // Getters for UI State
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<Integer> getUploadProgress() { return uploadProgress; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<OnboardingResponse> getOnboardingResult() { return onboardingResult; }

    // Set value helpers
    public void setCategory(String value) { category.setValue(value); }

    public void setSelectedCategories(List<String> values) {
        List<String> copy = values != null ? new ArrayList<>(values) : new ArrayList<>();
        selectedCategories.setValue(copy);
        category.setValue(copy.isEmpty() ? "" : copy.get(0));
    }

    public void setOtherServiceType(String value) {
        otherServiceType.setValue(value != null ? value : "");
    }

    public void setSelectedAreas(List<String> values) {
        selectedAreas.setValue(values != null ? new ArrayList<>(values) : new ArrayList<>());
    }

    public void setSelectedCities(List<ServiceCitySelection> values) {
        selectedCities.setValue(values != null ? new ArrayList<>(values) : new ArrayList<>());
    }

    public void setExperience(String value) { experience.setValue(value); }
    public void setHourlyRate(String value) { hourlyRate.setValue(value); }
    public void setBio(String value) { bio.setValue(value); }

    public void setIdType(String value) {
        idType.setValue(ID_TYPE_PASSPORT.equals(value) ? ID_TYPE_PASSPORT : ID_TYPE_NIC);
    }

    public void setIdImageUri(Uri value) { idImageUri.setValue(value); }
    public void setIdBackImageUri(Uri value) { idBackImageUri.setValue(value); }
    public void setCertificateImageUri(Uri value) { certificateImageUri.setValue(value); }

    public void loadDraft(SharedPreferences prefs, String userId) {
        if (draftLoaded || prefs == null || userId == null || userId.trim().isEmpty()) {
            return;
        }
        draftLoaded = true;
        String prefix = DRAFT_PREFIX + userId + "_";

        List<String> savedCats = jsonArrayToList(prefs.getString(prefix + "categories", "[]"));
        if (!savedCats.isEmpty()) {
            setSelectedCategories(savedCats);
        }
        String savedOther = prefs.getString(prefix + "other_service", "");
        if (!savedOther.isEmpty()) {
            otherServiceType.setValue(savedOther);
        }
        List<String> savedAreas = jsonArrayToList(prefs.getString(prefix + "areas", "[]"));
        if (!savedAreas.isEmpty()) {
            selectedAreas.setValue(savedAreas);
        }
        List<ServiceCitySelection> savedCities = SriLankaLocationHelper.deserializeSelections(
                prefs.getString(prefix + "cities", "[]"));
        if (!savedCities.isEmpty()) {
            selectedCities.setValue(SriLankaLocationHelper.syncWithDistricts(savedAreas, savedCities));
        }
        String savedExp = prefs.getString(prefix + "experience", "");
        if (!savedExp.isEmpty()) {
            experience.setValue(savedExp);
        }
        String savedRate = prefs.getString(prefix + "hourly_rate", "");
        if (!savedRate.isEmpty()) {
            hourlyRate.setValue(savedRate);
        }
        String savedBio = prefs.getString(prefix + "bio", "");
        if (!savedBio.isEmpty()) {
            bio.setValue(savedBio);
        }
        String savedIdType = prefs.getString(prefix + "id_type", ID_TYPE_NIC);
        setIdType(savedIdType);
    }

    public void saveDraft(SharedPreferences prefs, String userId) {
        if (prefs == null || userId == null || userId.trim().isEmpty()) {
            return;
        }
        String prefix = DRAFT_PREFIX + userId + "_";
        prefs.edit()
                .putString(prefix + "categories", listToJsonArray(selectedCategories.getValue()))
                .putString(prefix + "other_service", safeTrim(otherServiceType.getValue()))
                .putString(prefix + "areas", listToJsonArray(selectedAreas.getValue()))
                .putString(prefix + "cities", SriLankaLocationHelper.serializeSelections(selectedCities.getValue()))
                .putString(prefix + "experience", safeTrim(experience.getValue()))
                .putString(prefix + "hourly_rate", safeTrim(hourlyRate.getValue()))
                .putString(prefix + "bio", safeTrim(bio.getValue()))
                .putString(prefix + "id_type", idType.getValue() != null ? idType.getValue() : ID_TYPE_NIC)
                .apply();
    }

    public void clearDraft(SharedPreferences prefs, String userId) {
        if (prefs == null || userId == null || userId.trim().isEmpty()) {
            return;
        }
        String prefix = DRAFT_PREFIX + userId + "_";
        prefs.edit()
                .remove(prefix + "categories")
                .remove(prefix + "other_service")
                .remove(prefix + "areas")
                .remove(prefix + "cities")
                .remove(prefix + "experience")
                .remove(prefix + "hourly_rate")
                .remove(prefix + "bio")
                .remove(prefix + "id_type")
                .apply();
    }

    private String listToJsonArray(List<String> values) {
        JSONArray array = new JSONArray();
        if (values != null) {
            for (String val : values) {
                if (val != null && !val.trim().isEmpty()) {
                    array.put(val.trim());
                }
            }
        }
        return array.toString();
    }

    private List<String> jsonArrayToList(String json) {
        List<String> list = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return list;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                String val = array.optString(i, "").trim();
                if (!val.isEmpty()) {
                    list.add(val);
                }
            }
        } catch (Exception ignored) {}
        return list;
    }

    private String safeTrim(String val) {
        return val != null ? val.trim() : "";
    }

    public void submitOnboarding(String authToken, ContentResolver contentResolver, File cacheDir) {
        if (authToken == null || authToken.trim().isEmpty()) {
            errorMessage.setValue("Session expired. Please log in again.");
            return;
        }

        final String currentIdType = ID_TYPE_PASSPORT.equals(idType.getValue()) ? ID_TYPE_PASSPORT : ID_TYPE_NIC;
        final Uri frontUri = idImageUri.getValue();
        final Uri backUri = ID_TYPE_NIC.equals(currentIdType) ? idBackImageUri.getValue() : null;
        final Uri certUri = certificateImageUri.getValue();

        if (frontUri == null) {
            errorMessage.setValue(ID_TYPE_PASSPORT.equals(currentIdType)
                    ? "Please upload your Passport front photo."
                    : "Please upload your NIC front photo.");
            return;
        }
        if (ID_TYPE_NIC.equals(currentIdType) && backUri == null) {
            errorMessage.setValue("Please upload your NIC back photo.");
            return;
        }

        isLoading.setValue(true);
        uploadProgress.setValue(0);
        errorMessage.setValue(null);

        final String bearerToken = authToken.startsWith("Bearer ") ? authToken : "Bearer " + authToken;
        final List<String> cats = selectedCategories.getValue();
        final String legacyCat = (cats != null && !cats.isEmpty()) ? cats.get(0) : safeTrim(category.getValue());
        final String catsJson = listToJsonArray(cats);
        final String areasJson = listToJsonArray(selectedAreas.getValue());
        final String citiesJson = SriLankaLocationHelper.serializeSelections(selectedCities.getValue());
        final String expVal = safeTrim(experience.getValue());
        final String rateVal = safeTrim(hourlyRate.getValue());
        final String bioVal = safeTrim(bio.getValue());
        final String otherVal = safeTrim(otherServiceType.getValue());

        ioExecutor.execute(() -> {
            try {
                ImageUploadHelper.PreparedImage frontImg = prepareCompressedImage(contentResolver, cacheDir, "id_front", frontUri);
                ImageUploadHelper.PreparedImage backImg = backUri != null
                        ? prepareCompressedImage(contentResolver, cacheDir, "id_back", backUri)
                        : null;
                ImageUploadHelper.PreparedImage certImg = certUri != null
                        ? prepareCompressedImage(contentResolver, cacheDir, "certificate", certUri)
                        : null;

                long totalBytes = frontImg.file.length()
                        + (backImg != null ? backImg.file.length() : 0L)
                        + (certImg != null ? certImg.file.length() : 0L);
                final long safeTotal = Math.max(1L, totalBytes);
                final AtomicLong writtenBytes = new AtomicLong(0L);

                ImageUploadHelper.ByteProgressListener progressListener = delta -> {
                    long current = writtenBytes.addAndGet(delta);
                    int pct = (int) Math.min(100L, Math.round((current * 100.0) / safeTotal));
                    uploadProgress.postValue(pct);
                };

                MultipartBody.Part idFrontPart = buildCountingPart("idImage", frontImg, progressListener);
                MultipartBody.Part idBackPart = backImg != null ? buildCountingPart("idBackImage", backImg, progressListener) : null;
                MultipartBody.Part certPart = certImg != null ? buildCountingPart("certificateImage", certImg, progressListener) : null;

                RequestBody idTypeBody = RequestBody.create(MediaType.parse("text/plain"), currentIdType);
                RequestBody expBody = RequestBody.create(MediaType.parse("text/plain"), expVal);
                RequestBody rateBody = RequestBody.create(MediaType.parse("text/plain"), rateVal);
                RequestBody bioBody = RequestBody.create(MediaType.parse("text/plain"), bioVal);
                RequestBody categoryBody = RequestBody.create(MediaType.parse("text/plain"), legacyCat);
                RequestBody categoriesBody = RequestBody.create(MediaType.parse("text/plain"), catsJson);
                RequestBody otherBody = RequestBody.create(MediaType.parse("text/plain"), otherVal);
                RequestBody areasBody = RequestBody.create(MediaType.parse("text/plain"), areasJson);
                RequestBody citiesBody = RequestBody.create(MediaType.parse("text/plain"), citiesJson);

                ApiService apiService = RetrofitClient.getApiService();
                apiService.completeOnboarding(
                                bearerToken,
                                idFrontPart,
                                idBackPart,
                                certPart,
                                idTypeBody,
                                expBody,
                                rateBody,
                                bioBody,
                                categoryBody,
                                categoriesBody,
                                otherBody,
                                areasBody,
                                citiesBody
                        )
                        .enqueue(new Callback<OnboardingResponse>() {
                            @Override
                            public void onResponse(Call<OnboardingResponse> call, Response<OnboardingResponse> response) {
                                isLoading.postValue(false);
                                if (response.isSuccessful() && response.body() != null) {
                                    uploadProgress.postValue(100);
                                    onboardingResult.postValue(response.body());
                                } else if (response.code() != 401) {
                                    try {
                                        if (response.errorBody() != null) {
                                            JSONObject jObjError = new JSONObject(response.errorBody().string());
                                            String msg = jObjError.optString("message", "");
                                            if (msg.isEmpty()) {
                                                msg = jObjError.optString("error", "Submission failed. Please try again.");
                                            }
                                            errorMessage.postValue(msg);
                                        } else {
                                            errorMessage.postValue("Submission failed. Please try again.");
                                        }
                                    } catch (Exception e) {
                                        errorMessage.postValue(e.getMessage());
                                    }
                                }
                            }

                            @Override
                            public void onFailure(Call<OnboardingResponse> call, Throwable t) {
                                isLoading.postValue(false);
                                errorMessage.postValue("Network Error: " + t.getMessage());
                            }
                        });
            } catch (Exception e) {
                Log.e("OnboardingVM", "Error preparing onboarding upload: " + e.getMessage(), e);
                isLoading.postValue(false);
                errorMessage.postValue(e.getMessage() != null ? e.getMessage() : "Failed to process ID images.");
            }
        });
    }

    private ImageUploadHelper.PreparedImage prepareCompressedImage(ContentResolver resolver,
                                                                   File cacheDir,
                                                                   String prefix,
                                                                   Uri uri) throws Exception {
        if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
            File existing = new File(uri.getPath());
            if (existing.exists() && existing.length() > 0 && existing.length() <= 5L * 1024L * 1024L) {
                String mime = existing.getName().toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
                return new ImageUploadHelper.PreparedImage(existing, mime);
            }
        }
        return ImageUploadHelper.validateAndCompress(resolver, cacheDir, prefix, uri);
    }

    private MultipartBody.Part buildCountingPart(String partName,
                                                 ImageUploadHelper.PreparedImage prepared,
                                                 ImageUploadHelper.ByteProgressListener listener) {
        RequestBody rawBody = RequestBody.create(MediaType.parse(prepared.mimeType), prepared.file);
        RequestBody countingBody = new ImageUploadHelper.CountingRequestBody(rawBody, listener);
        return MultipartBody.Part.createFormData(partName, prepared.file.getName(), countingBody);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        ioExecutor.shutdownNow();
    }
}
