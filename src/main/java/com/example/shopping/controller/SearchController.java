package com.example.shopping.controller;

import com.example.shopping.entity.Product;
import com.example.shopping.repository.ProductRepository;
import com.example.shopping.service.CardService;
import com.example.shopping.service.IndexService;
import com.example.shopping.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final SearchService searchService;
    private final ProductRepository productRepo;
    private final IndexService indexService;

    public SearchController(SearchService searchService, ProductRepository productRepo, IndexService indexService) {
        this.searchService = searchService;
        this.productRepo = productRepo;
        this.indexService = indexService;
    }

    /** 导购主入口：自然语言 query → 推荐卡片 */
    @PostMapping("/search")
    public Map<String, Object> search(@RequestBody Map<String, String> body) {
        String query = body.get("query");
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query 不能为空");
        }
        CardService.RecommendationCard card = searchService.search(query);

        Map<String, Object> result = new HashMap<>();
        result.put("query", query);
        result.put("summary", card.summary());
        result.put("items", card.items());
        return result;
    }

    /** 商品详情 */
    @GetMapping("/product/{id}")
    public Product getProduct(@PathVariable Long id) {
        return productRepo.findById(id).orElseThrow();
    }

    /** 所有商品（调试用） */
    @GetMapping("/products")
    public List<Product> listProducts() {
        return productRepo.findAll();
    }

    /** 重新 seed */
    @PostMapping("/admin/seed")
    public Map<String, Object> reseed() {
        productRepo.deleteAll();
        indexService.seed();
        Map<String, Object> r = new HashMap<>();
        r.put("seeded", productRepo.count());
        return r;
    }

    /** 健康检查 */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> r = new HashMap<>();
        r.put("status", "ok");
        r.put("products", productRepo.count());
        return r;
    }
}
