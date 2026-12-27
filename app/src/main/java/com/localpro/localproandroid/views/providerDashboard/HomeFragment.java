package com.localpro.localproandroid.views.providerDashboard;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.adapter.BookingRequestAdapter;
import com.localpro.localproandroid.databinding.FragmentHomeBinding;
import com.localpro.localproandroid.models.BookingRequest;
import com.localpro.localproandroid.viewmodels.ProviderDashboardHomeViewModel;
import com.localpro.localproandroid.views.DarkDialogHelper;
import com.localpro.localproandroid.views.ProviderDashboardActivity;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HomeFragment extends Fragment implements BookingRequestAdapter.OnBookingActionListener {

    private static final long POLL_INTERVAL_MS = 25_000L;

    private FragmentHomeBinding binding;
    private ProviderDashboardHomeViewModel viewModel;
    private BookingRequestAdapter bookingAdapter;
    private Animation pulseAnimation;

    private boolean isProgrammaticOnlineChange = false;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || !isResumed()) {
                return;
            }
            viewModel.refreshAll(false);
            pollHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    private final ActivityResultLauncher<String> locationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (!isAdded() || binding == null) {
                    return;
                }
                if (Boolean.TRUE.equals(granted)) {
                    viewModel.setOnlineStatus(true, true);
                } else {
                    setSwitchCheckedSafely(false);
                    setOnlineUI(false);
                    if (getActivity() instanceof ProviderDashboardActivity) {
                        ((ProviderDashboardActivity) getActivity()).setOnlineState(false);
                    }
                    showSnackbar("Location permission is required to go online. Enable location access to receive jobs.");
                }
            }
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProviderDashboardHomeViewModel.class);
        pulseAnimation = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse_animation);

        viewModel.getProviderName().observe(getViewLifecycleOwner(), name -> {
            binding.tvProviderName.setText(name);
            if (name != null && !name.trim().isEmpty()) {
                binding.tvAvatarInitials.setText(String.valueOf(name.trim().charAt(0)).toUpperCase());
            } else {
                binding.tvAvatarInitials.setText("P");
            }
        });
        viewModel.getProviderEmail().observe(getViewLifecycleOwner(), email -> {
            binding.tvProviderEmail.setText(email);
        });

        // Bind Top Stats Cards (computed by backend in Asia/Colombo time)
        viewModel.getTotalEarnings().observe(getViewLifecycleOwner(), earnings -> {
            double amount = earnings != null ? earnings : 0.0;
            binding.tvEarnings.setText("LKR " + NumberFormat.getNumberInstance(Locale.US).format(Math.round(amount)));
        });

        viewModel.getActiveJobs().observe(getViewLifecycleOwner(), active -> {
            binding.tvActiveJobs.setText(String.valueOf(active != null ? active : 0));
        });

        viewModel.getRating().observe(getViewLifecycleOwner(), rating -> {
            if (rating == null || rating <= 0.0) {
                binding.tvRating.setText("No ratings yet");
                binding.tvRating.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                binding.tvRating.setTextColor(Color.parseColor("#CBD5E1"));
            } else {
                binding.tvRating.setText(String.format(Locale.US, "%.1f", rating));
                binding.tvRating.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
                binding.tvRating.setTextColor(Color.parseColor("#F59E0B"));
            }
        });

        viewModel.getJobsDone().observe(getViewLifecycleOwner(), jobs -> {
            binding.tvJobsDone.setText(String.valueOf(jobs != null ? jobs : 0));
        });

        // Quick Actions Listeners
        binding.actionProfile.setOnClickListener(v -> {
            if (getActivity() instanceof ProviderDashboardActivity) {
                ((ProviderDashboardActivity) getActivity()).navigateToProfile();
            }
        });

        binding.actionEarnings.setOnClickListener(v -> {
            if (getActivity() instanceof ProviderDashboardActivity) {
                ((ProviderDashboardActivity) getActivity()).navigateToEarnings();
            }
        });

        binding.actionReviews.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Reviews coming soon!", Toast.LENGTH_SHORT).show());

        // RecyclerView + Pull-to-refresh + Retry Setup
        bookingAdapter = new BookingRequestAdapter(this);
        binding.rvBookingRequests.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBookingRequests.setAdapter(bookingAdapter);

        binding.swipeRefreshLayout.setColorSchemeColors(Color.parseColor("#00D2FF"));
        binding.swipeRefreshLayout.setProgressBackgroundColorSchemeColor(Color.parseColor("#1E293B"));
        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.refreshAll(false));

        binding.btnRetryPending.setOnClickListener(v -> viewModel.refreshAll(true));

        setupOnlineToggle();
        observeDashboardState();

        // Sync initial UI to false (matching XML default) until stats load
        setSwitchCheckedSafely(false);
        setOnlineUI(false);

        viewModel.loadProviderInfo();
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshAll(true);
        startPolling();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopPolling();
    }

    private void startPolling() {
        pollHandler.removeCallbacks(pollRunnable);
        pollHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
    }

    private void stopPolling() {
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void observeDashboardState() {
        viewModel.getIsPendingLoading().observe(getViewLifecycleOwner(), loading -> {
            renderPendingStates();
        });

        viewModel.getPendingError().observe(getViewLifecycleOwner(), error -> {
            renderPendingStates();
        });

        viewModel.getBookings().observe(getViewLifecycleOwner(), list -> {
            binding.swipeRefreshLayout.setRefreshing(false);
            bookingAdapter.setRequests(list);
            binding.tvRequestCount.setText(list != null ? list.size() + " New" : "0 New");
            renderPendingStates();
        });

        viewModel.getErrorMsg().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show();
            }
        });

        viewModel.getIsUpdatingOnline().observe(getViewLifecycleOwner(), updating -> {
            if (binding != null) {
                binding.switchOnlineStatus.setEnabled(!Boolean.TRUE.equals(updating));
            }
        });

        viewModel.getIsOnline().observe(getViewLifecycleOwner(), online -> {
            boolean target = Boolean.TRUE.equals(online);
            if (target && !hasLocationPermission()) {
                // Saved online state on server, but app lacks location permission -> stay offline
                setSwitchCheckedSafely(false);
                setOnlineUI(false);
                if (getActivity() instanceof ProviderDashboardActivity) {
                    ((ProviderDashboardActivity) getActivity()).setOnlineState(false);
                }
                viewModel.setOnlineStatus(false, false);
                showSnackbar("Location permission is required to stay online.");
                return;
            }
            setSwitchCheckedSafely(target);
            setOnlineUI(target);
            if (getActivity() instanceof ProviderDashboardActivity) {
                ((ProviderDashboardActivity) getActivity()).setOnlineState(target);
            }
        });

        viewModel.getStatusSnackbarEvent().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.trim().isEmpty()) {
                showSnackbar(message);
                viewModel.consumeStatusSnackbarEvent();
            }
        });
    }

    private void renderPendingStates() {
        if (binding == null) return;

        boolean loading = Boolean.TRUE.equals(viewModel.getIsPendingLoading().getValue());
        String error = viewModel.getPendingError().getValue();
        List<BookingRequest> list = viewModel.getBookings().getValue();

        if (!loading) {
            binding.swipeRefreshLayout.setRefreshing(false);
        }

        if (loading && (list == null || list.isEmpty())) {
            binding.layoutLoadingState.setVisibility(View.VISIBLE);
            binding.layoutErrorState.setVisibility(View.GONE);
            binding.layoutEmptyState.setVisibility(View.GONE);
            binding.rvBookingRequests.setVisibility(View.GONE);
            return;
        }

        if (error != null && !error.trim().isEmpty() && (list == null || list.isEmpty())) {
            binding.tvPendingError.setText(error);
            binding.layoutLoadingState.setVisibility(View.GONE);
            binding.layoutErrorState.setVisibility(View.VISIBLE);
            binding.layoutEmptyState.setVisibility(View.GONE);
            binding.rvBookingRequests.setVisibility(View.GONE);
            return;
        }

        binding.layoutLoadingState.setVisibility(View.GONE);
        binding.layoutErrorState.setVisibility(View.GONE);
        if (list == null || list.isEmpty()) {
            binding.layoutEmptyState.setVisibility(View.VISIBLE);
            binding.rvBookingRequests.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyState.setVisibility(View.GONE);
            binding.rvBookingRequests.setVisibility(View.VISIBLE);
        }

        if (error != null && !error.trim().isEmpty()) {
            showSnackbar(error);
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void setSwitchCheckedSafely(boolean checked) {
        if (binding == null) return;
        isProgrammaticOnlineChange = true;
        binding.switchOnlineStatus.setChecked(checked);
        isProgrammaticOnlineChange = false;
    }

    private void setupOnlineToggle() {
        binding.switchOnlineStatus.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isProgrammaticOnlineChange) {
                return;
            }
            if (isChecked && !hasLocationPermission()) {
                setSwitchCheckedSafely(false);
                setOnlineUI(false);
                showSnackbar("Location permission is required to go online.");
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
                return;
            }
            viewModel.setOnlineStatus(isChecked, true);
        });
    }

    private void setOnlineUI(boolean online) {
        if (binding == null) return;
        if (online) {
            binding.cardOnlineToggle.setBackground(ContextCompat.getDrawable(requireContext(), R.drawable.bg_online_card));
            binding.tvOnlineTitle.setText("You are Online");
            binding.tvOnlineSubtitle.setText("Receiving booking requests from nearby customers");
            binding.tvStatusLabel.setText("ONLINE");
            binding.tvStatusLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.lp_green));
            binding.layoutStatusBadge.setBackground(ContextCompat.getDrawable(requireContext(), R.drawable.bg_status_online));
            binding.switchOnlineStatus.setThumbTintList(
                    android.content.res.ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.lp_green)));
            binding.switchOnlineStatus.setTrackTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#3310B981")));
            binding.viewPulseOuter.startAnimation(pulseAnimation);
            binding.viewStatusDot.setAlpha(1.0f);
        } else {
            binding.cardOnlineToggle.setBackground(ContextCompat.getDrawable(requireContext(), R.drawable.bg_offline_card));
            binding.tvOnlineTitle.setText("Go Online");
            binding.tvOnlineSubtitle.setText("Toggle to receive booking requests");
            binding.tvStatusLabel.setText("OFFLINE");
            binding.tvStatusLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.lp_text_secondary));
            binding.layoutStatusBadge.setBackground(ContextCompat.getDrawable(requireContext(), R.drawable.bg_status_offline));
            binding.switchOnlineStatus.setThumbTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#CBD5E1")));
            binding.switchOnlineStatus.setTrackTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#334155")));
            binding.viewPulseOuter.clearAnimation();
            binding.viewStatusDot.setAlpha(0.4f);
        }
    }

    private void showSnackbar(String message) {
        if (binding == null) return;
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onAccept(BookingRequest request, int position) {
        viewModel.acceptBooking(request);
    }

    @Override
    public void onDecline(BookingRequest request, int position) {
        DarkDialogHelper.showConfirm(
                requireContext(),
                "Decline Booking",
                "Are you sure you want to decline this?",
                "Yes",
                "No",
                true,
                () -> viewModel.declineBooking(request)
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopPolling();
        binding = null;
    }
}
