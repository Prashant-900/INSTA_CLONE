package com.prashant.insta_copy;

import android.content.Context;
import android.content.Intent;
import android.icu.text.LocaleDisplayNames;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.squareup.picasso.Picasso;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import de.hdodenhof.circleimageview.CircleImageView;

public class user_adapter extends RecyclerView.Adapter<user_adapter.Viewholder> {
    private Context context;
    private ArrayList<users> usersArrayList;

    public user_adapter(Context context, ArrayList<users> usersList) {
        this.context = context;
        this.usersArrayList = usersList;
    }

    @NonNull
    @Override
    public user_adapter.Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view= LayoutInflater.from(context).inflate(R.layout.userbox,parent,false);
        return new Viewholder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull user_adapter.Viewholder holder, int position) {
        users user=usersArrayList.get(position);
        holder.status.setText(user.status);
        holder.name.setText(user.name);
        if(!TextUtils.isEmpty(user.imageurl)){
            holder.pic.setImageDrawable(null); // Clear the image before setting a new one
            Picasso.get().load(user.imageurl).into(holder.pic);

        }
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent=new Intent(context,MainActivity.class);
                intent.putExtra("name",user.name);
                intent.putExtra("status",user.status);
                intent.putExtra("imageurl",user.imageurl);
                intent.putExtra("userid",user.id);
                context.startActivity(intent);
            }
        });
    }

    @Override
    public int getItemCount() {
        return usersArrayList.size();
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        TextView status,name;
        CircleImageView pic;
        public Viewholder(@NonNull View itemView) {
            super(itemView);
            pic=itemView.findViewById(R.id.userphoto);
            name=itemView.findViewById(R.id.username);
            status=itemView.findViewById(R.id.userstatus);
        }
    }
}
