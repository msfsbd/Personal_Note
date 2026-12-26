package com.green.personalnote;

import android.app.Activity;
import android.content.Context;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ThemeManager {
    private static final String PREF_NAME = "AppPrefs";
    private static final String THEME_KEY = "theme_mode";
    private static final String FONT_KEY = "selected_font";
    private static final String DEFAULT_FONT = "solaimanlipi";
    public static final int LIGHT_MODE = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int DARK_MODE = AppCompatDelegate.MODE_NIGHT_YES;
    public static final int SYSTEM_DEFAULT = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;

    public static void applyTheme(Context context) {
        int themeMode = getSavedTheme(context);
        AppCompatDelegate.setDefaultNightMode(themeMode);

        String fontName = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(FONT_KEY, DEFAULT_FONT);
        int themeResId;
        switch (fontName) {
            case "bensen":
                themeResId = R.style.AppTheme_Bensen;
                break;
            case "solaimanlipi":
            default:
                themeResId = R.style.AppTheme_SolaimanLipi;
                break;
        }

        context.setTheme(themeResId);
    }

    public static void saveTheme(Context context, int themeMode) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(THEME_KEY, themeMode)
                .apply();
        AppCompatDelegate.setDefaultNightMode(themeMode);
    }

    public static int getSavedTheme(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getInt(THEME_KEY, SYSTEM_DEFAULT);
    }

    public static void saveFont(Context context, String fontName) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(FONT_KEY, fontName)
                .apply();
        applyTheme(context);
    }

    public static void showThemeSelectionDialog(Activity activity) {
        String[] themeOptions = { "Light Mode", "Dark Mode", "System Default" };
        int currentTheme = getSavedTheme(activity);
        int checkedItem = (currentTheme == LIGHT_MODE) ? 0
                : (currentTheme == DARK_MODE) ? 1 : 2;

        new MaterialAlertDialogBuilder(activity)
                .setTitle("Select Theme")
                .setCancelable(false)
                .setSingleChoiceItems(themeOptions, checkedItem, null)
                .setPositiveButton("OK", (dialog, which) -> {
                    int selectedPosition = ((AlertDialog) dialog).getListView().getCheckedItemPosition();
                    int selectedTheme;
                    switch (selectedPosition) {
                        case 0:
                            selectedTheme = LIGHT_MODE;
                            break;
                        case 1:
                            selectedTheme = DARK_MODE;
                            break;
                        case 2:
                        default:
                            selectedTheme = SYSTEM_DEFAULT;
                            break;
                    }

                    saveTheme(activity, selectedTheme);
                    activity.recreate();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
