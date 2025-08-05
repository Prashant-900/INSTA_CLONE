package com.prashant.insta_copy;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;

import java.util.HashMap;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class profile extends AppCompatActivity {
    private EditText setName, setStatus, setBio;
    private FirebaseAuth auth;
    private ImageView back, save;
    private Uri imageURI;
    private String imageUrl = "";
    private FirebaseDatabase database;
    private CircleImageView profilePhoto;
    private ActivityResultLauncher<Intent> selectImageLauncher;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Initialize views
        setBio = findViewById(R.id.setbio);
        setName = findViewById(R.id.setname);
        setStatus = findViewById(R.id.setstatus);
        profilePhoto = findViewById(R.id.profile_photo);
        back = findViewById(R.id.profileback);
        save = findViewById(R.id.saveprofile);

        // Firebase initialization
        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();

        // Get data from intent
        String userId = getIntent().getStringExtra("userid");
        String profilePic = getIntent().getStringExtra("profilepic");

        // Validate user ID
        if (userId == null) {
            Toast.makeText(this, "User ID is missing!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Fetch user data from Firebase
        fetchUserData(userId, profilePic);

        // Set up image picker
        selectImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        imageURI = result.getData().getData();
                        profilePhoto.setImageURI(imageURI);
                    }
                });

        profilePhoto.setOnClickListener(view -> {
            if (userId.equals(auth.getUid())) { // Allow changing the image only for the current user
                Intent intent = new Intent();
                intent.setType("image/*");
                intent.setAction(Intent.ACTION_GET_CONTENT);
                selectImageLauncher.launch(Intent.createChooser(intent, "Select Image"));
            }
        });

        back.setOnClickListener(view -> onBackPressed());

        save.setOnClickListener(view -> {
            if (userId.equals(auth.getUid())) { // Allow saving only for the current user
                String updatedName = setName.getText().toString().trim();
                String updatedStatus = setStatus.getText().toString().trim();
                String updatedBio = setBio.getText().toString().trim();

                if (TextUtils.isEmpty(updatedName)) {
                    Toast.makeText(profile.this, "Please enter a name", Toast.LENGTH_SHORT).show();
                } else {
                    uploadImageAndSaveProfile(userId, updatedName, updatedStatus, updatedBio);
                }
            }
        });
    }

    private void fetchUserData(String userId, String profilePic) {
        database.getReference().child("users").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("name").getValue(String.class);
                    String status = snapshot.child("status").getValue(String.class);
                    String bio = snapshot.child("bio").getValue(String.class);
                    setupProfileFields(name, status, profilePic, bio, userId.equals(auth.getUid()));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(profile.this, "Error loading profile", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupProfileFields(String name, String status, String profilePic, String bio, boolean isEditable) {
        setName.setText(name);
        setStatus.setText(!TextUtils.isEmpty(status) ? status : "No Status");
        setBio.setText(!TextUtils.isEmpty(bio) ? bio : "No Bio");

        if (profilePic != null && !profilePic.isEmpty()) {
            Picasso.get().load(profilePic).into(profilePhoto);
        } else {
            profilePhoto.setImageResource(R.drawable.profile); // Default profile picture
        }

        setName.setFocusable(isEditable);
        setName.setFocusableInTouchMode(isEditable);
        setStatus.setFocusable(isEditable);
        setStatus.setFocusableInTouchMode(isEditable);
        setBio.setFocusable(isEditable);
        setBio.setFocusableInTouchMode(isEditable);

        back.setVisibility(isEditable ? View.VISIBLE : View.GONE);
        save.setVisibility(isEditable ? View.VISIBLE : View.GONE);
    }

    private void uploadImageAndSaveProfile(String userId, String name, String status, String bio) {
        if (imageURI != null) {
            MediaManager.get().upload(imageURI).callback(new UploadCallback() {
                @Override
                public void onSuccess(String requestId, Map resultData) {
                    imageUrl = resultData.get("url").toString().replace("http", "https");
                    saveProfileToFirebase(userId, name, status, bio, imageUrl);
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    Toast.makeText(profile.this, "Image upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onStart(String requestId) {}
                @Override
                public void onProgress(String requestId, long bytes, long totalBytes) {}
                @Override
                public void onReschedule(String requestId, ErrorInfo error) {}
            }).dispatch();
        } else {
            saveProfileToFirebase(userId, name, status, bio, imageUrl);
        }
    }

    private void saveProfileToFirebase(String userId, String name, String status, String bio, String imageUrl) {
        DatabaseReference reference = database.getReference().child("users").child(userId);

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("status", status);
        updates.put("bio", bio);
        if (!TextUtils.isEmpty(imageUrl)) {
            updates.put("imageurl", imageUrl);
        }

        reference.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(profile.this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(profile.this, availableuser.class));
                finish();
            } else {
                Toast.makeText(profile.this, "Failed to update profile", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

