package com.example.shopping.service;

import com.example.shopping.entity.Product;
import com.example.shopping.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 三路召回：
 * 1. 参数过滤（SQL WHERE：价格区间、CPU、GPU、RAM）
 * 2. 语义相似度（n-gram Jaccard，纯 Java 实现）
 * 3. 热门硬召回（按 7 天销量排序）
 */
@Service
public class RecallService {

    private static final Logger log = LoggerFactory.getLogger(RecallService.class);

    private final ProductRepository productRepo;

    @Value("${recall.param-top-k:20}")
    private int paramTopK;
    @Value("${recall.semantic-top-k:20}")
    private int semanticTopK;
    @Value("${recall.hot-top-k:20}")
    private int hotTopK;

    public RecallService(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    /**
     * 解析 query → 提取参数 → 三路召回
     * 简化版：用关键词匹配提取价格区间和品牌
     */
    public Map<String, List<Product>> recall(String query) {
        Map<String, List<Product>> channels = new HashMap<>();

        // ============ Channel 1: 参数过滤 ============
        List<Product> paramResults = paramRecall(query);
        channels.put("param", paramResults);
        log.info("参数召回: {} 条", paramResults.size());

        // ============ Channel 2: 语义相似度 ============
        List<Product> semanticResults = semanticRecall(query);
        channels.put("semantic", semanticResults);
        log.info("语义召回: {} 条", semanticResults.size());

        // ============ Channel 3: 热门硬召回 ============
        List<Product> hotResults = productRepo.findTopByOrderBySales7dDesc(hotTopK);
        channels.put("hot", hotResults);
        log.info("热门召回: {} 条", hotResults.size());

        return channels;
    }

    // ============ 参数召回 ============

    private List<Product> paramRecall(String query) {
        // 从 query 中提取参数：价格区间、CPU、GPU、RAM、品类
        Double minPrice = null, maxPrice = null;
        Integer minRam = null;
        String cpu = null, gpu = null;

        // 价格区间：识别 "预算5000"、"5000以内"、"3000-5000"、"低于4000"
        java.util.regex.Pattern priceRange = java.util.regex.Pattern.compile("(\\d{4})\\s*[-~到至]\\s*(\\d{4})");
        java.util.regex.Matcher m = priceRange.matcher(query);
        if (m.find()) {
            minPrice = Double.parseDouble(m.group(1));
            maxPrice = Double.parseDouble(m.group(2));
        } else {
            java.util.regex.Pattern budget = java.util.regex.Pattern.compile("(?:预算|以内|以下|低于|不超过)\\s*(\\d{4})");
            m = budget.matcher(query);
            if (m.find()) {
                maxPrice = Double.parseDouble(m.group(1));
            }
            java.util.regex.Pattern min = java.util.regex.Pattern.compile("(?:高于|超过|不低于)\\s*(\\d{4})");
            m = min.matcher(query);
            if (m.find()) {
                minPrice = Double.parseDouble(m.group(1));
            }
        }

        // RAM
        java.util.regex.Pattern ramP = java.util.regex.Pattern.compile("(\\d+)\\s*(?:GB|g|G)\\s*(?:内存|RAM|ram)");
        m = ramP.matcher(query);
        if (m.find()) {
            minRam = Integer.parseInt(m.group(1));
        }

        // CPU 关键词
        List<String> cpuKws = List.of("i3", "i5", "i7", "i9", "锐龙", "Ryzen", "r5", "r7", "r9", "骁龙", "Apple M", "M1", "M2", "M3");
        for (String kw : cpuKws) {
            if (query.toLowerCase().contains(kw.toLowerCase())) {
                cpu = kw;
                break;
            }
        }

        // GPU 关键词
        List<String> gpuKws = List.of("RTX", "GTX", "独显", "独立显卡", "游戏显卡", "核显");
        for (String kw : gpuKws) {
            if (query.toLowerCase().contains(kw.toLowerCase())) {
                gpu = kw;
                break;
            }
        }

        log.info("解析参数: 价格[{}-{}], CPU={}, GPU={}, RAM>={}", minPrice, maxPrice, cpu, gpu, minRam);

        // 如果没提取到任何参数 → 返回空（让其他通道顶）
        if (minPrice == null && maxPrice == null && cpu == null && gpu == null && minRam == null) {
            return new ArrayList<>();
        }

        List<Product> results = productRepo.filter(cpu, gpu, minPrice, maxPrice, minRam);
        return results.stream().limit(paramTopK).collect(Collectors.toList());
    }

    // ============ 语义召回（n-gram Jaccard 相似度）============

    private List<Product> semanticRecall(String query) {
        List<Product> all = productRepo.findAll();
        if (all.isEmpty()) return new ArrayList<>();

        // query 的 n-gram 集合（bigram + trigram）
        Set<String> queryBigrams = ngrams(query, 2);
        Set<String> queryTrigrams = ngrams(query, 3);
        Set<String> queryAll = new HashSet<>();
        queryAll.addAll(queryBigrams);
        queryAll.addAll(queryTrigrams);
        // 也加入单字和完整词（英文单词 / 中文词）
        for (String token : query.toLowerCase().split("\\s+|[，。、！？；：]")) {
            if (token.length() >= 2) queryAll.add(token);
        }

        List<Map.Entry<Product, Double>> scored = new ArrayList<>();
        for (Product p : all) {
            String haystack = (p.getName() + " " + (p.getDescription() != null ? p.getDescription() : "") + " " +
                              (p.getCategory() != null ? p.getCategory() : "") + " " +
                              (p.getCpuModel() != null ? p.getCpuModel() : "") + " " +
                              (p.getGpuModel() != null ? p.getGpuModel() : "")).toLowerCase();

            Set<String> hayBigrams = ngrams(haystack, 2);
            Set<String> hayTrigrams = ngrams(haystack, 3);
            Set<String> hayAll = new HashSet<>();
            hayAll.addAll(hayBigrams); hayAll.addAll(hayTrigrams);
            for (String token : haystack.split("\\s+|[,，.。;；:]")) {
                if (token.length() >= 2) hayAll.add(token);
            }

            double jaccard = jaccard(queryAll, hayAll);
            // 名称精确匹配加权
            double nameBonus = p.getName() != null && haystack.contains(query.toLowerCase()) ? 0.3 : 0;
            double finalScore = jaccard + nameBonus;

            if (finalScore > 0) {
                scored.add(new AbstractMap.SimpleEntry<>(p, finalScore));
            }
        }

        scored.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        return scored.stream().limit(semanticTopK).map(Map.Entry::getKey).collect(Collectors.toList());
    }

    private Set<String> ngrams(String s, int n) {
        Set<String> result = new HashSet<>();
        if (s == null || s.length() < n) return result;
        for (int i = 0; i <= s.length() - n; i++) {
            result.add(s.substring(i, i + n));
        }
        return result;
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) intersection.size() / union.size();
    }
}
