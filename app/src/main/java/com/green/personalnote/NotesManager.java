package com.green.personalnote;

import android.content.Intent;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.green.personalnote.databinding.ActivityMainBinding;
import com.green.personalnote.databinding.LongClickOptionBinding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NotesManager {
    private final MainActivity activity;
    private final ActivityMainBinding binding;
    private final LongClickOptionBinding longClickBinding;
    private final SharedPreferences prefs;
    private final BiometricHelper biometricHelper;
    private ItemAdapter adapter;
    private List<Item> allNotes;
    private List<Item> filteredNotes;
    private final Set<Integer> selectedItemIds = new HashSet<>();
    private boolean isSelectionMode = false;
    private int selectedCategoryId = -1;

    public NotesManager(MainActivity activity, ActivityMainBinding binding, SharedPreferences prefs, BiometricHelper biometricHelper) {
        this.activity = activity;
        this.binding = binding;
        this.longClickBinding = binding.longClickOption;
        this.prefs = prefs;
        this.biometricHelper = biometricHelper;
    }

    private boolean initialized = false;

    public void setupRecyclerView() {
        if (!initialized) {
            allNotes = loadAllNotes();
            filteredNotes = new ArrayList<>(allNotes);
            adapter = new ItemAdapter(filteredNotes,
                    activity, new ItemAdapter.OnItemClickListener() {
                @Override
                public void onItemClick(Item item) {
                    if (isSelectionMode) {
                        toggleItemSelection(item);
                    } else if (item.isLocked()) {
                        handleItemClickForLockedItem(item);
                    } else {
                        Intent intent = new Intent(activity, ItemDetailActivity.class);
                        intent.putExtra("EXTRA_ITEM_ID", item.getId());
                        intent.putExtra("EXTRA_ITEM_TITLE", item.getTitle());
                        intent.putExtra("EXTRA_ITEM_DESCRIPTION", item.getDescription());
                        intent.putExtra("EXTRA_ITEM_DATETIME", item.getDateTime());
                        intent.putExtra("EXTRA_CATEGORY_ID", item.getCategoryId());
                        intent.putExtra("EXTRA_CATEGORY_NAME",
                                DataLoader.getCategoryName(activity, item.getCategoryId()));
                        intent.putExtra("EXTRA_ITEM_PINNED", item.isPinned());
                        intent.putExtra("EXTRA_ITEM_LOCKED", item.isLocked());
                        intent.putExtra("EXTRA_ITEM_LAST_MODIFIED", item.getLastModified());
                        intent.putExtra("FROM_ALL_NOTES", true);
                        activity.editItemLauncher.launch(intent);
                    }
                }

                @Override
                public void onItemLongClick(Item item) {
                    if (!isSelectionMode) {
                        isSelectionMode = true;
                        toggleItemSelection(item);
                    }
                }
            });
            initialized = true;
        } else {
            allNotes = loadAllNotes();
            filteredNotes.clear();
            filteredNotes.addAll(allNotes);
        }

        SharedPreferences fontPrefs = activity.getSharedPreferences("font_prefs", android.content.Context.MODE_PRIVATE);
        binding.recyclerView.setLayoutManager(new GridLayoutManager(activity, prefs.getInt("grid_column_count", 1)));
        binding.recyclerView.setAdapter(adapter);
        binding.recyclerView.setItemAnimator(null);

        float titleFontSize = fontPrefs.getFloat("title_font_size", 16f);
        float descFontSize = fontPrefs.getFloat("desc_font_size", 16f);
        float cornerRadius = fontPrefs.getFloat("corner_radius", 8f);
        float strokeWidth = fontPrefs.getFloat("item_stroke_width", 0.6f);

        adapter.updateTitleFontSize(titleFontSize);
        adapter.updateDescFontSize(descFontSize);
        adapter.updateCornerRadius(cornerRadius);
        adapter.updateStrokeWidth(strokeWidth);

        applySort();
    }

    public void loadNotes(String query) {
        allNotes = loadAllNotes();
        filterNotes(query);
        activity.updateCount();
    }

    public void filterNotes(String query) {
        filteredNotes.clear();
        String lowerCaseQuery = TextUtils.isEmpty(query) ? "" : query.toLowerCase().trim();

        for (Item item : allNotes) {
            boolean matchesQuery = TextUtils.isEmpty(lowerCaseQuery) ||
                    item.getTitle().toLowerCase().contains(lowerCaseQuery) ||
                    item.getDescription().toLowerCase().contains(lowerCaseQuery);

            boolean matchesCategory = selectedCategoryId == -1 || item.getCategoryId() == selectedCategoryId;

            if (matchesQuery && matchesCategory) {
                filteredNotes.add(item);
            }
        }
        applySort();
        adapter.notifyDataSetChanged();
        activity.updateCount();

        if (binding.countNotes != null) {
            binding.countNotes.setText(String.valueOf(filteredNotes.size()));
        }
    }

    public void setCategoryId(int categoryId) {
        this.selectedCategoryId = categoryId;
    }

    public int getSelectedCategoryId() {
        return selectedCategoryId;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public ItemAdapter getAdapter() {
        return adapter;
    }

    public void setupLongClickOptions() {
        longClickBinding.optionLayout.setVisibility(View.GONE);
        longClickBinding.moveNoteButton.setVisibility(View.VISIBLE);
        longClickBinding.deleteButton.setOnClickListener(v -> showDeleteConfirmationDialog());
        longClickBinding.pinNoteButton.setOnClickListener(v -> showPinConfirmationDialog());
        longClickBinding.lockNoteButton.setOnClickListener(v -> {
            boolean isLockedItemSelected = false;
            for (int itemId : selectedItemIds) {
                Item item = getItemById(itemId);
                if (item != null && item.isLocked()) {
                    isLockedItemSelected = true;
                    break;
                }
            }
            if (isLockedItemSelected) {
                showUnlockConfirmationDialog();
            } else {
                showLockConfirmationDialog();
            }
        });
        longClickBinding.moveNoteButton.setOnClickListener(v -> showMoveToCategoryDialog());
    }

    private void updateOptionLayoutVisibility() {
        longClickBinding.optionLayout.setVisibility(selectedItemIds.isEmpty() ? View.GONE : View.VISIBLE);
        binding.fabAddNote.setVisibility(selectedItemIds.isEmpty() ? View.VISIBLE : View.GONE);
        longClickBinding.selectedCountTextView.setText(String.valueOf(selectedItemIds.size()));
        if (!selectedItemIds.isEmpty()) {
            boolean isLockedItemSelected = false;
            for (int itemId : selectedItemIds) {
                Item item = getItemById(itemId);
                if (item != null && item.isLocked()) {
                    isLockedItemSelected = true;
                    break;
                }
            }
            longClickBinding.lockNoteButton
                    .setImageResource(isLockedItemSelected ? R.drawable.ic_unlock : R.drawable.ic_lock);
        }
    }

    public void toggleItemSelection(Item item) {
        if (selectedItemIds.contains(item.getId())) {
            selectedItemIds.remove(item.getId());
            adapter.getSelectedItemIds().remove(item.getId());
            if (selectedItemIds.isEmpty()) {
                isSelectionMode = false;
            }
        } else {
            selectedItemIds.add(item.getId());
            adapter.getSelectedItemIds().add(item.getId());
        }
        adapter.notifyDataSetChanged();
        updateOptionLayoutVisibility();
    }

    public void clearSelection() {
        selectedItemIds.clear();
        adapter.getSelectedItemIds().clear();
        isSelectionMode = false;
        adapter.notifyDataSetChanged();
        updateOptionLayoutVisibility();
    }

    public void lockSelectedItems() {
        for (int itemId : selectedItemIds) {
            Item item = getItemById(itemId);
            if (item != null) {
                DataLoader.updateItemStatus(activity, item.getCategoryId(), itemId, item.isPinned(), true);
            }
        }
        clearSelection();
        loadNotes(binding.searchView.getQuery().toString());
        if (activity.driveBackupManager != null) activity.driveBackupManager.uploadBackupSilent();
    }

    public void unlockSelectedItems() {
        if (!biometricHelper.canAuthenticate()) {
            biometricHelper.showBiometricNotAvailableDialog();
            return;
        }

        biometricHelper.showBiometricPrompt("Unlock Items", "Authenticate to unlock the selected items",
                new BiometricHelper.BiometricCallback() {
                    @Override
                    public void onSuccess() {
                        for (int itemId : selectedItemIds) {
                            Item item = getItemById(itemId);
                            if (item != null) {
                                DataLoader.updateItemStatus(activity, item.getCategoryId(), itemId, item.isPinned(),
                                        false);
                            }
                        }
                        clearSelection();
                        loadNotes(binding.searchView.getQuery().toString());
                        if (activity.driveBackupManager != null)
                            activity.driveBackupManager.uploadBackupSilent();
                    }

                    @Override
                    public void onError(String error) {
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle("Authentication Error")
                                .setMessage(error)
                                .setPositiveButton("OK", null)
                                .show();
                    }

                    @Override
                    public void onFailed() {
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle("Authentication Failed")
                                .setMessage("Authentication failed. Please try again.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                });
    }

    public void togglePinSelectedItems() {
        for (int itemId : selectedItemIds) {
            Item item = getItemById(itemId);
            if (item != null) {
                boolean newPinned = !item.isPinned();
                DataLoader.updateItemStatus(activity, item.getCategoryId(), itemId, newPinned, item.isLocked());
            }
        }
        clearSelection();
        loadNotes(binding.searchView.getQuery().toString());
        if (activity.driveBackupManager != null) activity.driveBackupManager.uploadBackupSilent();
    }

    public void showMoveToCategoryDialog() {
        CategoryDialogManager.showCategorySelectionDialog(activity, "Move to Category", category -> {
            for (int itemId : selectedItemIds) {
                Item item = getItemById(itemId);
                if (item != null && item.getCategoryId() != category.getId()) {
                    DataLoader.moveItem(activity, item.getId(), item.getCategoryId(), category.getId());
                }
            }
            clearSelection();
            loadNotes(binding.searchView.getQuery().toString());
            if (activity.driveBackupManager != null)
                activity.driveBackupManager.uploadBackupSilent();
            Snackbar.make(binding.getRoot(), "Moved to " + category.getName(), Snackbar.LENGTH_SHORT).show();
        });
    }

    private void handleItemClickForLockedItem(Item item) {
        if (!biometricHelper.canAuthenticate()) {
            biometricHelper.showBiometricNotAvailableDialog();
            return;
        }

        biometricHelper.showBiometricPrompt("Unlock Item", "Authenticate to view the item",
                new BiometricHelper.BiometricCallback() {
                    @Override
                    public void onSuccess() {
                        Intent intent = new Intent(activity, ItemDetailActivity.class);
                        intent.putExtra("EXTRA_ITEM_ID", item.getId());
                        intent.putExtra("EXTRA_ITEM_TITLE", item.getTitle());
                        intent.putExtra("EXTRA_ITEM_DESCRIPTION", item.getDescription());
                        intent.putExtra("EXTRA_ITEM_DATETIME", item.getDateTime());
                        intent.putExtra("EXTRA_CATEGORY_ID", item.getCategoryId());
                        intent.putExtra("EXTRA_CATEGORY_NAME",
                                DataLoader.getCategoryName(activity, item.getCategoryId()));
                        intent.putExtra("FROM_ALL_NOTES", true);
                        activity.editItemLauncher.launch(intent);
                    }

                    @Override
                    public void onError(String error) {
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle("Authentication Error")
                                .setMessage(error)
                                .setPositiveButton("OK", null)
                                .show();
                    }

                    @Override
                    public void onFailed() {
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle("Authentication Failed")
                                .setMessage("Authentication failed. Please try again.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                });
    }

    public void showLockConfirmationDialog() {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Lock Items")
                .setMessage("Are you sure you want to lock " + selectedItemIds.size() + " item(s)?")
                .setPositiveButton("Lock", (dialog, which) -> lockSelectedItems())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void showUnlockConfirmationDialog() {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Unlock Items")
                .setMessage("Are you sure you want to unlock " + selectedItemIds.size() + " item(s)?")
                .setPositiveButton("Unlock", (dialog, which) -> unlockSelectedItems())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void showPinConfirmationDialog() {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Toggle Pin Status")
                .setMessage("Are you sure you want to toggle pin status for " + selectedItemIds.size() + " item(s)?")
                .setPositiveButton("Toggle", (dialog, which) -> togglePinSelectedItems())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void showDeleteConfirmationDialog() {
        if (selectedItemIds.isEmpty()) return;
        showActualDeleteDialog();
    }

    private void showActualDeleteDialog() {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Confirm Delete")
                .setMessage("Are you sure you want to delete " + selectedItemIds.size() + " item(s)?")
                .setPositiveButton("Delete", (dialog, which) -> authenticateBeforeBulkDelete())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void authenticateBeforeBulkDelete() {
        if (biometricHelper.canAuthenticate()) {
            biometricHelper.showBiometricPrompt(
                    "Delete Notes",
                    "Authenticate to delete selected notes",
                    new BiometricHelper.BiometricCallback() {
                        @Override
                        public void onSuccess() {
                            performBulkDeleteWithUndo();
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(activity, error, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailed() {
                            Toast.makeText(activity, "Authentication failed", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            performBulkDeleteWithUndo();
        }
    }

    private void performBulkDeleteWithUndo() {
        List<Item> deletedItems = new ArrayList<>();

        for (int itemId : selectedItemIds) {
            Item item = getItemById(itemId);
            if (item != null) {
                deletedItems.add(new Item(
                        item.getId(),
                        item.getCategoryId(),
                        item.getTitle(),
                        item.getDescription(),
                        item.getDateTime(),
                        item.isPinned(),
                        item.isLocked(),
                        item.getLastModified()
                ));
                DataLoader.deleteItem(activity, item.getCategoryId(), item.getId());
            }
        }

        clearSelection();
        loadNotes(binding.searchView.getQuery().toString());
        if (activity.driveBackupManager != null) activity.driveBackupManager.uploadBackupSilent();

        if (!deletedItems.isEmpty()) {
            Snackbar snackbar = Snackbar.make(binding.getRoot(),
                    deletedItems.size() + " item(s) deleted", Snackbar.LENGTH_LONG);
            snackbar.setAction("UNDO", v -> {
                for (Item deletedItem : deletedItems) {
                    DataLoader.saveItem(activity, deletedItem.getCategoryId(), deletedItem.getId(),
                            deletedItem.getTitle(), deletedItem.getDescription(), deletedItem.getDateTime());
                }
                loadNotes(binding.searchView.getQuery().toString());
                if (activity.driveBackupManager != null)
                    activity.driveBackupManager.uploadBackupSilent();
            });
            snackbar.show();
        }
    }

    private List<Item> loadAllNotes() {
        List<Item> allItems = new ArrayList<>();
        List<Category> categories = DataLoader.loadCategories(activity);
        categories = GridManager.loadCategoryOrder(activity, categories);

        for (Category category : categories) {
            List<Item> categoryItems = category.getItems();
            categoryItems.sort((item1, item2) -> {
                if (item1.isPinned() && !item2.isPinned())
                    return -1;
                if (!item1.isPinned() && item2.isPinned())
                    return 1;
                return 0;
            });
            allItems.addAll(categoryItems);
        }

        return allItems;
    }

    private Item getItemById(int itemId) {
        for (Item item : allNotes) {
            if (item.getId() == itemId) {
                return item;
            }
        }
        return null;
    }

    public boolean isSelectionMode() {
        return isSelectionMode;
    }

    private void applySort() {
        String key = prefs.getString("note_sort_key", "date");
        String order = prefs.getString("note_sort_order", "desc");
        boolean asc = "asc".equals(order);

        Comparator<Item> comparator;
        switch (key) {
            case "date":
            case "time":
            case "last_edit":
                comparator = (i1, i2) -> compareDate(i1.getDateTime(), i2.getDateTime());
                break;
            case "title":
                comparator = (i1, i2) -> i1.getTitle().compareToIgnoreCase(i2.getTitle());
                break;
            case "length":
            case "character":
                comparator = Comparator.comparingInt(i -> (i.getTitle() + i.getDescription()).length());
                break;
            case "category":
            default:
                comparator = (i1, i2) -> {
                    String c1 = DataLoader.getCategoryName(activity, i1.getCategoryId());
                    String c2 = DataLoader.getCategoryName(activity, i2.getCategoryId());
                    if (c1 == null)
                        c1 = "";
                    if (c2 == null)
                        c2 = "";
                    int byCat = c1.compareToIgnoreCase(c2);
                    if (byCat != 0)
                        return byCat;
                    return i1.getTitle().compareToIgnoreCase(i2.getTitle());
                };
        }

        if (!asc) {
            Comparator<Item> finalComparator = comparator;
            comparator = (i1, i2) -> finalComparator.compare(i2, i1);
        }

        Comparator<Item> finalComparator1 = comparator;
        Comparator<Item> pinnedFirst = (i1, i2) -> {
            if (i1.isPinned() && !i2.isPinned())
                return -1;
            if (!i1.isPinned() && i2.isPinned())
                return 1;
            return finalComparator1.compare(i1, i2);
        };

        filteredNotes.sort(pinnedFirst);
    }

    private int compareDate(String d1, String d2) {
        if (TextUtils.isEmpty(d1) && TextUtils.isEmpty(d2))
            return 0;
        if (TextUtils.isEmpty(d1))
            return -1;
        if (TextUtils.isEmpty(d2))
            return 1;
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd-MM-yyyy EEE hh.mma",
                    java.util.Locale.getDefault());
            java.util.Date a = f.parse(d1);
            java.util.Date b = f.parse(d2);
            assert a != null;
            return a.compareTo(b);
        } catch (Exception e) {
            return d1.compareTo(d2);
        }
    }
}

