package com.prashant.insta_copy;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.cloudinary.Transformation;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import de.hdodenhof.circleimageview.CircleImageView;

public class signin extends AppCompatActivity {
    TextView toLogin;
    EditText emailcreate, password, signname;
    Button create;
    CircleImageView chosenPic;
    String emailpattern = "[a-zA-Z0-9._-]+@[a-z]+\\.+[a-z]+";
    Uri imageURI;
    FirebaseAuth auth;
    FirebaseDatabase database;
    String imageurl;
    DatabaseReference reference;

    private ActivityResultLauncher<Intent> selectImageLauncher;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signin);

        Map config = new HashMap();
        config.put("cloud_name", "dtzsk95mv");  // Replace with your cloud name
        config.put("api_key", "711989735137186");        // Replace with your API key
        config.put("api_secret", "FqOh1ORu6j0BAdr0YGL6zHQM9X4");  // Replace with your API secret

        MediaManager.init(signin.this, config);

        create = findViewById(R.id.signinbtn);
        toLogin = findViewById(R.id.tologin);
        emailcreate = findViewById(R.id.signemail);
        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        signname = findViewById(R.id.signname);
        password = findViewById(R.id.signinpass);
        chosenPic = findViewById(R.id.choosepic);

        create.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String email = emailcreate.getText().toString();
                String pass = password.getText().toString();
                String name = signname.getText().toString();

                if (TextUtils.isEmpty(email) || TextUtils.isEmpty(pass) || TextUtils.isEmpty(name)) {
                    Toast.makeText(signin.this, "Enter The Spaces", Toast.LENGTH_SHORT).show();
                } else if (!email.matches(emailpattern)) {
                    Toast.makeText(signin.this, "Enter Email In Valid Format", Toast.LENGTH_SHORT).show();
                } else if (name.length() > 15) {
                    signname.setError("Name Can't Get Over 15 Char");
                } else if (pass.length() < 6) {
                    password.setError("Must Be Greater Than 6 Char");
                } else {
                    uploadImageToCloudinaryAndSignUp(name, email, pass);
                }
            }
        });

        // Initialize the ActivityResultLauncher
        selectImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        imageURI = result.getData().getData();
                        chosenPic.setImageURI(imageURI);
                    }
                });

        chosenPic.setOnClickListener(view -> {
            Intent intent = new Intent();
            intent.setType("image/*");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            selectImageLauncher.launch(Intent.createChooser(intent, "Select Image"));
        });

        toLogin.setOnClickListener(view -> {
            startActivity(new Intent(signin.this, Login.class));
        });
    }

    private void uploadImageToCloudinaryAndSignUp(String name, String email, String pass) {
        if (imageURI != null) {
            MediaManager.get().upload(imageURI)
                    .callback(new UploadCallback() {
                        @Override
                        public void onStart(String requestId) {
                            // Called when the upload starts
                        }

                        @Override
                        public void onProgress(String requestId, long bytes, long totalBytes) {
                            // Progress callback for the upload
                        }

                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            imageurl = Objects.requireNonNull(resultData.get("url")).toString().replace("http","https");
                            createFirebaseUser(name, email, pass, imageurl);
                        }

                        @Override
                        public void onError(String requestId, ErrorInfo error) {
                            Toast.makeText(signin.this, "Image upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onReschedule(String requestId, ErrorInfo error) {
                            // Reschedule callback
                        }
                    }).dispatch();
        } else {
            // If no image selected, proceed with the sign-up without image URL
            createFirebaseUser(name, email, pass, "https://res.cloudinary.com/dtzsk95mv/image/upload/v1731658731/xg6hudch8otisocaiezn.png");
        }
    }

    private void createFirebaseUser(String name, String email, String pass, @Nullable String imageurl) {
        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(@NonNull Task<AuthResult> task) {
                if (task.isSuccessful()) {
                    String id = task.getResult().getUser().getUid();
                    users newuser = new users(id, name, email, pass, "", imageurl,"");
                    reference = database.getReference().child("users").child(id);
                    reference.setValue(newuser).addOnCompleteListener(new OnCompleteListener<Void>() {
                        @Override
                        public void onComplete(@NonNull Task<Void> task) {
                            if (task.isSuccessful()) {
                                Intent intent = new Intent(signin.this, availableuser.class);
                                startActivity(intent);
                                finish();
                            }
                        }
                    });
                }
            }
        });
    }
}
