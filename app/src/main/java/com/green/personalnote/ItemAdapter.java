package com.green.personalnote;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.green.personalnote.databinding.ItemNotesBinding;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {
    private final List<Item> items;
    private final Context context;
    private float titleFontSize;
    private float descFontSize;
    private final int gridColumnCount;
    private float cornerRadius;
    private float strokeWidthDp;
    public final Set<Integer> selectedItemIds = new HashSet<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Item item);

        void onItemLongClick(Item item);
    }

    public ItemAdapter(List<Item> items, Context context,
            OnItemClickListener listener) {
        this.items = items;
        this.context = context;
        this.listener = listener;
        SharedPreferences prefs = context.getSharedPreferences("font_prefs", Context.MODE_PRIVATE);
        this.titleFontSize = prefs.getFloat("title_font_size", 16f);
        this.descFontSize = prefs.getFloat("desc_font_size", 16f);
        this.gridColumnCount = prefs.getInt("grid_column_count", 1);
        this.cornerRadius = prefs.getFloat("corner_radius", 8f);
        this.strokeWidthDp = prefs.getFloat("item_stroke_width", 0.6f);
    }

    public void updateCornerRadius(float newRadius) {
        this.cornerRadius = newRadius;
        notifyDataSetChanged();
    }

    public void updateStrokeWidth(float dp) {
        this.strokeWidthDp = dp;
        notifyDataSetChanged();
    }

    public void updateTitleFontSize(float newSize) {
        this.titleFontSize = newSize;
        notifyDataSetChanged();
    }

    public void updateDescFontSize(float newSize) {
        this.descFontSize = newSize;
        notifyDataSetChanged();
    }

    public Set<Integer> getSelectedItemIds() {
        return selectedItemIds;
    }

    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotesBinding binding = ItemNotesBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ItemViewHolder(binding, context);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ItemViewHolder extends RecyclerView.ViewHolder {
        final ItemNotesBinding binding;
        final Context context;
        private GradientDrawable overlayDrawable;

        ItemViewHolder(ItemNotesBinding binding, Context context) {
            super(binding.getRoot());
            this.binding = binding;
            this.context = context;
            this.overlayDrawable = new GradientDrawable();
        }

        void bind(Item item) {
            binding.textTitle.setText(item.getTitle());
            binding.textTitle.setTextSize(titleFontSize);
            binding.textDateTime.setText(item.getDateTime());

            if (binding.getRoot() instanceof MaterialCardView) {
                binding.getRoot().setRadius(cornerRadius);
                binding.getRoot().setStrokeWidth(dpToPx(strokeWidthDp));
            }

            boolean hasDescription = !TextUtils.isEmpty(item.getDescription());
            binding.textDescription.setVisibility(hasDescription ? View.VISIBLE : View.GONE);
            //binding.imageCategoryIcon.setVisibility(gridColumnCount == 1 ? View.VISIBLE : View.GONE);

            if (hasDescription) {
                binding.textDescription.setText(item.getDescription());
                binding.textDescription.setTextSize(descFontSize);
            }

            binding.selectionIndicator.setVisibility(selectedItemIds.contains(item.getId()) ? View.VISIBLE : View.GONE);
            binding.pinIconOverlay.setVisibility(item.isPinned() ? View.VISIBLE : View.GONE);
            binding.lockIconOverlay.setVisibility(item.isLocked() ? View.VISIBLE : View.GONE);
            //binding.imageCategoryIcon.setImageResource(R.drawable.ic_arrow_right);

            if (item.isLocked()) {
                binding.lockIconOverlay.setImageResource(R.drawable.ic_lock);
                overlayDrawable.setColor(ContextCompat.getColor(context, R.color.lock_overlay_color));
                overlayDrawable.setCornerRadius(cornerRadius);
                binding.getRoot().setBackground(overlayDrawable);
                binding.lockIconOverlay.setColorFilter(Color.WHITE);
                if (item.isPinned()) {
                    binding.pinIconOverlay.setImageResource(R.drawable.ic_pin);
                    binding.pinIconOverlay.setColorFilter(Color.WHITE);
                }
            } else if (item.isPinned()) {
                binding.pinIconOverlay.setImageResource(R.drawable.ic_pin);
                binding.pinIconOverlay.setColorFilter(null);
                binding.getRoot().setBackground(null);
                binding.lockIconOverlay.setColorFilter(null);
            } else {
                //binding.imageCategoryIcon.setImageResource(R.drawable.ic_arrow_right);
                binding.getRoot().setBackground(null);
                binding.pinIconOverlay.setColorFilter(null);
                binding.lockIconOverlay.setColorFilter(null);
            }

            binding.getRoot().setOnClickListener(v -> listener.onItemClick(item));
            binding.getRoot().setOnLongClickListener(v -> {
                listener.onItemLongClick(item);
                return true;
            });
        }

        private int dpToPx(float dp) {
            float density = context.getResources().getDisplayMetrics().density;
            return Math.round(dp * density);
        }
    }
}