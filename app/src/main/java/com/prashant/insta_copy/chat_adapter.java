package com.prashant.insta_copy;
import android.annotation.SuppressLint;
import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.squareup.picasso.Picasso;

import java.io.IOException;
import java.util.ArrayList;

import de.hdodenhof.circleimageview.CircleImageView;

public class chat_adapter extends RecyclerView.Adapter {
    ArrayList<chatmodel> arrayList;
    int ITEMSEND = 1;
    int ITEMRECIEV = 2;
    String imageurl;
    Context context;
    private MediaPlayer mediaPlayer;
    private final Handler handler = new Handler();
    private Runnable updatePlayTime;

    public chat_adapter(Context context, ArrayList<chatmodel> arrayList, String imageurl) {
        this.arrayList = arrayList;
        this.context = context;
        this.imageurl = imageurl;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == ITEMSEND) {
            View view = LayoutInflater.from(context).inflate(R.layout.senderbox, parent, false);
            return new senderviewholder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.recieverbox, parent, false);
            return new recieverviewholder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        chatmodel chat = arrayList.get(position);

        if (chat == null || TextUtils.isEmpty(chat.getMessage())) {
            return; // Skip processing if the chat is null or empty.
        }

        if (holder instanceof senderviewholder) {
            if (!chat.getMessage().startsWith("https://")) {
                ((senderviewholder) holder).msgtxt.setVisibility(View.VISIBLE);
                ((senderviewholder) holder).sentpic.setVisibility(View.GONE);
                ((senderviewholder) holder).audiolayout.setVisibility(View.GONE);
                ((senderviewholder) holder).msgtxt.setText(chat.getMessage());
            } else if (chat.getMessage().endsWith(".3gp")) {
                ((senderviewholder) holder).audiolayout.setVisibility(View.VISIBLE);
                ((senderviewholder) holder).msgtxt.setVisibility(View.GONE);
                ((senderviewholder) holder).sentpic.setVisibility(View.GONE);
                try {
                    setAudioPlayer(((senderviewholder) holder), chat.getMessage());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            } else {
                ((senderviewholder) holder).msgtxt.setVisibility(View.GONE);
                ((senderviewholder) holder).audiolayout.setVisibility(View.GONE);
                ((senderviewholder) holder).sentpic.setVisibility(View.VISIBLE);
                Picasso.get().load(chat.getMessage()).into(((senderviewholder) holder).sentpic);
            }
        } else if (holder instanceof recieverviewholder) {
            if (!chat.getMessage().startsWith("https://")) {
                ((recieverviewholder) holder).msgtxt.setVisibility(View.VISIBLE);
                ((recieverviewholder) holder).receivepic.setVisibility(View.GONE);
                ((recieverviewholder) holder).audiolayout.setVisibility(View.GONE);
                Picasso.get().load(imageurl).into(((recieverviewholder) holder).recieverpic);
                ((recieverviewholder) holder).msgtxt.setText(chat.getMessage());
            } else if (chat.getMessage().endsWith(".3gp")) {
                ((recieverviewholder) holder).audiolayout.setVisibility(View.VISIBLE);
                ((recieverviewholder) holder).msgtxt.setVisibility(View.GONE);
                ((recieverviewholder) holder).receivepic.setVisibility(View.GONE);
                try {
                    setAudioPlayer((recieverviewholder) holder,chat.getMessage());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            } else {
                ((recieverviewholder) holder).msgtxt.setVisibility(View.GONE);
                ((recieverviewholder) holder).audiolayout.setVisibility(View.GONE);
                ((recieverviewholder) holder).receivepic.setVisibility(View.VISIBLE);
                Picasso.get().load(chat.getMessage()).into(((recieverviewholder) holder).receivepic);
            }
        }
    }

    private void setAudioPlayer(Object holder, String audioUrl) throws IOException {
        final boolean[] isPlaying = {false};
        ImageView audiobtn;
        TextView playtime;

        if (holder instanceof senderviewholder) {
            senderviewholder senderHolder = (senderviewholder) holder;
            audiobtn = senderHolder.audiobtn;
            playtime = senderHolder.playtime;
        } else if (holder instanceof recieverviewholder) {
            recieverviewholder receiverHolder = (recieverviewholder) holder;
            audiobtn = receiverHolder.audiobtn;
            playtime = receiverHolder.playtime;
        } else {
            return; // Invalid holder type
        }
        mediaPlayer=new MediaPlayer();
        mediaPlayer.setDataSource(audioUrl);
        mediaPlayer.setOnPreparedListener(mp -> {
                    int durationMillis = mp.getDuration();
                    int minutes = durationMillis / 1000 / 60;
                    int seconds = (durationMillis / 1000) % 60;
                    playtime.setText(String.format("%02d:%02d", minutes, seconds));
                });
        audiobtn.setOnClickListener(view -> {
            isPlaying[0] = !isPlaying[0];
            if (isPlaying[0]) {
                audiobtn.setImageResource(R.drawable.pause);
                startPlaying(audioUrl, playtime, audiobtn, isPlaying);
            } else {
                audiobtn.setImageResource(R.drawable.play);
                stopPlaying(playtime);
            }
        });
        mediaPlayer.prepareAsync();
    }

    private void startPlaying(String audioUrl, TextView playtime, ImageView audiobtn, boolean[] isPlaying) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }

            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(audioUrl);
            mediaPlayer.prepare();
            mediaPlayer.start();

