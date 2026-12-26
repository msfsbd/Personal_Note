package com.green.personalnote;

import android.content.Intent;
import android.os.Build;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.Scope;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException;
import com.google.api.client.http.ByteArrayContent;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.FileList;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.lingala.zip4j.ZipFile;

public class GoogleDriveBackupManager {
    private final AppCompatActivity activity;
    private GoogleSignInClient googleSignInClient;
    private Drive driveService;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final BackupRestoreManager backupRestoreManager;

    private static boolean silentRestoreDone = false;

    public GoogleDriveBackupManager(AppCompatActivity activity, BackupRestoreManager backupRestoreManager) {
        this.activity = activity;
        this.backupRestoreManager = backupRestoreManager;
        setupGoogleSignIn();
    }

    public void signOut() {
        if (googleSignInClient != null) {
            googleSignInClient.signOut().addOnCompleteListener(activity, task -> {
                driveService = null;
                Toast.makeText(activity, "Signed Out", Toast.LENGTH_SHORT).show();
            });
        }
    }

    public String getCurrentEmail() {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(activity);
        return account != null ? account.getEmail() : null;
    }

    public boolean isSignedIn() {
        return GoogleSignIn.getLastSignedInAccount(activity) != null;
    }

    private void setupGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(new Scope(DriveScopes.DRIVE_FILE), new Scope(DriveScopes.DRIVE_APPDATA))
                .build();
        googleSignInClient = GoogleSignIn.getClient(activity, gso);
    }

    public void signIn(ActivityResultLauncher<Intent> launcher) {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(activity);
        if (account != null && GoogleSignIn.hasPermissions(account, new Scope(DriveScopes.DRIVE_FILE))) {
            initializeDriveService(account);
            Toast.makeText(activity, "Already Signed In as " + account.getEmail(), Toast.LENGTH_SHORT).show();
        } else {
            launcher.launch(googleSignInClient.getSignInIntent());
        }
    }

    public void handleSignInResult(Intent data) {
        GoogleSignIn.getSignedInAccountFromIntent(data)
                .addOnSuccessListener(account -> {
                    initializeDriveService(account);
                    Toast.makeText(activity, "Signed In Successfully", Toast.LENGTH_SHORT).show();
                    restoreBackupSilent();
                })
                .addOnFailureListener(e -> Toast.makeText(activity, "Sign In Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void initializeDriveService(GoogleSignInAccount account) {
        GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                activity, Collections.singleton(DriveScopes.DRIVE_FILE));
        credential.setSelectedAccount(account.getAccount());

        driveService = new Drive.Builder(
                new NetHttpTransport(),
                new GsonFactory(),
                credential)
                .setApplicationName("Personal Note")
                .build();
    }

    public void uploadBackup() {
        uploadBackupInternal(true);
    }

    public void uploadBackupSilent() {
        uploadBackupInternal(false);
    }

    private void uploadBackupInternal(boolean showToast) {
        if (driveService == null) {
            GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(activity);
            if (account != null) {
                initializeDriveService(account);
            } else {
                if (showToast) Toast.makeText(activity, "Please Sign In to Google Drive first", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (showToast) Toast.makeText(activity, "Backup Uploading...", Toast.LENGTH_SHORT).show();
        executorService.execute(() -> {
            try {
                // 1. Get current local data
                String localJson = backupRestoreManager.getBackupJSON();
                if (localJson == null) return;

                // 2. Check for remote backup
                String fileId = null;
                FileList result = driveService.files().list()
                        .setQ("name = 'personal_note_backup.zip' and trashed = false")
                        .setSpaces("drive")
                        .setFields("files(id, name)")
                        .execute();
                
                String mergedJson = localJson;
                if (result.getFiles() != null && !result.getFiles().isEmpty()) {
                    fileId = result.getFiles().get(0).getId();
                    
                    // Download remote ZIP to get its data.json for merging
                    InputStream inputStream = driveService.files().get(fileId).executeMediaAsInputStream();
                    File tmpRemote = File.createTempFile("remote_sync", ".zip", activity.getCacheDir());
                    try (FileOutputStream fos = new FileOutputStream(tmpRemote)) {
                        byte[] buffer = new byte[4096];
                        int n;
                        while ((n = inputStream.read(buffer)) > 0) fos.write(buffer, 0, n);
                    }
                    
                    try {
                        ZipFile zipFile = new ZipFile(tmpRemote);
                        var fh = zipFile.getFileHeader("data.json");
                        if (fh != null) {
                            try (InputStream is = zipFile.getInputStream(fh)) {
                                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                                byte[] buffer = new byte[4096];
                                int n;
                                while ((n = is.read(buffer)) > 0) baos.write(buffer, 0, n);
                                String remoteJson = null;
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    remoteJson = baos.toString(StandardCharsets.UTF_8);
                                }
                                mergedJson = DataLoader.mergeData(activity, remoteJson);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        tmpRemote.delete();
                    }
                }

                // 3. Prepare final ZIP (Merged JSON + Local Settings)
                // Temporarily overwrite local data.json with merged content to include it in zip
                File dataFile = new File(activity.getFilesDir(), "data.json");
                byte[] originalData = null;
                if (dataFile.exists()) {
                    originalData = new byte[(int) dataFile.length()];
                    try (FileInputStream fis = new FileInputStream(dataFile)) {
                        fis.read(originalData);
                    }
                }
                
                try (FileOutputStream fos = new FileOutputStream(dataFile)) {
                    fos.write(mergedJson.getBytes("UTF-8"));
                }
                
                // Refresh cache to match the merged data we just wrote
                DataLoader.clearCache();
                
                byte[] finalZipData = backupRestoreManager.getBackupZipData();
                
                // Restore original data.json if it was different
                if (originalData != null) {
                    try (FileOutputStream fos = new FileOutputStream(dataFile)) {
                        fos.write(originalData);
                    }
                    DataLoader.clearCache(); // Re-clear to ensure local state is consistent
                }

                // 4. Upload ZIP
                com.google.api.services.drive.model.File fileMetadata = new com.google.api.services.drive.model.File();
                fileMetadata.setName("personal_note_backup.zip");
                fileMetadata.setMimeType("application/zip");

                ByteArrayContent mediaContent = new ByteArrayContent("application/zip", finalZipData);

                if (fileId != null) {
                    driveService.files().update(fileId, fileMetadata, mediaContent).execute();
                } else {
                    driveService.files().create(fileMetadata, mediaContent).execute();
                }

                if (showToast) activity.runOnUiThread(() -> Toast.makeText(activity, "Backup Uploaded Successfully", Toast.LENGTH_SHORT).show());
            } catch (UserRecoverableAuthIOException e) {
                if (showToast) {
                    activity.runOnUiThread(() -> {
                        if (activity instanceof MainActivity) {
                            ((MainActivity) activity).driveConsentLauncher.launch(e.getIntent());
                        }
                    });
                }
            } catch (Exception e) {
                if (showToast) {
                    String errorMsg = e.getMessage();
                    activity.runOnUiThread(() -> Toast.makeText(activity, "Upload Failed: " + errorMsg, Toast.LENGTH_LONG).show());
                }
            }
        });
    }

    public void restoreBackup() {
        restoreBackupInternal(true);
    }

    public void restoreBackupSilent() {
        if (silentRestoreDone) return;
        restoreBackupInternal(false);
    }

    private void restoreBackupInternal(boolean showToast) {
        if (driveService == null) {
            GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(activity);
            if (account != null) {
                initializeDriveService(account);
            } else {
                if (showToast) Toast.makeText(activity, "Please Sign In to Google Drive first", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (showToast) Toast.makeText(activity, "Checking for Backup...", Toast.LENGTH_SHORT).show();
        executorService.execute(() -> {
            try {
                FileList result = driveService.files().list()
                        .setQ("name = 'personal_note_backup.zip' and trashed = false")
                        .setSpaces("drive")
                        .execute();

                if (result.getFiles().isEmpty()) {
                    if (showToast) activity.runOnUiThread(() -> Toast.makeText(activity, "No Backup Found", Toast.LENGTH_SHORT).show());
                    return;
                }

                String fileId = result.getFiles().get(0).getId();
                InputStream inputStream = driveService.files().get(fileId).executeMediaAsInputStream();
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int n;
                while ((n = inputStream.read(buffer)) > 0) {
                    baos.write(buffer, 0, n);
                }

                byte[] zipData = baos.toByteArray();
                
                activity.runOnUiThread(() -> {
                    try {
                        if (!showToast) {
                            silentRestoreDone = true;
                        }
                        backupRestoreManager.restoreFromZip(zipData);
                        if (showToast) Toast.makeText(activity, "Backup Restored & Synced Successfully", Toast.LENGTH_SHORT).show();
                    } catch (IOException e) {
                        e.printStackTrace();
                        if (showToast) Toast.makeText(activity, "Restore failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (UserRecoverableAuthIOException e) {
                if (showToast) {
                    activity.runOnUiThread(() -> {
                         if (activity instanceof MainActivity) {
                             ((MainActivity) activity).driveConsentLauncher.launch(e.getIntent());
                         }
                    });
                }
            } catch (Exception e) {
                if (showToast) {
                    activity.runOnUiThread(() -> Toast.makeText(activity, "Restore Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            }
        });
    }
}
