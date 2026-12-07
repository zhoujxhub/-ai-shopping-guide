package com.example.shopping.service;

import com.example.shopping.entity.Product;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 导购主入口：召回 → 融合 → 生成卡片
 */
@Service
public class SearchService {

    private final RecallService recallService;
    private final RrfService rrfService;
    private final CardService cardService;

    public SearchService(RecallService recallService, RrfService rrfService, CardService cardService) {
        this.recallService = recallService;
        this.rrfService = rrfService;
        this.cardService = cardService;
    }

    public CardService.RecommendationCard search(String query) {
        // 1. 三路召回
        Map<String, List<Product>> channels = recallService.recall(query);

        // 2. RRF 融合
        List<RrfService.ScoredProduct> fused = rrfService.fuse(channels);

        // 3. LLM 生成推荐卡片
        return cardService.generateCard(query, fused);
    }
}
