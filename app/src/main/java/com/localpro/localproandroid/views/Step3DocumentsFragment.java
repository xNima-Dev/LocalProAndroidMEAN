package com.localpro.localproandroid.views;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.ImageUploadHelper;
import com.localpro.localproandroid.viewmodels.OnboardingViewModel;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Step3DocumentsFragment extends Fragment {

    private static final String SLOT_FRONT = "ID_FRONT";
    private static final String SLOT_BACK = "ID_BACK";
    private static final String SLOT_CERT = "CERT";

    private static final int COLOR_CYAN = Color.parseColor("#00D2FF");
    private static final int COLOR_UNSELECTED_BORDER = Color.parseColor("#475569");
    private static final int COLOR_UNSELECTED_TEXT = Color.parseColor("#CBD5E1");

    private MaterialCardView cardIdTypeNic, cardIdTypePassport, cardUploadError;
    private TextView tvIdTypeNic, tvIdTypePassport, tvIdFrontLabel, tvUploadError;
    private View layoutIdBackSection, layoutIdFrontPreview, layoutIdBackPreview, layoutCertificatePreview;
    private View layoutProcessingImage;
    private Button btnUploadId, btnReplaceId, btnRemoveId;
    private Button btnUploadIdBack, btnReplaceIdBack, btnRemoveIdBack;
    private Button btnUploadCertificate, btnReplaceCertificate, btnRemoveCertificate;
    private Button btnRetrySubmit, btnBack, btnSubmit;
    private ImageView ivIdPreview, ivIdBackPreview, ivCertificatePreview;

    private OnboardingViewModel viewModel;
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private String activeSlot = SLOT_FRONT;
    private Uri pendingCameraUri = null;
    private boolean isProcessingImage = false;

    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    processSelectedImage(activeSlot, uri);
                }
            }
    );

    private final ActivityResultLauncher<Uri> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            success -> {
                if (Boolean.TRUE.equals(success) && pendingCameraUri != null) {
                    processSelectedImage(activeSlot, pendingCameraUri);
                }
            }
    );

    private final ActivityResultLauncher<String> cameraPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (Boolean.TRUE.equals(granted)) {
                    launchCameraCapture();
                } else {
                    Toast.makeText(requireContext(), "Camera permission is required to take a photo", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_step3_documents, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(OnboardingViewModel.class);

        cardIdTypeNic = view.findViewById(R.id.cardIdTypeNic);
        cardIdTypePassport = view.findViewById(R.id.cardIdTypePassport);
        tvIdTypeNic = view.findViewById(R.id.tvIdTypeNic);
        tvIdTypePassport = view.findViewById(R.id.tvIdTypePassport);
        tvIdFrontLabel = view.findViewById(R.id.tvIdFrontLabel);
        layoutIdBackSection = view.findViewById(R.id.layoutIdBackSection);

        btnUploadId = view.findViewById(R.id.btnUploadId);
        layoutIdFrontPreview = view.findViewById(R.id.layoutIdFrontPreview);
        ivIdPreview = view.findViewById(R.id.ivIdPreview);
        btnReplaceId = view.findViewById(R.id.btnReplaceId);
        btnRemoveId = view.findViewById(R.id.btnRemoveId);

        btnUploadIdBack = view.findViewById(R.id.btnUploadIdBack);
        layoutIdBackPreview = view.findViewById(R.id.layoutIdBackPreview);
        ivIdBackPreview = view.findViewById(R.id.ivIdBackPreview);
        btnReplaceIdBack = view.findViewById(R.id.btnReplaceIdBack);
        btnRemoveIdBack = view.findViewById(R.id.btnRemoveIdBack);

        btnUploadCertificate = view.findViewById(R.id.btnUploadCertificate);
        layoutCertificatePreview = view.findViewById(R.id.layoutCertificatePreview);
        ivCertificatePreview = view.findViewById(R.id.ivCertificatePreview);
        btnReplaceCertificate = view.findViewById(R.id.btnReplaceCertificate);
        btnRemoveCertificate = view.findViewById(R.id.btnRemoveCertificate);

        layoutProcessingImage = view.findViewById(R.id.layoutProcessingImage);
        cardUploadError = view.findViewById(R.id.cardUploadError);
        tvUploadError = view.findViewById(R.id.tvUploadError);
        btnRetrySubmit = view.findViewById(R.id.btnRetrySubmit);
        btnBack = view.findViewById(R.id.btnBackStep3);
        btnSubmit = view.findViewById(R.id.btnSubmitOnboarding);

        restoreState();
        observeUploadErrors();

        cardIdTypeNic.setOnClickListener(v -> selectIdType(OnboardingViewModel.ID_TYPE_NIC));
        cardIdTypePassport.setOnClickListener(v -> selectIdType(OnboardingViewModel.ID_TYPE_PASSPORT));

        btnUploadId.setOnClickListener(v -> openSourceChooser(SLOT_FRONT));
        btnReplaceId.setOnClickListener(v -> openSourceChooser(SLOT_FRONT));
        btnRemoveId.setOnClickListener(v -> {
            viewModel.setIdImageUri(null);
            updateSlotPreview(btnUploadId, layoutIdFrontPreview, ivIdPreview, null);
        });

        btnUploadIdBack.setOnClickListener(v -> openSourceChooser(SLOT_BACK));
        btnReplaceIdBack.setOnClickListener(v -> openSourceChooser(SLOT_BACK));
        btnRemoveIdBack.setOnClickListener(v -> {
            viewModel.setIdBackImageUri(null);
            updateSlotPreview(btnUploadIdBack, layoutIdBackPreview, ivIdBackPreview, null);
        });

        btnUploadCertificate.setOnClickListener(v -> openSourceChooser(SLOT_CERT));
        btnReplaceCertificate.setOnClickListener(v -> openSourceChooser(SLOT_CERT));
        btnRemoveCertificate.setOnClickListener(v -> {
            viewModel.setCertificateImageUri(null);
            updateSlotPreview(btnUploadCertificate, layoutCertificatePreview, ivCertificatePreview, null);
        });

        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof ProviderOnboardingActivity) {
                ((ProviderOnboardingActivity) getActivity()).goToStep(2);
            }
        });

        View.OnClickListener submitAction = v -> {
            if (isProcessingImage) {
                Toast.makeText(requireContext(), "Please wait until image compression finishes", Toast.LENGTH_SHORT).show();
                return;
            }
            if (validateInput()) {
                cardUploadError.setVisibility(View.GONE);
                if (getActivity() instanceof ProviderOnboardingActivity) {
                    ((ProviderOnboardingActivity) getActivity()).submitOnboardingForm();
                }
            }
        };

        btnSubmit.setOnClickListener(submitAction);
        btnRetrySubmit.setOnClickListener(submitAction);
    }

    private void observeUploadErrors() {
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.trim().isEmpty()) {
                tvUploadError.setText(error);
                cardUploadError.setVisibility(View.VISIBLE);
            } else {
                cardUploadError.setVisibility(View.GONE);
            }
        });
    }

    private void selectIdType(String idType) {
        viewModel.setIdType(idType);
        if (OnboardingViewModel.ID_TYPE_PASSPORT.equals(idType)) {
            viewModel.setIdBackImageUri(null);
        }
        SharedPreferences prefs = requireContext().getSharedPreferences("LocalProPrefs", Context.MODE_PRIVATE);
        String userId = prefs.getString("user_id", "");
        viewModel.saveDraft(prefs, userId);
        updateIdTypeUI(idType);
    }

    private void updateIdTypeUI(String idType) {
        boolean isPassport = OnboardingViewModel.ID_TYPE_PASSPORT.equals(idType);

        styleIdTypeCard(cardIdTypeNic, tvIdTypeNic, !isPassport);
        styleIdTypeCard(cardIdTypePassport, tvIdTypePassport, isPassport);

        tvIdFrontLabel.setText(isPassport ? "Passport Front Photo (Required)" : "NIC Front Photo (Required)");
        btnUploadId.setText(isPassport ? "Upload Passport Front Photo" : "Upload NIC Front Photo");
        layoutIdBackSection.setVisibility(isPassport ? View.GONE : View.VISIBLE);
    }

    private void styleIdTypeCard(MaterialCardView card, TextView label, boolean selected) {
        card.setStrokeColor(selected ? COLOR_CYAN : COLOR_UNSELECTED_BORDER);
        card.setStrokeWidth(Math.round(getResources().getDisplayMetrics().density * (selected ? 2f : 1.5f)));
        label.setTextColor(selected ? COLOR_CYAN : COLOR_UNSELECTED_TEXT);
    }

    private void openSourceChooser(String slot) {
        activeSlot = slot;
        List<ActionOptionBottomSheet.Option> options = new ArrayList<>();
        options.add(new ActionOptionBottomSheet.Option(
                "Take Photo (Camera)",
                R.drawable.ic_camera,
                this::handleCameraOption
        ));
        options.add(new ActionOptionBottomSheet.Option(
                "Choose from Gallery",
                R.drawable.ic_gallery,
                () -> galleryLauncher.launch("image/*")
        ));

        if (hasImageForSlot(slot)) {
            options.add(new ActionOptionBottomSheet.Option(
                    "Remove photo",
                    R.drawable.ic_delete,
                    true,
                    () -> clearSlot(slot)
            ));
        }

        ActionOptionBottomSheet.show(
                requireContext(),
                "Select Image Source",
                "Accepted formats: JPG or PNG (max 5 MB)",
                options
        );
    }

    private boolean hasImageForSlot(String slot) {
        if (SLOT_FRONT.equals(slot)) {
            return viewModel.getIdImageUri().getValue() != null;
        } else if (SLOT_BACK.equals(slot)) {
            return viewModel.getIdBackImageUri().getValue() != null;
        } else if (SLOT_CERT.equals(slot)) {
            return viewModel.getCertificateImageUri().getValue() != null;
        }
        return false;
    }

    private void clearSlot(String slot) {
        if (SLOT_FRONT.equals(slot)) {
            viewModel.setIdImageUri(null);
            updateSlotPreview(btnUploadId, layoutIdFrontPreview, ivIdPreview, null);
        } else if (SLOT_BACK.equals(slot)) {
            viewModel.setIdBackImageUri(null);
            updateSlotPreview(btnUploadIdBack, layoutIdBackPreview, ivIdBackPreview, null);
        } else if (SLOT_CERT.equals(slot)) {
            viewModel.setCertificateImageUri(null);
            updateSlotPreview(btnUploadCertificate, layoutCertificatePreview, ivCertificatePreview, null);
        }
    }

    private void handleCameraOption() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        try {
            File cameraDir = new File(requireContext().getCacheDir(), "camera");
            if (!cameraDir.exists()) {
                cameraDir.mkdirs();
            }
            File photoFile = new File(cameraDir, "capture_" + System.currentTimeMillis() + ".jpg");
            String authority = requireContext().getPackageName() + ".fileprovider";
            pendingCameraUri = FileProvider.getUriForFile(requireContext(), authority, photoFile);
            cameraLauncher.launch(pendingCameraUri);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not open camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void processSelectedImage(String slot, Uri sourceUri) {
        isProcessingImage = true;
        layoutProcessingImage.setVisibility(View.VISIBLE);
        cardUploadError.setVisibility(View.GONE);

        final Context appContext = requireContext().getApplicationContext();
        final String prefix = SLOT_BACK.equals(slot) ? "id_back"
                : (SLOT_CERT.equals(slot) ? "certificate" : "id_front");

        imageExecutor.execute(() -> {
            try {
                ImageUploadHelper.PreparedImage prepared = ImageUploadHelper.validateAndCompress(
                        appContext.getContentResolver(),
                        appContext.getCacheDir(),
                        prefix,
                        sourceUri
                );

                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    isProcessingImage = false;
                    layoutProcessingImage.setVisibility(View.GONE);
                    assignPreparedImage(slot, prepared.fileUri);
                });
            } catch (Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    isProcessingImage = false;
                    layoutProcessingImage.setVisibility(View.GONE);
                    String msg = e.getMessage() != null ? e.getMessage() : "Invalid image selected";
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void assignPreparedImage(String slot, Uri compressedUri) {
        if (SLOT_FRONT.equals(slot)) {
            viewModel.setIdImageUri(compressedUri);
            updateSlotPreview(btnUploadId, layoutIdFrontPreview, ivIdPreview, compressedUri);
        } else if (SLOT_BACK.equals(slot)) {
            viewModel.setIdBackImageUri(compressedUri);
            updateSlotPreview(btnUploadIdBack, layoutIdBackPreview, ivIdBackPreview, compressedUri);
        } else if (SLOT_CERT.equals(slot)) {
            viewModel.setCertificateImageUri(compressedUri);
            updateSlotPreview(btnUploadCertificate, layoutCertificatePreview, ivCertificatePreview, compressedUri);
        }
    }

    private void restoreState() {
        String savedIdType = viewModel.getIdType().getValue();
        updateIdTypeUI(savedIdType != null ? savedIdType : OnboardingViewModel.ID_TYPE_NIC);
        updateSlotPreview(btnUploadId, layoutIdFrontPreview, ivIdPreview, viewModel.getIdImageUri().getValue());
        updateSlotPreview(btnUploadIdBack, layoutIdBackPreview, ivIdBackPreview, viewModel.getIdBackImageUri().getValue());
        updateSlotPreview(btnUploadCertificate, layoutCertificatePreview, ivCertificatePreview, viewModel.getCertificateImageUri().getValue());
    }

    private void updateSlotPreview(Button uploadButton, View previewContainer, ImageView imageView, Uri uri) {
        if (uri != null) {
            imageView.setImageURI(null);
            imageView.setImageURI(uri);
            previewContainer.setVisibility(View.VISIBLE);
            uploadButton.setVisibility(View.GONE);
        } else {
            imageView.setImageDrawable(null);
            previewContainer.setVisibility(View.GONE);
            uploadButton.setVisibility(View.VISIBLE);
        }
    }

    private boolean validateInput() {
        boolean isPassport = OnboardingViewModel.ID_TYPE_PASSPORT.equals(viewModel.getIdType().getValue());
        if (viewModel.getIdImageUri().getValue() == null) {
            Toast.makeText(
                    requireContext(),
                    isPassport ? "Please upload your Passport front photo" : "Please upload your NIC front photo",
                    Toast.LENGTH_LONG
            ).show();
            return false;
        }
        if (!isPassport && viewModel.getIdBackImageUri().getValue() == null) {
            Toast.makeText(requireContext(), "Please upload your NIC back photo", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        imageExecutor.shutdownNow();
    }
}
