package com.example.Skill_Hub_Learning_Platform.application.services.chat;

import com.example.Skill_Hub_Learning_Platform.application.exceptions.ChatServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    private final ChatClient chatClient;

    public ChatServiceImpl(OpenAiChatModel chatModel) {
        this.chatClient = ChatClient.create(chatModel);
    }

    @Override
    public String getResponse(String message) {
        try {
            return chatClient.prompt(message)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("Chat model call failed: {}", e.getMessage());
            throw new ChatServiceException("Failed to get response from AI model", e);
        }
    }
}