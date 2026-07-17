package com.saiteja.operations.product;

import java.math.BigDecimal;
import java.net.URI;

import com.saiteja.operations.common.api.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product catalogue, inventory and lifecycle operations")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @Operation(summary = "Create a product")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductCreateRequest request) {
        var response = productService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/products/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by internal ID")
    public ProductResponse getById(@PathVariable @Positive Long id) {
        return productService.getById(id);
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort and paginate products")
    public PageResponse<ProductResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) @DecimalMin("0.00") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin("0.00") BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return productService.search(
            search, brand, category, status, minPrice, maxPrice, inStock,
            page, size, sort, direction);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update editable product details")
    public ProductResponse update(@PathVariable @Positive Long id,
                                  @Valid @RequestBody ProductUpdateRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product using its optimistic-lock version")
    public ResponseEntity<Void> delete(
            @PathVariable @Positive Long id,
            @RequestParam @PositiveOrZero Long version) {
        productService.delete(id, version);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a product")
    public ProductResponse changeStatus(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ProductStatusUpdateRequest request) {
        return productService.changeStatus(id, request);
    }

    @PatchMapping("/{id}/inventory")
    @Operation(summary = "Add to or subtract from product inventory")
    public ProductResponse adjustInventory(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ProductInventoryAdjustmentRequest request) {
        return productService.adjustInventory(id, request);
    }

    @PostMapping("/batch/status")
    @Operation(summary = "Apply one status change to selected products")
    public ProductBatchStatusResponse changeStatuses(
            @Valid @RequestBody ProductBatchStatusRequest request) {
        return productService.changeStatuses(request);
    }

    @GetMapping("/by-barcode/{barcode}")
    @Operation(summary = "Get a product by external barcode")
    public ProductResponse getByBarcode(
            @PathVariable @Pattern(regexp = "[0-9]{8,14}") String barcode) {
        return productService.getByBarcode(barcode);
    }

    @GetMapping("/low-stock")
    @Operation(summary = "Page through products at or below an inventory threshold")
    public PageResponse<ProductResponse> getLowStock(
            @RequestParam(defaultValue = "10") @PositiveOrZero Integer threshold,
            @RequestParam(defaultValue = "ACTIVE") ProductStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "inventoryQuantity") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return productService.getLowStock(threshold, status, page, size, sort, direction);
    }
}
