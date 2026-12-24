package com.localpro.localproandroid.views;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.core.widget.ImageViewCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.localpro.localproandroid.R;

import java.util.List;

/**
 * Reusable dark-themed bottom sheet displaying single-tap action rows with icons.
 */
public final class ActionOptionBottomSheet {

    public static final class Option {
        public final String label;
        @DrawableRes
        public final int iconResId;
        public final boolean isDestructive;
        public final Runnable action;

        public Option(String label, @DrawableRes int iconResId, Runnable action) {
            this(label, iconResId, false, action);
        }

        public Option(String label, @DrawableRes int iconResId, boolean isDestructive, Runnable action) {
            this.label = label;
            this.iconResId = iconResId;
            this.isDestructive = isDestructive;
            this.action = action;
        }
    }

    private ActionOptionBottomSheet() {}

    public static void show(Context context,
                            String title,
                            @Nullable String subtitle,
                            List<Option> options) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View sheetView = LayoutInflater.from(context).inflate(R.layout.dialog_action_option_sheet, null);
        dialog.setContentView(sheetView);

        TextView tvTitle = sheetView.findViewById(R.id.tvActionSheetTitle);
        TextView tvSubtitle = sheetView.findViewById(R.id.tvActionSheetSubtitle);
        LinearLayout container = sheetView.findViewById(R.id.layoutActionOptions);
        Button btnCancel = sheetView.findViewById(R.id.btnActionSheetCancel);

        tvTitle.setText(title);
        if (subtitle != null && !subtitle.trim().isEmpty()) {
            tvSubtitle.setText(subtitle);
            tvSubtitle.setVisibility(View.VISIBLE);
        } else {
            tvSubtitle.setVisibility(View.GONE);
        }

        LayoutInflater inflater = LayoutInflater.from(context);
        for (Option option : options) {
            View row = inflater.inflate(R.layout.item_action_option, container, false);
            ImageView ivIcon = row.findViewById(R.id.ivActionOptionIcon);
            TextView tvLabel = row.findViewById(R.id.tvActionOptionLabel);

            tvLabel.setText(option.label);
            int iconColor = Color.parseColor(option.isDestructive ? "#FCA5A5" : "#00D2FF");
            int textColor = Color.parseColor(option.isDestructive ? "#FCA5A5" : "#F8FAFC");

            tvLabel.setTextColor(textColor);
            if (option.iconResId != 0) {
                ivIcon.setVisibility(View.VISIBLE);
                ivIcon.setImageResource(option.iconResId);
                ImageViewCompat.setImageTintList(ivIcon, ColorStateList.valueOf(iconColor));
            } else {
                ivIcon.setVisibility(View.GONE);
            }

            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (option.action != null) {
                    option.action.run();
                }
            });
            container.addView(row);
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.parseColor("#0F172A"));
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        dialog.show();
    }
}
