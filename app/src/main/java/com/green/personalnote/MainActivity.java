package com.green.personalnote;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.green.personalnote.databinding.ActivityMainBinding;
import com.green.personalnote.databinding.BottomSheetFontSizeBinding;
import com.green.personalnote.databinding.DialogAddCategoryBinding;
import com.green.personalnote.databinding.DialogSelectCategoryBinding;
import com.green.personalnote.databinding.EmptyStateBinding;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private EmptyStateBinding emptyStateBinding;
    NotesManager notesManager;
    private boolean doubleBackToExit = false;
    private ActivityResultLauncher<String> restoreLauncher;
    public ActivityResultLauncher<Intent> editItemLauncher;
    public GoogleDriveBackupManager driveBackupManager;
    public ActivityResultLauncher<Intent> driveSignInLauncher;
    public ActivityResultLauncher<Intent> driveConsentLauncher;

    private Bundle savedInstanceState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.savedInstanceState = savedInstanceState;
        ThemeManager.applyTheme(this);
        BackupRestoreManager.applyDefaultsIfNeeded(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        emptyStateBinding = EmptyStateBinding.bind(binding.emptyState.getRoot());

        setupRestoreLauncher();
        setupEditItemLauncher();

        notesManager = new NotesManager(this, binding, getSharedPreferences("app_prefs", MODE_PRIVATE),
                new BiometricHelper(this));

        if (savedInstanceState != null) {
            int lastSelectedId = savedInstanceState.getInt("last_selected_category_id", -1);
            notesManager.setCategoryId(lastSelectedId);
        } else {
            SharedPreferences appPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            int lastCategoryId = appPrefs.getInt("last_selected_category_id", -1);
            notesManager.setCategoryId(lastCategoryId);
        }

        setupCategoryChips();
        switchToAllNotesTab();

        binding.fabAddNote.setOnClickListener(v -> {
            int currentCatId = notesManager.getSelectedCategoryId();
            if (currentCatId == -1) {
                showCategorySelectionDialog();
            } else {
                Intent intent = new Intent(this, AddItemActivity.class);
                intent.putExtra("EXTRA_CATEGORY_ID", currentCatId);
                intent.putExtra("EXTRA_CATEGORY_NAME", DataLoader.getCategoryName(this, currentCatId));
                editItemLauncher.launch(intent);
            }
        });
        binding.appTitle.setOnClickListener(v -> ThemeManager.showThemeSelectionDialog(MainActivity.this));
        binding.settingsMenu.setOnClickListener(v -> CategoryDialogManager.showMainSettingsDialog(this));
        setupBackPressedCallback();
        setupSearchBar();
        loadAppTitle();
        setupDriveBackup();
    }

    private void setupRestoreLauncher() {
        restoreLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> BackupRestoreManager.handleRestore(this, uri, () -> {
                    notesManager.loadNotes(binding.searchView.getQuery().toString());
                    setupCategoryChips();
                    updateCount();
                    if (driveBackupManager != null) driveBackupManager.uploadBackupSilent();
                }));
    }

    private void setupEditItemLauncher() {
        editItemLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        notesManager.loadNotes(binding.searchView.getQuery().toString());
                        updateCount();
                        if (driveBackupManager != null) driveBackupManager.uploadBackupSilent();
                    }
                });
    }

    public void setupCategoryChips() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        String chipPosition = prefs.getString("category_chip_position", "top");

        if ("top".equals(chipPosition)) {
            binding.topChipScrollView.setVisibility(View.VISIBLE);
            binding.bottomChipScrollView.setVisibility(View.GONE);

            RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) binding.fabAddNote.getLayoutParams();
            params.setMargins(0, 0, dpToPx(20), dpToPx(25));
            binding.fabAddNote.setLayoutParams(params);

            RelativeLayout.LayoutParams textParams = (RelativeLayout.LayoutParams) binding.bottomText.getLayoutParams();
            textParams.setMargins(0, 0, dpToPx(5), dpToPx(5));
            binding.bottomText.setLayoutParams(textParams);
        } else {
            binding.topChipScrollView.setVisibility(View.GONE);
            binding.bottomChipScrollView.setVisibility(View.VISIBLE);

            RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) binding.fabAddNote.getLayoutParams();
            params.setMargins(0, 0, dpToPx(20), dpToPx(60));
            binding.fabAddNote.setLayoutParams(params);

            RelativeLayout.LayoutParams textParams = (RelativeLayout.LayoutParams) binding.bottomText.getLayoutParams();
            textParams.setMargins(0, 0, dpToPx(5), dpToPx(20));
            binding.bottomText.setLayoutParams(textParams);
        }

        com.google.android.material.chip.ChipGroup chipGroup = "top".equals(chipPosition)
                ? binding.topChipGroup
                : binding.bottomChipGroup;

        chipGroup.removeAllViews();

        SharedPreferences fontPrefs = getSharedPreferences("font_prefs", MODE_PRIVATE);
        float fontSize = fontPrefs.getFloat("category_font_size", 14f);
        float cornerRadius = fontPrefs.getFloat("category_corner_radius", 16f);
        float strokeWidth = fontPrefs.getFloat("category_stroke_width", 1.0f);
        float categoryHeight = fontPrefs.getFloat("category_height", 32f);

        int mainColor = androidx.core.content.ContextCompat.getColor(this, R.color.main_color);
        int whiteColor = androidx.core.content.ContextCompat.getColor(this, android.R.color.white);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        int[] colors = new int[]{mainColor, whiteColor};
        int[] textColors = new int[]{whiteColor, mainColor};
        android.content.res.ColorStateList backgroundStates = new android.content.res.ColorStateList(states, colors);
        android.content.res.ColorStateList textStates = new android.content.res.ColorStateList(states, textColors);

        // Setup All Notes Chip using layout
        Chip allChip = (Chip) getLayoutInflater().inflate(R.layout.item_category_chip, chipGroup, false);
        int totalNotesCount = DataLoader.getTotalNoteCount(this);
        allChip.setText(getString(R.string.all_notes) + " - " + totalNotesCount);
        allChip.setCheckable(true);
        allChip.setChecked(notesManager.getSelectedCategoryId() == -1);

        allChip.setTextSize(fontSize);
        allChip.setChipBackgroundColor(backgroundStates);
        allChip.setTextColor(textStates);
        allChip.setChipStrokeColor(android.content.res.ColorStateList.valueOf(mainColor));
        allChip.setChipStrokeWidth(strokeWidth);
        allChip.setChipMinHeight(dpToPx((int) categoryHeight));

        com.google.android.material.shape.ShapeAppearanceModel allShapeModel = allChip.getShapeAppearanceModel()
                .toBuilder()
                .setAllCorners(com.google.android.material.shape.CornerFamily.ROUNDED, cornerRadius)
                .build();
        allChip.setShapeAppearanceModel(allShapeModel);

        allChip.setOnClickListener(v -> {
            notesManager.setCategoryId(-1);
            getSharedPreferences("app_prefs", MODE_PRIVATE).edit().putInt("last_selected_category_id", -1).apply();
            notesManager.loadNotes(binding.searchView.getQuery().toString());
            loadAppTitle();
            setupCategoryChips();
        });
        chipGroup.addView(allChip);

        final HorizontalScrollView activeScrollView = "top".equals(chipPosition)
                ? binding.topChipScrollView
                : binding.bottomChipScrollView;

        if (notesManager.getSelectedCategoryId() == -1) {
            activeScrollView.post(() -> {
                int scrollX = allChip.getLeft() - (activeScrollView.getWidth() / 2) + (allChip.getWidth() / 2);
                activeScrollView.smoothScrollTo(Math.max(0, scrollX), 0);
            });
        }

        List<Category> categories = GridManager.loadCategoryOrder(this, DataLoader.loadCategories(this));

        for (Category category : categories) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_category_chip, chipGroup, false);
            String categoryText = category.getName() + " - " + category.getNoteCount();
            chip.setText(categoryText);
            chip.setCheckable(true);
            boolean isChecked = notesManager.getSelectedCategoryId() == category.getId();
            chip.setChecked(isChecked);

            chip.setTextSize(fontSize);
            chip.setChipBackgroundColor(backgroundStates);
            chip.setTextColor(textStates);
            chip.setChipStrokeColor(android.content.res.ColorStateList.valueOf(mainColor));
            chip.setChipStrokeWidth(strokeWidth);
            chip.setChipMinHeight(dpToPx((int) categoryHeight));

            com.google.android.material.shape.ShapeAppearanceModel shapeAppearanceModel = chip.getShapeAppearanceModel()
                    .toBuilder()
                    .setAllCorners(com.google.android.material.shape.CornerFamily.ROUNDED, cornerRadius)
                    .build();
            chip.setShapeAppearanceModel(shapeAppearanceModel);

            if (category.isLocked()) {
                chip.setChipIconResource(R.drawable.ic_lock);
                chip.setChipIconTint(textStates);
            } else if (category.isPinned()) {
                chip.setChipIconResource(R.drawable.ic_pin);
                chip.setChipIconTint(textStates);
            }

            chip.setOnClickListener(v -> {
                if (category.isLocked()) {
                    handleLockedCategoryClick(category, chip);
                } else {
                    notesManager.setCategoryId(category.getId());
                    getSharedPreferences("app_prefs", MODE_PRIVATE).edit().putInt("last_selected_category_id", category.getId()).apply();
                    notesManager.loadNotes(binding.searchView.getQuery().toString());
                    loadAppTitle();
                    setupCategoryChips();
                }
            });

            chip.setOnLongClickListener(v -> {
                showCategoryOptionsDialog(category);
                return true;
            });

            chipGroup.addView(chip);

            if (category.getId() == notesManager.getSelectedCategoryId()) {
                activeScrollView.post(() -> {
                    int scrollX = chip.getLeft() - (activeScrollView.getWidth() / 2) + (chip.getWidth() / 2);
                    activeScrollView.smoothScrollTo(Math.max(0, scrollX), 0);
                });
            }
        }
    }

    private void handleLockedCategoryClick(Category category, Chip chip) {
        BiometricHelper biometricHelper = new BiometricHelper(this);
        if (!biometricHelper.canAuthenticate()) {
            biometricHelper.showBiometricNotAvailableDialog();
            chip.setChecked(false);
            return;
        }

        biometricHelper.showBiometricPrompt("Unlock Category", "Authenticate to view notes in this category",
                new BiometricHelper.BiometricCallback() {
                    @Override
                    public void onSuccess() {
                        notesManager.setCategoryId(category.getId());
                        getSharedPreferences("app_prefs", MODE_PRIVATE).edit().putInt("last_selected_category_id", category.getId()).apply();
                        notesManager.loadNotes(binding.searchView.getQuery().toString());
                        loadAppTitle();
                        setupCategoryChips();
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
                        setupCategoryChips();
                    }

                    @Override
                    public void onFailed() {
                        Toast.makeText(MainActivity.this, "Authentication failed", Toast.LENGTH_SHORT).show();
                        setupCategoryChips();
                    }
                });
    }

    private void showCategoryOptionsDialog(Category category) {
        String[] options = {"Pin/Unpin", "Lock/Unlock", "Delete", "Rename", "Manage Categories"};
        new MaterialAlertDialogBuilder(this)
                .setTitle(category.getName())
                .setCancelable(false)
                .setNegativeButton("Cancel", null)
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: // Pin/Unpin
                            DataLoader.updateCategoryStatus(this, category.getId(), !category.isPinned(),
                                    category.isLocked());
                            setupCategoryChips();
                            break;
                        case 1: // Lock/Unlock
                            handleLockUnlockCategory(category);
                            break;
                        case 2: // Delete
                            showDeleteCategoryConfirmation(category);
                            break;
                        case 3: // Rename
                            showRenameCategoryDialog(category);
                            break;
                        case 4: // Manage Categories
                            CategoryDialogManager.showMainSettingsDialog(this);
                            break;
                    }
                })
                .show();
    }

    private void handleLockUnlockCategory(Category category) {
        BiometricHelper biometricHelper = new BiometricHelper(this);
        if (!biometricHelper.canAuthenticate()) {
            biometricHelper.showBiometricNotAvailableDialog();
            return;
        }

        String title = category.isLocked() ? "Unlock Category" : "Lock Category";
        biometricHelper.showBiometricPrompt(title, "Authenticate to continue",
                new BiometricHelper.BiometricCallback() {
                    @Override
                    public void onSuccess() {
                        DataLoader.updateCategoryStatus(MainActivity.this, category.getId(), category.isPinned(),
                                !category.isLocked());
                        setupCategoryChips();
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailed() {
                        Toast.makeText(MainActivity.this, "Authentication failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showDeleteCategoryConfirmation(Category category) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Category")
                .setMessage("Are you sure you want to delete '" + category.getName() + "'? All notes in this category will be deleted.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (DataLoader.deleteCategory(this, category.getId())) {
                        if (notesManager.getSelectedCategoryId() == category.getId()) {
                            notesManager.setCategoryId(-1);
                        }
                        notesManager.loadNotes(binding.searchView.getQuery().toString());
                        setupCategoryChips();
                        updateCount();
                    }
                })
                .setNegativeButton("Cancel", null)
                .setCancelable(false)
                .show();
    }

    private void showRenameCategoryDialog(Category category) {
        DialogAddCategoryBinding dialogBinding = DialogAddCategoryBinding.inflate(getLayoutInflater());
        dialogBinding.editCategoryName.setText(category.getName());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Rename Category")
                .setCancelable(false)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(getString(R.string.cancel_button_text), null)
                .setPositiveButton(getString(R.string.save_button_text), (d, which) -> {
                    String newName = dialogBinding.editCategoryName.getText().toString().trim();
                    if (TextUtils.isEmpty(newName)) {
                        Toast.makeText(this, "Category name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (DataLoader.updateCategoryName(this, category.getId(), newName)) {
                        setupCategoryChips();
                    }
                })
                .show();

        GridManager.showKeyboard(dialogBinding.editCategoryName, 250);
    }

    private void switchToAllNotesTab() {
        if (!notesManager.isInitialized()) {
            notesManager.setupLongClickOptions();
        }
        notesManager.setupRecyclerView();
        binding.fabAddNote.setVisibility(View.VISIBLE);
        binding.searchView.setQueryHint("Search notes...");
        notesManager.loadNotes(binding.searchView.getQuery().toString());
        // Update search visibility based on saved state
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean searchEnabled = prefs.getBoolean("search_enabled", false);
        binding.searchLayout.setVisibility(searchEnabled ? View.VISIBLE : View.GONE);
        updateCount();
    }

    private void showCategorySelectionDialog() {
        List<Category> categories = GridManager.loadCategoryOrder(this, DataLoader.loadCategories(this));
        if (categories.isEmpty()) {
            Toast.makeText(this, "Please create a category first", Toast.LENGTH_SHORT).show();
            return;
        }

        DialogSelectCategoryBinding dialogBinding = DialogSelectCategoryBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(getString(R.string.cancel_button_text), null)
                .setNeutralButton("New Category", (d, which) -> showAddCategoryDialog())
                .setTitle("Select Category")
                .setCancelable(false)
                .create();

        dialogBinding.recyclerViewCategories.setLayoutManager(new LinearLayoutManager(this));
        CategorySelectionAdapter adapter = new CategorySelectionAdapter(categories, category -> {
            Intent intent = new Intent(this, AddItemActivity.class);
            intent.putExtra("EXTRA_CATEGORY_ID", category.getId());
            intent.putExtra("EXTRA_CATEGORY_NAME", category.getName());
            editItemLauncher.launch(intent);
            dialog.dismiss();
        });
        dialogBinding.recyclerViewCategories.setAdapter(adapter);

        dialog.show();
    }

    private void showAddCategoryDialog() {
        DialogAddCategoryBinding dialogBinding = DialogAddCategoryBinding.inflate(getLayoutInflater());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add New Category")
                .setView(dialogBinding.getRoot())
                .setNegativeButton(getString(R.string.cancel_button_text), null)
                .setPositiveButton(getString(R.string.save_button_text), (d, which) -> {
                    String categoryName = dialogBinding.editCategoryName.getText() != null
                            ? dialogBinding.editCategoryName.getText().toString().trim()
                            : "";
                    if (TextUtils.isEmpty(categoryName)) {
                        Toast.makeText(this, "Category name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int categoryId = (int) System.currentTimeMillis();
                    if (DataLoader.addCategory(this, categoryId, categoryName, "ic_category_default")) {
                        Toast.makeText(this, "Category added successfully", Toast.LENGTH_SHORT).show();
                        notesManager.loadNotes(binding.searchView.getQuery().toString());
                        setupCategoryChips();
                        updateCount();
                        if (driveBackupManager != null) driveBackupManager.uploadBackupSilent();
                    } else {
                        Toast.makeText(this, "Failed to add category", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();

        GridManager.showKeyboard(dialogBinding.editCategoryName, 250);
    }

    private void setupSearchBar() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean searchEnabled = prefs.getBoolean("search_enabled", false);
        binding.searchLayout.setVisibility(searchEnabled ? View.VISIBLE : View.GONE);

        binding.searchView.setIconifiedByDefault(false);
        binding.searchView.setQueryHint("Search notes...");

        // Ensure count is hidden initially if no search
        binding.countNotes.setVisibility(View.GONE);

        binding.searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                notesManager.filterNotes(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                notesManager.filterNotes(newText);
                binding.countNotes.setVisibility(TextUtils.isEmpty(newText) ? View.GONE : View.VISIBLE);
                return true;
            }
        });

        // Set clear button listener if needed, but SearchView usually handles it
        // If we want custom behavior when cleared:
        View closeButton = binding.searchView.findViewById(androidx.appcompat.R.id.search_close_btn);
        if (closeButton != null) {
            closeButton.setOnClickListener(v -> {
                binding.searchView.setQuery("", false);
                notesManager.filterNotes("");
                binding.countNotes.setVisibility(View.GONE);
            });
        }
    }

    private void setupDriveBackup() {
        BackupRestoreManager backupRestoreManager = new BackupRestoreManager(this);
        driveBackupManager = new GoogleDriveBackupManager(this, backupRestoreManager);

        driveSignInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        driveBackupManager.handleSignInResult(result.getData());
                    } else {
                        new DriveBackupDialogManager(this, driveBackupManager).showDialog();
                    }
                }
        );

        driveConsentLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        Toast.makeText(this, "Permission Granted. Please try again.", android.widget.Toast.LENGTH_SHORT).show();
                    }
                }
        );

        if (savedInstanceState == null) {
            if (driveBackupManager.isSignedIn()) {
                driveBackupManager.restoreBackupSilent();
            } else {
                new DriveBackupDialogManager(this, driveBackupManager).showDialog();
            }
        }
    }

    private void setupBackPressedCallback() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (notesManager.isSelectionMode()) {
                    notesManager.clearSelection();
                    return;
                }

                if (doubleBackToExit) {
                    finishAffinity();
                } else {
                    doubleBackToExit = true;
                    Snackbar.make(binding.getRoot(), "Press again to exit", Snackbar.LENGTH_LONG)
                            .setAction("Exit", v -> finishAffinity())
                            .show();
                    new Handler(Looper.getMainLooper()).postDelayed(() -> doubleBackToExit = false, 3000);
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    public ActivityResultLauncher<String> getRestoreLauncher() {
        return restoreLauncher;
    }

    public void updateAppTitle(String title) {
        int selectedCatId = notesManager.getSelectedCategoryId();
        if (selectedCatId != -1) {
            String catName = DataLoader.getCategoryName(this, selectedCatId);
            binding.appTitle.setText(catName != null ? catName : title);
        } else {
            binding.appTitle.setText(title);
        }
        binding.bottomText.setText(title + " - Developed By sfs");
    }

    private void loadAppTitle() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        String appTitle = prefs.getString("appTitle", "Personal NoteBook");
        updateAppTitle(appTitle);
    }

    public void updateCount() {
        int totalNotes = DataLoader.getTotalNoteCount(this);
        int totalCategories = DataLoader.getTotalCategoryCount(this);

        binding.countNote.setText("মোট নোটঃ " + totalNotes);
        binding.countCate.setText("ক্যাটাগরিঃ " + totalCategories);

        updateEmptyState(totalNotes);
    }

    private void updateEmptyState(int totalNotes) {
        boolean isEmpty = totalNotes == 0;
        binding.emptyState.getRoot().setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (isEmpty) {
            emptyStateBinding.emptyStateTitle.setText(R.string.no_notes_found);
            emptyStateBinding.emptyStateMessage.setText("Tap the + button to create your first note");
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (notesManager != null) {
            outState.putInt("last_selected_category_id", notesManager.getSelectedCategoryId());
        }
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }
}
