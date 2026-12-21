package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class SellerProfileService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MAX_NAME_LENGTH = 255;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String shopName = validateRequiredText(request.shopName(), "Shop name", MAX_NAME_LENGTH);
        String email = validateEmail(request.email());
        String description = normalizeOptionalText(request.description(), "Description", MAX_DESCRIPTION_LENGTH);
        Set<String> categories = normalizeTags(request.categories());

        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile(shopName, email, description, categories);
        return toResponse(saveProfile(profile, email));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile profile = getProfileOrThrow(id);

        String shopName = validateRequiredText(request.shopName(), "Shop name", MAX_NAME_LENGTH);
        String email = validateEmail(request.email());
        String description = normalizeOptionalText(request.description(), "Description", MAX_DESCRIPTION_LENGTH);
        Set<String> categories = normalizeTags(request.categories());

        ensureEmailAvailable(email, id);

        profile.setShopName(shopName);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setCategories(categories);

        return toResponse(saveProfile(profile, email));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = getProfileOrThrow(id);

        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        if (request.shopName() != null) {
            profile.setShopName(validateRequiredText(request.shopName(), "Shop name", MAX_NAME_LENGTH));
        }

        String updatedEmail = profile.getEmail();
        if (request.email() != null) {
            updatedEmail = validateEmail(request.email());
            ensureEmailAvailable(updatedEmail, id);
            profile.setEmail(updatedEmail);
        }

        if (request.description() != null) {
            profile.setDescription(normalizeOptionalText(request.description(), "Description", MAX_DESCRIPTION_LENGTH));
        }

        if (request.categories() != null) {
            profile.setCategories(normalizeTags(request.categories()));
        }

        return toResponse(saveProfile(profile, updatedEmail));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return sellerProfileRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        sellerProfileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> currentId == null || !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Contact email is already in use: " + email
                    );
                });
    }

    private SellerProfile saveProfile(SellerProfile profile, String email) {
        try {
            return sellerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Contact email is already in use: " + email,
                    ex
            );
        }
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

    private String validateEmail(String value) {
        String trimmed = validateRequiredText(value, "Contact email", MAX_NAME_LENGTH);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email must be a valid email address");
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
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categories must not contain null or blank values");
            }
            String trimmed = tag.trim();
            if (trimmed.length() > MAX_NAME_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Each category must be at most " + MAX_NAME_LENGTH + " characters"
                );
            }
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getShopName(),
                profile.getEmail(),
                profile.getDescription(),
                List.copyOf(profile.getCategories())
        );
    }
}
