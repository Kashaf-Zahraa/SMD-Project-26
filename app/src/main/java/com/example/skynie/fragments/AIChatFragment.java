package com.example.skynie.fragments;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.skynie.R;
import com.example.skynie.adapters.ChatAdapter;
import com.example.skynie.models.ChatMessage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AIChatFragment extends Fragment {

    private static final String OPENROUTER_API_KEY = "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";
    private static final String API_URL = "https://openrouter.ai/api/v1/chat/completions";

    private RecyclerView rvChatMessages;  // ← YE LINE MISSING THI
    private EditText etUserMessage;
    private ImageButton btnSend, btnClearChat;
    private ProgressBar progressLoading;

    private ChatAdapter chatAdapter;
    private List<ChatMessage> chatMessages = new ArrayList<>();
    private Executor executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ai_chat, container, false);

        rvChatMessages = view.findViewById(R.id.rvChatMessages);
        etUserMessage = view.findViewById(R.id.etUserMessage);
        btnSend = view.findViewById(R.id.btnSend);
        btnClearChat = view.findViewById(R.id.btnClearChat);
        progressLoading = view.findViewById(R.id.progressLoading);

        setupRecyclerView();
        setupListeners();

        addMessage("Hello! I'm Skynie AI Assistant. How can I help you with movies today?", ChatMessage.MessageType.AI);

        return view;
    }

    private void setupRecyclerView() {
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        layoutManager.setStackFromEnd(true);
        rvChatMessages.setLayoutManager(layoutManager);
        chatAdapter = new ChatAdapter(chatMessages);
        rvChatMessages.setAdapter(chatAdapter);

        rvChatMessages.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (bottom < oldBottom) {
                rvChatMessages.postDelayed(() -> {
                    if (chatMessages.size() > 0) {
                        rvChatMessages.smoothScrollToPosition(chatMessages.size() - 1);
                    }
                }, 100);
            }
        });
    }

    private void setupListeners() {
        btnSend.setOnClickListener(v -> sendMessage());
        btnClearChat.setOnClickListener(v -> clearChat());

        etUserMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                sendMessage();
                return true;
            }
            return false;
        });
    }

    private void sendMessage() {
        String userMessage = etUserMessage.getText().toString().trim();
        if (userMessage.isEmpty()) return;

        addMessage(userMessage, ChatMessage.MessageType.USER);
        etUserMessage.setText("");

        progressLoading.setVisibility(View.VISIBLE);
        btnSend.setEnabled(false);

        callGeminiAPI(userMessage);
    }

    private void callGeminiAPI(String prompt) {
        executor.execute(() -> {
            try {
                URL url = new URL(API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Authorization", "Bearer " + OPENROUTER_API_KEY);
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                String contextPrompt = "You are Skynie AI, an assistant for a movie ticketing app called Skynie. " +
                        "Help users with movie recommendations, showtimes, and general movie queries. " +
                        "Keep responses concise and friendly. " +
                        "User question: " + prompt;

                JSONObject requestBody = new JSONObject();
                requestBody.put("model", "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free");
                JSONArray messages = new JSONArray();
                JSONObject message = new JSONObject();
                message.put("role", "user");
                message.put("content", contextPrompt);
                messages.put(message);
                requestBody.put("messages", messages);

                OutputStream os = conn.getOutputStream();
                os.write(requestBody.toString().getBytes("UTF-8"));
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String inputLine;
                    while ((inputLine = in.readLine()) != null) {
                        response.append(inputLine);
                    }
                    in.close();

                    JSONObject jsonResponse = new JSONObject(response.toString());
                    String aiResponse = jsonResponse
                            .getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content");

                    getActivity().runOnUiThread(() -> {
                        addMessage(aiResponse, ChatMessage.MessageType.AI);
                        progressLoading.setVisibility(View.GONE);
                        btnSend.setEnabled(true);
                    });

                } else {
                    BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    errorReader.close();

                    final String errorMsg = "Error " + responseCode + ": " + errorResponse.toString();
                    getActivity().runOnUiThread(() -> {
                        addMessage("Sorry, I couldn't process that. Please try again.", ChatMessage.MessageType.AI);
                        Toast.makeText(getContext(), errorMsg, Toast.LENGTH_LONG).show();
                        progressLoading.setVisibility(View.GONE);
                        btnSend.setEnabled(true);
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
                getActivity().runOnUiThread(() -> {
                    addMessage("Sorry, something went wrong.", ChatMessage.MessageType.AI);
                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    progressLoading.setVisibility(View.GONE);
                    btnSend.setEnabled(true);
                });
            }
        });
    }

    private void addMessage(String message, ChatMessage.MessageType type) {
        chatMessages.add(new ChatMessage(message, type));
        chatAdapter.notifyItemInserted(chatMessages.size() - 1);
        rvChatMessages.smoothScrollToPosition(chatMessages.size() - 1);
    }

    private void clearChat() {
        chatMessages.clear();
        chatAdapter.notifyDataSetChanged();
        addMessage("Chat cleared! How can I help you?", ChatMessage.MessageType.AI);
    }
}