package com.example.shopping.entity;

import jakarta.persistence.*;

/** 商品数据（模拟电商商品） */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;   // 如 笔记本/手机/耳机

    /** CPU 型号（参数过滤用） */
    @Column(name = "cpu_model")
    private String cpuModel;

    /** GPU 型号（参数过滤用） */
    @Column(name = "gpu_model")
    private String gpuModel;

    @Column(name = "ram_gb")
    private Integer ramGb;

    @Column(name = "storage_gb")
    private Integer storageGb;

    @Column(nullable = false)
    private Double price;

    /** 描述文本（向量召回用） */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** 近 7 天销量（热门召回用） */
    @Column(name = "sales_7d")
    private Integer sales7d;

    /** 评分 0-5 */
    private Double rating;

    /** 封面图 URL */
    @Column(name = "image_url")
    private String imageUrl;

    public Product() {}

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private Long id; private String name, category, cpuModel, gpuModel, description, imageUrl;
        private Integer ramGb, storageGb, sales7d;
        private Double price, rating;
        public Builder id(Long v) { this.id = v; return this; }
        public Builder name(String v) { this.name = v; return this; }
        public Builder category(String v) { this.category = v; return this; }
        public Builder cpuModel(String v) { this.cpuModel = v; return this; }
        public Builder gpuModel(String v) { this.gpuModel = v; return this; }
        public Builder ramGb(Integer v) { this.ramGb = v; return this; }
        public Builder storageGb(Integer v) { this.storageGb = v; return this; }
        public Builder price(Double v) { this.price = v; return this; }
        public Builder description(String v) { this.description = v; return this; }
        public Builder sales7d(Integer v) { this.sales7d = v; return this; }
        public Builder rating(Double v) { this.rating = v; return this; }
        public Builder imageUrl(String v) { this.imageUrl = v; return this; }
        public Product build() {
            Product p = new Product();
            p.id = id; p.name = name; p.category = category; p.cpuModel = cpuModel; p.gpuModel = gpuModel;
            p.ramGb = ramGb; p.storageGb = storageGb; p.price = price; p.description = description;
            p.sales7d = sales7d; p.rating = rating; p.imageUrl = imageUrl;
            return p;
        }
    }

    // getter/setter（手写，不要 Lombok）
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCpuModel() { return cpuModel; }
    public void setCpuModel(String cpuModel) { this.cpuModel = cpuModel; }
    public String getGpuModel() { return gpuModel; }
    public void setGpuModel(String gpuModel) { this.gpuModel = gpuModel; }
    public Integer getRamGb() { return ramGb; }
    public void setRamGb(Integer ramGb) { this.ramGb = ramGb; }
    public Integer getStorageGb() { return storageGb; }
    public void setStorageGb(Integer storageGb) { this.storageGb = storageGb; }
    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getSales7d() { return sales7d; }
    public void setSales7d(Integer sales7d) { this.sales7d = sales7d; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
