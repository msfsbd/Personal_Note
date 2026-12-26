package com.green.personalnote;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.green.personalnote.databinding.DialogGoogleDriveBinding;

public class DriveBackupDialogManager {
    private final AppCompatActivity activity;
    private final GoogleDriveBackupManager driveBackupManager;
    private Dialog dialog;
    private DialogGoogleDriveBinding binding;

    public DriveBackupDialogManager(AppCompatActivity activity, GoogleDriveBackupManager driveBackupManager) {
        this.activity = activity;
        this.driveBackupManager = driveBackupManager;
    }

    public void showDialog() {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        
        binding = DialogGoogleDriveBinding.inflate(LayoutInflater.from(activity));
        dialog.setContentView(binding.getRoot());
        dialog.setCancelable(driveBackupManager.isSignedIn());
        
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }

        updateUI();
        setupListeners();

        dialog.show();
    }

    private void updateUI() {
        if (driveBackupManager.isSignedIn()) {
            String email = driveBackupManager.getCurrentEmail();
            binding.tvAccountStatus.setText("Signed in as: " + (email != null ? email : "Unknown"));
            binding.btnSignIn.setVisibility(View.GONE);
            binding.layoutActions.setVisibility(View.VISIBLE);
        } else {
            binding.tvAccountStatus.setText("Not Signed In");
            binding.btnSignIn.setText("Sign In with Google");
            binding.btnSignIn.setVisibility(View.VISIBLE);
            binding.layoutActions.setVisibility(View.GONE);
        }
    }

    private void setupListeners() {
        binding.btnSignIn.setOnClickListener(v -> {
            if (activity instanceof MainActivity mainActivity) {
                driveBackupManager.signIn(mainActivity.driveSignInLauncher);
                dialog.dismiss();
            }
        });

        binding.btnSignOut.setOnClickListener(v -> new MaterialAlertDialogBuilder(activity)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out from Google Drive?")
                .setPositiveButton("Yes", (dialogInterface, which) -> {
                    driveBackupManager.signOut();
                    updateUI();
                })
                .setNegativeButton("No", null)
                .show());

        binding.btnBackup.setOnClickListener(v -> {
            driveBackupManager.uploadBackup();
            dialog.dismiss();
        });

        binding.btnRestore.setOnClickListener(v -> {
            driveBackupManager.restoreBackup();
            dialog.dismiss();
        });
    }
}
