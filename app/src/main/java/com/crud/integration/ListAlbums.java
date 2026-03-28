package com.crud.integration;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class ListAlbums extends AppCompatActivity
        implements AlbumRVAdapter.AlbumClickInterface, AlbumRVAdapter.FavoriteClickInterface {

    private RecyclerView albumRV;
    private ProgressBar loadingPB;
    private FloatingActionButton addFAB;
    private View emptyStateContainer;
    private DatabaseReference databaseReference;
    private ArrayList<AlbumRVModal> albumRVModalArrayList;
    private AlbumRVAdapter albumRVAdapter;
    private FirebaseAuth mAuth;

    private ValueEventListener albumsValueListener;
    private DatabaseReference favoritesRef;
    private ValueEventListener favoritesValueListener;
    private DatabaseReference roleRef;
    private ValueEventListener roleValueListener;
    private final Set<String> favoriteAlbumIds = new HashSet<>();

    private boolean isAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_albums);
        albumRV = findViewById(R.id.idRVAlbums);
        loadingPB = findViewById(R.id.idPBLoading);
        addFAB = findViewById(R.id.idAddFAB);
        emptyStateContainer = findViewById(R.id.idLayoutAlbumEmptyState);
        databaseReference = FirebaseDbHelper.getInstance().getReference("Albums");
        albumRVModalArrayList = new ArrayList<>();

        mAuth = FirebaseAuth.getInstance();
        albumRVAdapter = new AlbumRVAdapter(albumRVModalArrayList, this, this, this);
        albumRV.setLayoutManager(new LinearLayoutManager(this));
        albumRV.setAdapter(albumRVAdapter);

        addFAB.setOnClickListener(view ->
                startActivity(new Intent(ListAlbums.this, AddAlbumActivity.class)));

        attachRoleListener();
        getAllAlbums();
    }

    private void attachRoleListener() {
        detachRoleListener();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            isAdmin = false;
            addFAB.setVisibility(View.GONE);
            albumRVAdapter.setFavoritesEnabled(true);
            attachFavoritesListenerForCurrentUser();
            return;
        }
        roleRef = FirebaseDbHelper.getInstance().getReference("users").child(user.getUid()).child("role");
        roleValueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                isAdmin = UserRoles.isAdmin(UserRoles.normalize(snapshot.getValue(String.class)));
                addFAB.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
                albumRVAdapter.setFavoritesEnabled(!isAdmin);
                if (isAdmin) {
                    detachFavoritesListener();
                    albumRVAdapter.setFavoriteAlbumIds(new HashSet<>());
                } else {
                    attachFavoritesListenerForCurrentUser();
                }
                invalidateOptionsMenu();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                isAdmin = false;
                addFAB.setVisibility(View.GONE);
                albumRVAdapter.setFavoritesEnabled(true);
                attachFavoritesListenerForCurrentUser();
                invalidateOptionsMenu();
            }
        };
        roleRef.addValueEventListener(roleValueListener);
    }

    private void detachRoleListener() {
        if (roleRef != null && roleValueListener != null) {
            roleRef.removeEventListener(roleValueListener);
        }
        roleRef = null;
        roleValueListener = null;
    }

    private void attachFavoritesListenerForCurrentUser() {
        detachFavoritesListener();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            return;
        }
        favoritesRef = FirebaseDbHelper.getInstance().getReference("favorites").child(user.getUid());
        favoritesValueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                favoriteAlbumIds.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String key = child.getKey();
                    if (key != null) {
                        favoriteAlbumIds.add(key);
                    }
                }
                albumRVAdapter.setFavoriteAlbumIds(new HashSet<>(favoriteAlbumIds));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // ignore
            }
        };
        favoritesRef.addValueEventListener(favoritesValueListener);
    }

    private void detachFavoritesListener() {
        if (favoritesRef != null && favoritesValueListener != null) {
            favoritesRef.removeEventListener(favoritesValueListener);
        }
        favoritesRef = null;
        favoritesValueListener = null;
    }

    private void getAllAlbums() {
        if (albumsValueListener != null) {
            databaseReference.removeEventListener(albumsValueListener);
        }
        loadingPB.setVisibility(View.VISIBLE);
        if (emptyStateContainer != null) {
            emptyStateContainer.setVisibility(View.GONE);
        }
        albumRV.setVisibility(View.VISIBLE);
        albumRVModalArrayList.clear();
        albumRVAdapter.notifyDataSetChanged();
        albumsValueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                loadingPB.setVisibility(View.GONE);
                albumRVModalArrayList.clear();
                for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                    AlbumRVModal album = childSnapshot.getValue(AlbumRVModal.class);
                    if (album != null) {
                        albumRVModalArrayList.add(album);
                    }
                }
                albumRVAdapter.notifyDataSetChanged();
                updateEmptyState();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadingPB.setVisibility(View.GONE);
                updateEmptyState();
                Toast.makeText(ListAlbums.this, getString(R.string.albums_load_failed, error.getMessage()), Toast.LENGTH_SHORT).show();
            }
        };
        databaseReference.addValueEventListener(albumsValueListener);
    }

    private void updateEmptyState() {
        boolean empty = albumRVModalArrayList.isEmpty();
        if (emptyStateContainer != null) {
            emptyStateContainer.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
        albumRV.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (albumsValueListener != null) {
            databaseReference.removeEventListener(albumsValueListener);
            albumsValueListener = null;
        }
        detachFavoritesListener();
        detachRoleListener();
    }

    @Override
    public void onAlbumClick(int position) {
        displayBottomSheet(albumRVModalArrayList.get(position));
    }

    @Override
    public void onFavoriteClick(int position) {
        if (isAdmin) {
            return;
        }
        AlbumRVModal album = albumRVModalArrayList.get(position);
        if (album.getAlbumID() != null) {
            toggleFavorite(album.getAlbumID());
        }
    }

    private void toggleFavorite(@NonNull String albumId) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || isAdmin) {
            return;
        }
        DatabaseReference ref = FirebaseDbHelper.getInstance().getReference("favorites")
                .child(user.getUid()).child(albumId);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    ref.removeValue();
                } else {
                    ref.setValue(true);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ListAlbums.this, R.string.favorite_update_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayBottomSheet(AlbumRVModal albumRVModal) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View layout = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_dialog, null);
        bottomSheetDialog.setContentView(layout);
        bottomSheetDialog.setCancelable(true);
        bottomSheetDialog.setCanceledOnTouchOutside(true);
        bottomSheetDialog.show();

        TextView albumName = layout.findViewById(R.id.idTVAlbumName);
        TextView albumDesc = layout.findViewById(R.id.idTVDesc);
        TextView albumSinger = layout.findViewById(R.id.idTVSinger);
        TextView albumGenre = layout.findViewById(R.id.idTVGenre);
        ImageView albumImg = layout.findViewById(R.id.idIVAlbum);
        Button editBtn = layout.findViewById(R.id.idBtnEdit);
        Button favoriteBtn = layout.findViewById(R.id.idBtnFavorite);
        Button viewDetailsBtn = layout.findViewById(R.id.idBtnViewDetails);

        albumName.setText(albumRVModal.getAlbumName());
        albumDesc.setText(albumRVModal.getAlbumDesc());
        albumSinger.setText("By " + albumRVModal.getAlbumSinger());
        albumGenre.setText(albumRVModal.getAlbumGenre());
        Picasso.get().load(albumRVModal.getAlbumImg()).into(albumImg);

        editBtn.setVisibility(isAdmin ? View.VISIBLE : View.GONE);

        String aid = albumRVModal.getAlbumID();
        if (isAdmin) {
            favoriteBtn.setVisibility(View.GONE);
        } else {
            favoriteBtn.setVisibility(View.VISIBLE);
            boolean fav = aid != null && favoriteAlbumIds.contains(aid);
            favoriteBtn.setText(fav ? getString(R.string.remove_from_favorites) : getString(R.string.add_to_favorites));
            favoriteBtn.setOnClickListener(view -> {
                if (aid != null) {
                    toggleFavorite(aid);
                }
                bottomSheetDialog.dismiss();
            });
        }

        editBtn.setOnClickListener(view -> {
            Intent i = new Intent(ListAlbums.this, EditAlbumActivity.class);
            i.putExtra("album", albumRVModal);
            startActivity(i);
        });

        viewDetailsBtn.setOnClickListener(view -> {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setData(Uri.parse(albumRVModal.getAlbumLink()));
            startActivity(i);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }


    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.idLogOut) {
            Toast.makeText(this, "User Logged Out..", Toast.LENGTH_SHORT).show();
            mAuth.signOut();
            startActivity(new Intent(ListAlbums.this, LoginActivity.class));
            this.finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
