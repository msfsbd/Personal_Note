package com.green.personalnote;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ForegroundColorSpan;
import android.text.style.URLSpan;
import android.text.util.Linkify;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.green.personalnote.databinding.ActivityItemDetailBinding;
import com.green.personalnote.databinding.DialogSaveScrollBinding;
import com.green.personalnote.databinding.DialogSelectCategoryBinding;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemDetailActivity extends AppCompatActivity {
    private ActivityItemDetailBinding binding;
    private Item item;
    private ActivityResultLauncher<Intent> editItemLauncher;
    private ScaleGestureDetector scaleGestureDetector;
    private float textSize = 16f;
    private static final float MIN_TEXT_SIZE = 12f;
    private static final float MAX_TEXT_SIZE = 30f;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String KEY_TEXT_SIZE = "textSize_";
    private static final String KEY_SAVE_SCROLL = "saveScroll_";
    private static final String KEY_SCROLL_POSITION = "scrollPosition_";
    private static final String KEY_AUTO_SCROLL = "autoScroll_";
    private static final String KEY_AUTO_SCROLL_SPEED = "autoScrollSpeed_";
    private static final String KEY_DETECT_EMAIL = "detect_email_";
    private static final String KEY_DETECT_URL = "detect_url_";
    private static final String KEY_DETECT_PHONE = "detect_phone_";
    private static final String KEY_DETECT_COLOR_EMAIL = "detect_color_email_";
    private static final String KEY_DETECT_COLOR_URL = "detect_color_url_";
    private static final String KEY_DETECT_COLOR_PHONE = "detect_color_phone_";
    private static final String KEY_TEXT_COLOR = "text_color_";
    private static final String KEY_TEXT_ALIGN = "text_align_";
    private static final String KEY_UPDATE_DATETIME = "update_datetime_";
    private float autoScrollSpeed = 2f;
    private Handler autoScrollHandler;
    private Runnable autoScrollRunnable;
    private boolean fromAllNotes = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.applyTheme(this);
        binding = ActivityItemDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        allMethodsInitialise();
    }

    private void allMethodsInitialise() {
        autoScrollHandler = new Handler(Looper.getMainLooper());
        setupEditLauncher();
        initializeItem();
        loadTextSize();
        setupViews();
        setupClickListeners();
        setupPinchZoom();
        setupScrollListener();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAutoScroll();
    }

    private void loadTextSize() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        textSize = prefs.getFloat(KEY_TEXT_SIZE + item.getId(), 16f);
        autoScrollSpeed = prefs.getFloat(KEY_AUTO_SCROLL_SPEED + item.getId(), 2f);
    }

    private void saveTextSize() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putFloat(KEY_TEXT_SIZE + item.getId(), textSize).apply();
        prefs.edit().putFloat(KEY_AUTO_SCROLL_SPEED + item.getId(), autoScrollSpeed).apply();
    }

    private void setupEditLauncher() {
        editItemLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) {
                Intent data = result.getData();
                if (data != null) {
                    int updatedId = data.getIntExtra("EXTRA_ITEM_ID", item.getId());
                    String updatedTitle = data.getStringExtra("EXTRA_ITEM_TITLE");
                    String updatedDescription = data.getStringExtra("EXTRA_ITEM_DESCRIPTION");
                    String returnedCreationDate = data.getStringExtra("EXTRA_ITEM_DATETIME");
                    String returnedUpdatedDate = data.getStringExtra("EXTRA_ITEM_UPDATED_DATETIME");

                    String newCreation = returnedCreationDate != null ? returnedCreationDate : item.getDateTime();
                    item = new Item(updatedId, item.getCategoryId(),
                            updatedTitle != null ? updatedTitle : item.getTitle(),
                            updatedDescription != null ? updatedDescription : item.getDescription(),
                            newCreation,
                            item.isPinned(), item.isLocked(), System.currentTimeMillis());

                    binding.appTitle.setText(item.getTitle());
                    binding.textDescription.setText(item.getDescription());
                    binding.textDateTime.setText(item.getDateTime());

                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    if (returnedUpdatedDate != null && !returnedUpdatedDate.isEmpty()) {
                        prefs.edit().putString(KEY_UPDATE_DATETIME + item.getId(), returnedUpdatedDate).apply();
                        binding.updateDateTime.setText(returnedUpdatedDate);
                        binding.updateDateTime.setVisibility(View.VISIBLE);
                    }

                    setResult(RESULT_OK);
                }
            }
        });
    }

    private void initializeItem() {
        Intent intent = getIntent();
        int id = intent.getIntExtra("EXTRA_ITEM_ID", 0);
        int categoryId = intent.getIntExtra("EXTRA_CATEGORY_ID", 0);
        String title = intent.getStringExtra("EXTRA_ITEM_TITLE");
        String description = intent.getStringExtra("EXTRA_ITEM_DESCRIPTION");
        String dateTime = intent.getStringExtra("EXTRA_ITEM_DATETIME");
        boolean isPinned = intent.getBooleanExtra("EXTRA_ITEM_PINNED", false);
        boolean isLocked = intent.getBooleanExtra("EXTRA_ITEM_LOCKED", false);
        long lastModified = intent.getLongExtra("EXTRA_ITEM_LAST_MODIFIED", System.currentTimeMillis());
        fromAllNotes = intent.getBooleanExtra("FROM_ALL_NOTES", false);

        item = new Item(id, categoryId, title, description, dateTime, isPinned, isLocked, lastModified);
    }

    private void setupViews() {
        binding.appTitle.setText(item.getTitle());
        binding.textDescription.setText(item.getDescription());
        binding.textDateTime.setText(item.getDateTime());
        binding.textDescription.setVisibility(TextUtils.isEmpty(item.getDescription()) ? View.GONE : View.VISIBLE);
        binding.textDateTime.setVisibility(TextUtils.isEmpty(item.getDateTime()) ? View.GONE : View.VISIBLE);
        binding.textDescription.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
        binding.textDescription.setTextIsSelectable(true);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_SAVE_SCROLL + item.getId(), false)) {
            int scrollPosition = prefs.getInt(KEY_SCROLL_POSITION + item.getId(), 0);
            binding.descriptionScrollView.post(() -> binding.descriptionScrollView.scrollTo(0, scrollPosition));
        }

        if (prefs.getBoolean(KEY_AUTO_SCROLL + item.getId(), false)) {
            startAutoScroll();
        }
        applyTextSettings(prefs);
        applyLinkDetectionToDescription(prefs);

        String updateDt = prefs.getString(KEY_UPDATE_DATETIME + item.getId(), null);
        if (updateDt != null && !updateDt.isEmpty()) {
            binding.updateDateTime.setText(updateDt);
            binding.updateDateTime.setVisibility(View.VISIBLE);
        } else {
            binding.updateDateTime.setVisibility(View.GONE);
        }

        setupProgressBar();
        binding.descriptionScrollView.post(this::updateProgressBar);
    }

    private void setupClickListeners() {
        setupCopyShareButtons();
        setupEditButton();
        setupDeleteButton();
        setupMoveButton();
        binding.settingsMenu.setOnClickListener(v -> openViewSettings());
        binding.bottomTimeLayout.setOnClickListener(v -> openViewSettings());
        binding.textDescription.setTextIsSelectable(true);
    }

    private void setupPinchZoom() {
        scaleGestureDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float scaleFactor = detector.getScaleFactor();
                textSize *= scaleFactor;
                textSize = Math.max(MIN_TEXT_SIZE, Math.min(textSize, MAX_TEXT_SIZE));
                binding.textDescription.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
                saveTextSize();
                updateProgressBar();
                return true;
            }
        });

        binding.descriptionScrollView.setOnTouchListener((v, event) -> {
            scaleGestureDetector.onTouchEvent(event);
            v.onTouchEvent(event);
            return true;
        });
    }

    private void setupScrollListener() {
        binding.descriptionScrollView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (prefs.getBoolean(KEY_SAVE_SCROLL + item.getId(), false)) {
                prefs.edit().putInt(KEY_SCROLL_POSITION + item.getId(), scrollY).apply();
            }
            updateProgressBar();
        });
    }

    private void openViewSettings() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        DialogSaveScrollBinding dialogBinding = DialogSaveScrollBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        dialogBinding.saveScrollSwitch.setChecked(prefs.getBoolean(KEY_SAVE_SCROLL + item.getId(), false));
        dialogBinding.autoScrollSwitch.setChecked(prefs.getBoolean(KEY_AUTO_SCROLL + item.getId(), false));
        dialogBinding.autoScrollSpeedSlider.setValue(prefs.getFloat(KEY_AUTO_SCROLL_SPEED + item.getId(), 2f) / 2f);
        dialogBinding.autoScrollSpeedSlider.setVisibility(dialogBinding.autoScrollSwitch.isChecked() ? View.VISIBLE : View.GONE);

        int onPrimary = MaterialColors.getColor(dialogBinding.getRoot(),
                com.google.android.material.R.attr.colorOnPrimary);
        int onSurface = MaterialColors.getColor(dialogBinding.getRoot(),
                com.google.android.material.R.attr.colorOnSurface);

        Map<TextView, View> toggleMap = new HashMap<>();
        toggleMap.put(dialogBinding.zoomInformation, dialogBinding.informationLayout);
        toggleMap.put(dialogBinding.saveScrollLabel, dialogBinding.saveScrollSwitch);
        toggleMap.put(dialogBinding.autoScrollLabel, dialogBinding.autoScrollSwitch);
        toggleMap.put(dialogBinding.fontChange, dialogBinding.fontLayout);

        toggleMap.forEach((textView, targetView) -> {
            boolean isVisible = targetView.getVisibility() == View.VISIBLE;
            textView.setBackgroundResource(
                    isVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
            textView.setTextColor(isVisible ? onPrimary : onSurface);
            textView.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                    isVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);
        });
        dialogBinding.customFont.setTextColor(onSurface);

        Map<TextView, String> fontMap = new HashMap<>();
        fontMap.put(dialogBinding.bensenFont, "bensen");
        fontMap.put(dialogBinding.solaimanLipiFont, "solaimanlipi");

        String currentFont = prefs.getString("selected_font", "solaimanlipi");
        updateFontSelectionBackground(fontMap, currentFont, dialogBinding);

        View.OnClickListener toggleListener = v -> {
            TextView textView = (TextView) v;
            View targetView = toggleMap.get(textView);
            if (targetView != null) {
                boolean isVisible = targetView.getVisibility() == View.VISIBLE;
                targetView.setVisibility(isVisible ? View.GONE : View.VISIBLE);

                boolean newIsVisible = !isVisible;

                textView.setBackgroundResource(
                        newIsVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
                textView.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                        newIsVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);
                textView.setTextColor(newIsVisible ? onPrimary : onSurface);

                if (newIsVisible && targetView instanceof SwitchMaterial)
                    targetView.requestFocus();
                if (v == dialogBinding.autoScrollLabel) {
                    dialogBinding.autoScrollSpeedSlider.setVisibility(
                            newIsVisible && dialogBinding.autoScrollSwitch.isChecked() ? View.VISIBLE : View.GONE);
                }
            }
        };

        View.OnClickListener fontClickListener = v -> {
            String selectedFont = fontMap.get(v);
            if (selectedFont != null) {
                prefs.edit().putString("selected_font", selectedFont).apply();
                updateFontSelectionBackground(fontMap, selectedFont, dialogBinding);
                dialog.dismiss();
                recreate();
            }
        };

        dialogBinding.zoomInformation.setOnClickListener(toggleListener);
        dialogBinding.saveScrollLabel.setOnClickListener(toggleListener);
        dialogBinding.autoScrollLabel.setOnClickListener(toggleListener);
        dialogBinding.fontChange.setOnClickListener(toggleListener);
        dialogBinding.bensenFont.setOnClickListener(fontClickListener);
        dialogBinding.solaimanLipiFont.setOnClickListener(fontClickListener);

        dialogBinding.saveScrollSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(KEY_SAVE_SCROLL + item.getId(), isChecked).apply();
            if (!isChecked) {
                prefs.edit().remove(KEY_SCROLL_POSITION + item.getId()).apply();
            }
        });

        dialogBinding.autoScrollSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(KEY_AUTO_SCROLL + item.getId(), isChecked).apply();
            dialogBinding.autoScrollSpeedSlider.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked) {
                startAutoScroll();
            } else {
                stopAutoScroll();
            }
        });

        dialogBinding.autoScrollSpeedSlider.addOnChangeListener((slider, value, fromUser) -> {
            autoScrollSpeed = value * 2f;
            prefs.edit().putFloat(KEY_AUTO_SCROLL_SPEED + item.getId(), autoScrollSpeed).apply();
            if (prefs.getBoolean(KEY_AUTO_SCROLL + item.getId(), false)) {
                startAutoScroll();
            }
        });

        setupLinkDetectionViews(dialogBinding, prefs);
        setupTextSettingsViews(dialogBinding, prefs);

        dialog.show();
    }

    private void updateFontSelectionBackground(Map<TextView, String> fontMap, String selectedFont, DialogSaveScrollBinding binding) {
        int onPrimary = MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorOnPrimary);
        int onSurface = MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorOnSurface);

        fontMap.forEach((view, value) -> {
            boolean isSelected = value.equals(selectedFont);
            view.setBackgroundResource(
                    isSelected ? R.drawable.radius_background_selected : R.drawable.radius_background);
            view.setTextColor(isSelected ? onPrimary : onSurface);
        });
    }

    private void setupLinkDetectionViews(DialogSaveScrollBinding dialogBinding, SharedPreferences prefs) {
        Map<TextView, View> toggleMap = new HashMap<>();
        toggleMap.put(dialogBinding.zoomInformation, dialogBinding.informationLayout);
        toggleMap.put(dialogBinding.saveScrollLabel, dialogBinding.saveScrollSwitch);
        toggleMap.put(dialogBinding.autoScrollLabel, dialogBinding.autoScrollSwitch);
        toggleMap.put(dialogBinding.fontChange, dialogBinding.fontLayout);
        toggleMap.put(dialogBinding.enableLink, dialogBinding.linkLayout);

        int onPrimary = MaterialColors.getColor(dialogBinding.getRoot(),
                com.google.android.material.R.attr.colorOnPrimary);
        int onSurface = MaterialColors.getColor(dialogBinding.getRoot(),
                com.google.android.material.R.attr.colorOnSurface);

        boolean linkLayoutVisible = dialogBinding.linkLayout.getVisibility() == View.VISIBLE;
        dialogBinding.enableLink.setBackgroundResource(
                linkLayoutVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
        dialogBinding.enableLink.setTextColor(linkLayoutVisible ? onPrimary : onSurface);
        dialogBinding.enableLink.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                linkLayoutVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);

        dialogBinding.enableLink.setOnClickListener(v -> {
            boolean isVisible = dialogBinding.linkLayout.getVisibility() == View.VISIBLE;
            dialogBinding.linkLayout.setVisibility(isVisible ? View.GONE : View.VISIBLE);

            boolean newIsVisible = !isVisible;
            dialogBinding.enableLink.setBackgroundResource(
                    newIsVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
            dialogBinding.enableLink.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                    newIsVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);
            dialogBinding.enableLink.setTextColor(newIsVisible ? onPrimary : onSurface);
        });

        Map<TextView, String> linkPrefMap = new HashMap<>();
        linkPrefMap.put(dialogBinding.urlLink, KEY_DETECT_URL);
        linkPrefMap.put(dialogBinding.phoneLink, KEY_DETECT_PHONE);
        linkPrefMap.put(dialogBinding.emailLink, KEY_DETECT_EMAIL);

        updateLinkSelectionBackground(dialogBinding, prefs);

        View.OnClickListener linkToggle = v -> {
            TextView tv = (TextView) v;
            String key = linkPrefMap.get(tv);
            if (key != null) {
                boolean current = prefs.getBoolean(key + item.getId(), true);
                prefs.edit().putBoolean(key + item.getId(), !current).apply();
                updateLinkSelectionBackground(dialogBinding, prefs);
                applyLinkDetectionToDescription(prefs);
            }
        };

        View.OnLongClickListener colorPicker = v -> {
            int[] colors = getPaletteColors();
            String[] names = getPaletteNames();

            TextView clickedView = (TextView) v;
            String colorKey = linkPrefMap.get(clickedView).equals(KEY_DETECT_EMAIL) ? KEY_DETECT_COLOR_EMAIL :
                linkPrefMap.get(clickedView).equals(KEY_DETECT_URL) ? KEY_DETECT_COLOR_URL :
                KEY_DETECT_COLOR_PHONE;

            new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.select_detect_color)
                .setItems(names, (dialog, which) -> {
                int selected = colors[which];
                prefs.edit().putInt(colorKey + item.getId(), selected).apply();
                updateLinkSelectionBackground(dialogBinding, prefs);
                applyLinkDetectionToDescription(prefs);
                }).show();

            return true;
        };

        dialogBinding.urlLink.setOnClickListener(linkToggle);
        dialogBinding.phoneLink.setOnClickListener(linkToggle);
        dialogBinding.emailLink.setOnClickListener(linkToggle);

        dialogBinding.urlLink.setOnLongClickListener(colorPicker);
        dialogBinding.phoneLink.setOnLongClickListener(colorPicker);
        dialogBinding.emailLink.setOnLongClickListener(colorPicker);

        applyLinkDetectionToDescription(prefs);
    }

    private void updateLinkSelectionBackground(DialogSaveScrollBinding binding, SharedPreferences prefs) {
        int onPrimary = MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorOnPrimary);
        int onSurface = MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorOnSurface);

        boolean urlOn = prefs.getBoolean(KEY_DETECT_URL + item.getId(), true);
        boolean phoneOn = prefs.getBoolean(KEY_DETECT_PHONE + item.getId(), true);
        boolean emailOn = prefs.getBoolean(KEY_DETECT_EMAIL + item.getId(), true);

        binding.urlLink.setBackgroundResource(urlOn ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.urlLink.setTextColor(urlOn ? onPrimary : onSurface);

        binding.phoneLink.setBackgroundResource(phoneOn ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.phoneLink.setTextColor(phoneOn ? onPrimary : onSurface);

        binding.emailLink.setBackgroundResource(emailOn ? R.drawable.radius_background_selected : R.drawable.radius_background);
        binding.emailLink.setTextColor(emailOn ? onPrimary : onSurface);
    }

    private void setupTextSettingsViews(DialogSaveScrollBinding dialogBinding, SharedPreferences prefs) {
        int onPrimary = MaterialColors.getColor(dialogBinding.getRoot(),
            com.google.android.material.R.attr.colorOnPrimary);
        int onSurface = MaterialColors.getColor(dialogBinding.getRoot(),
            com.google.android.material.R.attr.colorOnSurface);

        boolean colorLayoutVisible = dialogBinding.textColorLayout.getVisibility() == View.VISIBLE;
        dialogBinding.textColorLabel.setBackgroundResource(
            colorLayoutVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
        dialogBinding.textColorLabel.setTextColor(colorLayoutVisible ? onPrimary : onSurface);
        dialogBinding.textColorLabel.setCompoundDrawablesWithIntrinsicBounds(0, 0,
            colorLayoutVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);

        dialogBinding.textColorLabel.setOnClickListener(v -> {
            boolean isVisible = dialogBinding.textColorLayout.getVisibility() == View.VISIBLE;
            dialogBinding.textColorLayout.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            boolean newIsVisible = !isVisible;
            dialogBinding.textColorLabel.setBackgroundResource(
                newIsVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
            dialogBinding.textColorLabel.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                newIsVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);
            dialogBinding.textColorLabel.setTextColor(newIsVisible ? onPrimary : onSurface);
        });

        boolean alignLayoutVisible = dialogBinding.textAlignmentLayout.getVisibility() == View.VISIBLE;
        dialogBinding.textAlignmentLabel.setBackgroundResource(
            alignLayoutVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
        dialogBinding.textAlignmentLabel.setTextColor(alignLayoutVisible ? onPrimary : onSurface);
        dialogBinding.textAlignmentLabel.setCompoundDrawablesWithIntrinsicBounds(0, 0,
            alignLayoutVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);

        dialogBinding.textAlignmentLabel.setOnClickListener(v -> {
            boolean isVisible = dialogBinding.textAlignmentLayout.getVisibility() == View.VISIBLE;
            dialogBinding.textAlignmentLayout.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            boolean newIsVisible = !isVisible;
            dialogBinding.textAlignmentLabel.setBackgroundResource(
                newIsVisible ? R.drawable.radius_background_selected : R.drawable.radius_background);
            dialogBinding.textAlignmentLabel.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                newIsVisible ? R.drawable.arrow_drop_up : R.drawable.arrow_drop_down, 0);
            dialogBinding.textAlignmentLabel.setTextColor(newIsVisible ? onPrimary : onSurface);
        });

        dialogBinding.textMoveNote.setOnClickListener(v -> setupMoveButton());

        dialogBinding.changeTextColor.setOnClickListener(v -> {
            int[] colors = getPaletteColors();
            String[] names = getPaletteNames();
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.change_text_color)
                    .setItems(names, (dialog, which) -> {
                        int selected = colors[which];
                        prefs.edit().putInt(KEY_TEXT_COLOR + item.getId(), selected).apply();
                        dialogBinding.textColorPreview.setTextColor(selected);
                        int idx = getPaletteIndexForColor(selected);
                        if (idx >= 0) dialogBinding.textColorPreview.setText(names[idx]);
                        else dialogBinding.textColorPreview.setText(R.string.custom_color);
                        applyTextSettings(prefs);
                    }).show();
        });

        View.OnClickListener alignClick = v -> {
            int align = View.TEXT_ALIGNMENT_VIEW_START;
            int id = v.getId();
            if (id == R.id.alignCenter) align = View.TEXT_ALIGNMENT_CENTER;
            else if (id == R.id.alignRight) align = View.TEXT_ALIGNMENT_VIEW_END;
            prefs.edit().putInt(KEY_TEXT_ALIGN + item.getId(), align).apply();

            if (align == View.TEXT_ALIGNMENT_CENTER) {
                binding.textDescription.setGravity(Gravity.CENTER_HORIZONTAL);
            } else if (align == View.TEXT_ALIGNMENT_VIEW_END) {
                binding.textDescription.setGravity(Gravity.END);
            } else {
                binding.textDescription.setGravity(Gravity.START);
            }
            binding.textDescription.setTextAlignment(align);

            try {
                CharSequence current = binding.textDescription.getText();
                android.text.SpannableStringBuilder ssb = new android.text.SpannableStringBuilder(current);
                android.text.Layout.Alignment a = android.text.Layout.Alignment.ALIGN_NORMAL;
                if (align == View.TEXT_ALIGNMENT_CENTER) a = android.text.Layout.Alignment.ALIGN_CENTER;
                else if (align == View.TEXT_ALIGNMENT_VIEW_END) a = android.text.Layout.Alignment.ALIGN_OPPOSITE;
                android.text.style.AlignmentSpan.Standard as = new android.text.style.AlignmentSpan.Standard(a);
                ssb.setSpan(as, 0, ssb.length(), android.text.Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
                binding.textDescription.setText(ssb);
            } catch (Exception ignored) {
            }
            int selColor = MaterialColors.getColor(dialogBinding.getRoot(), com.google.android.material.R.attr.colorOnPrimary);
            int unselColor = MaterialColors.getColor(dialogBinding.getRoot(), com.google.android.material.R.attr.colorOnSurface);
            dialogBinding.alignLeft.setBackgroundResource(align == View.TEXT_ALIGNMENT_VIEW_START ? R.drawable.radius_background_selected : R.drawable.radius_background);
            dialogBinding.alignLeft.setTextColor(align == View.TEXT_ALIGNMENT_VIEW_START ? selColor : unselColor);
            dialogBinding.alignCenter.setBackgroundResource(align == View.TEXT_ALIGNMENT_CENTER ? R.drawable.radius_background_selected : R.drawable.radius_background);
            dialogBinding.alignCenter.setTextColor(align == View.TEXT_ALIGNMENT_CENTER ? selColor : unselColor);
            dialogBinding.alignRight.setBackgroundResource(align == View.TEXT_ALIGNMENT_VIEW_END ? R.drawable.radius_background_selected : R.drawable.radius_background);
            dialogBinding.alignRight.setTextColor(align == View.TEXT_ALIGNMENT_VIEW_END ? selColor : unselColor);
        };

        dialogBinding.alignLeft.setOnClickListener(alignClick);
        dialogBinding.alignCenter.setOnClickListener(alignClick);
        dialogBinding.alignRight.setOnClickListener(alignClick);

        dialogBinding.resetSettings.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_settings)
                .setMessage(R.string.reset_settings)
                .setPositiveButton(R.string.ok_button_text, (d, w) -> {
                prefs.edit().remove(KEY_TEXT_COLOR + item.getId()).apply();
                prefs.edit().remove(KEY_TEXT_ALIGN + item.getId()).apply();
                prefs.edit().remove(KEY_DETECT_EMAIL + item.getId()).apply();
                prefs.edit().remove(KEY_DETECT_URL + item.getId()).apply();
                prefs.edit().remove(KEY_DETECT_PHONE + item.getId()).apply();
                prefs.edit().remove(KEY_DETECT_COLOR_EMAIL + item.getId()).apply();
                prefs.edit().remove(KEY_DETECT_COLOR_URL + item.getId()).apply();
                prefs.edit().remove(KEY_DETECT_COLOR_PHONE + item.getId()).apply();
                prefs.edit().remove(KEY_SAVE_SCROLL + item.getId()).apply();
                prefs.edit().remove(KEY_SCROLL_POSITION + item.getId()).apply();
                prefs.edit().remove(KEY_AUTO_SCROLL + item.getId()).apply();
                prefs.edit().remove(KEY_AUTO_SCROLL_SPEED + item.getId()).apply();
                prefs.edit().remove(KEY_TEXT_SIZE + item.getId()).apply();
                applyTextSettings(prefs);
                updateLinkSelectionBackground(dialogBinding, prefs);
                applyLinkDetectionToDescription(prefs);
                            int previewColor = prefs.getInt(KEY_TEXT_COLOR + item.getId(), Color.BLACK);
                            dialogBinding.textColorPreview.setTextColor(previewColor);
                            int idxDefault = getPaletteIndexForColor(previewColor);
                            if (idxDefault >= 0) dialogBinding.textColorPreview.setText(getPaletteNames()[idxDefault]);
                            else dialogBinding.textColorPreview.setText(R.string.default_text_color);
                        int savedAlign2 = prefs.getInt(KEY_TEXT_ALIGN + item.getId(), View.TEXT_ALIGNMENT_VIEW_START);
                        int selColor2 = MaterialColors.getColor(dialogBinding.getRoot(), com.google.android.material.R.attr.colorOnPrimary);
                        int unselColor2 = MaterialColors.getColor(dialogBinding.getRoot(), com.google.android.material.R.attr.colorOnSurface);
                        dialogBinding.alignLeft.setBackgroundResource(savedAlign2 == View.TEXT_ALIGNMENT_VIEW_START ? R.drawable.radius_background_selected : R.drawable.radius_background);
                        dialogBinding.alignLeft.setTextColor(savedAlign2 == View.TEXT_ALIGNMENT_VIEW_START ? selColor2 : unselColor2);
                        dialogBinding.alignCenter.setBackgroundResource(savedAlign2 == View.TEXT_ALIGNMENT_CENTER ? R.drawable.radius_background_selected : R.drawable.radius_background);
                        dialogBinding.alignCenter.setTextColor(savedAlign2 == View.TEXT_ALIGNMENT_CENTER ? selColor2 : unselColor2);
                        dialogBinding.alignRight.setBackgroundResource(savedAlign2 == View.TEXT_ALIGNMENT_VIEW_END ? R.drawable.radius_background_selected : R.drawable.radius_background);
                        dialogBinding.alignRight.setTextColor(savedAlign2 == View.TEXT_ALIGNMENT_VIEW_END ? selColor2 : unselColor2);
                })
                .setNegativeButton(R.string.cancel_button_text, null)
                .show();
        });

        int savedColor = prefs.getInt(KEY_TEXT_COLOR + item.getId(), Color.BLACK);
        dialogBinding.textColorPreview.setTextColor(savedColor);
        int idx = getPaletteIndexForColor(savedColor);
        if (idx >= 0) dialogBinding.textColorPreview.setText(getPaletteNames()[idx]);
        else dialogBinding.textColorPreview.setText(R.string.default_text_color);

        int savedAlign = prefs.getInt(KEY_TEXT_ALIGN + item.getId(), View.TEXT_ALIGNMENT_VIEW_START);
        dialogBinding.alignLeft.setBackgroundResource(savedAlign == View.TEXT_ALIGNMENT_VIEW_START ? R.drawable.radius_background_selected : R.drawable.radius_background);
        dialogBinding.alignLeft.setTextColor(savedAlign == View.TEXT_ALIGNMENT_VIEW_START ? onPrimary : onSurface);
        dialogBinding.alignCenter.setBackgroundResource(savedAlign == View.TEXT_ALIGNMENT_CENTER ? R.drawable.radius_background_selected : R.drawable.radius_background);
        dialogBinding.alignCenter.setTextColor(savedAlign == View.TEXT_ALIGNMENT_CENTER ? onPrimary : onSurface);
        dialogBinding.alignRight.setBackgroundResource(savedAlign == View.TEXT_ALIGNMENT_VIEW_END ? R.drawable.radius_background_selected : R.drawable.radius_background);
        dialogBinding.alignRight.setTextColor(savedAlign == View.TEXT_ALIGNMENT_VIEW_END ? onPrimary : onSurface);
    }

    private void applyTextSettings(SharedPreferences prefs) {
        int textColor = prefs.getInt(KEY_TEXT_COLOR + item.getId(), Color.BLACK);
        int align = prefs.getInt(KEY_TEXT_ALIGN + item.getId(), View.TEXT_ALIGNMENT_VIEW_START);
        binding.textDescription.setTextColor(textColor);

        if (align == View.TEXT_ALIGNMENT_CENTER) {
            binding.textDescription.setGravity(Gravity.CENTER_HORIZONTAL);
        } else if (align == View.TEXT_ALIGNMENT_VIEW_END) {
            binding.textDescription.setGravity(Gravity.END);
        } else {
            binding.textDescription.setGravity(Gravity.START);
        }
        binding.textDescription.setTextAlignment(align);
        }

    private void applyLinkDetectionToDescription(SharedPreferences prefs) {
        String desc = item.getDescription();
        if (desc == null) desc = "";

        SpannableString spannable = new SpannableString(desc);

        int emailMask = 0;
        int urlMask = 0;
        int phoneMask = 0;

        if (prefs.getBoolean(KEY_DETECT_EMAIL + item.getId(), true)) {
            emailMask = Linkify.EMAIL_ADDRESSES;
        }
        if (prefs.getBoolean(KEY_DETECT_URL + item.getId(), true)) {
            urlMask = Linkify.WEB_URLS;
        }
        if (prefs.getBoolean(KEY_DETECT_PHONE + item.getId(), true)) {
            phoneMask = Linkify.PHONE_NUMBERS;
        }

        int totalMask = emailMask | urlMask | phoneMask;

        if (totalMask != 0) {
            Linkify.addLinks(spannable, totalMask);
            applyLinkColors(spannable, prefs);
            binding.textDescription.setMovementMethod(LinkMovementMethod.getInstance());
        } else {
            binding.textDescription.setMovementMethod(null);
        }

        binding.textDescription.setText(spannable);
    }

    private void applyLinkColors(SpannableString spannable, SharedPreferences prefs) {
        URLSpan[] spans = spannable.getSpans(0, spannable.length(), URLSpan.class);

        int emailColor = prefs.getInt(KEY_DETECT_COLOR_EMAIL + item.getId(), MaterialColors.getColor(binding.getRoot(),
                androidx.appcompat.R.attr.colorPrimary));
        int urlColor = prefs.getInt(KEY_DETECT_COLOR_URL + item.getId(), MaterialColors.getColor(binding.getRoot(),
                androidx.appcompat.R.attr.colorPrimary));
        int phoneColor = prefs.getInt(KEY_DETECT_COLOR_PHONE + item.getId(), MaterialColors.getColor(binding.getRoot(),
                androidx.appcompat.R.attr.colorPrimary));

        for (URLSpan span : spans) {
            int spanStart = spannable.getSpanStart(span);
            int spanEnd = spannable.getSpanEnd(span);
            String url = span.getURL();

            int color = urlColor;
            if (url.startsWith("mailto:")) {
                color = emailColor;
            } else if (url.startsWith("tel:")) {
                color = phoneColor;
            }

            spannable.removeSpan(span);
            android.text.style.URLSpan newSpan = new android.text.style.URLSpan(url);
            spannable.setSpan(newSpan, spanStart, spanEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannable.setSpan(new ForegroundColorSpan(color), spanStart, spanEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private int[] getPaletteColors() {
        return new int[]{
                Color.parseColor("#000000"),
                Color.parseColor("#1E88E5"),
                Color.parseColor("#43A047"),
                Color.parseColor("#F4511E"),
                Color.parseColor("#6A1B9A"),
                Color.parseColor("#0D47A1"),
                Color.parseColor("#E53935"),
                Color.parseColor("#FFB300"),
                Color.parseColor("#00ACC1"),
                Color.parseColor("#5E35B1"),
                Color.parseColor("#C0CA33"),
                Color.parseColor("#36A366")
        };
    }

    private String[] getPaletteNames() {
        return new String[]{
                getString(R.string.color_black),
                getString(R.string.color_blue),
                getString(R.string.color_green),
                getString(R.string.color_orange),
                getString(R.string.color_purple),
                getString(R.string.color_deep_blue),
                getString(R.string.color_red),
                getString(R.string.color_amber),
                getString(R.string.color_cyan),
                getString(R.string.color_deep_purple),
                getString(R.string.color_lime),
                getString(R.string.used_green),
        };
    }

    private int getPaletteIndexForColor(int color) {
        int[] colors = getPaletteColors();
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] == color) return i;
        }
        return -1;
    }

    private void startAutoScroll() {
        stopAutoScroll();
        autoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                binding.descriptionScrollView.smoothScrollBy(0, (int) (autoScrollSpeed / 2));
                autoScrollHandler.postDelayed(this, 80);
            }
        };
        autoScrollHandler.post(autoScrollRunnable);
    }

    private void stopAutoScroll() {
        if (autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
            autoScrollRunnable = null;
        }
    }

    @SuppressWarnings("deprecation")
    private void setupProgressBar() {
        if (binding.progressBar.getTag() == null) {
            LayerDrawable layerDrawable = (LayerDrawable) binding.progressBar.getProgressDrawable();

            Drawable backgroundDrawable = layerDrawable.findDrawableByLayerId(android.R.id.background);
            if (backgroundDrawable != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    backgroundDrawable.setColorFilter(
                            new BlendModeColorFilter(Color.TRANSPARENT, BlendMode.SRC_IN));
                } else {
                    backgroundDrawable.setColorFilter(Color.TRANSPARENT, PorterDuff.Mode.SRC_IN);
                }
            }

            binding.progressBar.setTag(Boolean.TRUE);
        }
    }

    private void updateProgressBar() {
        View contentView = binding.descriptionScrollView.getChildAt(0);
        if (contentView == null)
            return;

        int totalHeight = contentView.getHeight();
        int scrollY = binding.descriptionScrollView.getScrollY();
        int viewHeight = binding.descriptionScrollView.getHeight();

        int progress;
        if (totalHeight <= viewHeight) {
            progress = 100;
        } else {
            float maxScroll = totalHeight - viewHeight;
            progress = (int) ((float) scrollY / maxScroll * 100);
            progress = Math.max(0, Math.min(progress, 100));
        }

        binding.progressBar.setProgress(progress);
    }

    private void setupCopyShareButtons() {
        String contentToShare = item.getTitle() + "\n" + item.getDescription();

        binding.copyNote.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText(getString(R.string.clipboard_label_note), contentToShare);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, R.string.note_copied_clipboard, Toast.LENGTH_SHORT).show();
            }
        });

        binding.shareNote.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, contentToShare);
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_note_title)));
        });
    }

    private void setupEditButton() {
        binding.editNote.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddItemActivity.class);
            intent.putExtra("EXTRA_CATEGORY_ID", item.getCategoryId());
            intent.putExtra("EXTRA_CATEGORY_NAME", DataLoader.getCategoryName(this, item.getCategoryId()));
            intent.putExtra("EXTRA_ITEM_ID", item.getId());
            intent.putExtra("EXTRA_ITEM_TITLE", item.getTitle());
            intent.putExtra("EXTRA_ITEM_DESCRIPTION", item.getDescription());
            intent.putExtra("EXTRA_ITEM_DATETIME", item.getDateTime());
            editItemLauncher.launch(intent);
        });
    }

    private void setupMoveButton() {
        binding.moveNote.setOnClickListener(v -> {
            List<Category> categories = GridManager.loadCategoryOrder(this, DataLoader.loadCategories(this));
            if (categories.isEmpty()) {
                Toast.makeText(this, "Please create a category first", Toast.LENGTH_SHORT).show();
                return;
            }

            DialogSelectCategoryBinding dialogBinding = DialogSelectCategoryBinding.inflate(getLayoutInflater());
            AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                    .setView(dialogBinding.getRoot())
                    .setNegativeButton(getString(R.string.cancel_button_text), null)
                    .setTitle("Move to Category")
                    .create();

            dialogBinding.recyclerViewCategories.setLayoutManager(new LinearLayoutManager(this));
            CategorySelectionAdapter adapter = new CategorySelectionAdapter(categories, category -> {
                if (category.getId() != item.getCategoryId()) {
                    boolean ok = DataLoader.moveItem(this, item.getId(), item.getCategoryId(), category.getId());
                    if (ok) {
                        Toast.makeText(this, "Moved to " + category.getName(), Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        Toast.makeText(this, R.string.item_deleted_failed, Toast.LENGTH_SHORT).show();
                    }
                }
                dialog.dismiss();
            });
            dialogBinding.recyclerViewCategories.setAdapter(adapter);
            dialog.show();
        });
    }

    private void setupDeleteButton() {
        binding.deleteNote.setOnClickListener(v -> {
            showDeleteConfirmationDialog();
        });
    }

    private void showDeleteConfirmationDialog() {
        String itemName = item.getTitle();

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_item_title)
                .setMessage(String.format(getString(R.string.delete_item_message2), itemName))
                .setPositiveButton(R.string.delete_button_text, (dialog, which) -> {
                    authenticateBeforeDelete();
                })
                .setNegativeButton(R.string.cancel_button_text, null)
                .show();
    }

    private void authenticateBeforeDelete() {
        BiometricHelper biometricHelper = new BiometricHelper(this);

        if (biometricHelper.canAuthenticate()) {
            biometricHelper.showBiometricPrompt(
                    "Delete Note",
                    "Authenticate to delete this note",
                    new BiometricHelper.BiometricCallback() {
                        @Override
                        public void onSuccess() {
                            performDeleteWithUndo();
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(ItemDetailActivity.this, error, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailed() {
                            Toast.makeText(ItemDetailActivity.this, "Authentication failed", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            performDeleteWithUndo();
        }
    }

    private void performDeleteWithUndo() {
        int categoryId = item.getCategoryId();
        int itemId = item.getId();

        Item deletedItem = new Item(
                item.getId(),
                item.getCategoryId(),
                item.getTitle(),
                item.getDescription(),
                item.getDateTime(),
                item.isPinned(),
                item.isLocked(),
                item.getLastModified()
        );

        if (DataLoader.deleteItem(this, categoryId, itemId)) {
            Snackbar snackbar = Snackbar.make(binding.getRoot(),
                    R.string.item_deleted_success, Snackbar.LENGTH_LONG);
            snackbar.setAction(R.string.undo, v -> {
                DataLoader.saveItem(this, deletedItem.getCategoryId(), deletedItem.getId(),
                        deletedItem.getTitle(), deletedItem.getDescription(), deletedItem.getDateTime());
                setResult(RESULT_OK);
                finish();
            });

            snackbar.addCallback(new Snackbar.Callback() {
                @Override
                public void onDismissed(Snackbar snackbar, int event) {
                    if (event != DISMISS_EVENT_ACTION) {
                        setResult(RESULT_OK);
                        finish();
                    }
                }
            });

            snackbar.show();
        } else {
            Toast.makeText(this, R.string.item_deleted_failed, Toast.LENGTH_SHORT).show();
        }
    }
}

    /*private void setupDeleteButton() {
        binding.deleteNote.setOnClickListener(v -> {
            BiometricHelper biometricHelper = new BiometricHelper(this);

            if (biometricHelper.canAuthenticate()) {
                biometricHelper.showBiometricPrompt(
                        "Delete Note",
                        "Authenticate to delete this note",
                        new BiometricHelper.BiometricCallback() {
                            @Override
                            public void onSuccess() {
                                showDeleteConfirmationDialog();
                            }

                            @Override
                            public void onError(String error) {}

                            @Override
                            public void onFailed() {}
                        });
            } else {
                biometricHelper.showBiometricNotAvailableDialog();
            }
        });
    }

    private void showDeleteConfirmationDialog() {
        String itemName = item.getTitle();

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_item_title)
                .setMessage(String.format(getString(R.string.delete_item_message2), itemName))
                .setPositiveButton(R.string.delete_button_text, (dialog, which) -> performDeleteWithUndo())
                .setNegativeButton(R.string.cancel_button_text, null)
                .show();
    }

    private void performDeleteWithUndo() {
        int categoryId = item.getCategoryId();
        int itemId = item.getId();

        Item deletedItem = new Item(
                item.getId(),
                item.getCategoryId(),
                item.getTitle(),
                item.getDescription(),
                item.getDateTime(),
                item.isPinned(),
                item.isLocked()
        );

        if (DataLoader.deleteItem(this, categoryId, itemId)) {
            Snackbar snackbar = Snackbar.make(binding.getRoot(),
                    R.string.item_deleted_success, Snackbar.LENGTH_LONG);
            snackbar.setAction(R.string.undo, v -> {
                DataLoader.saveItem(this, deletedItem.getCategoryId(), deletedItem.getId(),
                        deletedItem.getTitle(), deletedItem.getDescription(), deletedItem.getDateTime());
                setResult(RESULT_OK);
                finish();
            });

            snackbar.addCallback(new Snackbar.Callback() {
                @Override
                public void onDismissed(Snackbar snackbar, int event) {
                    if (event != DISMISS_EVENT_ACTION) {
                        setResult(RESULT_OK);
                        finish();
                    }
                }
            });

            snackbar.show();
        } else {
            Toast.makeText(this, R.string.item_deleted_failed, Toast.LENGTH_SHORT).show();
        }
    }*/
