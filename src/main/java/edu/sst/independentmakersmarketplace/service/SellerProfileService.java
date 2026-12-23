package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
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
import java.util.regex.Pattern;

@Service
public class SellerProfileService {

    private static final Pattern EMAIL_FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int NAME_MIN = 2;
    private static final int NAME_MAX = 100;
    private static final int EMAIL_MAX = 254;
    private static final int DESC_MIN = 5;
    private static final int DESC_MAX = 1000;
    private static final int TAG_COUNT_MAX = 10;
    private static final int TAG_MIN = 1;
    private static final int TAG_MAX = 40;
    private static final int PAGE_SIZE_MAX = 100;

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String shopName = cleanText(request.shopName(), "Shop name", NAME_MIN, NAME_MAX);
        String email = cleanEmail(request.email());
        String description = cleanText(request.description(), "Description", DESC_MIN, DESC_MAX);
        Set<String> categories = cleanCategories(request.categories());

        verifyEmailUnique(email, null);

        SellerProfile entity = new SellerProfile(shopName, email, description, categories);
        return mapRecord(persist(entity, email));
    }

    @Transactional(readOnly = true)
    public SellerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<SellerProfile> result = sellerProfileRepository.findAll(pageable);
        return mapPage(result, page, size);
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        requirePositiveId(id, "Profile ID");
        return mapRecord(loadOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        requirePositiveId(id, "Profile ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        SellerProfile entity = loadOrThrow(id);

        String shopName = cleanText(request.shopName(), "Shop name", NAME_MIN, NAME_MAX);
        String email = cleanEmail(request.email());
        String description = cleanText(request.description(), "Description", DESC_MIN, DESC_MAX);
        Set<String> categories = cleanCategories(request.categories());

        verifyEmailUnique(email, id);

        entity.setShopName(shopName);
        entity.setEmail(email);
        entity.setDescription(description);
        entity.setCategories(categories);

        return mapRecord(persist(entity, email));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        requirePositiveId(id, "Profile ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        SellerProfile entity = loadOrThrow(id);

        if (request.isShopNamePresent()) {
            if (request.getShopName() == null) {
                throw new InvalidRequestException("Shop name must not be null");
            }
            entity.setShopName(cleanText(request.getShopName(), "Shop name", NAME_MIN, NAME_MAX));
        }

        String activeEmail = entity.getEmail();
        if (request.isEmailPresent()) {
            if (request.getEmail() == null) {
                throw new InvalidRequestException("Contact email must not be null");
            }
            activeEmail = cleanEmail(request.getEmail());
            verifyEmailUnique(activeEmail, id);
            entity.setEmail(activeEmail);
        }

        if (request.isDescriptionPresent()) {
            if (request.getDescription() == null) {
                throw new InvalidRequestException("Description must not be null");
            }
            entity.setDescription(cleanText(request.getDescription(), "Description", DESC_MIN, DESC_MAX));
        }

        if (request.isCategoriesPresent()) {
            if (request.getCategories() == null) {
                throw new InvalidRequestException("Categories must not be null");
            }
            entity.setCategories(cleanCategories(request.getCategories()));
        }

        return mapRecord(persist(entity, activeEmail));
    }

    @Transactional(readOnly = true)
    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        String cleanedTag = cleanText(tag, "Tag", TAG_MIN, TAG_MAX);
        Pageable pageable = buildPageable(page, size);
        Page<SellerProfile> result = sellerProfileRepository.findDistinctByTag(cleanedTag, pageable);
        return mapPage(result, page, size);
    }

    private SellerProfile loadOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
                .orElseThrow(() -> new SellerProfileNotFoundException(id));
    }

    private void verifyEmailUnique(String email, Long excludeId) {
        sellerProfileRepository.findByEmailIgnoreCase(email)
                .filter(found -> excludeId == null || !found.getId().equals(excludeId))
                .ifPresent(found -> {
                    throw new DuplicateSellerProfileEmailException(
                            "Contact email is already in use: " + email
                    );
                });
    }

    private SellerProfile persist(SellerProfile entity, String email) {
        try {
            return sellerProfileRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateSellerProfileEmailException(
                    "Contact email is already in use: " + email,
                    ex
            );
        }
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

    private String cleanEmail(String input) {
        if (input == null || input.isBlank()) {
            throw new InvalidRequestException("Contact email must not be blank");
        }
        if (input.length() > EMAIL_MAX) {
            throw new InvalidRequestException("Contact email must be at most " + EMAIL_MAX + " characters");
        }
        if (!EMAIL_FORMAT.matcher(input).matches()) {
            throw new InvalidRequestException("Contact email must be a valid email address");
        }
        return input;
    }

    private Set<String> cleanCategories(List<String> input) {
        if (input == null) {
            throw new InvalidRequestException("Categories array is required");
        }
        if (input.size() > TAG_COUNT_MAX) {
            throw new InvalidRequestException("Categories must contain at most " + TAG_COUNT_MAX + " items");
        }
        Set<String> result = new LinkedHashSet<>();
        Set<String> lowerSeen = new HashSet<>();
        for (String item : input) {
            String trimmed = cleanText(item, "Category", TAG_MIN, TAG_MAX);
            if (lowerSeen.add(trimmed.toLowerCase(Locale.ROOT))) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private SellerProfileResponse mapRecord(SellerProfile entity) {
        return new SellerProfileResponse(
                entity.getId(),
                entity.getShopName(),
                entity.getEmail(),
                entity.getDescription(),
                List.copyOf(entity.getCategories())
        );
    }

    private SellerProfilePageResponse mapPage(Page<SellerProfile> result, int page, int size) {
        List<SellerProfileResponse> items = result.getContent().stream()
                .map(this::mapRecord)
                .toList();
        boolean empty = result.getTotalElements() == 0;
        return new SellerProfilePageResponse(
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
