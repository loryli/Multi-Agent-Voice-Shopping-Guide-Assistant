package com.jichi.voiceshopping.service;

import com.jichi.voiceshopping.agent.AgentMemoryPolicy;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.jichi.voiceshopping.agent.AgentFactory;
import com.jichi.voiceshopping.dto.EmotionResult;
import com.jichi.voiceshopping.dto.RecommendResult;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmotionService {

    private final AgentFactory factory;
    private final SessionMoodDetector moodDetector;
    private final ObjectMapper mapper;
    private final AgentMemoryPolicy memoryPolicy;   // 新增字段

    public EmotionResult wrap(String sessionId, String userUtterance, RecommendResult rec) {
        String mood = moodDetector.detect(sessionId, userUtterance);

        Map<String, Object> input = Map.of(
                "userUtterance", userUtterance,
                "sessionMood", mood,
                "explanationTone", rec.explanationTone(),
                "products", rec.items()
        );

        ReActAgent agent = factory.get(sessionId).emotion();

        memoryPolicy.beforeEmotionCall(agent);

        try {
            Msg resp = agent.call(Msg.builder()
                    .role(MsgRole.USER)
                    .textContent(mapper.writeValueAsString(input))
                    .build()).block();

            Map<String, Object> parsed = mapper.readValue(extractJson(resp.getTextContent()),
                    new TypeReference<>() {});
            String speech = (String) parsed.get("speechText");
            return new EmotionResult(speech, rec.items());
        } catch (Exception e) {
            log.warn("EmotionAgent 解析失败，降级为模板文案", e);
            return new EmotionResult(fallback(rec), rec.items());
        }
    }

    private String fallback(RecommendResult rec) {
        if (rec.items().isEmpty()) {
            return "鸡哥帮你找了一下，这个条件下合适的不多，要不要放宽点预算再看看？";
        }
        StringBuilder sb = new StringBuilder("好，鸡哥给你挑了几款。");
        int i = 1;
        for (var item : rec.items()) {
            sb.append("第").append(i++).append("款：").append(item.name()).append("，")
              .append(item.reason() == null ? "" : item.reason()).append("。");
        }
        sb.append("你看看选哪个？");
        return sb.toString();
    }

    private String extractJson(String text) {
        int s = text.indexOf('{');
        int e = text.lastIndexOf('}');
        if (s >= 0 && e > s) return text.substring(s, e + 1);
        return text;
    }
}