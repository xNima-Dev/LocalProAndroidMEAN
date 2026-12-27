package com.localpro.localproandroid.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.localpro.localproandroid.models.CreateBookingRequest;
import com.localpro.localproandroid.models.CreateBookingResponse;
import com.localpro.localproandroid.repositories.CustomerRepository;

import org.json.JSONObject;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@HiltViewModel
public class BookingConfirmationViewModel extends ViewModel {
    private final CustomerRepository customerRepository;

    private final MutableLiveData<String> bookingSuccessId = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    @Inject
    public BookingConfirmationViewModel(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public LiveData<String> getBookingSuccessId() { return bookingSuccessId; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }

    public void createBooking(String providerId, String category, String jobDescription, 
                              String distanceText, double estimatedEarning, double customerLat, double customerLon) {
        
        isLoading.setValue(true);
        
        CreateBookingRequest request = new CreateBookingRequest(
                providerId, category, jobDescription, distanceText, estimatedEarning, customerLat, customerLon
        );

        customerRepository.createBooking(request).enqueue(new Callback<CreateBookingResponse>() {
            @Override
            public void onResponse(Call<CreateBookingResponse> call, Response<CreateBookingResponse> response) {
                isLoading.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    String newBookingId = response.body().getBooking() != null
                            ? response.body().getBooking().getId() : null;
                    bookingSuccessId.setValue(newBookingId);
                } else {
                    String parsedMsg = extractErrorMessage(response);
                    if (parsedMsg != null && !parsedMsg.isEmpty()) {
                        errorMessage.setValue(parsedMsg);
                    } else if (response.code() == 409) {
                        errorMessage.setValue("This provider is currently offline and cannot accept bookings right now.");
                    } else {
                        errorMessage.setValue("Error creating booking. Code: " + response.code());
                    }
                }
            }

            private String extractErrorMessage(Response<?> response) {
                try {
                    if (response.errorBody() == null) return null;
                    String raw = response.errorBody().string();
                    if (raw == null || raw.trim().isEmpty()) return null;
                    JSONObject obj = new JSONObject(raw);
                    String msg = obj.optString("message", "");
                    if (msg.isEmpty()) {
                        msg = obj.optString("error", "");
                    }
                    return msg;
                } catch (Exception ignored) {
                    return null;
                }
            }

            @Override
            public void onFailure(Call<CreateBookingResponse> call, Throwable t) {
                isLoading.setValue(false);
                errorMessage.setValue("Network error: " + t.getMessage());
            }
        });
    }
}
