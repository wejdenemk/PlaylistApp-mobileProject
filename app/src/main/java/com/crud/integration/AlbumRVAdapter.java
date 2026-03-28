package com.crud.integration;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class AlbumRVAdapter extends RecyclerView.Adapter<AlbumRVAdapter.ViewHolder> {

    private final ArrayList<AlbumRVModal> albumRVModalArrayList;
    private final Context context;
    int lastPos = -1;
    private final AlbumClickInterface albumClickInterface;
    private final FavoriteClickInterface favoriteClickInterface;
    private final Set<String> favoriteAlbumIds = new HashSet<>();
    // Add this field at the top of the class (with the other fields)
    private boolean favoritesEnabled = true;

    // Add this method (alongside setFavoriteAlbumIds)
    public void setFavoritesEnabled(boolean enabled) {
        this.favoritesEnabled = enabled;
        notifyDataSetChanged();
    }

    public AlbumRVAdapter(ArrayList<AlbumRVModal> albumRVModalArrayList, Context context,
                          AlbumClickInterface albumClickInterface,
                          FavoriteClickInterface favoriteClickInterface) {
        this.albumRVModalArrayList = albumRVModalArrayList;
        this.context = context;
        this.albumClickInterface = albumClickInterface;
        this.favoriteClickInterface = favoriteClickInterface;
    }

    public void setFavoriteAlbumIds(Set<String> ids) {
        favoriteAlbumIds.clear();
        if (ids != null) {
            favoriteAlbumIds.addAll(ids);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlbumRVAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.album_rv_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlbumRVAdapter.ViewHolder holder, int position) {
        AlbumRVModal albumRVModal = albumRVModalArrayList.get(holder.getAdapterPosition());
        holder.albumNameTV.setText(albumRVModal.getAlbumName());
        holder.albumPriceTV.setText(albumRVModal.getAlbumPrice() + " Min");
        Picasso.get().load(albumRVModal.getAlbumImg()).into(holder.albumTV);
        setAnimation(holder.itemView, holder.getAdapterPosition());

        if (favoritesEnabled) {
            holder.favoriteBtn.setVisibility(View.VISIBLE);
            boolean fav = albumRVModal.getAlbumID() != null
                    && favoriteAlbumIds.contains(albumRVModal.getAlbumID());
            holder.favoriteBtn.setImageResource(fav
                    ? android.R.drawable.star_big_on
                    : android.R.drawable.star_big_off);
            holder.favoriteBtn.setOnClickListener(v -> {
                if (favoriteClickInterface != null) {
                    favoriteClickInterface.onFavoriteClick(holder.getAdapterPosition());
                }
            });
        } else {
            holder.favoriteBtn.setVisibility(View.GONE);
            holder.favoriteBtn.setOnClickListener(null);
        }

        holder.itemView.setOnClickListener(view ->
                albumClickInterface.onAlbumClick(holder.getAdapterPosition()));
    }

    private void setAnimation(View itemView, int position) {
        if (position > lastPos) {
            Animation animation = AnimationUtils.loadAnimation(context, android.R.anim.slide_in_left);
            itemView.setAnimation(animation);
            lastPos = position;
        }
    }

    @Override
    public int getItemCount() {
        return albumRVModalArrayList.size();
    }

    public interface AlbumClickInterface {
        void onAlbumClick(int position);
    }

    public interface FavoriteClickInterface {
        void onFavoriteClick(int position);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView albumNameTV;
        private final TextView albumPriceTV;
        private final ImageView albumTV;
        private final ImageButton favoriteBtn;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            albumNameTV = itemView.findViewById(R.id.idTVAlbumName);
            albumPriceTV = itemView.findViewById(R.id.idTVPrice);
            albumTV = itemView.findViewById(R.id.idIVAlbum);
            favoriteBtn = itemView.findViewById(R.id.idBtnFavorite);
        }
    }
}
