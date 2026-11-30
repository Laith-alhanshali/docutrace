package com.laith.docutrace.web;

import com.laith.docutrace.chat.ChatService;
import com.laith.docutrace.dto.ChatRequest;
import com.laith.docutrace.dto.ChatResponse;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/api/chat")
    public ChatResponse ask(@Valid @RequestBody ChatRequest request){
        return chatService.ask(request);
    }
}
