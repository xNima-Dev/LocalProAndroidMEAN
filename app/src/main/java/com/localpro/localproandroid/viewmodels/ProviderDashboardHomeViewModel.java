package com.localpro.localproandroid.viewmodels;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.localpro.localproandroid.models.BookingRequest;
import com.localpro.localproandroid.models.BookingResponse;
import com.localpro.localproandroid.models.ProviderStatsResponse;
import com.localpro.localproandroid.models.ProviderStatusResponse;
import com.localpro.localproandroid.repositories.UserRepository;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@HiltViewModel
public class ProviderDashboardHomeViewModel extends ViewModel {
    private final UserRepository userRepository;

    private final MutableLiveData<String> providerName = new MutableLiveData<>();
    private final MutableLiveData<String> providerEmail = new MutableLiveData<>();

    private final MutableLiveData<List<BookingRequest>> bookings = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isPendingLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> pendingError = new MutableLiveData<>();
    private final MutableLiveData<String> errorMsg = new MutableLiveData<>();

    // Real-time stats from backend (Asia/Colombo today + null averageRating when unrated)
    private final MutableLiveData<Double> totalEarnings = new MutableLiveData<>(0.0);
    private final MutableLiveData<Integer> activeJobs = new MutableLiveData<>(0);
    private final MutableLiveData<Double> rating = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> ratedJobsCount = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> jobsDone = new MutableLiveData<>(0);

    // Online toggle persistence
    private final MutableLiveData<Boolean> isOnline = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> isUpdatingOnline = new MutableLiveData<>(false);
    private final MutableLiveData<String> statusSnackbarEvent = new MutableLiveData<>();

    private boolean hasLoadedBookingsOnce = false;

    @Inject
    public ProviderDashboardHomeViewModel(@NonNull UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public LiveData<String> getProviderName() { return providerName; }
    public LiveData<String> getProviderEmail() { return providerEmail; }
    public LiveData<Double> getTotalEarnings() { return totalEarnings; }
    public LiveData<Integer> getActiveJobs() { return activeJobs; }
    public LiveData<Double> getRating() { return rating; }
    public LiveData<Integer> getRatedJobsCount() { return ratedJobsCount; }
    public LiveData<Integer> getJobsDone() { return jobsDone; }
    public LiveData<Boolean> getIsOnline() { return isOnline; }
    public LiveData<Boolean> getIsUpdatingOnline() { return isUpdatingOnline; }
    public LiveData<String> getStatusSnackbarEvent() { return statusSnackbarEvent; }
    public LiveData<List<BookingRequest>> getBookings() { return bookings; }
    public LiveData<Boolean> getIsPendingLoading() { return isPendingLoading; }
    public LiveData<String> getPendingError() { return pendingError; }
    public LiveData<String> getErrorMsg() { return errorMsg; }

    public void consumeStatusSnackbarEvent() {
        statusSnackbarEvent.setValue(null);
    }

    public void loadProviderInfo() {
        providerName.setValue(userRepository.getProviderName());
        providerEmail.setValue(userRepository.getProviderEmail());
        fetchDashboardStats();
    }

    public void refreshAll(boolean showSpinnerIfFirstOrError) {
        fetchDashboardStats();
        loadBookingRequests("pending", showSpinnerIfFirstOrError);
    }

    public void fetchDashboardStats() {
        userRepository.getProviderStats().enqueue(new Callback<ProviderStatsResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProviderStatsResponse> call,
                                   @NonNull Response<ProviderStatsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ProviderStatsResponse stats = response.body();
                    totalEarnings.setValue(stats.getEarningsToday());
                    jobsDone.setValue(stats.getJobsToday());
                    activeJobs.setValue(stats.getActiveJobs());
                    ratedJobsCount.setValue(stats.getRatedJobsCount());
                    rating.setValue(stats.getAverageRating());
                    if (!Boolean.TRUE.equals(isUpdatingOnline.getValue())) {
                        isOnline.setValue(stats.isOnline());
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProviderStatsResponse> call, @NonNull Throwable t) {
                Log.w("ProviderDashboardVM", "Stats fetch failed: " + t.getMessage());
            }
        });
    }

