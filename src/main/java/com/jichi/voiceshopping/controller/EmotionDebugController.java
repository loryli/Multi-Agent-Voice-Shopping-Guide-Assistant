package com.jichi.voiceshopping.controller;

import com.jichi.voiceshopping.dto.EmotionResult;
import com.jichi.voiceshopping.dto.RecommendResult;
import com.jichi.voiceshopping.service.EmotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/agent")
@RequiredArgsConstructor
public class EmotionDebugController {

    private final EmotionService emotionService;

    @PostMapping("/emotion")
    public EmotionResult wrap(@RequestParam String sessionId,
                              @RequestBody EmotionDebugReq req) {
        return emotionService.wrap(sessionId, req.utterance(), req.rec());
    }

    public record EmotionDebugReq(String utterance, RecommendResult rec) {}
}