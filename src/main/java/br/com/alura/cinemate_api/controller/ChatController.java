package br.com.alura.cinemate_api.controller;

import br.com.alura.cinemate_api.model.ChatTurn;
import br.com.alura.cinemate_api.service.ChatService;
import br.com.alura.cinemate_api.service.ChatService.ChatResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chats;

    public ChatController(ChatService chats) {
        this.chats = chats;
    }

    @PostMapping
    public ChatResponse recommend(@RequestBody ChatRequest request) {
        String message = request.message();
        if (message == null || message.isBlank() || message.length() > 1500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie uma mensagem de até 1500 caracteres.");
        }

        return chats.send(request.conversationId(), message.strip());
    }

    @GetMapping("/{conversationId}")
    public List<ChatTurn> history(@PathVariable UUID conversationId) {
        return chats.history(conversationId);
    }

    public record ChatRequest(String message, UUID conversationId) {
    }
}
