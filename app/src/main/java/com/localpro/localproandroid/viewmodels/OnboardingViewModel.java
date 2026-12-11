package com.localpro.localproandroid.viewmodels;

import android.content.ContentResolver;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.localpro.localproandroid.api.ApiService;
import com.localpro.localproandroid.api.RetrofitClient;
import com.localpro.localproandroid.models.OnboardingResponse;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OnboardingViewModel extends ViewModel {

    private static final String DRAFT_PREFIX = "onboarding_draft_";

    // Form data fields
    private final MutableLiveData<String> category = new MutableLiveData<>("");
    private final MutableLiveData<List<String>> selectedCategories = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> otherServiceType = new MutableLiveData<>("");
    private final MutableLiveData<List<String>> selectedAreas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> experience = new MutableLiveData<>("");
    private final MutableLiveData<String> hourlyRate = new MutableLiveData<>("");
    private final MutableLiveData<String> bio = new MutableLiveData<>("");
    private final MutableLiveData<Uri> idImageUri = new MutableLiveData<>();
    private final MutableLiveData<Uri> certificateImageUri = new MutableLiveData<>();

    private boolean draftLoaded = false;

    // UI State fields
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<OnboardingResponse> onboardingResult = new MutableLiveData<>();

    // Getters for Form Data
    public MutableLiveData<String> getCategory() { return category; }
    public MutableLiveData<List<String>> getSelectedCategories() { return selectedCategories; }
    public MutableLiveData<String> getOtherServiceType() { return otherServiceType; }
    public MutableLiveData<List<String>> getSelectedAreas() { return selectedAreas; }
    public MutableLiveData<String> getExperience() { return experience; }
    public MutableLiveData<String> getHourlyRate() { return hourlyRate; }
    public MutableLiveData<String> getBio() { return bio; }
    public MutableLiveData<Uri> getIdImageUri() { return idImageUri; }
    public MutableLiveData<Uri> getCertificateImageUri() { return certificateImageUri; }

    // Getters for UI State
    public LiveData<Boolean> getIsLoading() { return isLoading; }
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

    public void setExperience(String value) { experience.setValue(value); }
    public void setHourlyRate(String value) { hourlyRate.setValue(value); }
    public void setBio(String value) { bio.setValue(value); }
    public void setIdImageUri(Uri value) { idImageUri.setValue(value); }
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
                .putString(prefix + "experience", safeTrim(experience.getValue()))
                .putString(prefix + "hourly_rate", safeTrim(hourlyRate.getValue()))
                .putString(prefix + "bio", safeTrim(bio.getValue()))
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
                .remove(prefix + "experience")
                .remove(prefix + "hourly_rate")
                .remove(prefix + "bio")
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

        isLoading.setValue(true);
        errorMessage.setValue(null);

        String bearerToken = authToken.startsWith("Bearer ") ? authToken : "Bearer " + authToken;

        List<String> cats = selectedCategories.getValue();
        String legacyCat = (cats != null && !cats.isEmpty()) ? cats.get(0) : safeTrim(category.getValue());
        String catsJson = listToJsonArray(cats);
        String areasJson = listToJsonArray(selectedAreas.getValue());

        // Prepare RequestBodies for text fields
        RequestBody expBody = RequestBody.create(MediaType.parse("text/plain"), safeTrim(experience.getValue()));
        RequestBody rateBody = RequestBody.create(MediaType.parse("text/plain"), safeTrim(hourlyRate.getValue()));
        RequestBody bioBody = RequestBody.create(MediaType.parse("text/plain"), safeTrim(bio.getValue()));
        RequestBody categoryBody = RequestBody.create(MediaType.parse("text/plain"), legacyCat);
        RequestBody categoriesBody = RequestBody.create(MediaType.parse("text/plain"), catsJson);
        RequestBody otherBody = RequestBody.create(MediaType.parse("text/plain"), safeTrim(otherServiceType.getValue()));
        RequestBody areasBody = RequestBody.create(MediaType.parse("text/plain"), areasJson);

        // Prepare Multipart parts for images
        MultipartBody.Part idFilePart = prepareFilePart(contentResolver, cacheDir, "idImage", idImageUri.getValue());
        if (idFilePart == null) {
            isLoading.setValue(false);
            errorMessage.setValue("Failed to process Government ID Image.");
            return;
        }

        MultipartBody.Part certFilePart = null;
        if (certificateImageUri.getValue() != null) {
            certFilePart = prepareFilePart(contentResolver, cacheDir, "certificateImage", certificateImageUri.getValue());
        }

        ApiService apiService = RetrofitClient.getApiService();
        apiService.completeOnboarding(
                        bearerToken,
                        idFilePart,
                        certFilePart,
                        expBody,
                        rateBody,
                        bioBody,
                        categoryBody,
                        categoriesBody,
                        otherBody,
                        areasBody
                )
                .enqueue(new Callback<OnboardingResponse>() {
                    @Override
                    public void onResponse(Call<OnboardingResponse> call, Response<OnboardingResponse> response) {
                        isLoading.setValue(false);
                        if (response.isSuccessful() && response.body() != null) {
                            onboardingResult.setValue(response.body());
                        } else {
                            try {
                                if (response.errorBody() != null) {
                                    JSONObject jObjError = new JSONObject(response.errorBody().string());
                                    String msg = jObjError.optString("message", "");
                                    if (msg.isEmpty()) {
                                        msg = jObjError.optString("error", "Submission failed. Please try again.");
                                    }
                                    errorMessage.setValue(msg);
                                } else {
                                    errorMessage.setValue("Submission failed. Please try again.");
                                }
                            } catch (Exception e) {
                                errorMessage.setValue(e.getMessage());
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<OnboardingResponse> call, Throwable t) {
                        isLoading.setValue(false);
                        errorMessage.setValue("Network Error: " + t.getMessage());
                    }
                });
    }

    private MultipartBody.Part prepareFilePart(ContentResolver contentResolver, File cacheDir, String partName, Uri fileUri) {
        if (fileUri == null) return null;
        try {
            String fileName = null;
            Cursor returnCursor = contentResolver.query(fileUri, null, null, null, null);
            if (returnCursor != null) {
                int nameIndex = returnCursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1 && returnCursor.moveToFirst()) {
                    fileName = returnCursor.getString(nameIndex);
                }
                returnCursor.close();
            }

            if (fileName == null) {
                fileName = fileUri.getLastPathSegment();
            }
            if (fileName == null) {
                fileName = "upload_image.jpg";
            }

            File file = new File(cacheDir, fileName);
            InputStream inputStream = contentResolver.openInputStream(fileUri);
            if (inputStream == null) return null;

            FileOutputStream outputStream = new FileOutputStream(file);
            byte[] buffer = new byte[1024];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, read);
            }
            outputStream.flush();
            outputStream.close();
            inputStream.close();

            String fileType = contentResolver.getType(fileUri);
            if (fileType == null) {
                fileType = "image/*";
            }

            RequestBody requestFile = RequestBody.create(MediaType.parse(fileType), file);
            return MultipartBody.Part.createFormData(partName, file.getName(), requestFile);
        } catch (Exception e) {
            Log.e("OnboardingVM", "Error preparing file: " + e.getMessage(), e);
            return null;
        }
    }
}
