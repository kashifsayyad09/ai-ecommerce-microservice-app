package com.ecommerce.product.service;

import com.ecommerce.product.dto.ProductDtos.*;
import com.ecommerce.product.events.ProductEventPublisher;
import com.ecommerce.product.exception.ProductNotFoundException;
import com.ecommerce.product.model.Product;
import com.ecommerce.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductEventPublisher eventPublisher;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest req) {
        String slug = generateSlug(req.getName()) + "-" + System.currentTimeMillis();
        Product product = Product.builder()
            .name(req.getName())
            .slug(slug)
            .sku(req.getSku())
            .description(req.getDescription())
            .shortDescription(req.getShortDescription())
            .brand(req.getBrand())
            .category(req.getCategory())
            .subCategory(req.getSubCategory())
            .price(req.getPrice())
            .discountedPrice(req.getDiscountedPrice())
            .costPrice(req.getCostPrice())
            .imageUrl(req.getImageUrl())
            .images(req.getImages() != null ? req.getImages() : List.of())
            .tags(req.getTags() != null ? req.getTags() : List.of())
            .specifications(req.getSpecifications() != null ? req.getSpecifications() : java.util.Map.of())
            .weight(req.getWeight())
            .dimensions(req.getDimensions())
            .isFeatured(req.getIsFeatured() != null ? req.getIsFeatured() : false)
            .isDigital(req.getIsDigital() != null ? req.getIsDigital() : false)
            .status(Product.ProductStatus.ACTIVE)
            .build();

        Product saved = productRepository.save(product);
        log.info("Product created: {} ({})", saved.getName(), saved.getId());

        // Publish event for AI service to index in vector store
        eventPublisher.publishProductCreated(saved);

        return toResponse(saved);
    }

    @Cacheable(value = "products", key = "#id")
    public ProductResponse getProductById(UUID id) {
        return toResponse(findById(id));
    }

    @Cacheable(value = "products", key = "'slug:' + #slug")
    public ProductResponse getProductBySlug(String slug) {
        return productRepository.findBySlug(slug)
            .map(this::toResponse)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + slug));
    }

    public ProductPageResponse searchProducts(ProductSearchRequest req) {
        Pageable pageable = buildPageable(req.getSortBy(), req.getPage(), req.getSize());

        Page<Product> page;
        if (req.getKeyword() != null && !req.getKeyword().isBlank()) {
            page = productRepository.searchByKeyword(req.getKeyword(), pageable);
        } else if (req.getCategory() != null) {
            page = productRepository.findByCategoryAndStatus(
                req.getCategory(), Product.ProductStatus.ACTIVE, pageable);
        } else if (req.getMinPrice() != null && req.getMaxPrice() != null) {
            page = productRepository.findByPriceRange(req.getMinPrice(), req.getMaxPrice(), pageable);
        } else {
            page = productRepository.findAll(pageable);
        }

        return ProductPageResponse.builder()
            .content(page.getContent().stream().map(this::toResponse).collect(Collectors.toList()))
            .pageNumber(page.getNumber())
            .pageSize(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .last(page.isLast())
            .build();
    }

    @Cacheable(value = "products:category", key = "#category + ':' + #page")
    public ProductPageResponse getProductsByCategory(String category, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("rating").descending());
        Page<Product> result = productRepository.findByCategoryAndStatus(
            category, Product.ProductStatus.ACTIVE, pageable);
        return ProductPageResponse.builder()
            .content(result.getContent().stream().map(this::toResponse).collect(Collectors.toList()))
            .pageNumber(result.getNumber())
            .pageSize(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .last(result.isLast())
            .build();
    }

    public List<ProductResponse> getTrendingProducts(int limit) {
        return productRepository.findTrendingProducts(limit)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProductResponse> getFeaturedProducts(int limit) {
        return productRepository.findFeaturedProducts(PageRequest.of(0, limit))
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProductResponse> getSimilarProducts(UUID productId, int limit) {
        Product p = findById(productId);
        return productRepository.findSimilarProducts(p.getCategory(), productId, limit)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProductResponse> getProductsByIds(List<UUID> ids) {
        return productRepository.findByIdIn(ids)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public ProductResponse updateProduct(UUID id, UpdateProductRequest req) {
        Product product = findById(id);
        if (req.getName() != null) product.setName(req.getName());
        if (req.getDescription() != null) product.setDescription(req.getDescription());
        if (req.getShortDescription() != null) product.setShortDescription(req.getShortDescription());
        if (req.getPrice() != null) product.setPrice(req.getPrice());
        if (req.getDiscountedPrice() != null) product.setDiscountedPrice(req.getDiscountedPrice());
        if (req.getImageUrl() != null) product.setImageUrl(req.getImageUrl());
        if (req.getTags() != null) product.setTags(req.getTags());
        if (req.getSpecifications() != null) product.setSpecifications(req.getSpecifications());
        if (req.getStatus() != null)
            product.setStatus(Product.ProductStatus.valueOf(req.getStatus()));
        if (req.getIsFeatured() != null) product.setIsFeatured(req.getIsFeatured());

        Product updated = productRepository.save(product);
        eventPublisher.publishProductUpdated(updated);
        log.info("Product updated: {}", updated.getId());
        return toResponse(updated);
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public void deleteProduct(UUID id) {
        Product p = findById(id);
        p.setStatus(Product.ProductStatus.DISCONTINUED);
        productRepository.save(p);
        log.info("Product soft-deleted: {}", id);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Product findById(UUID id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
    }

    private ProductResponse toResponse(Product p) {
        return ProductResponse.builder()
            .id(p.getId()).name(p.getName()).slug(p.getSlug())
            .description(p.getDescription()).shortDescription(p.getShortDescription())
            .sku(p.getSku()).brand(p.getBrand()).category(p.getCategory())
            .subCategory(p.getSubCategory()).price(p.getPrice())
            .discountedPrice(p.getDiscountedPrice()).rating(p.getRating())
            .reviewCount(p.getReviewCount()).imageUrl(p.getImageUrl())
            .images(p.getImages()).tags(p.getTags())
            .specifications(p.getSpecifications()).weight(p.getWeight())
            .dimensions(p.getDimensions()).status(p.getStatus().name())
            .isFeatured(p.getIsFeatured()).isDigital(p.getIsDigital())
            .createdAt(p.getCreatedAt()).updatedAt(p.getUpdatedAt())
            .build();
    }

    private String generateSlug(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
            .replaceAll("[^\\p{ASCII}]", "")
            .toLowerCase()
            .replaceAll("[^a-z0-9\\s-]", "")
            .replaceAll("\\s+", "-");
    }

    private Pageable buildPageable(String sortBy, int page, int size) {
        Sort sort = switch (sortBy != null ? sortBy : "") {
            case "price_asc"  -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "rating"     -> Sort.by("rating").descending();
            case "newest"     -> Sort.by("createdAt").descending();
            default           -> Sort.by("rating").descending();
        };
        return PageRequest.of(page, size > 0 ? size : 20, sort);
    }
}
