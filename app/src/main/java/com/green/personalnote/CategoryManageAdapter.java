package com.green.personalnote;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.green.personalnote.databinding.DialogItemCategoryManagedBinding;

import java.util.List;

public class CategoryManageAdapter extends RecyclerView.Adapter<CategoryManageAdapter.CategoryViewHolder> {
    private final List<Category> categories;
    private OnCategoryManageListener listener;

    public interface OnCategoryManageListener {
        void onViewCategory(Category category);

        void onEditCategory(Category category);

        void onDeleteCategory(Category category);
    }

    public CategoryManageAdapter(List<Category> categories, OnCategoryManageListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    public void setOnCategoryManageListener(OnCategoryManageListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        DialogItemCategoryManagedBinding binding = DialogItemCategoryManagedBinding
                .inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new CategoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        holder.bind(categories.get(position));
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    class CategoryViewHolder extends RecyclerView.ViewHolder {
        private final DialogItemCategoryManagedBinding binding;

        CategoryViewHolder(DialogItemCategoryManagedBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Category category) {
            binding.categoryName.setText(category.getName());
            binding.categoryName.setOnClickListener(v -> listener.onViewCategory(category));
            binding.editCategoryButton.setOnClickListener(v -> listener.onEditCategory(category));
            binding.deleteCategoryButton.setOnClickListener(v -> listener.onDeleteCategory(category));
            binding.itemInCategory.setText(String.valueOf(category.getItems().size()));
        }
    }
}
