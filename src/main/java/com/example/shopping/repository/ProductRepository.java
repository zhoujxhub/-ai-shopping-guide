package com.example.shopping.repository;

import com.example.shopping.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /** 热门按销量排序 */
    @Query("SELECT p FROM Product p ORDER BY p.sales7d DESC")
    List<Product> findHotProducts(Pageable pageable);

    default List<Product> findTopByOrderBySales7dDesc(int limit) {
        return findHotProducts(PageRequest.of(0, limit));
    }

    /** 按品类 */
    List<Product> findByCategory(String category);

    /** 价格区间 */
    List<Product> findByPriceBetween(double min, double max);

    /** 参数过滤：CPU + GPU + RAM + 价格区间 */
    @Query("SELECT p FROM Product p WHERE " +
           "(:cpu IS NULL OR :cpu = '' OR LOWER(p.cpuModel) LIKE CONCAT('%', LOWER(:cpu), '%')) AND " +
           "(:gpu IS NULL OR :gpu = '' OR LOWER(p.gpuModel) LIKE CONCAT('%', LOWER(:gpu), '%')) AND " +
           "(:minPrice IS NULL OR p.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR p.price <= :maxPrice) AND " +
           "(:minRam IS NULL OR p.ramGb >= :minRam)")
    List<Product> filter(@Param("cpu") String cpu,
                         @Param("gpu") String gpu,
                         @Param("minPrice") Double minPrice,
                         @Param("maxPrice") Double maxPrice,
                         @Param("minRam") Integer minRam);
}
