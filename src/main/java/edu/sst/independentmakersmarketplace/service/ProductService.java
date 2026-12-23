package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ProductService {

    private static final int NAME_MIN = 2;
    private static final int NAME_MAX = 100;
    private static final int DESC_MIN = 5;
    private static final int DESC_MAX = 1000;
    private static final int TAG_COUNT_MAX = 10;
    private static final int TAG_MIN = 1;
    private static final int TAG_MAX = 40;
    private static final int PAGE_SIZE_MAX = 100;

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String name = cleanText(request.name(), "Product name", NAME_MIN, NAME_MAX);
        String description = cleanText(request.description(), "Description", DESC_MIN, DESC_MAX);
        Set<String> tags = cleanTags(request.tags());
        requirePositiveId(request.ownerId(), "Owner ID");
        SellerProfile owner = loadOwnerOrThrow(request.ownerId());

        Product entity = new Product(name, description, tags, owner);
        return mapRecord(productRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<Product> result = productRepository.findAll(pageable);
        return mapPage(result, page, size);
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        requirePositiveId(id, "Listing ID");
        return mapRecord(loadProductOrThrow(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        requirePositiveId(id, "Listing ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Product entity = loadProductOrThrow(id);

        String name = cleanText(request.name(), "Product name", NAME_MIN, NAME_MAX);
        String description = cleanText(request.description(), "Description", DESC_MIN, DESC_MAX);
        Set<String> tags = cleanTags(request.tags());
        requirePositiveId(request.ownerId(), "Owner ID");
        SellerProfile owner = loadOwnerOrThrow(request.ownerId());

        entity.setName(name);
        entity.setDescription(description);
        entity.setTags(tags);
        entity.setOwner(owner);

        return mapRecord(productRepository.save(entity));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        requirePositiveId(id, "Listing ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Product entity = loadProductOrThrow(id);

        if (request.isNamePresent()) {
            if (request.getName() == null) {
                throw new InvalidRequestException("Product name must not be null");
            }
            entity.setName(cleanText(request.getName(), "Product name", NAME_MIN, NAME_MAX));
        }

        if (request.isDescriptionPresent()) {
            if (request.getDescription() == null) {
                throw new InvalidRequestException("Description must not be null");
            }
            entity.setDescription(cleanText(request.getDescription(), "Description", DESC_MIN, DESC_MAX));
        }

        if (request.isTagsPresent()) {
            if (request.getTags() == null) {
                throw new InvalidRequestException("Tags must not be null");
            }
            entity.setTags(cleanTags(request.getTags()));
        }

        if (request.isOwnerIdPresent()) {
            if (request.getOwnerId() == null) {
                throw new InvalidRequestException("Owner ID must not be null");
            }
            requirePositiveId(request.getOwnerId(), "Owner ID");
            entity.setOwner(loadOwnerOrThrow(request.getOwnerId()));
        }

        return mapRecord(productRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse searchByTag(String tag, int page, int size) {
        String cleanedTag = cleanText(tag, "Tag", TAG_MIN, TAG_MAX);
        Pageable pageable = buildPageable(page, size);
        Page<Product> result = productRepository.findDistinctByTag(cleanedTag, pageable);
        return mapPage(result, page, size);
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        requirePositiveId(ownerId, "Owner ID");
        Pageable pageable = buildPageable(page, size);
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new SellerProfileNotFoundException(ownerId);
        }
        Page<Product> result = productRepository.findByOwner_Id(ownerId, pageable);
        return mapPage(result, page, size);
    }

    private Product loadProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private SellerProfile loadOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new SellerProfileNotFoundException(ownerId));
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Page index must be 0 or greater");
        }
        if (size < 1 || size > PAGE_SIZE_MAX) {
            throw new InvalidRequestException("Page size must be between 1 and " + PAGE_SIZE_MAX);
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private void requirePositiveId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(label + " must be a positive number");
        }
    }

    private String cleanText(String input, String label, int min, int max) {
        if (input == null || input.isBlank()) {
            throw new InvalidRequestException(label + " must not be blank");
        }
        String trimmed = input.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidRequestException(
                    label + " must be between " + min + " and " + max + " characters after trimming"
            );
        }
        return trimmed;
    }

    private Set<String> cleanTags(List<String> input) {
        if (input == null) {
            throw new InvalidRequestException("Tags array is required");
        }
        if (input.size() > TAG_COUNT_MAX) {
            throw new InvalidRequestException("Tags must contain at most " + TAG_COUNT_MAX + " items");
        }
        Set<String> result = new LinkedHashSet<>();
        Set<String> lowerSeen = new HashSet<>();
        for (String item : input) {
            String trimmed = cleanText(item, "Tag", TAG_MIN, TAG_MAX);
            if (lowerSeen.add(trimmed.toLowerCase(Locale.ROOT))) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private ProductResponse mapRecord(Product entity) {
        return new ProductResponse(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                List.copyOf(entity.getTags()),
                entity.getOwner().getId()
        );
    }

    private ProductPageResponse mapPage(Page<Product> result, int page, int size) {
        List<ProductResponse> items = result.getContent().stream()
                .map(this::mapRecord)
                .toList();
        boolean empty = result.getTotalElements() == 0;
        return new ProductPageResponse(
                items,
                page,
                size,
                result.getTotalElements(),
                empty ? 0 : result.getTotalPages(),
                empty || result.isFirst(),
                empty || result.isLast()
        );
    }
}
