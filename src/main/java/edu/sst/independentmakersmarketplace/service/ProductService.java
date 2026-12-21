package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ProductService {

    private static final int MAX_NAME_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        String name = validateRequiredText(request.name(), "Product name", MAX_NAME_LENGTH);
        String description = normalizeOptionalText(request.description(), "Description", MAX_DESCRIPTION_LENGTH);
        Set<String> tags = normalizeTags(request.tags());
        SellerProfile owner = getOwnerOrThrow(request.ownerId());

        Product product = new Product(name, description, tags, owner);
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(getProductOrThrow(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = getProductOrThrow(id);

        String name = validateRequiredText(request.name(), "Product name", MAX_NAME_LENGTH);
        String description = normalizeOptionalText(request.description(), "Description", MAX_DESCRIPTION_LENGTH);
        Set<String> tags = normalizeTags(request.tags());
        SellerProfile owner = getOwnerOrThrow(request.ownerId());

        product.setName(name);
        product.setDescription(description);
        product.setTags(tags);
        product.setOwner(owner);

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = getProductOrThrow(id);

        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        if (request.name() != null) {
            product.setName(validateRequiredText(request.name(), "Product name", MAX_NAME_LENGTH));
        }

        if (request.description() != null) {
            product.setDescription(normalizeOptionalText(request.description(), "Description", MAX_DESCRIPTION_LENGTH));
        }

        if (request.tags() != null) {
            product.setTags(normalizeTags(request.tags()));
        }

        if (request.ownerId() != null) {
            if (request.ownerId() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must be a positive number");
            }
            product.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return productRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByOwnerId(Long ownerId) {
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Seller profile not found with id: " + ownerId
            );
        }
        return productRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product listing not found with id: " + id
                ));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller profile not found with id: " + ownerId
                ));
    }

    private String validateRequiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must be at most " + maxLength + " characters"
            );
        }
        return trimmed;
    }

    private String normalizeOptionalText(String value, String fieldName, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must be at most " + maxLength + " characters"
            );
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            return new LinkedHashSet<>();
        }
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not contain null or blank values");
            }
            String trimmed = tag.trim();
            if (trimmed.length() > MAX_NAME_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Each tag must be at most " + MAX_NAME_LENGTH + " characters"
                );
            }
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                List.copyOf(product.getTags()),
                product.getOwner().getId()
        );
    }
}
