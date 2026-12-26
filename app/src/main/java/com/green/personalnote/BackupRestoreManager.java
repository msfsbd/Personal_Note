package com.green.personalnote;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.green.personalnote.databinding.DialogBackupNameBinding;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.EncryptionMethod;
import net.lingala.zip4j.model.enums.CompressionMethod;

public record BackupRestoreManager(AppCompatActivity activity) {
    private static final String BACKUP_DIR = "Personal Note";
    private static final String JSON_FILE = "data.json";
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_LAST_BACKUP_PASSWORD = "last_backup_password";

    private static byte[] zipData(Context context) throws IOException {
        File sourceFile = new File(context.getFilesDir(), JSON_FILE);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos);
             FileInputStream fis = new FileInputStream(sourceFile)) {
            ZipEntry dataEntry = new ZipEntry(JSON_FILE);
            zos.putNextEntry(dataEntry);
            byte[] buffer = new byte[4096];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, length);
            }
            zos.closeEntry();
            File sharedPrefsDir = new File(context.getFilesDir().getParentFile(), "shared_prefs");
            File[] prefsFiles = sharedPrefsDir.listFiles((dir, name) -> name.endsWith(".xml"));
            if (prefsFiles != null) {
                for (File prefsFile : prefsFiles) {
                    try (FileInputStream spFis = new FileInputStream(prefsFile)) {
                        ZipEntry spEntry = new ZipEntry("shared_prefs/" + prefsFile.getName());
                        zos.putNextEntry(spEntry);
                        while ((length = spFis.read(buffer)) > 0) {
                            zos.write(buffer, 0, length);
                        }
                        zos.closeEntry();
                    }
                }
            }
        }
        return baos.toByteArray();
    }

    private static File createZipWithPassword(Context context, File outFile, String password) throws IOException {
        try {
            ZipFile zipFile = new ZipFile(outFile, password.toCharArray());
            ZipParameters params = new ZipParameters();
            params.setCompressionMethod(CompressionMethod.STORE);
            params.setEncryptFiles(true);
            params.setEncryptionMethod(EncryptionMethod.AES);
            params.setFileNameInZip(JSON_FILE);
            zipFile.addFile(new File(context.getFilesDir(), JSON_FILE), params);
            File sharedPrefsDir = new File(context.getFilesDir().getParentFile(), "shared_prefs");
            File[] prefsFiles = sharedPrefsDir.listFiles((dir, name) -> name.endsWith(".xml"));
            if (prefsFiles != null) {
                for (File prefsFile : prefsFiles) {
                    ZipParameters p = new ZipParameters();
                    p.setCompressionMethod(CompressionMethod.STORE);
                    p.setEncryptFiles(true);
                    p.setEncryptionMethod(EncryptionMethod.AES);
                    p.setFileNameInZip("shared_prefs/" + prefsFile.getName());
                    zipFile.addFile(prefsFile, p);
                }
            }
            return outFile;
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    public void restoreFromJSON(String json) {
        if (activity == null || json == null || json.isEmpty()) return;
        try {
            File destFile = new File(activity.getFilesDir(), JSON_FILE);
            try (FileOutputStream fos = new FileOutputStream(destFile)) {
                fos.write(json.getBytes(StandardCharsets.UTF_8));
            }
            // After restoring JSON, we should refresh the cache and UI
            DataLoader.clearCache();
            activity.recreate();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public byte[] getBackupZipData() throws IOException {
        return zipData(activity);
    }

    public void restoreFromZip(byte[] zipData) throws IOException {
        File tmp = new File(activity.getCacheDir(), "restore_tmp.zip");
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            fos.write(zipData);
        }
        try {
            ZipFile zipFile = new ZipFile(tmp);
            if (zipFile.isEncrypted()) {
                String password = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .getString(KEY_LAST_BACKUP_PASSWORD, "");
                if (!TextUtils.isEmpty(password)) {
                    zipFile.setPassword(password.toCharArray());
                } else {
                    throw new IOException("Missing password for protected backup");
                }
            }

            // Extract data.json
            if (zipFile.getFileHeader(JSON_FILE) != null) {
                File destFile = new File(activity.getFilesDir(), JSON_FILE);
                try (InputStream is = zipFile.getInputStream(zipFile.getFileHeader(JSON_FILE));
                     FileOutputStream fos = new FileOutputStream(destFile)) {
                    byte[] buffer = new byte[4096];
                    int n;
                    while ((n = is.read(buffer)) > 0) {
                        fos.write(buffer, 0, n);
                    }
                }
            }

            // Extract and Restore SharedPreferences properly
            for (var fh : zipFile.getFileHeaders()) {
                String name = fh.getFileName();
                if (name.startsWith("shared_prefs/") && name.endsWith(".xml")) {
                    String prefsName = name.substring("shared_prefs/".length(), name.length() - 4);
                    
                    // Read the XML content
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    try (InputStream is = zipFile.getInputStream(fh)) {
                        byte[] buffer = new byte[4096];
                        int n;
                        while ((n = is.read(buffer)) > 0) {
                            baos.write(buffer, 0, n);
                        }
                    }
                    
                    // We need to restore the values into SharedPreferences
                    // Since we can't easily parse Android SP XML here without a lot of code,
                    // we'll write it to the file and then FORCE a reload by killing the process 
                    // or using a trick. The safest way for a full restore is to write files 
                    // and then restart the app.
                    
                    File sharedPrefsDir = new File(activity.getFilesDir().getParentFile(), "shared_prefs");
                    if (!sharedPrefsDir.exists()) sharedPrefsDir.mkdirs();
                    File outFile = new File(sharedPrefsDir, name.substring("shared_prefs/".length()));
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        fos.write(baos.toByteArray());
                    }
                }
            }
            
            DataLoader.clearCache();
            // To ensure SP are reloaded from disk, we recreate activity
            // But sometimes a full process restart is better for SP.
            // For now, recreate should work if we don't have many background tasks.
            activity.recreate();
            
        } catch (Exception e) {
            throw new IOException(e);
        } finally {
            tmp.delete();
        }
    }

    public String getBackupJSON() {
        if (activity == null) return null;
        try {
            File sourceFile = new File(activity.getFilesDir(), JSON_FILE);
            String content = null;
            if (sourceFile.exists()) {
                content = readFileToString(new FileInputStream(sourceFile));
            }

            if (content == null || content.trim().isEmpty()) {
                content = readFileToString(activity.getAssets().open(JSON_FILE));
            }

            return (content == null || content.trim().isEmpty()) ? null : content;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private String readFileToString(InputStream is) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            String content = sb.toString();
            return content.isEmpty() ? null : content;
        }
    }

    public static boolean createBackup(Context context, String fileName, boolean protect, String password) {
        try {
            File sourceFile = new File(context.getFilesDir(), JSON_FILE);
            if (!sourceFile.exists()) {
                Toast.makeText(context, "No data file to backup", Toast.LENGTH_SHORT).show();
                return false;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver resolver = context.getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName + ".zip");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + BACKUP_DIR);
                values.put(MediaStore.Downloads.IS_PENDING, 1);

                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    Toast.makeText(context, "Failed to create backup file", Toast.LENGTH_SHORT).show();
                    return false;
                }

                File tmp = new File(context.getCacheDir(), "backup_tmp.zip");
                if (protect && password != null && !password.isEmpty()) {
                    try {
                        createZipWithPassword(context, tmp, password);
                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                .edit().putString(KEY_LAST_BACKUP_PASSWORD, password).apply();
                    } catch (IOException e) {
                        Toast.makeText(context, "Encryption failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        return false;
                    }
                } else {
                    byte[] zipped = zipData(context);
                    try (FileOutputStream fos = new FileOutputStream(tmp)) {
                        fos.write(zipped);
                    }
                }
                try (OutputStream os = resolver.openOutputStream(uri);
                     FileInputStream fis = new FileInputStream(tmp)) {
                    byte[] buffer = new byte[4096];
                    int n;
                    while ((n = fis.read(buffer)) > 0) {
                        os.write(buffer, 0, n);
                    }
                }
                tmp.delete();

                values.clear();
                values.put(MediaStore.Downloads.IS_PENDING, 0);
                resolver.update(uri, values, null, null);
                return true;
            } else {
                File backupDir = new File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), BACKUP_DIR);
                if (!backupDir.exists() && !backupDir.mkdirs()) {
                    Toast.makeText(context, "Failed to create backup directory", Toast.LENGTH_SHORT).show();
                    return false;
                }

                File backupFile = new File(backupDir, fileName + ".zip");
                if (protect && password != null && !password.isEmpty()) {
                    createZipWithPassword(context, backupFile, password);
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .edit().putString(KEY_LAST_BACKUP_PASSWORD, password).apply();
                    return true;
                } else {
                    byte[] zipped = zipData(context);
                    try (FileOutputStream fos = new FileOutputStream(backupFile)) {
                        fos.write(zipped);
                        return true;
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(context, "Backup error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    public static void showBackupDialog(AppCompatActivity activity) {
        DialogBackupNameBinding dialogBinding = DialogBackupNameBinding.inflate(activity.getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("Backup File Name")
                .setView(dialogBinding.getRoot())
                .create();

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy EEE hh:mma", Locale.getDefault());
        String defaultFileName = dateFormat.format(new Date()) + " - Personal Note";
        dialogBinding.editBackupName.setText(defaultFileName);

        dialogBinding.buttonCancel.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.protectSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            dialogBinding.inputLayoutPassword.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        dialogBinding.buttonSave.setOnClickListener(v -> {
            String fileName = dialogBinding.editBackupName.getText() != null
                    ? dialogBinding.editBackupName.getText().toString().trim()
                    : "";
            if (TextUtils.isEmpty(fileName)) {
                dialogBinding.inputLayoutBackupName.setError("File name is required");
                return;
            }
            boolean protect = dialogBinding.protectSwitch.isChecked();
            String password = "";
            if (protect) {
                password = dialogBinding.editPassword.getText() != null
                        ? dialogBinding.editPassword.getText().toString()
                        : "";
                if (TextUtils.isEmpty(password)) {
                    dialogBinding.inputLayoutPassword.setError("Password is required");
                    return;
                }
            }
            boolean success = createBackup(activity, fileName, protect, password);
            Toast.makeText(activity, success ? "Backup created successfully" : "Failed to create backup",
                    Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    public static void handleRestore(AppCompatActivity activity, Uri uri, Runnable onRestoreSuccess) {
        if (uri != null) {
            try {
                File destFile = new File(activity.getFilesDir(), JSON_FILE);
                byte[] fileBytes;
                try (InputStream is = activity.getContentResolver().openInputStream(uri);
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) > 0) {
                        baos.write(buf, 0, n);
                    }
                    fileBytes = baos.toByteArray();
                }
                boolean restoredFromZip = false;
                // Write to temp file for Zip4j
                File tmp = new File(activity.getCacheDir(), "restore_tmp.zip");
                try (FileOutputStream fos = new FileOutputStream(tmp)) {
                    fos.write(fileBytes);
                }
                try {
                    ZipFile zipFile = new ZipFile(tmp);
                    if (zipFile.isEncrypted()) {
                        String password = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                .getString(KEY_LAST_BACKUP_PASSWORD, "");
                        if (!TextUtils.isEmpty(password)) {
                            zipFile.setPassword(password.toCharArray());
                        } else {
                            throw new IOException("Missing password for protected backup");
                        }
                    }
                    // Extract data.json to destination with MERGE
                    if (zipFile.getFileHeader(JSON_FILE) != null) {
                        try (InputStream is = zipFile.getInputStream(zipFile.getFileHeader(JSON_FILE))) {
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            byte[] buffer = new byte[4096];
                            int n;
                            while ((n = is.read(buffer)) > 0) {
                                baos.write(buffer, 0, n);
                            }
                            String remoteJson = baos.toString("UTF-8");
                            DataLoader.mergeData(activity, remoteJson);
                        }
                        restoredFromZip = true;
                    }
                    // Extract shared_prefs
                    for (var fh : zipFile.getFileHeaders()) {
                        String name = fh.getFileName();
                        if (name.startsWith("shared_prefs/") && name.endsWith(".xml")) {
                            File sharedPrefsDir = new File(activity.getFilesDir().getParentFile(), "shared_prefs");
                            if (!sharedPrefsDir.exists()) sharedPrefsDir.mkdirs();
                            File outFile = new File(sharedPrefsDir, name.substring("shared_prefs/".length()));
                            try (InputStream is = zipFile.getInputStream(fh);
                                 FileOutputStream fos = new FileOutputStream(outFile)) {
                                byte[] buffer = new byte[4096];
                                int n;
                                while ((n = is.read(buffer)) > 0) {
                                    fos.write(buffer, 0, n);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    // Fallback: try raw JSON with MERGE
                    try {
                        String remoteJson = new String(fileBytes, StandardCharsets.UTF_8);
                        DataLoader.mergeData(activity, remoteJson);
                        restoredFromZip = true; // Mark as success if merge worked
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                } finally {
                    tmp.delete();
                }
                if (!restoredFromZip) {
                    // Final Fallback: treat as raw JSON and try to merge
                    try {
                        String remoteJson = new String(fileBytes, StandardCharsets.UTF_8);
                        DataLoader.mergeData(activity, remoteJson);
                    } catch (Exception ex) {
                        // If all fails, write raw
                        try (FileOutputStream fos = new FileOutputStream(destFile)) {
                            fos.write(fileBytes);
                        }
                    }
                }
                Toast.makeText(activity, "Restore & Sync successful", Toast.LENGTH_SHORT).show();
                onRestoreSuccess.run();
                activity.recreate();
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(activity, "Failed to restore backup: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static void applyDefaultsIfNeeded(Context context) {
        try {
            List<Category> categories = DataLoader.loadCategories(context);
            boolean noData = categories == null || categories.isEmpty();
            File internalData = new File(context.getFilesDir(), JSON_FILE);
            if (noData && !internalData.exists()) {
                InputStream is = context.getAssets().open(JSON_FILE);
                byte[] buf = new byte[4096];
                int n;
                try (FileOutputStream fos = context.openFileOutput(JSON_FILE, Context.MODE_PRIVATE)) {
                    while ((n = is.read(buf)) > 0) {
                        fos.write(buf, 0, n);
                    }
                }
                is.close();
            }
            File sharedPrefsDir = new File(context.getFilesDir().getParentFile(), "shared_prefs");
            if (!sharedPrefsDir.exists()) sharedPrefsDir.mkdirs();
            String[] assetPrefs = context.getAssets().list("shared_prefs");
            if (assetPrefs != null) {
                for (String name : assetPrefs) {
                    File outFile = new File(sharedPrefsDir, name);
                    if (!outFile.exists()) {
                        InputStream is = context.getAssets().open("shared_prefs/" + name);
                        try (FileOutputStream fos = new FileOutputStream(outFile)) {
                            byte[] buf = new byte[4096];
                            int n;
                            while ((n = is.read(buf)) > 0) {
                                fos.write(buf, 0, n);
                            }
                        }
                        is.close();
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }
}
