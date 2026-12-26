package com.green.personalnote;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.green.personalnote.databinding.ActivityAddItemBinding;
import com.green.personalnote.databinding.AddNoteBottomSheetBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class AddItemActivity extends AppCompatActivity {
    private ActivityAddItemBinding binding;
    private int categoryId;
    private int itemId;
    private boolean isEditMode;
    private SimpleDateFormat dateTimeFormat;
    private SharedPreferences editTextPrefs;
    private boolean doubleBackToExit = false;
    private final ArrayDeque<TextChange> undoStack = new ArrayDeque<>();
    private final ArrayDeque<TextChange> redoStack = new ArrayDeque<>();
    private String originalTitle = "";
    private String originalDescription = "";
    private String originalDateTime = "";
    private boolean isTextWatcherEnabled = true;
    private static final int MAX_STACK_SIZE = 100;
    private ListFormatter listFormatter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.applyTheme(this);
        binding = ActivityAddItemBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initializeFields();
        setupUI();
        setupListeners();
        setupBackPressedCallback();
    }

    private void initializeFields() {
        categoryId = getIntent().getIntExtra("EXTRA_CATEGORY_ID", -1);
        itemId = getIntent().getIntExtra("EXTRA_ITEM_ID", -1);
        isEditMode = itemId != -1;
        dateTimeFormat = new SimpleDateFormat("dd-MM-yyyy EEE hh.mma", Locale.getDefault());
        editTextPrefs = getSharedPreferences("font_prefs", MODE_PRIVATE);
        listFormatter = new ListFormatter(this, binding.editDescription);
    }

    private void setupUI() {
        String categoryName = getIntent().getStringExtra("EXTRA_CATEGORY_NAME");
        if (categoryName == null && categoryId != -1) {
            categoryName = DataLoader.getCategoryName(this, categoryId);
        }

        binding.appTitle.setText(isEditMode
                ? "Edit Item in " + (categoryName != null ? categoryName : "Category")
                : "Add Item to " + (categoryName != null ? categoryName : "Category"));

        String titleFontKey = String.format("title_font_size_%d", itemId);
        String descFontKey = String.format("desc_font_size_%d", itemId);
        String cornerRadiusKey = String.format("corner_radius_%d", itemId);

        float titleFontSize = editTextPrefs.getFloat(titleFontKey, 16f);
        float descFontSize = editTextPrefs.getFloat(descFontKey, 16f);
        float cornerRadius = editTextPrefs.getFloat(cornerRadiusKey, 8f);

        binding.editTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, titleFontSize);
        binding.editDescription.setTextSize(TypedValue.COMPLEX_UNIT_SP, descFontSize);
        updateCornerRadiusForAllEditTexts(cornerRadius);
        binding.dateTime.setText(dateTimeFormat.format(new Date()));

        if (isEditMode) {
            binding.editTitle.setText(getIntent().getStringExtra("EXTRA_ITEM_TITLE"));
            binding.editDescription.setText(getIntent().getStringExtra("EXTRA_ITEM_DESCRIPTION"));
            String existingDateTime = getIntent().getStringExtra("EXTRA_ITEM_DATETIME");
            if (!TextUtils.isEmpty(existingDateTime)) {
                binding.editDateTime.setText(existingDateTime);
                originalDateTime = existingDateTime;
            }
            originalTitle = getIntent().getStringExtra("EXTRA_ITEM_TITLE") != null ? getIntent().getStringExtra("EXTRA_ITEM_TITLE") : "";
            originalDescription = getIntent().getStringExtra("EXTRA_ITEM_DESCRIPTION") != null ? getIntent().getStringExtra("EXTRA_ITEM_DESCRIPTION") : "";
        } else {
            binding.editDateTime.setText(dateTimeFormat.format(new Date()));
        }
    }

    private void showMoreOptions() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        AddNoteBottomSheetBinding dialogBinding = AddNoteBottomSheetBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());

        String titleFontKey = String.format("title_font_size_%d", itemId);
        String descFontKey = String.format("desc_font_size_%d", itemId);
        String cornerRadiusKey = String.format("corner_radius_%d", itemId);

        float titleFontSize = editTextPrefs.getFloat(titleFontKey, 16f);
        float descFontSize = editTextPrefs.getFloat(descFontKey, 16f);
        float cornerRadius = editTextPrefs.getFloat(cornerRadiusKey, 8f);

        dialogBinding.titleFontSizeSlider.setValue(Math.max(12f, Math.min(30f, titleFontSize)));
        dialogBinding.descriptionFontSizeSlider.setValue(Math.max(12f, Math.min(30f, descFontSize)));
        dialogBinding.editTextCornerRadiusSlider.setValue(Math.max(12f, Math.min(100f, cornerRadius)));

        String currentText = binding.editDescription.getText().toString();
        String[] lines = currentText.split("\n");

        listFormatter.updateButtonTexts(dialogBinding.renumberList, dialogBinding.bulletList);

        setupToggle(dialogBinding.titleFontSize, dialogBinding.titleFontSizeSlider);
        setupToggle(dialogBinding.descriptionFontSize, dialogBinding.descriptionFontSizeSlider);
        setupToggle(dialogBinding.editTextCornerRadius, dialogBinding.editTextCornerRadiusSlider);

        dialogBinding.titleFontSizeSlider.addOnChangeListener((slider, value, fromUser) -> {
            editTextPrefs.edit().putFloat(titleFontKey, value).apply();
            binding.editTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, value);
        });

        dialogBinding.descriptionFontSizeSlider.addOnChangeListener((slider, value, fromUser) -> {
            editTextPrefs.edit().putFloat(descFontKey, value).apply();
            binding.editDescription.setTextSize(TypedValue.COMPLEX_UNIT_SP, value);
        });

        dialogBinding.editTextCornerRadiusSlider.addOnChangeListener((slider, value, fromUser) -> {
            editTextPrefs.edit().putFloat(cornerRadiusKey, value).apply();
            updateCornerRadiusForAllEditTexts(value);
        });

        dialogBinding.renumberList.setOnClickListener(v -> {
            listFormatter.toggleNumbering(() ->
                    listFormatter.updateButtonTexts(dialogBinding.renumberList, dialogBinding.bulletList)
            );
        });

        dialogBinding.bulletList.setOnClickListener(v -> {
            listFormatter.toggleBullets(() ->
                    listFormatter.updateButtonTexts(dialogBinding.renumberList, dialogBinding.bulletList)
            );
        });

        dialog.show();
    }

    private void setupListeners() {
        binding.editDateTime.setOnClickListener(v -> showDateTimePicker());
        binding.fabSave.setOnClickListener(v -> saveItems(false));
        binding.settingsMenu.setOnClickListener(v -> showMoreOptions());
        binding.dateTime.setOnClickListener(v -> binding.settingsMenu.performClick());

        setupTextWatcher(binding.editTitle, true);
        setupTextWatcher(binding.editDescription, false);

        binding.undoButton.setOnClickListener(v -> undo());
        binding.redoButton.setOnClickListener(v -> redo());

        binding.undoButton.setOnLongClickListener(v -> {
            showClearTextDialog();
            return true;
        });

        binding.redoButton.setOnLongClickListener(v -> {
            showClearTextDialog();
            return true;
        });

        if (isEditMode) {
            // GridManager.showKeyboard(binding.editDescription, 250);
        } else {
            GridManager.showKeyboard(binding.editDescription, 250);
        }
    }

    private void setupToggle(View view, View slider) {
        view.setOnClickListener(v -> {
            boolean isVisible = slider.getVisibility() == View.VISIBLE;
            slider.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            TextView tv = (TextView) view;
            tv.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0,
                    isVisible ? R.drawable.arrow_drop_down : R.drawable.arrow_drop_up, 0);
            tv.setBackgroundResource(isVisible ? R.drawable.radius_background : R.drawable.radius_background_selected);
            int onPrimary = com.google.android.material.color.MaterialColors.getColor(tv,
                    com.google.android.material.R.attr.colorOnPrimary);
            int onSurface = com.google.android.material.color.MaterialColors.getColor(tv,
                    com.google.android.material.R.attr.colorOnSurface);
            tv.setTextColor(isVisible ? onSurface : onPrimary);
        });
    }

    private void updateCornerRadiusForAllEditTexts(float radius) {
        // Find TextInputLayouts correctly by checking parents
        List<TextInputLayout> layouts = new java.util.ArrayList<>();
        
        View[] editTexts = {binding.editTitle, binding.editDescription, binding.editDateTime};
        for (View et : editTexts) {
            View parent = (View) et.getParent();
            while (parent != null && !(parent instanceof TextInputLayout)) {
                parent = (View) parent.getParent();
            }
            if (parent instanceof TextInputLayout) {
                layouts.add((TextInputLayout) parent);
            }
        }

        for (TextInputLayout layout : layouts) {
            layout.setBoxCornerRadii(radius, radius, radius, radius);
        }
    }

    private void showDateTimePicker() {
        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Date")
                .setSelection(getInitialDate())
                .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {
            MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                    .setTitleText("Select Time")
                    .setTimeFormat(TimeFormat.CLOCK_12H)
                    .setHour(getInitialHour())
                    .setMinute(getInitialMinute())
                    .build();

            timePicker.addOnPositiveButtonClickListener(v -> {
                Calendar calendar = Calendar.getInstance();
                calendar.setTimeInMillis(selection);
                calendar.set(Calendar.HOUR_OF_DAY, timePicker.getHour());
                calendar.set(Calendar.MINUTE, timePicker.getMinute());
                String formattedDateTime = dateTimeFormat.format(calendar.getTime());
                binding.editDateTime.setText(formattedDateTime);
            });

            timePicker.show(getSupportFragmentManager(), "TIME_PICKER");
        });

        datePicker.show(getSupportFragmentManager(), "DATE_PICKER");
    }

    private Calendar parseDateTime(String text) {
        if (!TextUtils.isEmpty(text)) {
            try {
                Date date = dateTimeFormat.parse(text);
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(date);
                return calendar;
            } catch (Exception e) {
            }
        }
        return Calendar.getInstance();
    }

    private long getInitialDate() {
        return parseDateTime(getItemTextData().dateTime).getTimeInMillis();
    }

    private int getInitialHour() {
        return parseDateTime(getItemTextData().dateTime).get(Calendar.HOUR_OF_DAY);
    }

    private int getInitialMinute() {
        return parseDateTime(getItemTextData().dateTime).get(Calendar.MINUTE);
    }

    private void setupTextWatcher(TextInputEditText field, boolean isTitleField) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                if (isTextWatcherEnabled && (count > 0 || after > 0)) {
                    if (undoStack.size() >= MAX_STACK_SIZE) {
                        undoStack.removeLast();
                    }
                    String currentTitle = binding.editTitle.getText().toString();
                    String currentDescription = binding.editDescription.getText().toString();
                    if (!undoStack.isEmpty() && undoStack.peek().title.equals(currentTitle)
                            && undoStack.peek().description.equals(currentDescription)) {
                        return;
                    }
                    undoStack.push(new TextChange(
                            isTitleField ? s.toString() : currentTitle,
                            isTitleField ? currentDescription : s.toString(),
                            start, count, after));
                    redoStack.clear();
                    updateButtonStates();
                }
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void showClearTextDialog() {
        TextInputEditText focusedField = binding.editTitle.hasFocus() ? binding.editTitle : binding.editDescription;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Clear Text")
                .setMessage("Are you sure you want to clear the text in "
                        + (binding.editTitle.hasFocus() ? "Title?" : "Description?"))
                .setPositiveButton("Clear", (dialog, which) -> {
                    isTextWatcherEnabled = false;
                    undoStack.push(new TextChange(
                            binding.editTitle.getText().toString(),
                            binding.editDescription.getText().toString(),
                            0, 0, 0));
                    focusedField.setText("");
                    redoStack.clear();
                    updateButtonStates();
                    isTextWatcherEnabled = true;
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void undo() {
        if (!undoStack.isEmpty()) {
            isTextWatcherEnabled = false;
            TextChange change = undoStack.pop();
            redoStack.push(new TextChange(
                    Objects.requireNonNull(binding.editTitle.getText()).toString(),
                    Objects.requireNonNull(binding.editDescription.getText()).toString(),
                    change.start, change.after, change.count));
            binding.editTitle.setText(change.title);
            binding.editDescription.setText(change.description);
            binding.editTitle.setSelection(change.title.length());
            binding.editDescription.setSelection(change.description.length());
            updateButtonStates();
            isTextWatcherEnabled = true;
        }
    }

    private void redo() {
        if (!redoStack.isEmpty()) {
            isTextWatcherEnabled = false;
            TextChange change = redoStack.pop();
            undoStack.push(new TextChange(
                    Objects.requireNonNull(binding.editTitle.getText()).toString(),
                    Objects.requireNonNull(binding.editDescription.getText()).toString(),
                    change.start, change.after, change.count));
            binding.editTitle.setText(change.title);
            binding.editDescription.setText(change.description);
            binding.editTitle.setSelection(change.title.length());
            binding.editDescription.setSelection(change.description.length());
            updateButtonStates();
            isTextWatcherEnabled = true;
        }
    }

    private void updateButtonStates() {
        binding.undoButton.setEnabled(!undoStack.isEmpty());
        binding.redoButton.setEnabled(!redoStack.isEmpty());
    }

    private ItemTextData getItemTextData() {
        ItemTextData data = new ItemTextData();
        data.title = getText(binding.editTitle);
        data.description = getText(binding.editDescription);
        data.dateTime = getText(binding.editDateTime);
        return data;
    }

    private void saveItems(boolean fromBackPressed) {
        ItemTextData data = getItemTextData();

        if (TextUtils.isEmpty(data.description)) {
            binding.editDescription.setError("Description Is Required");
            binding.editDescription.requestFocus();
            GridManager.showKeyboard(binding.editDescription, 250);
            return;
        }

        String finalTitle = data.title;
        if (TextUtils.isEmpty(finalTitle)) {
            finalTitle = data.description.trim();
            if (finalTitle.length() > 40) {
                int endIndex = finalTitle.lastIndexOf(' ', 40);
                if (endIndex == -1) endIndex = 40;
                finalTitle = finalTitle.substring(0, endIndex) + "...";
            }

            else if (finalTitle.length() > 30) {
                finalTitle += "...";
            }

            binding.editTitle.setText(finalTitle);
        }

        if (!isEditMode) {
            itemId = (int) System.currentTimeMillis();
        }

        boolean success;
        Intent resultIntent = new Intent();
        resultIntent.putExtra("EXTRA_ITEM_ID", itemId);
        resultIntent.putExtra("EXTRA_ITEM_TITLE", finalTitle);
        resultIntent.putExtra("EXTRA_ITEM_DESCRIPTION", data.description);
        resultIntent.putExtra("EXTRA_CATEGORY_ID", categoryId);

        if (isEditMode) {
            String creationDate = !TextUtils.isEmpty(originalDateTime) ? originalDateTime : data.dateTime;
            boolean changed = !finalTitle.equals(originalTitle) || !data.description.equals(originalDescription);
            String updatedDate = null;
            if (changed) {
                updatedDate = dateTimeFormat.format(new Date());
            }

            success = DataLoader.saveItem(this, categoryId, itemId, finalTitle, data.description, creationDate);
            if (success) {
                resultIntent.putExtra("EXTRA_ITEM_DATETIME", creationDate);
                if (updatedDate != null)
                    resultIntent.putExtra("EXTRA_ITEM_UPDATED_DATETIME", updatedDate);
            }
        } else {
            String creationDate = data.dateTime;
            success = DataLoader.saveItem(this, categoryId, itemId, finalTitle, data.description, creationDate);
            if (success) {
                resultIntent.putExtra("EXTRA_ITEM_DATETIME", creationDate);
            }
        }

        if (success) {
            Toast.makeText(this,
                    isEditMode ? "Item updated successfully"
                            : (fromBackPressed ? "Item saved via back press" : "Item saved successfully"),
                    Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK, resultIntent);
            if (!fromBackPressed) {
                finish();
            }
        } else {
            Toast.makeText(this, "Failed to save Item", Toast.LENGTH_SHORT).show();
        }
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void setupBackPressedCallback() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                ItemTextData data = getItemTextData();
                if (!TextUtils.isEmpty(data.description)) {
                    saveItems(true);
                    finish(); // ক্যাটাগরি এক্টিভিটিতে ফিরে যাওয়ার জন্য
                } else if (doubleBackToExit) {
                    finish(); // ক্যাটাগরি এক্টিভিটিতে ফিরে যাওয়ার জন্য
                } else {
                    doubleBackToExit = true;
                    Snackbar.make(binding.getRoot(), "Press again to exit", Snackbar.LENGTH_LONG)
                            .setAction("Exit", v -> finish())
                            .show();
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        doubleBackToExit = false;
                    }, 3000);
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    static class TextChange {
        String title;
        String description;
        int start;
        int count;
        int after;

        TextChange(String title, String description, int start, int count, int after) {
            this.title = title;
            this.description = description;
            this.start = start;
            this.count = count;
            this.after = after;
        }
    }

    static class ItemTextData {
        public String title;
        public String description;
        public String dateTime;
    }
}


/*private void saveItems(boolean fromBackPressed) {
        ItemTextData data = getItemTextData();

        if (TextUtils.isEmpty(data.title)) {
            binding.editTitle.setError("Title Is Required");
            binding.editTitle.requestFocus();
            GridManager.showKeyboard(binding.editTitle, 250);
            return;
        }

        if (TextUtils.isEmpty(data.description)) {
            binding.editDescription.setError("Description Is Required");
            binding.editDescription.requestFocus();
            GridManager.showKeyboard(binding.editDescription, 250);
            return;
        }

        if (!isEditMode) {
            itemId = (int) System.currentTimeMillis();
        }

        boolean success;
        Intent resultIntent = new Intent();
        resultIntent.putExtra("EXTRA_ITEM_ID", itemId);
        resultIntent.putExtra("EXTRA_ITEM_TITLE", data.title);
        resultIntent.putExtra("EXTRA_ITEM_DESCRIPTION", data.description);
        resultIntent.putExtra("EXTRA_CATEGORY_ID", categoryId);

        if (isEditMode) {
            String creationDate = !TextUtils.isEmpty(originalDateTime) ? originalDateTime : data.dateTime;
            boolean changed = !data.title.equals(originalTitle) || !data.description.equals(originalDescription);
            String updatedDate = null;
            if (changed) {
                updatedDate = dateTimeFormat.format(new Date());
            }

            success = DataLoader.saveItem(this, categoryId, itemId, data.title, data.description, creationDate);
            if (success) {
                resultIntent.putExtra("EXTRA_ITEM_DATETIME", creationDate);
                if (updatedDate != null)
                    resultIntent.putExtra("EXTRA_ITEM_UPDATED_DATETIME", updatedDate);
            }
        } else {
            String creationDate = data.dateTime;
            success = DataLoader.saveItem(this, categoryId, itemId, data.title, data.description, creationDate);
            if (success) {
                resultIntent.putExtra("EXTRA_ITEM_DATETIME", creationDate);
            }
        }

        if (success) {
            Toast.makeText(this,
                    isEditMode ? "Item updated successfully"
                            : (fromBackPressed ? "Item saved via back press" : "Item saved successfully"),
                    Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK, resultIntent);
            if (!fromBackPressed) {
                finish();
            }
        } else {
            Toast.makeText(this, "Failed to save Item", Toast.LENGTH_SHORT).show();
        }
    }*/

/*binding.editDescription.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.fabSave.setAlpha(0.5f);
            } else {
                binding.fabSave.setAlpha(1.0f);
            }
        });*/