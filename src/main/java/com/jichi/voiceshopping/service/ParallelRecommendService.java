package com.jichi.voiceshopping.service;

import com.jichi.voiceshopping.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParallelRecommendService {

    private final UserProfileService profileService;
    private final RecommendCandidatesService candidates;
    private final ProfileReranker reranker;
    private final RecommendReasonService reasonService;

    public RecommendResult recommend(String sessionId, Long userId,
                                     String utterance, Map<String, Object> slots) {
        CompletableFuture<UserProfileSnapshot> profileFuture =
                CompletableFuture.supplyAsync(() -> profileService.load(userId));

        CompletableFuture<List<RecommendedItem>> candidatesFuture =
                CompletableFuture.supplyAsync(() -> candidates.fetchCandidates(
                        utterance, slots, 20));

        List<RecommendedItem> reranked = profileFuture
                .thenCombine(candidatesFuture, (profile, cands) -> reranker.rerank(cands, profile, slots))
                .join();

        if (reranked.isEmpty()) return new RecommendResult(List.of(), "empty");

        List<RecommendedItem> top3 = reranked.stream().limit(3).toList();
        List<RecommendedItem> withReasons = reasonService.attachReasons(
                sessionId, utterance + "; " + slots, top3);

        return new RecommendResult(withReasons, "professional");
    }
}