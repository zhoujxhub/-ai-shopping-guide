package com.example.shopping.controller;

import com.example.shopping.entity.EvalQuery;
import com.example.shopping.entity.Product;
import com.example.shopping.repository.EvalQueryRepository;
import com.example.shopping.repository.ProductRepository;
import com.example.shopping.service.RecallService;
import com.example.shopping.service.RrfService;
import com.example.shopping.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/eval")
public class EvalController {

    private final EvalQueryRepository evalRepo;
    private final ProductRepository productRepo;
    private final RecallService recallService;
    private final RrfService rrfService;
    private final SearchService searchService;

    public EvalController(EvalQueryRepository evalRepo, ProductRepository productRepo,
                          RecallService recallService, RrfService rrfService, SearchService searchService) {
        this.evalRepo = evalRepo; this.productRepo = productRepo;
        this.recallService = recallService; this.rrfService = rrfService; this.searchService = searchService;
    }

    /** 跑评测 → 返回命中率报告 */
    @PostMapping("/run")
    public Map<String, Object> run() {
        // 如果评测集为空，自动生成一批
        if (evalRepo.count() == 0) autoSeedEval();

        List<EvalQuery> queries = evalRepo.findAll();
        int hitCount = 0;
        int categoryHitCount = 0;
        List<Map<String, Object>> details = new ArrayList<>();

        for (EvalQuery eq : queries) {
            // 跑完整召回融合
            var channels = recallService.recall(eq.getQuery());
            var fused = rrfService.fuse(channels);

            Set<Long> expected = new HashSet<>();
            if (eq.getExpectedSkus() != null) {
                for (String s : eq.getExpectedSkus().split("[,，;；]")) {
                    try { expected.add(Long.parseLong(s.trim())); } catch (Exception ignored) {}
                }
            }

            Set<Long> topIds = new HashSet<>();
            for (int i = 0; i < Math.min(5, fused.size()); i++) {
                topIds.add(fused.get(i).product.getId());
            }

            boolean hit = expected.isEmpty() ? false : topIds.stream().anyMatch(expected::contains);
            if (hit) hitCount++;

            boolean categoryHit = false;
            if (eq.getCategory() != null) {
                for (int i = 0; i < Math.min(5, fused.size()); i++) {
                    if (eq.getCategory().equalsIgnoreCase(fused.get(i).product.getCategory())) {
                        categoryHit = true; break;
                    }
                }
            }
            if (categoryHit) categoryHitCount++;

            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("query", eq.getQuery());
            detail.put("hit", hit);
            detail.put("categoryHit", categoryHit);
            detail.put("topProducts", fused.stream().limit(5).map(s -> s.product.getName() + "(¥" + s.product.getPrice() + ")").toList());
            details.add(detail);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalQueries", queries.size());
        result.put("skuHitCount", hitCount);
        result.put("skuHitRate", queries.isEmpty() ? 0 : Math.round(100.0 * hitCount / queries.size() * 10.0) / 10.0);
        result.put("categoryHitCount", categoryHitCount);
        result.put("categoryHitRate", queries.isEmpty() ? 0 : Math.round(100.0 * categoryHitCount / queries.size() * 10.0) / 10.0);
        result.put("rrfK", rrfService.getK());
        result.put("details", details);
        return result;
    }

    private void autoSeedEval() {
        List<EvalQuery> seed = List.of(
                EvalQuery.builder().query("预算5000想买个能打游戏的笔记本")
                        .category("笔记本").expectedSkus("2,7").build(),
                EvalQuery.builder().query("3000以内买个轻薄本")
                        .category("笔记本").expectedSkus("6").build(),
                EvalQuery.builder().query("苹果手机最新款 256G")
                        .category("手机").expectedSkus("8").build(),
                EvalQuery.builder().query("专业降噪头戴耳机")
                        .category("耳机").expectedSkus("13").build(),
                EvalQuery.builder().query("预算2万 满血RTX4090游戏本")
                        .category("笔记本").expectedSkus("2").build(),
                EvalQuery.builder().query("学生党预算4000以内的笔记本电脑")
                        .category("笔记本").expectedSkus("6").build(),
                EvalQuery.builder().query("华为旗舰手机 拍照好")
                        .category("手机").expectedSkus("9").build(),
                EvalQuery.builder().query("索尼降噪耳机 WH-1000XM 最新款")
                        .category("耳机").expectedSkus("13").build()
        );
        evalRepo.saveAll(seed);
    }

    /** 评测集管理 */
    @GetMapping
    public List<EvalQuery> list() { return evalRepo.findAll(); }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        evalRepo.deleteAll();
        autoSeedEval();
        Map<String, Object> r = new HashMap<>();
        r.put("seeded", evalRepo.count());
        return r;
    }
}
