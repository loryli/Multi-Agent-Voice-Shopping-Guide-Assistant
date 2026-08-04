package com.jichi.voiceshopping.service;

import com.jichi.voiceshopping.dto.RecommendedItem;
import com.jichi.voiceshopping.entity.ProductEntity;
import com.jichi.voiceshopping.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RecommendCandidatesService {

    private final ProductVectorService vector;
    private final ProductRepository repo;

    public List<RecommendedItem> fetchCandidates(String query, Map<String, Object> slots, int topN) {
        SqlFilterBuilder.Filter f = SqlFilterBuilder.fromSlots(slots);
        if ("跑鞋".equals(slots.get("category"))) {
            f = SqlFilterBuilder.merge(f, SqlFilterBuilder.runningShoeFilter(slots));
        }
        List<Long> ids = vector.search(query, f.clause(), f.params(), topN);
        if (ids.isEmpty()) return List.of();

        Map<Long, ProductEntity> map = new HashMap<>();
        repo.findByIdIn(ids).forEach(p -> map.put(p.getId(), p));

        List<RecommendedItem> out = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            ProductEntity p = map.get(ids.get(i));
            if (p == null) continue;
            out.add(new RecommendedItem(
                    p.getId(),
                    p.getName(),
                    p.getPrice(),
                    null,
                    1.0 - i * 0.03,   // 初始分按向量检索顺序递减
                    p.getAttributes() == null ? Map.of() : p.getAttributes()
            ));
        }
        return out;
    }
}