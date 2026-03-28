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

public class AddAlbumActivity extends AppCompatActivity {

    private TextInputEditText albumName, albumPrice, albumSinger, albumDesc, albumLink;
    private Spinner albumGenre;
    private Button addAlbumBtn;
    private Button pickCoverBtn;
    private ImageView coverPreview;
    private ProgressBar loadingPB;
    private DatabaseReference databaseReference;
    private String albumID;

    private Uri pickedCoverUri;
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
            setContentView(R.layout.activity_add_album);

            albumName = findViewById(R.id.idEdtAlbumName);
            albumPrice = findViewById(R.id.idEdtAlbumPrice);
            albumSinger = findViewById(R.id.idEdtSingerName);
            albumDesc = findViewById(R.id.idEdtAlbumDesc);
            albumGenre = findViewById(R.id.idEdtAlbumGenre);
            albumLink = findViewById(R.id.idEdtAlbumLink);
            addAlbumBtn = findViewById(R.id.idbtnAddAlbum);
            pickCoverBtn = findViewById(R.id.idBtnPickCover);
            coverPreview = findViewById(R.id.idIVAlbumCover);
            loadingPB = findViewById(R.id.idPBL);

            FirebaseDatabase firebaseDatabase = FirebaseDbHelper.getInstance();
            databaseReference = firebaseDatabase.getReference("Albums");

            pickCoverBtn.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

            addAlbumBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    String name = albumName.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) {
                        albumName.setError(getString(R.string.album_name_required));
                        albumName.requestFocus();
                        return;
                    }

                    loadingPB.setVisibility(View.VISIBLE);
                    addAlbumBtn.setEnabled(false);
                    pickCoverBtn.setEnabled(false);

                    String price = albumPrice.getText().toString();
                    String singer = albumSinger.getText().toString();
                    String desc = albumDesc.getText().toString();
                    String genre = albumGenre.getSelectedItem().toString();
                    String link = albumLink.getText().toString();
                    albumID = name;

                    if (pickedCoverUri != null) {
                        AlbumCoverStorage.uploadCover(pickedCoverUri, new AlbumCoverStorage.Callback() {
                            @Override
                            public void onSuccess(String downloadUrl) {
                                persistAlbum(name, desc, price, singer, downloadUrl, genre, link);
                            }

                            @Override
                            public void onFailure(@NonNull Exception e) {
                                loadingPB.setVisibility(View.GONE);
                                addAlbumBtn.setEnabled(true);
                                pickCoverBtn.setEnabled(true);
                                Toast.makeText(AddAlbumActivity.this,
                                        getString(R.string.cover_upload_failed, e.getMessage()),
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        persistAlbum(name, desc, price, singer, "", genre, link);
                    }
                }
            });
        });
    }

    private void persistAlbum(String name, String desc, String price, String singer,
                              String imageUrl, String genre, String link) {
        AlbumRVModal albumRVModal = new AlbumRVModal(name, desc, price, singer, imageUrl, genre, link, albumID);
        databaseReference.child(albumID).setValue(albumRVModal).addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                loadingPB.setVisibility(View.GONE);
                addAlbumBtn.setEnabled(true);
                pickCoverBtn.setEnabled(true);
                if (task.isSuccessful()) {
                    Toast.makeText(AddAlbumActivity.this, "Album Added ..", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(AddAlbumActivity.this, ListAlbums.class));
                    finish();
                } else {
                    Toast.makeText(AddAlbumActivity.this,
                            "Error: " + (task.getException() != null ? task.getException().getMessage() : "unknown"),
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
