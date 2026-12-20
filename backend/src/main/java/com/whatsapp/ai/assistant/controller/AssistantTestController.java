package com.whatsapp.ai.assistant.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.whatsapp.ai.assistant.service.AssistantService;

@RestController
@RequestMapping("/api/assistant/test")
public class AssistantTestController {

    private final AssistantService assistantService;

    public AssistantTestController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping
    public String test(@RequestBody TestRequest request) {
        return assistantService.reply(request.senderPhone(), request.message());
    }

    public record TestRequest(String senderPhone, String message) {}
}