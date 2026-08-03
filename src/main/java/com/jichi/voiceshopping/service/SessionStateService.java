package com.jichi.voiceshopping.service;

import tools.jackson.databind.ObjectMapper;
import com.jichi.voiceshopping.entity.SessionStateEntity;
import com.jichi.voiceshopping.repository.SessionStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SessionStateService {

    private final SessionStateRepository repo;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    private String key(String sessionId) {
        return "vs:session:" + sessionId;
    }

    @SneakyThrows
    public SessionStateEntity load(String sessionId) {
        String cached = redis.opsForValue().get(key(sessionId));
        if (cached != null) return mapper.readValue(cached, SessionStateEntity.class);
        Optional<SessionStateEntity> fromDb = repo.findById(sessionId);
        if (fromDb.isPresent()) {
            syncToRedis(fromDb.get());
            return fromDb.get();
        }
        SessionStateEntity init = new SessionStateEntity();
        init.setSessionId(sessionId);
        init.setPhase("INTENT");
        return init;
    }

    @Transactional
    @SneakyThrows
    public void save(SessionStateEntity state) {
        repo.save(state);
        syncToRedis(state);
    }

    @SneakyThrows
    private void syncToRedis(SessionStateEntity state) {
        redis.opsForValue().set(key(state.getSessionId()),
                mapper.writeValueAsString(state),
                Duration.ofMinutes(30));
    }
}