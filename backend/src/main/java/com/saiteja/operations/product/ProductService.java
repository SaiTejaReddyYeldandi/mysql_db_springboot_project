package com.saiteja.operations.product;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.saiteja.operations.common.api.PageResponse;
import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.common.error.ResourceConflictException;
import com.saiteja.operations.common.error.ResourceNotFoundException;
import com.saiteja.operations.common.error.StaleResourceException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> PRODUCT_SORT_FIELDS = Set.of(
        "id", "externalBarcode", "productName", "brand", "primaryCategory",
        "nutritionGrade", "unitPrice", "inventoryQuantity", "status", "createdAt", "updatedAt"
    );

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final Clock clock;

    @Autowired
    public ProductService(ProductRepository productRepository, ProductMapper productMapper) {
        this(productRepository, productMapper, Clock.systemUTC());
    }

    ProductService(ProductRepository productRepository, ProductMapper productMapper, Clock clock) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.clock = clock;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        var barcode = normalizeRequired(request.externalBarcode());
        if (productRepository.existsByExternalBarcode(barcode)) {
            throw new ResourceConflictException("Product barcode " + barcode + " already exists");
        }

        var now = Instant.now(clock);
        var product = Product.create(
            barcode,
            normalizeRequired(request.productName()),
            normalizeOptional(request.brand()),
            normalizeOptional(request.primaryCategory()),
            normalizeOptional(request.quantityDescription()),
            normalizeNutritionGrade(request.nutritionGrade()),
            request.unitPrice(),
            request.inventoryQuantity(),
            now
        );
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    public ProductResponse getById(Long id) {
        return productMapper.toResponse(requireProduct(id));
    }

    public ProductResponse getByBarcode(String barcode) {
        var normalizedBarcode = normalizeRequired(barcode);
        var product = productRepository.findByExternalBarcode(normalizedBarcode)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Product barcode " + normalizedBarcode + " was not found"));
        return productMapper.toResponse(product);
    }

    public PageResponse<ProductResponse> search(
            String search, String brand, String category, ProductStatus status,
            BigDecimal minPrice, BigDecimal maxPrice, Boolean inStock,
            int page, int size, String sort, String direction) {
        validatePriceRange(minPrice, maxPrice);
        var pageable = productPageRequest(page, size, sort, direction);
        var specification = ProductSpecifications.withFilters(
            search, brand, category, status, minPrice, maxPrice, inStock);
        return PageResponse.from(productRepository.findAll(specification, pageable)
            .map(productMapper::toResponse));
    }

    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest request) {
        var product = requireProduct(id);
        verifyVersion(product, request.version());
        product.updateDetails(
            normalizeRequired(request.productName()),
            normalizeOptional(request.brand()),
            normalizeOptional(request.primaryCategory()),
            normalizeOptional(request.quantityDescription()),
            normalizeNutritionGrade(request.nutritionGrade()),
            request.unitPrice(),
            Instant.now(clock)
        );
        productRepository.flush();
        return productMapper.toResponse(product);
    }

    @Transactional
    public void delete(Long id, Long expectedVersion) {
        var product = requireProduct(id);
        verifyVersion(product, expectedVersion);
        productRepository.delete(product);
        productRepository.flush();
    }

    @Transactional
    public ProductResponse changeStatus(Long id, ProductStatusUpdateRequest request) {
        var product = requireProduct(id);
        verifyVersion(product, request.version());
        product.changeStatus(request.status(), Instant.now(clock));
        productRepository.flush();
        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse adjustInventory(Long id, ProductInventoryAdjustmentRequest request) {
        if (request.adjustment() == 0) {
            throw new InvalidRequestException("Inventory adjustment must not be zero");
        }
        var product = requireProduct(id);
        verifyVersion(product, request.version());

        final int adjustedQuantity;
        try {
            adjustedQuantity = Math.addExact(product.getInventoryQuantity(), request.adjustment());
        }
        catch (ArithmeticException exception) {
            throw new ResourceConflictException("Inventory adjustment exceeds the supported range");
        }
        if (adjustedQuantity < 0) {
            throw new ResourceConflictException(
                "Inventory adjustment would make product " + id + " quantity negative");
        }

        product.setInventoryQuantity(adjustedQuantity, Instant.now(clock));
        productRepository.flush();
        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductBatchStatusResponse changeStatuses(ProductBatchStatusRequest request) {
        var seenIds = new HashSet<Long>();
        for (var item : request.products()) {
            if (!seenIds.add(item.id())) {
                throw new InvalidRequestException("Product batch contains duplicate ID " + item.id());
            }
        }

        var products = request.products().stream().map(item -> {
            var product = requireProduct(item.id());
            verifyVersion(product, item.version());
            return product;
        }).toList();

        var now = Instant.now(clock);
        products.forEach(product -> product.changeStatus(request.status(), now));
        productRepository.flush();
        return new ProductBatchStatusResponse(
            products.size(), request.status(), products.stream().map(Product::getId).toList());
    }

    public PageResponse<ProductResponse> getLowStock(Integer threshold, ProductStatus status,
                                                      int page, int size, String sort,
                                                      String direction) {
        if (threshold < 0) {
            throw new InvalidRequestException("Low-stock threshold must be zero or greater");
        }
        var pageable = productPageRequest(page, size, sort, direction);
        return PageResponse.from(productRepository
            .findByInventoryQuantityLessThanEqualAndStatus(threshold, status, pageable)
            .map(productMapper::toResponse));
    }

    private Product requireProduct(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " was not found"));
    }

    private void verifyVersion(Product product, Long expectedVersion) {
        if (!Objects.equals(product.getVersion(), expectedVersion)) {
            throw new StaleResourceException(
                "Product " + product.getId() + " has version " + product.getVersion()
                    + ", but request supplied version " + expectedVersion);
        }
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.signum() < 0
                || maxPrice != null && maxPrice.signum() < 0) {
            throw new InvalidRequestException("Product price filters must be zero or greater");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidRequestException("Minimum price must not exceed maximum price");
        }
    }

    private PageRequest productPageRequest(int page, int size, String sort, String direction) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be zero or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!PRODUCT_SORT_FIELDS.contains(sort)) {
            throw new InvalidRequestException(
                "Unsupported sort field " + sort + "; allowed values are " + PRODUCT_SORT_FIELDS);
        }

        try {
            return PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sort));
        }
        catch (IllegalArgumentException exception) {
            throw new InvalidRequestException("Sort direction must be asc or desc");
        }
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeNutritionGrade(String value) {
        var normalized = normalizeOptional(value);
        return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
    }
}
