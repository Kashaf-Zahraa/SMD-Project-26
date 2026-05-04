package com.example.skynie.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.skynie.R;
import com.example.skynie.models.ChatMessage;

import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatVH> {

    private final List<ChatMessage> messages;

    public ChatAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public ChatVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new ChatVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatVH holder, int position) {
        ChatMessage msg = messages.get(position);

        if (msg.type == ChatMessage.MessageType.USER) {
            holder.llUserMessage.setVisibility(View.VISIBLE);
            holder.llAiMessage.setVisibility(View.GONE);
            holder.tvUserMessage.setText(msg.message);
        } else {
            holder.llUserMessage.setVisibility(View.GONE);
            holder.llAiMessage.setVisibility(View.VISIBLE);
            holder.tvAiMessage.setText(msg.message);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatVH extends RecyclerView.ViewHolder {
        LinearLayout llUserMessage, llAiMessage;
        TextView tvUserMessage, tvAiMessage;

        ChatVH(View v) {
            super(v);
            llUserMessage = v.findViewById(R.id.llUserMessage);
            llAiMessage = v.findViewById(R.id.llAiMessage);
            tvUserMessage = v.findViewById(R.id.tvUserMessage);
            tvAiMessage = v.findViewById(R.id.tvAiMessage);
        }
    }
}