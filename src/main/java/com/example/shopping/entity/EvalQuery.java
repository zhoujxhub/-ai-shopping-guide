package com.example.shopping.entity;

import jakarta.persistence.*;

/** 评测 QA 对（评测集） */
@Entity
@Table(name = "eval_queries")
public class EvalQuery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String query;

    /** 期望命中的商品 SKU（逗号分隔） */
    @Column(name = "expected_skus", columnDefinition = "TEXT")
    private String expectedSkus;

    /** 期望 category（粗粒度评估用） */
    private String category;

    public EvalQuery() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public String getExpectedSkus() { return expectedSkus; }
    public void setExpectedSkus(String expectedSkus) { this.expectedSkus = expectedSkus; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private Long id; private String query, expectedSkus, category;
        public Builder id(Long v) { this.id = v; return this; }
        public Builder query(String v) { this.query = v; return this; }
        public Builder expectedSkus(String v) { this.expectedSkus = v; return this; }
        public Builder category(String v) { this.category = v; return this; }
        public EvalQuery build() {
            EvalQuery e = new EvalQuery();
            e.id = id; e.query = query; e.expectedSkus = expectedSkus; e.category = category;
            return e;
        }
    }
}