            // Update playtime
            updatePlayTime = new Runnable() {
                @Override
                public void run() {
                    if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                        int currentPosition = mediaPlayer.getCurrentPosition() / 1000;
                        int minutes = currentPosition / 60;
                        int seconds = currentPosition % 60;
                        playtime.setText(String.format("%02d:%02d", minutes, seconds));
                        handler.postDelayed(this, 1000);
                    }
                }
            };
            handler.post(updatePlayTime);

            mediaPlayer.setOnCompletionListener(mp -> {
                audiobtn.setImageResource(R.drawable.play);
                int durationmilli=mediaPlayer.getDuration();
                int minute=durationmilli/1000/60;
                int second=(durationmilli/1000)%60;
                playtime.setText(String.format("%02d:%02d",minute,second));
                handler.removeCallbacks(updatePlayTime);
                isPlaying[0] = false;
            });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void stopPlaying(TextView playtime) {
        if (mediaPlayer != null) {
            int durationmilli=mediaPlayer.getDuration();
            int minute=durationmilli/1000/60;
            int second=(durationmilli/1000)%60;
            playtime.setText(String.format("%02d:%02d",minute,second));
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
            handler.removeCallbacks(updatePlayTime);
        }
    }

    @Override
    public int getItemViewType(int position) {
        chatmodel chat = arrayList.get(position);
        if (chat.getSenderid().equals(FirebaseAuth.getInstance().getUid())) {
            return ITEMSEND;
        } else {
            return ITEMRECIEV;
        }
    }

    @Override
    public int getItemCount() {
        return arrayList.size();
    }

    private class senderviewholder extends RecyclerView.ViewHolder {
        TextView msgtxt, playtime;
        LinearLayout audiolayout;
        ImageView sentpic, audiobtn;

        public senderviewholder(View itemView) {
            super(itemView);
            playtime = itemView.findViewById(R.id.audioplaytimer);
            audiolayout = itemView.findViewById(R.id.s_audiolay);
            audiobtn = itemView.findViewById(R.id.audiobtn);
            msgtxt = itemView.findViewById(R.id.senderchat);
            sentpic = itemView.findViewById(R.id.sentimage);
        }
    }

    private class recieverviewholder extends RecyclerView.ViewHolder {
        TextView msgtxt, playtime;
        LinearLayout audiolayout;
        CircleImageView recieverpic;
        ImageView receivepic, audiobtn;

        @SuppressLint("WrongViewCast")
        public recieverviewholder(View itemView) {
            super(itemView);
            playtime = itemView.findViewById(R.id.r_audioplaytimer);
            audiolayout = itemView.findViewById(R.id.r_audiolay);
            audiobtn = itemView.findViewById(R.id.r_audiobtn);
            recieverpic = itemView.findViewById(R.id.recieverpic);
            receivepic = itemView.findViewById(R.id.recieveimage);
            msgtxt = itemView.findViewById(R.id.recieverchat);
        }
    }
}
