package com.green.personalnote;

public class Item {
    private int id;
    private int categoryId;
    private String title;
    private String description;
    private String dateTime;
    private boolean isPinned;
    private boolean isLocked;
    private long lastModified;

    public Item(int id, int categoryId, String title, String description, String dateTime, boolean isPinned, boolean isLocked, long lastModified) {
        this.id = id;
        this.categoryId = categoryId;
        this.title = title;
        this.description = description;
        this.dateTime = dateTime;
        this.isPinned = isPinned;
        this.isLocked = isLocked;
        this.lastModified = lastModified;
    }

    public int getId() {
        return id;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getDateTime() {
        return dateTime;
    }

    public boolean isPinned() {
        return isPinned;
    }

    public boolean isLocked() {
        return isLocked;
    }

    public long getLastModified() {
        return lastModified;
    }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }
}