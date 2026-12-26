package com.green.personalnote;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataLoader {
    private static final String JSON_FILE = "data.json";
    private static List<Category> cachedCategories = null;

    public static void clearCache() {
        cachedCategories = null;
    }

    public static List<Category> loadCategories(Context context) {
        if (cachedCategories != null) {
            return cachedCategories;
        }
        List<Category> categories = new ArrayList<>();
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                int id = categoryObj.getInt("id");
                String name = categoryObj.getString("name");
                String icon = categoryObj.getString("icon");
                boolean isPinned = categoryObj.optBoolean("is_pinned", false);
                boolean isLocked = categoryObj.optBoolean("is_locked", false);
                JSONArray itemsArray = categoryObj.getJSONArray("items");
                List<Item> items = new ArrayList<>();

                for (int j = 0; j < itemsArray.length(); j++) {
                    JSONObject itemObj = itemsArray.getJSONObject(j);
                    int itemId = itemObj.getInt("id");
                    int categoryId = itemObj.optInt("categoryId", id);
                    String title = itemObj.getString("title");
                    String description = itemObj.optString("description", "");
                    String dateTime = itemObj.optString("dateTime", "");
                    boolean itemPinned = itemObj.optBoolean("is_pinned", false);
                    boolean itemLocked = itemObj.optBoolean("is_locked", false);
                    long lastModified = itemObj.optLong("last_modified", System.currentTimeMillis());
                    items.add(new Item(itemId, categoryId, title, description, dateTime, itemPinned, itemLocked, lastModified));
                }

                long catLastModified = categoryObj.optLong("last_modified", System.currentTimeMillis());
                categories.add(new Category(id, name, icon, items, isPinned, isLocked, catLastModified));
            }
            cachedCategories = categories;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return categories;
    }

    private static void saveAndRefresh(Context context, JSONObject jsonObject) throws Exception {
        FileOutputStream fos = context.openFileOutput(JSON_FILE, Context.MODE_PRIVATE);
        fos.write(jsonObject.toString(2).getBytes());
        fos.close();
        clearCache();
        loadCategories(context);
    }

    public static boolean saveItem(Context context, int categoryId, int itemId, String title, String description, String dateTime) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");
            boolean itemUpdated = false;

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    JSONArray itemsArray = categoryObj.getJSONArray("items");

                    for (int j = 0; j < itemsArray.length(); j++) {
                        JSONObject itemObj = itemsArray.getJSONObject(j);
                        if (itemObj.getInt("id") == itemId) {
                            itemObj.put("title", title);
                            itemObj.put("description", description);
                            itemObj.put("dateTime", dateTime);
                            itemObj.put("last_modified", System.currentTimeMillis());
                            itemUpdated = true;
                            break;
                        }
                    }

                    if (!itemUpdated) {
                        JSONObject newItem = new JSONObject();
                        newItem.put("id", itemId);
                        newItem.put("categoryId", categoryId);
                        newItem.put("title", title);
                        newItem.put("description", description);
                        newItem.put("dateTime", dateTime);
                        newItem.put("is_pinned", false);
                        newItem.put("is_locked", false);
                        newItem.put("is_favorite", false);
                        newItem.put("last_modified", System.currentTimeMillis());
                        itemsArray.put(newItem);
                        itemUpdated = true;
                    }

                    if (itemUpdated) {
                        break;
                    }
                }
            }

            if (itemUpdated) {
                saveAndRefresh(context, jsonObject);
                return true;
            } else {
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean deleteItem(Context context, int categoryId, int itemId) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    JSONArray itemsArray = categoryObj.getJSONArray("items");
                    for (int j = 0; j < itemsArray.length(); j++) {
                        JSONObject itemObj = itemsArray.getJSONObject(j);
                        if (itemObj.getInt("id") == itemId) {
                            itemsArray.remove(j);
                            saveAndRefresh(context, jsonObject);
                            return true;
                        }
                    }
                    break;
                }
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean moveItem(Context context, int itemId, int fromCategoryId, int toCategoryId) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            JSONObject itemToMove = null;
            int sourceIndex = -1;
            int targetIndex = -1;

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                int catId = categoryObj.getInt("id");
                if (catId == fromCategoryId) {
                    sourceIndex = i;
                    JSONArray itemsArray = categoryObj.getJSONArray("items");
                    for (int j = 0; j < itemsArray.length(); j++) {
                        JSONObject itemObj = itemsArray.getJSONObject(j);
                        if (itemObj.getInt("id") == itemId) {
                            itemToMove = itemObj;
                            itemsArray.remove(j);
                            break;
                        }
                    }
                }
                if (catId == toCategoryId) {
                    targetIndex = i;
                }
            }

            if (itemToMove == null || targetIndex == -1) {
                return false;
            }

            // Update categoryId in item
            itemToMove.put("categoryId", toCategoryId);
            itemToMove.put("last_modified", System.currentTimeMillis());

            JSONObject targetCategory = categoriesArray.getJSONObject(targetIndex);
            JSONArray targetItems = targetCategory.getJSONArray("items");
            targetItems.put(itemToMove);

            saveAndRefresh(context, jsonObject);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean addCategory(Context context, int categoryId, String name, String icon) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            JSONObject newCategory = new JSONObject();
            newCategory.put("id", categoryId);
            newCategory.put("name", name);
            newCategory.put("icon", icon);
            newCategory.put("is_pinned", false);
            newCategory.put("is_locked", false);
            newCategory.put("last_modified", System.currentTimeMillis());
            newCategory.put("items", new JSONArray());
            categoriesArray.put(newCategory);

            saveAndRefresh(context, jsonObject);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean editCategory(Context context, int categoryId, String name, String icon) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    categoryObj.put("name", name);
                    categoryObj.put("icon", icon);
                    categoryObj.put("last_modified", System.currentTimeMillis());
                    break;
                }
            }

            saveAndRefresh(context, jsonObject);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean deleteCategory(Context context, int categoryId) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    categoriesArray.remove(i);
                    break;
                }
            }

            saveAndRefresh(context, jsonObject);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void updateCategoryStatus(Context context, int categoryId, boolean isPinned, boolean isLocked) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    categoryObj.put("is_pinned", isPinned);
                    categoryObj.put("is_locked", isLocked);
                    categoryObj.put("last_modified", System.currentTimeMillis());
                    break;
                }
            }

            saveAndRefresh(context, jsonObject);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void updateItemStatus(Context context, int categoryId, int itemId, boolean isPinned, boolean isLocked) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    JSONArray itemsArray = categoryObj.getJSONArray("items");
                    for (int j = 0; j < itemsArray.length(); j++) {
                        JSONObject itemObj = itemsArray.getJSONObject(j);
                        if (itemObj.getInt("id") == itemId) {
                            itemObj.put("is_pinned", isPinned);
                            itemObj.put("is_locked", isLocked);
                            itemObj.put("last_modified", System.currentTimeMillis());
                            break;
                        }
                    }
                    break;
                }
            }

            saveAndRefresh(context, jsonObject);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static int getTotalNoteCount(Context context) {
        List<Category> categories = loadCategories(context);
        int totalNotes = 0;
        for (Category category : categories) {
            totalNotes += category.getItems().size();
        }
        return totalNotes;
    }

    public static int getTotalCategoryCount(Context context) {
        return loadCategories(context).size();
    }

    public static boolean updateCategoryName(Context context, int categoryId, String newName) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            String json;
            if (file.exists()) {
                InputStream is = context.openFileInput(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            } else {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                json = new String(buffer, "UTF-8");
            }

            JSONObject jsonObject = new JSONObject(json);
            JSONArray categoriesArray = jsonObject.getJSONArray("categories");

            for (int i = 0; i < categoriesArray.length(); i++) {
                JSONObject categoryObj = categoriesArray.getJSONObject(i);
                if (categoryObj.getInt("id") == categoryId) {
                    categoryObj.put("name", newName);
                    categoryObj.put("last_modified", System.currentTimeMillis());
                    break;
                }
            }

            saveAndRefresh(context, jsonObject);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static String mergeData(Context context, String remoteJson) {
        try {
            JSONObject localObj = new JSONObject(loadJsonFromInternalStorage(context));
            JSONObject remoteObj = new JSONObject(remoteJson);

            JSONArray localCats = localObj.getJSONArray("categories");
            JSONArray remoteCats = remoteObj.getJSONArray("categories");

            Map<Integer, JSONObject> mergedCatsMap = new HashMap<>();

            for (int i = 0; i < localCats.length(); i++) {
                JSONObject cat = localCats.getJSONObject(i);
                mergedCatsMap.put(cat.getInt("id"), cat);
            }

            for (int i = 0; i < remoteCats.length(); i++) {
                JSONObject remoteCat = remoteCats.getJSONObject(i);
                int id = remoteCat.getInt("id");
                if (mergedCatsMap.containsKey(id)) {
                    JSONObject localCat = mergedCatsMap.get(id);
                    long localMod = localCat.optLong("last_modified", 0);
                    long remoteMod = remoteCat.optLong("last_modified", 0);

                    if (remoteMod > localMod) {
                        JSONArray mergedItems = mergeItems(localCat.getJSONArray("items"), remoteCat.getJSONArray("items"));
                        remoteCat.put("items", mergedItems);
                        mergedCatsMap.put(id, remoteCat);
                    } else {
                        JSONArray mergedItems = mergeItems(localCat.getJSONArray("items"), remoteCat.getJSONArray("items"));
                        localCat.put("items", mergedItems);
                    }
                } else {
                    mergedCatsMap.put(id, remoteCat);
                }
            }

            JSONArray finalCats = new JSONArray();
            for (JSONObject cat : mergedCatsMap.values()) {
                finalCats.put(cat);
            }

            localObj.put("categories", finalCats);
            String result = localObj.toString();
            saveJsonToInternalStorage(context, result);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return remoteJson;
        }
    }

    private static JSONArray mergeItems(JSONArray localItems, JSONArray remoteItems) throws Exception {
        Map<Integer, JSONObject> mergedItemsMap = new HashMap<>();

        for (int i = 0; i < localItems.length(); i++) {
            JSONObject item = localItems.getJSONObject(i);
            mergedItemsMap.put(item.getInt("id"), item);
        }

        for (int i = 0; i < remoteItems.length(); i++) {
            JSONObject remoteItem = remoteItems.getJSONObject(i);
            int id = remoteItem.getInt("id");
            if (mergedItemsMap.containsKey(id)) {
                JSONObject localItem = mergedItemsMap.get(id);
                long localMod = localItem.optLong("last_modified", 0);
                long remoteMod = remoteItem.optLong("last_modified", 0);
                if (remoteMod > localMod) {
                    mergedItemsMap.put(id, remoteItem);
                }
            } else {
                mergedItemsMap.put(id, remoteItem);
            }
        }

        JSONArray result = new JSONArray();
        for (JSONObject item : mergedItemsMap.values()) {
            result.put(item);
        }
        return result;
    }

    private static String loadJsonFromInternalStorage(Context context) {
        try {
            File file = new File(context.getFilesDir(), JSON_FILE);
            if (!file.exists()) {
                InputStream is = context.getAssets().open(JSON_FILE);
                int size = is.available();
                byte[] buffer = new byte[size];
                is.read(buffer);
                is.close();
                return new String(buffer, "UTF-8");
            }
            InputStream is = context.openFileInput(JSON_FILE);
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            return new String(buffer, "UTF-8");
        } catch (Exception e) {
            return "{\"categories\":[]}";
        }
    }

    private static void saveJsonToInternalStorage(Context context, String json) {
        try {
            FileOutputStream fos = context.openFileOutput(JSON_FILE, Context.MODE_PRIVATE);
            fos.write(json.getBytes("UTF-8"));
            fos.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getCategoryName(Context context, int categoryId) {
        List<Category> categories = loadCategories(context);
        for (Category category : categories) {
            if (category.getId() == categoryId) {
                return category.getName();
            }
        }
        return "Unknown";
    }
}
