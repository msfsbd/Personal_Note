package com.green.personalnote;

import android.content.Context;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

public class ListFormatter {
    private final Context context;
    private final TextInputEditText editText;

    public ListFormatter(Context context, TextInputEditText editText) {
        this.context = context;
        this.editText = editText;
    }

    public void toggleNumbering(Runnable onComplete) {
        performToggle(true, onComplete);
    }

    public void toggleBullets(Runnable onComplete) {
        performToggle(false, onComplete);
    }

    private void performToggle(boolean isNumbering, Runnable onComplete) {
        String currentText = editText.getText().toString();
        boolean hasSelection = hasTextSelection();
        boolean currentlyHasThisFormat = isNumbering ? hasNumberingInRange(currentText, hasSelection)
                : hasBulletsInRange(currentText, hasSelection);

        String cleanedText = cleanPrefixesInRange(currentText, hasSelection);

        String finalText;
        String toastMessage;

        if (currentlyHasThisFormat) {
            finalText = cleanedText;
            toastMessage = isNumbering ? "Numbering removed" : "Bullets removed";
        } else {
            finalText = isNumbering ? applyNumberingInRange(cleanedText, hasSelection)
                    : applyBulletsInRange(cleanedText, hasSelection);
            toastMessage = isNumbering ? "List numbered" : "Bullet list applied";
        }

        applyText(finalText, () -> {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show();
            if (onComplete != null) onComplete.run();
        });
    }

    private boolean hasTextSelection() {
        int start = editText.getSelectionStart();
        int end = editText.getSelectionEnd();
        return start != end && start >= 0 && end > start;
    }

    private String cleanPrefixesInRange(String text, boolean hasSelection) {
        String[] lines = text.split("\n", -1);
        int startLine = 0;
        int endLine = lines.length - 1;

        if (hasSelection) {
            startLine = getLineIndex(text, editText.getSelectionStart());
            endLine = getLineIndex(text, editText.getSelectionEnd() - 1);
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i >= startLine && i <= endLine) {
                sb.append(removeNumberPrefix(removeBulletPrefix(line.trim())));
            } else {
                sb.append(line);
            }
            if (i < lines.length - 1) sb.append("\n");
        }
        return sb.toString();
    }

    private String applyNumberingInRange(String text, boolean hasSelection) {
        return applyFormatInRange(text, hasSelection, true);
    }

    private String applyBulletsInRange(String text, boolean hasSelection) {
        return applyFormatInRange(text, hasSelection, false);
    }

    private String applyFormatInRange(String text, boolean hasSelection, boolean isNumbering) {
        String[] lines = text.split("\n", -1);
        int startLine = 0;
        int endLine = lines.length - 1;

        if (hasSelection) {
            startLine = getLineIndex(text, editText.getSelectionStart());
            endLine = getLineIndex(text, editText.getSelectionEnd() - 1);
        }

        StringBuilder sb = new StringBuilder();
        int counter = 1;
        for (int i = 0; i < lines.length; i++) {
            String content = lines[i].trim();
            if (i >= startLine && i <= endLine) {
                if (!content.isEmpty()) {
                    if (isNumbering) {
                        sb.append(String.format(Locale.getDefault(), "%02d. %s", counter++, content));
                    } else {
                        sb.append("• ").append(content);
                    }
                } else {
                    sb.append("");
                }
            } else {
                sb.append(lines[i]);
            }
            if (i < lines.length - 1) sb.append("\n");
        }
        return sb.toString();
    }

    private boolean hasNumberingInRange(String text, boolean hasSelection) {
        return checkFormatInRange(text, hasSelection, true);
    }

    private boolean hasBulletsInRange(String text, boolean hasSelection) {
        return checkFormatInRange(text, hasSelection, false);
    }

    private boolean checkFormatInRange(String text, boolean hasSelection, boolean isNumbering) {
        String[] lines = text.split("\n", -1);
        int startLine = 0;
        int endLine = lines.length - 1;

        if (hasSelection) {
            startLine = getLineIndex(text, editText.getSelectionStart());
            endLine = getLineIndex(text, editText.getSelectionEnd() - 1);
        }

        for (int i = startLine; i <= endLine; i++) {
            String trimmed = lines[i].trim();
            if (isNumbering) {
                if (trimmed.matches("^\\d+\\s*\\.\\s+.*")) return true;
            } else {
                if (trimmed.startsWith("• ")) return true;
            }
        }
        return false;
    }

    private String removeNumberPrefix(String line) {
        String s = line;
        while (s.matches("^\\d+\\s*\\.\\s+.*")) {
            s = s.replaceFirst("^\\d+\\s*\\.\\s+", "").trim();
        }
        return s;
    }

    private String removeBulletPrefix(String line) {
        String s = line;
        while (s.startsWith("• ")) {
            s = s.substring(2).trim();
        }
        return s;
    }

    private int getLineIndex(String text, int charIndex) {
        if (charIndex <= 0) return 0;
        if (charIndex >= text.length()) return text.split("\n", -1).length - 1;

        int line = 0;
        for (int i = 0; i < charIndex; i++) {
            if (text.charAt(i) == '\n') line++;
        }
        return line;
    }

    private void applyText(String newText, Runnable onAfterSet) {
        editText.post(() -> {
            editText.setText(newText);
            editText.setSelection(newText.length());
            if (onAfterSet != null) onAfterSet.run();
        });
    }

    public void updateButtonTexts(TextView numberButton, TextView bulletButton) {
        String text = editText.getText().toString();
        boolean hasNumber = hasNumberingInRange(text, false);
        boolean hasBullet = hasBulletsInRange(text, false);

        numberButton.setText(hasNumber ? "Remove Numbering" : "Number List");
        bulletButton.setText(hasBullet ? "Remove Bullets" : "Bullet List");
    }
}