package com.green.personalnote;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.green.personalnote.databinding.ItemCategoryPositionBinding;

import java.util.ArrayList;
import java.util.List;

public class CategoryPositionAdapter extends RecyclerView.Adapter<CategoryPositionAdapter.ViewHolder> {
    private final List<Category> categories;

    public CategoryPositionAdapter(List<Category> categories) {
        this.categories = new ArrayList<>(categories);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryPositionBinding binding = ItemCategoryPositionBinding
                .inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category category = categories.get(position);
        holder.binding.categoryName.setText(category.getName());
        holder.binding.itemInCategory.setText(String.valueOf(category.getItems().size()));
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ItemCategoryPositionBinding binding;

        public ViewHolder(ItemCategoryPositionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
