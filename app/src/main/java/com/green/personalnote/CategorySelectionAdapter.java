package com.green.personalnote;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.green.personalnote.databinding.ItemCategorySelectionBinding;

import java.util.List;

public class CategorySelectionAdapter extends RecyclerView.Adapter<CategorySelectionAdapter.CategoryViewHolder> {
    private final List<Category> categories;
    private final OnCategoryClickListener listener;

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
    }

    public CategorySelectionAdapter(List<Category> categories, OnCategoryClickListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategorySelectionBinding binding = ItemCategorySelectionBinding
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
        private final ItemCategorySelectionBinding binding;

        CategoryViewHolder(ItemCategorySelectionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Category category) {
            binding.textCategoryName.setText(category.getName());
            binding.totalNote.setText(String.valueOf(category.getNoteCount()));

            int resId = binding.getRoot().getContext().getResources().getIdentifier(
                    category.getIcon(), "drawable", binding.getRoot().getContext().getPackageName());

            if (category.isLocked()) {
                binding.imageCategoryIcon.setImageResource(R.drawable.ic_lock);
                binding.imageCategoryIcon
                        .setColorFilter(ContextCompat.getColor(binding.getRoot().getContext(), R.color.main_color));
            } else if (category.isPinned()) {
                binding.imageCategoryIcon.setImageResource(R.drawable.ic_pin);
                binding.imageCategoryIcon
                        .setColorFilter(ContextCompat.getColor(binding.getRoot().getContext(), R.color.main_color));
            } else {
                binding.imageCategoryIcon.setImageResource(resId != 0 ? resId : R.drawable.ic_add_category);
                binding.imageCategoryIcon
                        .setColorFilter(ContextCompat.getColor(binding.getRoot().getContext(), R.color.main_color));
            }

            binding.getRoot().setOnClickListener(v -> listener.onCategoryClick(category));
        }
    }
}
