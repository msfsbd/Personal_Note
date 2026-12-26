package com.green.personalnote;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.green.personalnote.databinding.DialogAddCategoryBinding;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class GridManager {
    public static void showEditCategoryDialog(AppCompatActivity activity, Category category) {
        DialogAddCategoryBinding dialogBinding = DialogAddCategoryBinding.inflate(activity.getLayoutInflater());
        dialogBinding.inputLayoutCategoryName.setHint("Edit Category Name");
        dialogBinding.editCategoryName.setText(category.getName());
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Edit Category")
                .setView(dialogBinding.getRoot())
                .setNegativeButton(activity.getString(R.string.cancel_button_text), null)
                .setPositiveButton(activity.getString(R.string.save_button_text), (dialog1, which) -> {
                    String categoryName = dialogBinding.editCategoryName.getText() != null
                            ? dialogBinding.editCategoryName.getText().toString().trim()
                            : "";
                    if (TextUtils.isEmpty(categoryName)) {
                        Toast.makeText(activity, "Category name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (DataLoader.editCategory(activity, category.getId(), categoryName, category.getIcon())) {
                        Toast.makeText(activity, "Category updated successfully", Toast.LENGTH_SHORT).show();
                        if (activity instanceof MainActivity) {
                            ((MainActivity) activity).setupCategoryChips();
                            ((MainActivity) activity).notesManager.loadNotes("");
                        }
                    } else {
                        Toast.makeText(activity, "Failed to update category", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();

        GridManager.showKeyboard(dialogBinding.editCategoryName, 250);
    }

    public static void saveCategoryOrder(Context context, List<Category> categories) {
        SharedPreferences prefs = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        String order = categories.stream()
                .map(category -> String.valueOf(category.getId()))
                .collect(Collectors.joining(","));
        prefs.edit().putString("category_order", order).apply();
    }

    public static List<Category> loadCategoryOrder(Context context, List<Category> categories) {
        SharedPreferences prefs = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        String order = prefs.getString("category_order", "");
        if (order.isEmpty()) {
            sortCategories(categories);
            return categories;
        }
        List<Integer> orderIds = Arrays.stream(order.split(","))
                .map(Integer::parseInt)
                .collect(Collectors.toList());
        List<Category> sortedCategories = new ArrayList<>();
        for (Integer id : orderIds) {
            for (Category category : categories) {
                if (category.getId() == id) {
                    sortedCategories.add(category);
                    break;
                }
            }
        }
        for (Category category : categories) {
            if (!sortedCategories.contains(category)) {
                sortedCategories.add(category);
            }
        }
        sortCategories(sortedCategories);
        return sortedCategories;
    }

    private static void sortCategories(List<Category> categories) {
        Collections.sort(categories, (c1, c2) -> {
            if (c1.isPinned() && !c2.isPinned())
                return -1;
            if (!c1.isPinned() && c2.isPinned())
                return 1;
            return 0;
        });
    }

    public static void showKeyboard(View view, long delay) {
        EditText editText;
        if (view instanceof EditText) {
            editText = (EditText) view;
        } else if (view instanceof SearchView) {
            editText = view.findViewById(androidx.appcompat.R.id.search_src_text);
        } else {
            editText = null;
        }
        if (editText != null) {
            editText.requestFocus();
            InputMethodManager imm = (InputMethodManager) editText.getContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            editText.postDelayed(() -> imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT), delay);
        }
    }

    public static void hideKeyboard(View view) {
        EditText editText;
        if (view instanceof EditText) {
            editText = (EditText) view;
        } else if (view instanceof SearchView) {
            editText = view.findViewById(androidx.appcompat.R.id.search_src_text);
        } else {
            editText = null;
        }
        if (editText != null) {
            InputMethodManager imm = (InputMethodManager) editText.getContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
        }
    }
}
