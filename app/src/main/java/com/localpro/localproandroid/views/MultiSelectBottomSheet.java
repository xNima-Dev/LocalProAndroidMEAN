package com.localpro.localproandroid.views;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.CompoundButtonCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.localpro.localproandroid.R;
import com.localpro.localproandroid.utils.ServiceCategoryIconHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reusable dark-themed searchable multi-select bottom sheet with white text,
 * cyan checkboxes, optional category icons, and optional section headers.
 */
public final class MultiSelectBottomSheet {

    public static final class OptionItem {
        public final String value;
        public final String label;
        @DrawableRes
        public final int iconResId;
        public final boolean isHeader;

        public OptionItem(String value, String label, @DrawableRes int iconResId) {
            this(value, label, iconResId, false);
        }

        private OptionItem(String value, String label, @DrawableRes int iconResId, boolean isHeader) {
            this.value = value;
            this.label = label;
            this.iconResId = iconResId;
            this.isHeader = isHeader;
        }

        public static OptionItem header(String title) {
            return new OptionItem("__HEADER__::" + title, title, 0, true);
        }
    }

    public interface OnSelectionConfirmedListener {
        void onConfirmed(List<String> selectedValues);
    }

    public interface SelectionChangeRule {
        boolean onToggled(OptionItem toggledItem, boolean isNowSelected, Set<String> workingSelection);
    }

    private MultiSelectBottomSheet() {}

    public static void show(Context context,
                            String title,
                            String subtitle,
                            String searchHint,
                            List<OptionItem> items,
                            List<String> initialSelectedValues,
                            OnSelectionConfirmedListener listener) {
        show(context, title, subtitle, searchHint, items, initialSelectedValues, null, listener);
    }

    public static void show(Context context,
                            String title,
                            String subtitle,
                            String searchHint,
                            List<OptionItem> items,
                            List<String> initialSelectedValues,
                            SelectionChangeRule selectionRule,
                            OnSelectionConfirmedListener listener) {
        show(context, title, subtitle, searchHint, items, initialSelectedValues,
                selectionRule, null, listener, null);
    }

    public static void show(Context context,
                            String title,
                            String subtitle,
                            String searchHint,
                            List<OptionItem> items,
                            List<String> initialSelectedValues,
                            @Nullable SelectionChangeRule selectionRule,
                            @Nullable String clearButtonText,
                            OnSelectionConfirmedListener listener,
                            @Nullable Runnable onDismissCallback) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View sheetView = LayoutInflater.from(context).inflate(R.layout.dialog_multi_select_sheet, null);
        dialog.setContentView(sheetView);

        TextView tvTitle = sheetView.findViewById(R.id.tvSheetTitle);
        TextView tvSubtitle = sheetView.findViewById(R.id.tvSheetSubtitle);
        EditText etSearch = sheetView.findViewById(R.id.etSheetSearch);
        RecyclerView rvOptions = sheetView.findViewById(R.id.rvSheetOptions);
        TextView tvEmpty = sheetView.findViewById(R.id.tvSheetEmpty);
        Button btnClear = sheetView.findViewById(R.id.btnSheetClear);
        Button btnDone = sheetView.findViewById(R.id.btnSheetDone);

        tvTitle.setText(title);
        tvSubtitle.setText(subtitle);
        etSearch.setHint(searchHint);

        Set<String> workingSelection = new HashSet<>();
        if (initialSelectedValues != null) {
            workingSelection.addAll(initialSelectedValues);
        }

