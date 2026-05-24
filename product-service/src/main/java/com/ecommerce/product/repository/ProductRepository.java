package com.ecommerce.product.repository;

import com.ecommerce.product.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID>,
        JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);
    Optional<Product> findBySku(String sku);

    Page<Product> findByCategoryAndStatus(
        String category, Product.ProductStatus status, Pageable pageable);

    Page<Product> findByBrandAndStatus(
        String brand, Product.ProductStatus status, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' " +
           "AND (LOWER(p.name) LIKE LOWER(CONCAT('%',:kw,'%')) " +
           "  OR LOWER(p.description) LIKE LOWER(CONCAT('%',:kw,'%')) " +
           "  OR LOWER(p.brand) LIKE LOWER(CONCAT('%',:kw,'%')))")
    Page<Product> searchByKeyword(@Param("kw") String keyword, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' " +
           "AND p.price BETWEEN :min AND :max ORDER BY p.rating DESC")
    Page<Product> findByPriceRange(
        @Param("min") BigDecimal min, @Param("max") BigDecimal max, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isFeatured = true AND p.status = 'ACTIVE' " +
           "ORDER BY p.rating DESC")
    List<Product> findFeaturedProducts(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' " +
           "AND p.category = :category AND p.id != :excludeId " +
           "ORDER BY p.rating DESC LIMIT :limit")
    List<Product> findSimilarProducts(
        @Param("category") String category,
        @Param("excludeId") UUID excludeId,
        @Param("limit") int limit);

    @Query("SELECT p FROM Product p ORDER BY p.reviewCount DESC LIMIT :limit")
    List<Product> findTrendingProducts(@Param("limit") int limit);

    List<Product> findByIdIn(List<UUID> ids);

    long countByCategory(String category);
}
