package com.example.shopping.service;

import com.example.shopping.entity.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * RRF (Reciprocal Rank Fusion) 融合
 * score = Σ 1 / (k + rank_i)
 * k 默认 60（论文推荐值）
 */
@Service
public class RrfService {

    private static final Logger log = LoggerFactory.getLogger(RrfService.class);

    @Value("${recall.rrf-k:60}")
    private int k;

    @Value("${recall.final-top-k:5}")
    private int finalTopK;

    public List<ScoredProduct> fuse(Map<String, List<Product>> channels) {
        Map<Long, Double> scores = new HashMap<>();
        Map<Long, Product> productMap = new HashMap<>();

        for (var entry : channels.entrySet()) {
            String channelName = entry.getKey();
            List<Product> list = entry.getValue();
            log.info("RRF 通道 {}: {} 条", channelName, list.size());

            for (int i = 0; i < list.size(); i++) {
                Product p = list.get(i);
                double rrfScore = 1.0 / (k + i + 1);  // rank 从 1 开始
                scores.merge(p.getId(), rrfScore, Double::sum);
                productMap.putIfAbsent(p.getId(), p);
            }
        }

        // 按 RRF 分数降序
        List<ScoredProduct> result = scores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .map(e -> new ScoredProduct(productMap.get(e.getKey()), e.getValue()))
                .limit(finalTopK)
                .toList();

        log.info("RRF 融合后: {} 条 top{}", result.size(), finalTopK);
        return result;
    }

    public int getK() { return k; }

    /** 带分数的商品 */
    public static class ScoredProduct {
        public final Product product;
        public final double rrfScore;

        public ScoredProduct(Product product, double rrfScore) {
            this.product = product;
            this.rrfScore = rrfScore;
        }
    }
}