        OptionAdapter adapter = new OptionAdapter(items, workingSelection, tvEmpty, selectionRule);
        rvOptions.setLayoutManager(new LinearLayoutManager(context));
        rvOptions.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                adapter.filter(s != null ? s.toString() : "");
            }
        });

        if (clearButtonText != null && !clearButtonText.trim().isEmpty()) {
            btnClear.setVisibility(View.VISIBLE);
            btnClear.setText(clearButtonText);
            btnClear.setOnClickListener(v -> {
                workingSelection.clear();
                dialog.dismiss();
                if (listener != null) {
                    listener.onConfirmed(new ArrayList<>());
                }
            });
        } else {
            btnClear.setVisibility(View.GONE);
        }

        btnDone.setOnClickListener(v -> {
            List<String> orderedResult = new ArrayList<>();
            for (OptionItem item : items) {
                if (!item.isHeader && workingSelection.contains(item.value)) {
                    orderedResult.add(item.value);
                }
            }
            dialog.dismiss();
            if (listener != null) {
                listener.onConfirmed(orderedResult);
            }
        });

        if (onDismissCallback != null) {
            dialog.setOnDismissListener(d -> onDismissCallback.run());
        }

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

    private static final class OptionAdapter extends RecyclerView.Adapter<OptionAdapter.OptionViewHolder> {

        private static final ColorStateList CHECKBOX_TINT = new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[]{}
                },
                new int[]{
                        Color.parseColor("#00D2FF"),
                        Color.parseColor("#94A3B8")
                }
        );

        private final List<OptionItem> allItems;
        private final List<OptionItem> filteredItems;
        private final Set<String> selectedValues;
        private final TextView tvEmpty;
        private final SelectionChangeRule selectionRule;

        OptionAdapter(List<OptionItem> items,
                      Set<String> selectedValues,
                      TextView tvEmpty,
                      SelectionChangeRule selectionRule) {
            this.allItems = new ArrayList<>(items);
            this.filteredItems = new ArrayList<>(items);
            this.selectedValues = selectedValues;
            this.tvEmpty = tvEmpty;
            this.selectionRule = selectionRule;
            updateEmptyState();
        }

        void filter(String query) {
            String q = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
            filteredItems.clear();
            if (q.isEmpty()) {
                filteredItems.addAll(allItems);
            } else {
                OptionItem pendingHeader = null;
                for (OptionItem item : allItems) {
                    if (item.isHeader) {
                        pendingHeader = item;
                    } else if (item.label.toLowerCase(Locale.ROOT).contains(q)) {
                        if (pendingHeader != null) {
                            filteredItems.add(pendingHeader);
                            pendingHeader = null;
                        }
                        filteredItems.add(item);
                    }
                }
            }
            updateEmptyState();
            notifyDataSetChanged();
        }

        private void updateEmptyState() {
            if (tvEmpty != null) {
                boolean hasSelectable = false;
                for (OptionItem item : filteredItems) {
                    if (!item.isHeader) {
                        hasSelectable = true;
                        break;
                    }
                }
                tvEmpty.setVisibility(hasSelectable ? View.GONE : View.VISIBLE);
            }
        }

        @NonNull
        @Override
        public OptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_multi_select_option, parent, false);
            return new OptionViewHolder(row);
        }

        @Override
        public void onBindViewHolder(@NonNull OptionViewHolder holder, int position) {
            OptionItem item = filteredItems.get(position);
            if (item.isHeader) {
                holder.itemView.setBackgroundColor(Color.TRANSPARENT);
                holder.itemView.setClickable(false);
                holder.itemView.setOnClickListener(null);
                holder.ivIcon.setVisibility(View.GONE);
                holder.cbSelected.setVisibility(View.GONE);
                holder.tvLabel.setText(item.label);
                holder.tvLabel.setTextColor(Color.parseColor("#00D2FF"));
                holder.tvLabel.setTextSize(13f);
                holder.tvLabel.setTypeface(null, Typeface.BOLD);
                return;
            }

            holder.itemView.setBackgroundResource(R.drawable.input_background);
            holder.itemView.setClickable(true);
            holder.cbSelected.setVisibility(View.VISIBLE);
            holder.tvLabel.setTextSize(15f);
            holder.tvLabel.setTypeface(null, Typeface.NORMAL);

            boolean isSelected = selectedValues.contains(item.value);
            holder.tvLabel.setText(item.label);
            holder.tvLabel.setTextColor(Color.parseColor(isSelected ? "#FFFFFF" : "#CBD5E1"));

            CompoundButtonCompat.setButtonTintList(holder.cbSelected, CHECKBOX_TINT);
            holder.cbSelected.setChecked(isSelected);

            if (item.iconResId != 0) {
                holder.ivIcon.setVisibility(View.VISIBLE);
                holder.ivIcon.setImageResource(item.iconResId);
                ServiceCategoryIconHelper.applySelectionTint(holder.ivIcon, isSelected);
            } else {
                holder.ivIcon.setVisibility(View.GONE);
            }

            holder.itemView.setOnClickListener(v -> {
                boolean nowSelected;
                if (selectedValues.contains(item.value)) {
                    selectedValues.remove(item.value);
                    nowSelected = false;
                } else {
                    selectedValues.add(item.value);
                    nowSelected = true;
                }
                boolean changedMultiple = selectionRule != null
                        && selectionRule.onToggled(item, nowSelected, selectedValues);
                if (changedMultiple) {
                    notifyDataSetChanged();
                } else {
                    int adapterPos = holder.getAdapterPosition();
                    if (adapterPos != RecyclerView.NO_POSITION) {
                        notifyItemChanged(adapterPos);
                    }
                }
            });
        }

        @Override
        public int getItemCount() {
            return filteredItems.size();
        }

        static final class OptionViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivIcon;
            final TextView tvLabel;
            final CheckBox cbSelected;

            OptionViewHolder(@NonNull View itemView) {
                super(itemView);
                ivIcon = itemView.findViewById(R.id.ivOptionIcon);
                tvLabel = itemView.findViewById(R.id.tvOptionLabel);
                cbSelected = itemView.findViewById(R.id.cbOptionSelected);
            }
        }
    }
}
