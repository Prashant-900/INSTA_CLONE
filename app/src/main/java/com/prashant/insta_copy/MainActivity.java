package com.prashant.insta_copy;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import de.hdodenhof.circleimageview.CircleImageView;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_CODE = 101;

    EditText text;
    private String audioFilePath;
    FirebaseAuth auth;
    FirebaseDatabase database;
    chat_adapter adapter;
    LinearLayout namelayout;
    ArrayList<chatmodel> arrayList;
    Uri sendimage;
    String receiverid, senderid, senderroom, recieverroom;
    TextView username, userstatus, sendtext;
    CircleImageView userpic;
    MediaRecorder mediaRecorder;
    ImageView back, mic, selectimage, camera;
    RecyclerView chatrecycleview;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Set status bar color and icons
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.BLACK);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(0); // Ensure white icons
        }

        // Check Permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ||
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, PERMISSION_CODE);
            }
        }

        // Initialize Views
        namelayout=findViewById(R.id.namelayout);
        back = findViewById(R.id.back);
        userpic = findViewById(R.id.userpic);
        username = findViewById(R.id.textView);
        userstatus = findViewById(R.id.textView2);
        text = findViewById(R.id.text);
        chatrecycleview = findViewById(R.id.chatrecycleview);
        mic = findViewById(R.id.mic);
        selectimage = findViewById(R.id.selectimage);
        sendtext = findViewById(R.id.sendtext);
        camera = findViewById(R.id.camera);

        // Firebase Initialization
        auth = FirebaseAuth.getInstance();
        senderid = auth.getCurrentUser().getUid();
        receiverid = getIntent().getStringExtra("userid");
        senderroom = senderid + receiverid;
        recieverroom = receiverid + senderid;

        // Get user info from intent
        String name = getIntent().getStringExtra("name");
        String status = getIntent().getStringExtra("status");
        String pic = getIntent().getStringExtra("imageurl");

        username.setText(name);
        userstatus.setText(status);

        if (!TextUtils.isEmpty(pic)) {
            Picasso.get().load(pic).into(userpic);
        }

        // To Profile
        View.OnClickListener sharedclicklistener = view -> {
            Intent intent=new Intent(MainActivity.this,profile.class);
            intent.putExtra("profilepic",pic);
            intent.putExtra("username",name);
            intent.putExtra("userid",receiverid);
            intent.putExtra("userstaus",status);
            startActivity(intent);
        };

        namelayout.setOnClickListener(sharedclicklistener);
        userpic.setOnClickListener(sharedclicklistener);


        // Initialize RecyclerView
        arrayList = new ArrayList<>();
        adapter = new chat_adapter(this, arrayList, pic);
        chatrecycleview.setLayoutManager(new LinearLayoutManager(this));
        chatrecycleview.setAdapter(adapter);

        // Set Gradient Text Effect
        TextPaint paint = sendtext.getPaint();
        Shader shader = new LinearGradient(
                0, 0, sendtext.getWidth(), 0,
                new int[]{Color.parseColor("#1C67C6"), Color.parseColor("#09ABC8")},
                null,
                Shader.TileMode.CLAMP);
        paint.setShader(shader);

        // Handle Keyboard Visibility
        View rootView = findViewById(android.R.id.content);
        rootView.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            int heightDiff = rootView.getRootView().getHeight() - rootView.getHeight();
            boolean isKeyboardVisible = heightDiff > dpToPx(200); // Approximate keyboard height

            if (isKeyboardVisible) {
                mic.setVisibility(View.GONE);
                selectimage.setVisibility(View.GONE);
                sendtext.setVisibility(View.VISIBLE);
            } else {
                mic.setVisibility(View.VISIBLE);
                selectimage.setVisibility(View.VISIBLE);
                sendtext.setVisibility(View.GONE);
            }
        });


        TextView tvTimer = findViewById(R.id.tvTimer);
        Handler handler = new Handler();
        AtomicInteger seconds = new AtomicInteger();

        mic.setOnTouchListener((view, motionEvent) -> {
            switch (motionEvent.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    text.setVisibility(View.GONE);
                    camera.setVisibility(View.GONE);
                    tvTimer.setVisibility(View.VISIBLE);
                    startRecording();
                    seconds.set(0);
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            int minutes = seconds.get() / 60;
                            int secs = seconds.get() % 60;
                            tvTimer.setText(String.format("%02d:%02d", minutes, secs));
                            seconds.getAndIncrement();
                            handler.postDelayed(this, 1000);
                        }
                    }, 500);
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    text.setVisibility(View.VISIBLE);
                    camera.setVisibility(View.VISIBLE);
                    tvTimer.setText("00:00");
                    tvTimer.setVisibility(View.GONE);
                    handler.removeCallbacksAndMessages(null);
                    stopRecordingAndUpload();
                    return true;

                default:
                    return false;
            }
        });

        // Back Button Listener
        back.setOnClickListener(view -> {
            startActivity(new Intent(MainActivity.this, availableuser.class));
            finish();
        });

        // Initialize Cloudinary
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "dtzsk95mv");
        config.put("api_key", "711989735137186");
        config.put("api_secret", "FqOh1ORu6j0BAdr0YGL6zHQM9X4");

        try {
            MediaManager.init(this, config);
        } catch (IllegalStateException e) {
            // Ignore if already initialized
        }

        // Send Text Message
        sendtext.setOnClickListener(view -> {
            String message = text.getText().toString().trim();
            if (!message.isEmpty()) {
                sendTextMessage(message);
            }
        });

        // Receive Messages
        database = FirebaseDatabase.getInstance();
        DatabaseReference reference = database.getReference().child("chats").child(senderroom).child("messages");
        reference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                arrayList.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    chatmodel chat = dataSnapshot.getValue(chatmodel.class);
                    arrayList.add(chat);
                }
                adapter.notifyDataSetChanged();
                chatrecycleview.scrollToPosition(arrayList.size() - 1);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Chat", "Database error: " + error.getMessage());
            }
        });

        // Select Image
        selectimage.setOnClickListener(view -> {
            hideKeyboard();
            Intent intent = new Intent();
            intent.setType("image/*");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(Intent.createChooser(intent, "Select Image"), 100);
        });
    }

    // Handle Image Selection
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            sendimage = data.getData();
            if (sendimage != null) {
                uploadImageToCloudinary(sendimage);
            } else {
                Toast.makeText(this, "Failed to get image. Please try again.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Start Audio Recording
    private void startRecording() {
        audioFilePath = getExternalFilesDir(null).getAbsolutePath() + "/audio_record.3gp";

        mediaRecorder = new MediaRecorder();
        mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
        mediaRecorder.setOutputFile(audioFilePath);
        mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);

        try {
            mediaRecorder.prepare();
            mediaRecorder.start();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Recording failed to start.", Toast.LENGTH_SHORT).show();
        }
    }

    // Stop Recording and Upload
    private void stopRecordingAndUpload() {
        try {
            if (mediaRecorder != null) {
                mediaRecorder.stop();
                mediaRecorder.release();
                mediaRecorder = null;
            }
            uploadAudioToCloudinary(audioFilePath);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error stopping the recording.", Toast.LENGTH_SHORT).show();
        }
    }

    // Utility: Convert DP to PX
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // Upload Audio to Cloudinary
    private void uploadAudioToCloudinary(String filePath) {
        try {
            Log.d("AudioUpload", "Stopping and uploading audio from path: " + audioFilePath);

            MediaManager.get().upload(filePath).option("resource_type","video").callback(new UploadCallback() {
                @Override
                public void onStart(String requestId) {
                    Toast.makeText(MainActivity.this, "Uploading audio...", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onProgress(String requestId, long bytes, long totalBytes) {
                    int progress = (int) ((bytes * 100) / totalBytes);
                    Log.d("AudioUpload", "Progress: " + progress + "%");
                }

                @Override
                public void onSuccess(String requestId, Map resultData) {
                    String uploadedUrl = resultData.get("url").toString().replace("http","https");
                    sendAudioMessage(uploadedUrl); // Send the URL to Firebase or chat
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    Log.e("AudioUpload", "Error: " + error.getDescription());
                    Toast.makeText(MainActivity.this, "Audio upload failed!", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onReschedule(String requestId, ErrorInfo error) {
                    Log.e("AudioUpload", "Reschedule: " + error.getDescription());
                }
            }).dispatch();
        } catch (Exception e) {
            Log.e("AudioRecording", "Error while stopping and uploading: ", e);
            Toast.makeText(this, "Failed to stop recording!", Toast.LENGTH_SHORT).show();
        }
    }


    // Send Audio Message
    private void sendAudioMessage(String audioUrl) {
        chatmodel chat = new chatmodel(audioUrl, senderid, String.valueOf(System.currentTimeMillis()));
        database.getReference().child("chats").child(senderroom).child("messages").push()
                .setValue(chat).addOnCompleteListener(task -> {
                    database.getReference().child("chats").child(recieverroom).child("messages").push()
                            .setValue(chat);
                });
        deleteTempFile();
    }

    // Delete Temporary File
    private void deleteTempFile() {
        File file = new File(audioFilePath);
        if (file.exists()) {
            boolean deleted = file.delete();
            if (!deleted) {
                Log.e("TempFile", "Failed to delete temp audio file.");
            }
        }
    }
    // Upload Image to Cloudinary
    private void uploadImageToCloudinary(Uri uri) {
        MediaManager.get().upload(uri).callback(new UploadCallback() {
            @Override
            public void onStart(String requestId) {
                Log.d("ImageUpload", "Upload started");
            }

            @Override
            public void onProgress(String requestId, long bytes, long totalBytes) {
                // Progress handling
            }

            @Override
            public void onSuccess(String requestId, Map resultData) {
                String imageUrl = Objects.requireNonNull(resultData.get("url")).toString().replace("http", "https");
                sendImageMessage(imageUrl);
            }

            @Override
            public void onError(String requestId, ErrorInfo error) {
                Log.e("ImageUpload", "Error: " + error.getDescription());
                Toast.makeText(MainActivity.this, "Image upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onReschedule(String requestId, ErrorInfo error) {
                Log.e("ImageUpload", "Rescheduled: " + error.getDescription());
            }
        }).dispatch();
    }


    // Send Image Message
    private void sendImageMessage(String imageUrl) {
        chatmodel chat = new chatmodel(imageUrl, senderid, String.valueOf(System.currentTimeMillis()));
        arrayList.add(chat);
        adapter.notifyItemInserted(arrayList.size() - 1);
        database.getReference().child("chats").child(senderroom).child("messages").push()
                .setValue(chat).addOnCompleteListener(task -> {
                    database.getReference().child("chats").child(recieverroom).child("messages").push()
                            .setValue(chat);
                });
    }

    // Hide Keyboard
    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }

    // Send Text Message
    private void sendTextMessage(String message) {
        chatmodel chat = new chatmodel(message, senderid, String.valueOf(System.currentTimeMillis()));
        database.getReference().child("chats").child(senderroom).child("messages").push()
                .setValue(chat).addOnCompleteListener(task -> {
                    database.getReference().child("chats").child(recieverroom).child("messages").push()
                            .setValue(chat);
                });
        text.setText("");
    }
}