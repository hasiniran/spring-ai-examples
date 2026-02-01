package org.springframework.ai.ollama.chat;

import org.springframework.web.bind.annotation.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private ChatClient chatClient;

    public AssistantController(ChatClient.Builder builder) {

        this.chatClient = builder
                            .defaultSystem("""
                                    You are a weather assistant.\s
                                     If you need weather data, use the 'weatherFunction' tool.
                                     Always provide a helpful summary based on the tool's output.
                                """)
                            .defaultAdvisors(new SimpleLoggerAdvisor())
                            .defaultFunctions("weatherFunction") // Auto-register the tool
                            .build();
    }


    @PostMapping("/chat")
    public String ask(@RequestBody ChatRequest request) {
        return this.chatClient.prompt()
                .user(request.message())
                .call()
                .content();
    }
}

record ChatRequest(String message) {}




