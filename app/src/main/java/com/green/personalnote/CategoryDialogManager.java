package com.green.personalnote;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.green.personalnote.databinding.DialogAppSettingsBinding;
import com.green.personalnote.databinding.DialogCategoryOrderBinding;
import com.green.personalnote.databinding.DialogCategorySettingsBinding;
import com.green.personalnote.databinding.DialogManageCategoriesListBinding;
import com.green.personalnote.databinding.DialogSelectCategoryBinding;
import com.green.personalnote.databinding.DialogSettingsMainBinding;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoryDialogManager {
    public interface OnCategorySelected {
        void onSelect(Category category);
    }

    public static void showCategorySelectionDialog(AppCompatActivity activity, String title, OnCategorySelected onSelect) {
        List<Category> categories = GridManager.loadCategoryOrder(activity, DataLoader.loadCategories(activity));
        if (categories.isEmpty()) {
            Toast.makeText(activity, "Please create a category first", Toast.LENGTH_SHORT).show();
            return;
        }

        DialogSelectCategoryBinding dialogBinding = DialogSelectCategoryBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(activity.getString(R.string.cancel_button_text), null)
                .setTitle(title)
                .create();

        dialogBinding.recyclerViewCategories.setLayoutManager(new LinearLayoutManager(activity));
        CategorySelectionAdapter adapter = new CategorySelectionAdapter(categories, category -> {
            if (onSelect != null) onSelect.onSelect(category);
            dialog.dismiss();
        });
        dialogBinding.recyclerViewCategories.setAdapter(adapter);
        dialog.show();
    }

    public static void showMainSettingsDialog(AppCompatActivity activity) {
        DialogSettingsMainBinding dialogBinding = DialogSettingsMainBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogBinding.getRoot())
                .setNegativeButton("Close", null)
                .setCancelable(false)
                .create();

        SharedPreferences appPrefs = activity.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        SharedPreferences prefs = activity.getSharedPreferences("font_prefs", Context.MODE_PRIVATE);
        boolean searchEnabled = appPrefs.getBoolean("search_enabled", false);
        dialogBinding.searchSwitch.setChecked(searchEnabled);

        dialogBinding.searchSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            appPrefs.edit().putBoolean("search_enabled", isChecked).apply();
            if (activity instanceof MainActivity main) {
                main.findViewById(R.id.searchLayout).setVisibility(isChecked ? View.VISIBLE : View.GONE);
                if (!isChecked) {
                    androidx.appcompat.widget.SearchView searchView = main.findViewById(R.id.searchView);
                    searchView.setQuery("", false);
                    main.notesManager.filterNotes("");
                }
            }
        });

        setupNotesDesignSettings(activity, dialogBinding, prefs, appPrefs);

        // Category Settings
        dialogBinding.btnCategory.setOnClickListener(v -> {
            dialog.dismiss();
            showCategorySettingsDialog(activity);
        });

        dialogBinding.btnSettings.setOnClickListener(v -> {
            dialog.dismiss();
            showAppSettingsDialog(activity);
        });

        dialog.show();
    }

    public static void showCategorySettingsDialog(AppCompatActivity activity) {
        DialogCategorySettingsBinding dialogBinding = DialogCategorySettingsBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogBinding.getRoot())
                .setNegativeButton("Back", (d, w) -> showMainSettingsDialog(activity))
                .create();

        SharedPreferences prefs = activity.getSharedPreferences("font_prefs", Context.MODE_PRIVATE);

        // Toggle logic for Sliders and Layouts
        dialogBinding.changeFontSize.setOnClickListener(v -> toggleView(dialogBinding.changeFontSize, dialogBinding.categoryFontSlider));
        dialogBinding.categoryCornerRadius.setOnClickListener(v -> toggleView(dialogBinding.categoryCornerRadius, dialogBinding.categoryCornerRadiusSlider));
        dialogBinding.categoryStrokeWidth.setOnClickListener(v -> toggleView(dialogBinding.categoryStrokeWidth, dialogBinding.categoryStrokeWidthSlider));
        dialogBinding.categoryHeight.setOnClickListener(v -> toggleView(dialogBinding.categoryHeight, dialogBinding.categoryHeightSlider));
        dialogBinding.categoryPosition.setOnClickListener(v -> toggleView(dialogBinding.categoryPosition, dialogBinding.categoryPositionLayout));

        // Initial Values
        float fontS = prefs.getFloat("category_font_size", 16f);
        float radiusS = prefs.getFloat("category_corner_radius", 16f);
        float strokeS = prefs.getFloat("category_stroke_width", 1.0f);
        float heightS = prefs.getFloat("category_height", 32f);

        dialogBinding.categoryFontSlider.setValue(Math.max(12, Math.min(24, Math.round(fontS))));
        dialogBinding.categoryCornerRadiusSlider.setValue(Math.max(0, Math.min(50, Math.round(radiusS))));
        dialogBinding.categoryStrokeWidthSlider.setValue(Math.max(0f, Math.min(5f, (float) (Math.round(strokeS * 10.0) / 10.0))));
        dialogBinding.categoryHeightSlider.setValue(Math.max(20, Math.min(60, Math.round(heightS))));

        // Slider Listeners
        dialogBinding.categoryFontSlider.addOnChangeListener((s, v, f) -> {
            prefs.edit().putFloat("category_font_size", v).apply();
            if (activity instanceof MainActivity) ((MainActivity) activity).setupCategoryChips();
        });
        dialogBinding.categoryCornerRadiusSlider.addOnChangeListener((s, v, f) -> {
            prefs.edit().putFloat("category_corner_radius", v).apply();
            if (activity instanceof MainActivity) ((MainActivity) activity).setupCategoryChips();
        });
        dialogBinding.categoryStrokeWidthSlider.addOnChangeListener((s, v, f) -> {
            prefs.edit().putFloat("category_stroke_width", v).apply();
            if (activity instanceof MainActivity) ((MainActivity) activity).setupCategoryChips();
        });
        dialogBinding.categoryHeightSlider.addOnChangeListener((s, v, f) -> {
            prefs.edit().putFloat("category_height", v).apply();
            if (activity instanceof MainActivity) ((MainActivity) activity).setupCategoryChips();
        });

        // Category Position Settings
        SharedPreferences appPrefs = activity.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        String currentPos = appPrefs.getString("category_chip_position", "top");
        updateSelection(dialogBinding.posTop, dialogBinding.posBottom, "top".equals(currentPos));

        dialogBinding.posTop.setOnClickListener(v -> {
            appPrefs.edit().putString("category_chip_position", "top").apply();
            updateSelection(dialogBinding.posTop, dialogBinding.posBottom, true);
            if (activity instanceof MainActivity) ((MainActivity) activity).setupCategoryChips();
        });

        dialogBinding.posBottom.setOnClickListener(v -> {
            appPrefs.edit().putString("category_chip_position", "bottom").apply();
            updateSelection(dialogBinding.posTop, dialogBinding.posBottom, false);
            if (activity instanceof MainActivity) ((MainActivity) activity).setupCategoryChips();
        });

        // Manage/Order Click Listeners
        dialogBinding.btnManageCategories.setOnClickListener(v -> {
            dialog.dismiss();
            showManageCategoriesListDialog(activity, true);
        });
        dialogBinding.btnCategoryOrder.setOnClickListener(v -> {
            dialog.dismiss();
            showCategoryOrderDialog(activity, true);
        });

        dialog.show();
    }

    private static void setupNotesDesignSettings(AppCompatActivity activity, DialogSettingsMainBinding binding, SharedPreferences prefs, SharedPreferences appPrefs) {
        binding.titleFontSize.setOnClickListener(v -> toggleView(binding.titleFontSize, binding.titleFontSizeSlider));
        binding.descriptionFontSize.setOnClickListener(v -> toggleView(binding.descriptionFontSize, binding.descriptionFontSizeSlider));
        binding.sortByNote.setOnClickListener(v -> toggleView(binding.sortByNote, binding.sortOptionsLayout));
        binding.gridItem.setOnClickListener(v -> toggleView(binding.gridItem, binding.gridLayout));
        binding.itemCornerRadius.setOnClickListener(v -> toggleView(binding.itemCornerRadius, binding.itemCornerRadiusSlider));
        binding.itemStrokeWidth.setOnClickListener(v -> toggleView(binding.itemStrokeWidth, binding.itemStrokeWidthSlider));
        binding.itemSettings.setOnClickListener(v -> toggleView(binding.itemSettings, binding.moreSetting));

        updateSortOptionsSelection(activity, binding, appPrefs);

        float titleSize = prefs.getFloat("title_font_size", 16f);
        float descSize = prefs.getFloat("desc_font_size", 16f);
        float radius = prefs.getFloat("corner_radius", 8f);
        float stroke = prefs.getFloat("item_stroke_width", 0.6f);

        binding.titleFontSizeSlider.setValue(Math.max(12, Math.min(30, Math.round(titleSize))));
        binding.descriptionFontSizeSlider.setValue(Math.max(12, Math.min(30, Math.round(descSize))));
        binding.itemCornerRadiusSlider.setValue(Math.max(0, Math.min(100, Math.round(radius))));
        binding.itemStrokeWidthSlider.setValue(Math.max(0.1f, Math.min(1.0f, (float) (Math.round(stroke * 10.0) / 10.0))));

        // Slider Listeners
        binding.titleFontSizeSlider.addOnChangeListener((slider, value, fromUser) -> {
            prefs.edit().putFloat("title_font_size", value).apply();
            if (activity instanceof MainActivity) {
                ((MainActivity) activity).notesManager.getAdapter().updateTitleFontSize(value);
            }
        });
        binding.descriptionFontSizeSlider.addOnChangeListener((slider, value, fromUser) -> {
            prefs.edit().putFloat("desc_font_size", value).apply();
            if (activity instanceof MainActivity) {
                ((MainActivity) activity).notesManager.getAdapter().updateDescFontSize(value);
            }
        });
        binding.itemCornerRadiusSlider.addOnChangeListener((slider, value, fromUser) -> {
            prefs.edit().putFloat("corner_radius", value).apply();
            if (activity instanceof MainActivity) {
                ((MainActivity) activity).notesManager.getAdapter().updateCornerRadius(value);
            }
        });
        binding.itemStrokeWidthSlider.addOnChangeListener((slider, value, fromUser) -> {
            prefs.edit().putFloat("item_stroke_width", value).apply();
            if (activity instanceof MainActivity) {
                ((MainActivity) activity).notesManager.getAdapter().updateStrokeWidth(value);
            }
        });

        // Grid Selection
        int gridCount = prefs.getInt("grid_column_count", 1);
        updateGridSelection(activity, binding, gridCount);
        binding.grid1.setOnClickListener(v -> updateGrid(activity, binding, prefs, 1));
        binding.grid2.setOnClickListener(v -> updateGrid(activity, binding, prefs, 2));
        binding.grid3.setOnClickListener(v -> updateGrid(activity, binding, prefs, 3));

        // Sort Options
        View.OnClickListener sortClick = v -> {
            String key = appPrefs.getString("note_sort_key", "date");
            String order = appPrefs.getString("note_sort_order", "desc");
            
            if (v == binding.sortByTime) key = "time";
            else if (v == binding.sortByLastEdit) key = "last_edit";
            else if (v == binding.sortByCharacter) key = "character";
            else if (v == binding.sortByCategory) key = "category";
            else if (v == binding.sortAscending) order = "asc";
            else if (v == binding.sortDescending) order = "desc";

            appPrefs.edit().putString("note_sort_key", key).putString("note_sort_order", order).apply();
            
            if (activity instanceof MainActivity) {
                MainActivity main = (MainActivity) activity;
                main.notesManager.loadNotes(main.findViewById(androidx.appcompat.R.id.search_src_text) != null ? 
                    ((android.widget.EditText)main.findViewById(androidx.appcompat.R.id.search_src_text)).getText().toString() : "");
            }
            updateSortOptionsSelection(activity, binding, appPrefs);
        };
        binding.sortByTime.setOnClickListener(sortClick);
        binding.sortByLastEdit.setOnClickListener(sortClick);
        binding.sortByCharacter.setOnClickListener(sortClick);
        binding.sortByCategory.setOnClickListener(sortClick);
        binding.sortAscending.setOnClickListener(sortClick);
        binding.sortDescending.setOnClickListener(sortClick);
    }

    private static void toggleView(TextView tv, View content) {
        boolean isVisible = content.getVisibility() == View.VISIBLE;
        content.setVisibility(isVisible ? View.GONE : View.VISIBLE);
        tv.setCompoundDrawablesWithIntrinsicBounds(0, 0, isVisible ? R.drawable.arrow_drop_down : R.drawable.arrow_drop_up, 0);
        tv.setBackgroundResource(isVisible ? R.drawable.radius_background : R.drawable.radius_background_selected);

        int color = MaterialColors.getColor(tv, isVisible ? com.google.android.material.R.attr.colorOnSurface : com.google.android.material.R.attr.colorOnPrimary);
        tv.setTextColor(color);

        // Handle drawable tint (White when selected/up, Default when down)
        int tintColor = isVisible ? MaterialColors.getColor(tv, com.google.android.material.R.attr.colorOnSurface) : Color.WHITE;
        androidx.core.graphics.drawable.DrawableCompat.setTint(
                androidx.core.graphics.drawable.DrawableCompat.wrap(tv.getCompoundDrawables()[2]),
                tintColor
        );
    }

    private static void updateGrid(AppCompatActivity activity, DialogSettingsMainBinding binding, SharedPreferences prefs, int count) {
        prefs.edit().putInt("grid_column_count", count).apply();
        if (activity instanceof MainActivity main) {
            RecyclerView recyclerView = main.findViewById(R.id.recyclerView);
            if (recyclerView != null) {
                recyclerView.setLayoutManager(new GridLayoutManager(activity, count));
            }
            if (main.notesManager.getAdapter() != null) {
                main.notesManager.getAdapter().notifyDataSetChanged();
            }
        }
        updateGridSelection(activity, binding, count);
    }

    private static void updateGridSelection(Context context, DialogSettingsMainBinding binding, int count) {
        binding.grid1.setBackgroundResource(count == 1 ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.grid2.setBackgroundResource(count == 2 ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.grid3.setBackgroundResource(count == 3 ? R.drawable.radius_background_selected : R.drawable.radius_background);
        int onPrimary = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE);
        int onSurface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurface, Color.BLACK);
        binding.grid1.setTextColor(count == 1 ? onPrimary : onSurface);
        binding.grid2.setTextColor(count == 2 ? onPrimary : onSurface);
        binding.grid3.setTextColor(count == 3 ? onPrimary : onSurface);
    }

    private static void updateSortOptionsSelection(Context context, DialogSettingsMainBinding binding, SharedPreferences prefs) {
        String key = prefs.getString("note_sort_key", "date");
        String order = prefs.getString("note_sort_order", "desc");

        binding.sortByTime.setBackgroundResource("time".equals(key) || "date".equals(key) ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.sortByLastEdit.setBackgroundResource("last_edit".equals(key) ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.sortByCharacter.setBackgroundResource("character".equals(key) ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.sortByCategory.setBackgroundResource("category".equals(key) ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.sortAscending.setBackgroundResource("asc".equals(order) ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.sortDescending.setBackgroundResource("desc".equals(order) ? R.drawable.radius_background_selected : R.drawable.radius_background);

        int onPrimary = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE);
        int onSurface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurface, Color.BLACK);

        binding.sortByTime.setTextColor(("time".equals(key) || "date".equals(key)) ? onPrimary : onSurface);
        binding.sortByLastEdit.setTextColor("last_edit".equals(key) ? onPrimary : onSurface);
        binding.sortByCharacter.setTextColor("character".equals(key) ? onPrimary : onSurface);
        binding.sortByCategory.setTextColor("category".equals(key) ? onPrimary : onSurface);
        binding.sortAscending.setTextColor("asc".equals(order) ? onPrimary : onSurface);
        binding.sortDescending.setTextColor("desc".equals(order) ? onPrimary : onSurface);
    }

    public static void showManageCategoriesListDialog(AppCompatActivity activity, boolean fromCategorySettings) {
        DialogManageCategoriesListBinding dialogBinding = DialogManageCategoriesListBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogBinding.getRoot())
                .setNegativeButton("Back", (d, w) -> {
                    if (fromCategorySettings) showCategorySettingsDialog(activity);
                    else showMainSettingsDialog(activity);
                })
                .create();

        dialogBinding.recyclerViewCategories.setLayoutManager(new LinearLayoutManager(activity));
        List<Category> categories = GridManager.loadCategoryOrder(activity, DataLoader.loadCategories(activity));
        CategoryManageAdapter manageAdapter = new CategoryManageAdapter(categories, null);

        manageAdapter.setOnCategoryManageListener(new CategoryManageAdapter.OnCategoryManageListener() {
            @Override
            public void onViewCategory(Category category) {
                if (activity instanceof MainActivity) {
                    ((MainActivity) activity).notesManager.setCategoryId(category.getId());
                    ((MainActivity) activity).notesManager.loadNotes("");
                    ((MainActivity) activity).setupCategoryChips();
                }
                dialog.dismiss();
            }

            @Override
            public void onEditCategory(Category category) {
                GridManager.showEditCategoryDialog(activity, category);
                dialog.dismiss();
            }

            @Override
            public void onDeleteCategory(Category category) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle("Delete Category")
                        .setMessage("Are you sure you want to delete " + category.getName() + "?")
                        .setPositiveButton("Delete", (d, which) -> {
                            if (DataLoader.deleteCategory(activity, category.getId())) {
                                Toast.makeText(activity, "Deleted", Toast.LENGTH_SHORT).show();
                                categories.remove(category);
                                manageAdapter.notifyDataSetChanged();
                                if (activity instanceof MainActivity) {
                                    ((MainActivity) activity).setupCategoryChips();
                                } // Note: Fixed indentation/removed unused placeholder
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });

        dialogBinding.recyclerViewCategories.setAdapter(manageAdapter);
        dialog.show();
    }

    public static void showCategoryOrderDialog(AppCompatActivity activity, boolean fromCategorySettings) {
        DialogCategoryOrderBinding dialogBinding = DialogCategoryOrderBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogBinding.getRoot())
                .setNegativeButton("Back", (d, w) -> {
                    if (fromCategorySettings) showCategorySettingsDialog(activity);
                    else showMainSettingsDialog(activity);
                })
                .create();

        dialogBinding.recyclerViewPositions.setLayoutManager(new LinearLayoutManager(activity));
        List<Category> categories = GridManager.loadCategoryOrder(activity, DataLoader.loadCategories(activity));
        CategoryPositionAdapter positionAdapter = new CategoryPositionAdapter(categories);
        dialogBinding.recyclerViewPositions.setAdapter(positionAdapter);

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                int from = viewHolder.getBindingAdapterPosition();
                int to = target.getBindingAdapterPosition();
                Collections.swap(categories, from, to);
                positionAdapter.notifyItemMoved(from, to);
                GridManager.saveCategoryOrder(activity, categories);
                if (activity instanceof MainActivity) {
                    ((MainActivity) activity).setupCategoryChips();
                }
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            }
        });
        itemTouchHelper.attachToRecyclerView(dialogBinding.recyclerViewPositions);

        dialog.show();
    }

    public static void showAppSettingsDialog(AppCompatActivity activity) {
        DialogAppSettingsBinding dialogBinding = DialogAppSettingsBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setView(dialogBinding.getRoot())
                .setNegativeButton("Back", (d, w) -> showMainSettingsDialog(activity))
                .create();

        SharedPreferences prefs = activity.getSharedPreferences("font_prefs", Context.MODE_PRIVATE);
        SharedPreferences appPrefs = activity.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        // Visibility Toggles
        Map<TextView, View> toggleMap = new HashMap<>();
        toggleMap.put(dialogBinding.appTitleChange, dialogBinding.appNameLayout);
        toggleMap.put(dialogBinding.themeChange, dialogBinding.themeLayout);
        toggleMap.put(dialogBinding.fontChange, dialogBinding.fontLayout);
        toggleMap.put(dialogBinding.backupRestoreNote, dialogBinding.backupRestoreLayout);

        toggleMap.forEach((tv, layout) -> tv.setOnClickListener(v -> {
            boolean isVisible = layout.getVisibility() == View.VISIBLE;
            layout.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            tv.setCompoundDrawablesWithIntrinsicBounds(0, 0, isVisible ? R.drawable.arrow_drop_down : R.drawable.arrow_drop_up, 0);
            tv.setBackgroundResource(isVisible ? R.drawable.radius_background : R.drawable.radius_background_selected);
            int color = MaterialColors.getColor(tv, isVisible ? com.google.android.material.R.attr.colorOnSurface : com.google.android.material.R.attr.colorOnPrimary);
            tv.setTextColor(color);
        }));

        // App Title
        dialogBinding.etAppName.setText(appPrefs.getString("appTitle", "Personal NoteBook"));
        dialogBinding.buttonSave.setOnClickListener(v -> {
            String newTitle = dialogBinding.etAppName.getText().toString().trim();
            if (!TextUtils.isEmpty(newTitle)) {
                appPrefs.edit().putString("appTitle", newTitle).apply();
                if (activity instanceof MainActivity)
                    ((MainActivity) activity).updateAppTitle(newTitle);
                Toast.makeText(activity, "Title saved", Toast.LENGTH_SHORT).show();
            }
        });

        // Theme
        dialogBinding.lightMode.setOnClickListener(v -> applyTheme(activity, ThemeManager.LIGHT_MODE, dialog));
        dialogBinding.darkMode.setOnClickListener(v -> applyTheme(activity, ThemeManager.DARK_MODE, dialog));
        dialogBinding.systemDefault.setOnClickListener(v -> applyTheme(activity, ThemeManager.SYSTEM_DEFAULT, dialog));

        // Font
        dialogBinding.bensenFont.setOnClickListener(v -> {
            activity.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE).edit().putString("selected_font", "bensen").apply();
            activity.recreate();
            dialog.dismiss();
        });
        dialogBinding.solaimanLipiFont.setOnClickListener(v -> {
            activity.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE).edit().putString("selected_font", "solaimanlipi").apply();
            activity.recreate();
            dialog.dismiss();
        });

        // Backup
        dialogBinding.cloudBackup.setOnClickListener(v -> {
            if (activity instanceof MainActivity) {
                new DriveBackupDialogManager(activity, ((MainActivity) activity).driveBackupManager).showDialog();
                dialog.dismiss();
            }
        });
        dialogBinding.backupNote.setOnClickListener(v -> {
            BackupRestoreManager.showBackupDialog(activity);
            dialog.dismiss();
        });
        dialogBinding.restoreNote.setOnClickListener(v -> {
            if (activity instanceof MainActivity) {
                ((MainActivity) activity).getRestoreLauncher().launch("*/*");
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private static void applyTheme(AppCompatActivity activity, int mode, AlertDialog dialog) {
        ThemeManager.saveTheme(activity, mode);
        activity.recreate();
        dialog.dismiss();
    }

    private static void updateSelection(TextView v1, TextView v2, boolean isFirst) {
        v1.setBackgroundResource(isFirst ? R.drawable.radius_background_selected : R.drawable.radius_background);
        v2.setBackgroundResource(!isFirst ? R.drawable.radius_background_selected : R.drawable.radius_background);
        int color1 = MaterialColors.getColor(v1, isFirst ? com.google.android.material.R.attr.colorOnPrimary : com.google.android.material.R.attr.colorOnSurface);
        int color2 = MaterialColors.getColor(v2, !isFirst ? com.google.android.material.R.attr.colorOnPrimary : com.google.android.material.R.attr.colorOnSurface);
        v1.setTextColor(color1);
        v2.setTextColor(color2);
    }
}
