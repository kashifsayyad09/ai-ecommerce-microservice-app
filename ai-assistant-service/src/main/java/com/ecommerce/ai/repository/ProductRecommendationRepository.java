package com.ecommerce.ai.repository;

import com.ecommerce.ai.model.ProductRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ProductRecommendationRepository extends JpaRepository<ProductRecommendation, UUID> {

    @Query("SELECT pr FROM ProductRecommendation pr WHERE pr.userId = :userId " +
           "AND pr.createdAt >= :since ORDER BY pr.relevanceScore DESC LIMIT :limit")
    List<ProductRecommendation> findTopRecommendationsForUser(
        @Param("userId") String userId,
        @Param("since") LocalDateTime since,
        @Param("limit") int limit);

    @Query("SELECT pr FROM ProductRecommendation pr WHERE pr.userId = :userId " +
           "AND pr.recommendationType = :type ORDER BY pr.relevanceScore DESC")
    List<ProductRecommendation> findByUserAndType(
        @Param("userId") String userId,
        @Param("type") ProductRecommendation.RecommendationType type);

    @Query("SELECT pr.productId, COUNT(pr) as clickCount FROM ProductRecommendation pr " +
           "WHERE pr.isClicked = true AND pr.createdAt >= :since " +
           "GROUP BY pr.productId ORDER BY clickCount DESC LIMIT 10")
    List<Object[]> findTopClickedProducts(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(pr) FROM ProductRecommendation pr " +
           "WHERE pr.userId = :userId AND pr.isPurchased = true")
    Long countPurchasedRecommendations(@Param("userId") String userId);
}
