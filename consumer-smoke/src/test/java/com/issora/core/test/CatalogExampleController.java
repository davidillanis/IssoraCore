package com.issora.core.test;

import com.issora.core.infrastructure.graphql.dto.PageRequestDTO;
import com.issora.core.infrastructure.graphql.dto.PageResponseDTO;
import com.issora.core.infrastructure.util.BaseResponseUtils;
import com.issora.core.rest.PublicRestException;
import com.issora.core.rest.RestResponse;
import com.issora.core.rest.RestResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@RestController
class CatalogExampleController {
    private static final Set<String> SORTABLE_FIELDS = Set.of("id", "name");
    private static final long MAX_OFFSET = 20;
    private static final List<Product> PRODUCTS = List.of(
            new Product(17, "tea"), new Product(22, "coffee"), new Product(30, "jam"));

    @InitBinder("productRequest")
    void validateProduct(WebDataBinder binder) {
        binder.addValidators(Validator.forInstanceOf(ProductRequest.class, (product, errors) -> {
            if ("restricted".equals(product.category())) {
                errors.reject("restrictedCategory", "Category is restricted.");
            }
        }));
    }

    @PostMapping("/catalog")
    ResponseEntity<RestResponse<Product>> create(@Valid @RequestBody ProductRequest product, BindingResult binding) {
        return RestResponses.create(binding, "INVALID_PRODUCT", () -> createProduct(product));
    }

    @GetMapping("/catalog")
    ResponseEntity<RestResponse<List<Product>>> getAll(@RequestParam(defaultValue = "") String prefix) {
        return RestResponses.getAll(() -> findProducts(prefix));
    }

    @GetMapping("/legacy/catalog")
    CompletableFuture<ResponseEntity<?>> legacyList(@RequestParam(defaultValue = "") String prefix) {
        return BaseResponseUtils.list(findProducts(prefix));
    }

    @GetMapping("/catalog/page")
    ResponseEntity<RestResponse<PageResponseDTO<Product>>> getPage(PageRequestDTO request) {
        return RestResponses.execute(HttpStatus.OK, () -> findPage(request));
    }

    private Product createProduct(ProductRequest request) {
        return switch (request.name()) {
            case "tea" -> throw PublicRestException.of(HttpStatus.CONFLICT, "Product exists",
                    List.of("Choose another name."), "PRODUCT_EXISTS");
            case "failure" -> throw new IllegalStateException("private catalog diagnostic");
            default -> new Product(31, request.name());
        };
    }

    private List<Product> findProducts(String prefix) {
        return switch (prefix) {
            case "restricted" -> throw PublicRestException.of(HttpStatus.FORBIDDEN, "Catalog is restricted",
                    List.of());
            case "failure" -> throw new IllegalStateException("private catalog diagnostic");
            default -> PRODUCTS.stream().filter(product -> product.name().startsWith(prefix)).toList();
        };
    }

    private PageResponseDTO<Product> findPage(PageRequestDTO request) {
        Pageable pageable = validatedPageable(request);
        var products = PRODUCTS;
        var order = pageable.getSort().iterator();
        if (order.hasNext()) {
            var sort = order.next();
            Comparator<Product> comparator = "name".equals(sort.getProperty())
                    ? Comparator.comparing(Product::name) : Comparator.comparingInt(Product::id);
            products = products.stream().sorted(sort.isAscending() ? comparator : comparator.reversed()).toList();
        }
        int start = (int) Math.min(pageable.getOffset(), products.size());
        int end = Math.min(start + pageable.getPageSize(), products.size());
        return PageResponseDTO.of(new PageImpl<>(products.subList(start, end), pageable, products.size()));
    }

    private Pageable validatedPageable(PageRequestDTO request) {
        try {
            return request.toPageable(SORTABLE_FIELDS, MAX_OFFSET);
        } catch (IllegalArgumentException invalidPage) {
            throw PublicRestException.of(HttpStatus.BAD_REQUEST, "Invalid pagination",
                    List.of("Sort by id or name and use an offset of at most 20."), "INVALID_PAGINATION");
        }
    }

    record ProductRequest(@NotBlank(message = "Required.") String name, String category) {}

    record Product(int id, String name) {}
}
