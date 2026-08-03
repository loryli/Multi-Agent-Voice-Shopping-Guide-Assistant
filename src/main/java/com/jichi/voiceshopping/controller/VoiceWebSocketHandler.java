package com.jichi.voiceshopping.controller;

import tools.jackson.databind.ObjectMapper;
import com.jichi.voiceshopping.voice.AsrService;
import com.jichi.voiceshopping.voice.TtsService;
import io.reactivex.Flowable;
import io.reactivex.processors.PublishProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class VoiceWebSocketHandler extends AbstractWebSocketHandler {

    private final AsrService asr;
    private final TtsService tts;
    private final ObjectMapper mapper;

    // 每个 WebSocket session 有自己的音频流
    private final Map<String, PublishProcessor<ByteBuffer>> audioStreams = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        PublishProcessor<ByteBuffer> audioStream = PublishProcessor.create();
        audioStreams.put(session.getId(), audioStream);

        asr.recognize(audioStream, (text, isEnd) -> {
            // session 可能已经被前端关了（ASR 服务端的尾部结果回来晚于 close），直接跳过
            if (!session.isOpen()) return;
            try {
                session.sendMessage(new TextMessage(mapper.writeValueAsString(
                        Map.of("type", "asr", "text", text, "final", isEnd))));
                if (isEnd) {
                    // 这里后面会接 Orchestrator：给 Orchestrator 塞 text
                    onUserUtterance(session, text);
                }
            } catch (Exception e) {
                log.warn("下发 ASR 结果失败（session 可能已关闭）: {}", e.getMessage());
            }
        });
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        PublishProcessor<ByteBuffer> stream = audioStreams.get(session.getId());
        if (stream != null) stream.onNext(message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        PublishProcessor<ByteBuffer> stream = audioStreams.remove(session.getId());
        if (stream != null) stream.onComplete();
    }

    /** 用户一句话识别完，触发 Agent 流程（这节先只做回显） */
    private void onUserUtterance(WebSocketSession session, String utterance) {
        // ASR 断句触发时可能 text 是空的（纯静音），跳过回显避免空包惹 TTS 报错
        if (utterance == null || utterance.isBlank()) return;

        Flowable<String> textFlow = Flowable.just("鸡哥听到了，你说的是：" + utterance);
        tts.synthesize(textFlow).subscribe(
                audio -> {
                    try {
                        if (session.isOpen()) session.sendMessage(new BinaryMessage(audio));
                    } catch (Exception e) {
                        log.error("下发 TTS 失败", e);
                    }
                },
                err -> log.error("TTS 订阅出错", err),    // 不接 onError 会把异常抛到 OkHttp 线程
                () -> log.debug("TTS 下行完成 session={}", session.getId())
        );
    }
}