    public void setOnlineStatus(boolean targetOnline, boolean showFeedback) {
        Boolean current = isOnline.getValue();
        final boolean previous = current != null && current;
        isUpdatingOnline.setValue(true);
        isOnline.setValue(targetOnline);

        userRepository.updateProviderStatus(targetOnline).enqueue(new Callback<ProviderStatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProviderStatusResponse> call,
                                   @NonNull Response<ProviderStatusResponse> response) {
                isUpdatingOnline.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    boolean saved = response.body().isOnline();
                    isOnline.setValue(saved);
                    if (showFeedback) {
                        statusSnackbarEvent.setValue(saved
                                ? "You are now online — receiving booking requests"
                                : "You are now offline");
                    }
                } else {
                    isOnline.setValue(previous);
                    if (showFeedback && response.code() != 401) {
                        statusSnackbarEvent.setValue("Could not update status (code " + response.code() + ")");
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProviderStatusResponse> call, @NonNull Throwable t) {
                isUpdatingOnline.setValue(false);
                isOnline.setValue(previous);
                if (showFeedback) {
                    statusSnackbarEvent.setValue("Network error while updating online status");
                }
            }
        });
    }

    public void loadBookingRequests(String status) {
        loadBookingRequests(status, true);
    }

    public void loadBookingRequests(String status, boolean showLoadingState) {
        if (showLoadingState && (!hasLoadedBookingsOnce || pendingError.getValue() != null)) {
            isPendingLoading.setValue(true);
        }
        pendingError.setValue(null);

        Call<BookingResponse> call;
        if ("PENDING".equalsIgnoreCase(status)) {
            call = userRepository.getPendingBookings();
        } else if ("ACTIVE".equalsIgnoreCase(status)) {
            call = userRepository.getActiveBookings();
        } else if ("COMPLETED".equalsIgnoreCase(status)) {
            call = userRepository.getCompletedBookings();
        } else {
            call = userRepository.getCancelledBookings();
        }

        call.enqueue(new Callback<BookingResponse>() {
            @Override
            public void onResponse(@NonNull Call<BookingResponse> call, @NonNull Response<BookingResponse> response) {
                isPendingLoading.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    hasLoadedBookingsOnce = true;
                    pendingError.setValue(null);
                    List<BookingRequest> list = response.body().getBookings();
                    bookings.setValue(list != null ? new ArrayList<>(list) : new ArrayList<>());
                } else if (response.code() != 401) {
                    pendingError.setValue("Could not load pending requests (Error " + response.code() + ").");
                }
            }

            @Override
            public void onFailure(@NonNull Call<BookingResponse> call, @NonNull Throwable t) {
                isPendingLoading.setValue(false);
                Log.e("ProviderDashboardVM", "Network Failure", t);
                pendingError.setValue("Unable to reach server. Check your connection and try again.");
            }
        });
    }

    public void logout() {
        userRepository.clearUserSession();
    }

    public void acceptBooking(BookingRequest request) {
        userRepository.acceptBooking(request.getId()).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    removeBookingFromList(request);
                    fetchDashboardStats();
                    statusSnackbarEvent.setValue("Booking accepted!");
                } else if (response.code() == 409) {
                    removeBookingFromList(request);
                    statusSnackbarEvent.setValue("This booking was already accepted by another provider.");
                } else if (response.code() != 401) {
                    errorMsg.setValue("Could not accept booking (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                errorMsg.setValue("Network error while accepting booking.");
            }
        });
    }

    public void declineBooking(BookingRequest request) {
        userRepository.declineBooking(request.getId()).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    removeBookingFromList(request);
                    statusSnackbarEvent.setValue("Booking declined");
                } else if (response.code() != 401) {
                    errorMsg.setValue("Could not decline booking (" + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                errorMsg.setValue("Network error while declining booking.");
            }
        });
    }

    private void removeBookingFromList(BookingRequest request) {
        List<BookingRequest> currentList = bookings.getValue();
        if (currentList != null) {
            List<BookingRequest> updated = new ArrayList<>(currentList);
            updated.remove(request);
            bookings.setValue(updated);
        }
    }
}
