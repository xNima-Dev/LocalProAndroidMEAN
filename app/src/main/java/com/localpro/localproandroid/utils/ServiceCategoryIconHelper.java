package com.localpro.localproandroid.utils;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.core.widget.ImageViewCompat;

import com.google.android.material.chip.Chip;
import com.localpro.localproandroid.R;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps service category IDs to outlined vector drawables and applies consistent selection tints.
 */
public final class ServiceCategoryIconHelper {

    public static final int COLOR_ICON_SELECTED = Color.parseColor("#00D2FF");
    public static final int COLOR_ICON_UNSELECTED = Color.parseColor("#CBD5E1");

    private static final Map<String, Integer> CATEGORY_ICONS;

    static {
        Map<String, Integer> map = new HashMap<>();
        map.put("ac-repair", R.drawable.ic_service_ac_repair);
        map.put("appliance-repair", R.drawable.ic_service_appliance_repair);
        map.put("cctv-installation", R.drawable.ic_service_cctv_installation);
        map.put("carpentry", R.drawable.ic_service_carpentry);
        map.put("cleaning", R.drawable.ic_service_cleaning);
        map.put("electrician", R.drawable.ic_service_electrician);
        map.put("electronic-repair", R.drawable.ic_service_electronic_repair);
        map.put("gardening", R.drawable.ic_service_gardening);
        map.put("masonry", R.drawable.ic_service_masonry);
        map.put("painting", R.drawable.ic_service_painting);
        map.put("plumbing", R.drawable.ic_service_plumbing);
        map.put("other", R.drawable.ic_service_other);
        CATEGORY_ICONS = Collections.unmodifiableMap(map);
    }

    private ServiceCategoryIconHelper() {}

    @DrawableRes
    public static int getIconRes(String categoryId) {
        if (categoryId == null) {
            return R.drawable.ic_service_other;
        }
        Integer res = CATEGORY_ICONS.get(categoryId.trim().toLowerCase());
        return res != null ? res : R.drawable.ic_service_other;
    }

    public static void applySelectionTint(ImageView imageView, boolean isSelected) {
        if (imageView == null) {
            return;
        }
        int color = isSelected ? COLOR_ICON_SELECTED : COLOR_ICON_UNSELECTED;
        ImageViewCompat.setImageTintList(imageView, ColorStateList.valueOf(color));
    }

    public static void applyChipIconTint(Chip chip, boolean isSelected) {
        if (chip == null) {
            return;
        }
        int color = isSelected ? COLOR_ICON_SELECTED : COLOR_ICON_UNSELECTED;
        chip.setChipIconTint(ColorStateList.valueOf(color));
    }
}
