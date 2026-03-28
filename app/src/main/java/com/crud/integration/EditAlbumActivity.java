package com.crud.integration;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.squareup.picasso.Picasso;

public class EditAlbumActivity extends AppCompatActivity {

    private TextInputEditText albumName, albumPrice, albumSinger, albumDesc, albumLink;
    private Button updateAlbumBtn, deleteAlbumBtn;
    private Button pickCoverBtn;
    private ImageView coverPreview;
    private Spinner albumGenre;
    private ProgressBar loadingPB;
    private DatabaseReference databaseReference;
    private String albumID;
    private AlbumRVModal albumRVModal;

    private Uri pickedCoverUri;
    private String currentCoverUrl;
    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                pickedCoverUri = uri;
                if (coverPreview != null) {
                    coverPreview.setImageURI(uri);
                }
            }
        });

        UserProfileHelper.runIfAdmin(this, () -> {
            setContentView(R.layout.activity_edit_album);

            FirebaseDatabase firebaseDatabase = FirebaseDbHelper.getInstance();
            albumName = findViewById(R.id.idEdtAlbumName);
            albumPrice = findViewById(R.id.idEdtAlbumPrice);
            albumSinger = findViewById(R.id.idEdtSingerName);
            albumDesc = findViewById(R.id.idEdtAlbumDesc);
            albumGenre = findViewById(R.id.idEdtAlbumGenre);
            albumLink = findViewById(R.id.idEdtAlbumLink);
            updateAlbumBtn = findViewById(R.id.idbtnUpdateAlbum);
            deleteAlbumBtn = findViewById(R.id.idbtnDeleteAlbum);
            pickCoverBtn = findViewById(R.id.idBtnPickCover);
            coverPreview = findViewById(R.id.idIVAlbumCover);
            loadingPB = findViewById(R.id.idPBL);

            albumRVModal = getIntent().getParcelableExtra("album");
            if (albumRVModal == null) {
                finish();
                return;
            }
            albumName.setText(albumRVModal.getAlbumName());
            albumPrice.setText(albumRVModal.getAlbumPrice());
            albumSinger.setText(albumRVModal.getAlbumSinger());
            albumDesc.setText(albumRVModal.getAlbumDesc());
            albumLink.setText(albumRVModal.getAlbumLink());
            albumID = albumRVModal.getAlbumID();
            currentCoverUrl = albumRVModal.getAlbumImg() != null ? albumRVModal.getAlbumImg() : "";
            if (!TextUtils.isEmpty(currentCoverUrl)) {
                Picasso.get().load(currentCoverUrl).into(coverPreview);
            }
            databaseReference = firebaseDatabase.getReference("Albums").child(albumID);

            pickCoverBtn.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

            updateAlbumBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    String name = albumName.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) {
                        albumName.setError(getString(R.string.album_name_required));
                        albumName.requestFocus();
                        return;
                    }

                    loadingPB.setVisibility(View.VISIBLE);
                    updateAlbumBtn.setEnabled(false);
                    deleteAlbumBtn.setEnabled(false);
                    pickCoverBtn.setEnabled(false);

                    String price = albumPrice.getText().toString();
                    String singer = albumSinger.getText().toString();
                    String desc = albumDesc.getText().toString();
                    String genre = albumGenre.getSelectedItem().toString();
                    String link = albumLink.getText().toString();

                    if (pickedCoverUri != null) {
                        AlbumCoverStorage.uploadCover(pickedCoverUri, new AlbumCoverStorage.Callback() {
                            @Override
                            public void onSuccess(String downloadUrl) {
                                persistAlbum(name, desc, price, singer, downloadUrl, genre, link);
                            }

                            @Override
                            public void onFailure(@NonNull Exception e) {
                                loadingPB.setVisibility(View.GONE);
                                updateAlbumBtn.setEnabled(true);
                                deleteAlbumBtn.setEnabled(true);
                                pickCoverBtn.setEnabled(true);
                                Toast.makeText(EditAlbumActivity.this,
                                        getString(R.string.cover_upload_failed, e.getMessage()),
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        persistAlbum(name, desc, price, singer, currentCoverUrl, genre, link);
                    }
                }
            });

            deleteAlbumBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    deleteAlbum();
                }
            });
        });
    }

    private void persistAlbum(String name, String desc, String price, String singer,
                              String imageUrl, String genre, String link) {
        AlbumRVModal album = new AlbumRVModal(name, desc, price, singer, imageUrl, genre, link, albumID);
        databaseReference.setValue(album).addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                loadingPB.setVisibility(View.GONE);
                updateAlbumBtn.setEnabled(true);
                deleteAlbumBtn.setEnabled(true);
                pickCoverBtn.setEnabled(true);
                if (task.isSuccessful()) {
                    Toast.makeText(EditAlbumActivity.this, "Album updated", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(EditAlbumActivity.this, ListAlbums.class));
                    finish();
                } else {
                    Toast.makeText(EditAlbumActivity.this,
                            "Fail to update: " + (task.getException() != null ? task.getException().getMessage() : ""),
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void deleteAlbum() {
        databaseReference.removeValue();
        Toast.makeText(this, "Album deleted ..", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(EditAlbumActivity.this, ListAlbums.class));
        finish();
    }
}
