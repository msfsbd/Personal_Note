package com.green.personalnote;

import java.util.List;

public class Category {
    private int id;
    private String name;
    private String icon;
    private List<Item> items;
    private boolean isPinned;
    private boolean isLocked;
    private long lastModified;

    public Category(int id, String name, String icon, List<Item> items, boolean isPinned, boolean isLocked, long lastModified) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.items = items;
        this.isPinned = isPinned;
        this.isLocked = isLocked;
        this.lastModified = lastModified;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getIcon() {
        return icon;
    }

    public List<Item> getItems() {
        return items;
    }

    public boolean isPinned() {
        return isPinned;
    }

    public void setPinned(boolean pinned) {
        this.isPinned = pinned;
    }

    public boolean isLocked() {
        return isLocked;
    }

    public void setLocked(boolean locked) {
        this.isLocked = locked;
    }

    public long getLastModified() {
        return lastModified;
    }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }

    public int getNoteCount() {
        if (items != null) {
            return items.size();
        }
        return 0;
    }
}