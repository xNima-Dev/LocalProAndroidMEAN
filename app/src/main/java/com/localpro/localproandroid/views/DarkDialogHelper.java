package com.localpro.localproandroid.views;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.localpro.localproandroid.R;

/**
 * Shared dark-themed dialog helper with explicit light/cyan/red contrast
 * unaffected by system Light/Dark mode.
 */
public final class DarkDialogHelper {

    public interface OnPositiveClickListener {
        void onPositiveClick(AlertDialog dialog);
    }

    private DarkDialogHelper() {}

    public static AlertDialog showConfirm(Context context,
                                          String title,
                                          String message,
                                          String positiveText,
                                          String negativeText,
                                          boolean destructivePositive,
                                          @Nullable Runnable onConfirm) {
        return showInternal(
                context,
                title,
                message,
                null,
                positiveText,
                negativeText,
                destructivePositive,
                dialog -> {
                    dialog.dismiss();
                    if (onConfirm != null) {
                        onConfirm.run();
                    }
                }
        );
    }

    public static AlertDialog showCustomView(Context context,
                                             String title,
                                             View customView,
                                             String positiveText,
                                             String negativeText,
                                             @Nullable OnPositiveClickListener onPositiveClick) {
        return showInternal(
                context,
                title,
                null,
                customView,
                positiveText,
                negativeText,
                false,
                onPositiveClick
        );
    }

    private static AlertDialog showInternal(Context context,
                                            String title,
                                            @Nullable String message,
                                            @Nullable View customView,
                                            String positiveText,
                                            String negativeText,
                                            boolean destructivePositive,
                                            @Nullable OnPositiveClickListener onPositiveClick) {
        View root = LayoutInflater.from(context).inflate(R.layout.dialog_dark_confirm, null);

        TextView tvTitle = root.findViewById(R.id.tvDarkDialogTitle);
        TextView tvMessage = root.findViewById(R.id.tvDarkDialogMessage);
        FrameLayout contentContainer = root.findViewById(R.id.containerDarkDialogContent);
        MaterialButton btnNegative = root.findViewById(R.id.btnDarkDialogNegative);
        MaterialButton btnPositive = root.findViewById(R.id.btnDarkDialogPositive);

        tvTitle.setText(title);

        if (message != null && !message.trim().isEmpty()) {
            tvMessage.setText(message);
            tvMessage.setVisibility(View.VISIBLE);
        } else {
            tvMessage.setVisibility(View.GONE);
        }

        if (customView != null) {
            contentContainer.removeAllViews();
            contentContainer.addView(customView);
            contentContainer.setVisibility(View.VISIBLE);
        } else {
            contentContainer.setVisibility(View.GONE);
        }

        btnNegative.setText(negativeText);
        btnPositive.setText(positiveText);

        if (destructivePositive) {
            btnPositive.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EF4444")));
            btnPositive.setTextColor(Color.parseColor("#FFFFFF"));
        } else {
            btnPositive.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00D2FF")));
            btnPositive.setTextColor(Color.parseColor("#0F172A"));
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(root)
                .create();

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnNegative.setOnClickListener(v -> dialog.dismiss());
        btnPositive.setOnClickListener(v -> {
            if (onPositiveClick != null) {
                onPositiveClick.onPositiveClick(dialog);
            } else {
                dialog.dismiss();
            }
        });

        dialog.show();
        return dialog;
    }
}
