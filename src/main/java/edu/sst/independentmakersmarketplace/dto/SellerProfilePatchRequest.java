package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Partial update payload for a seller profile.
 * Both omitted fields and explicit null values leave the existing value unchanged.
 */
public record SellerProfilePatchRequest(
        String shopName,
        String email,
        String description,
        List<String> categories
) {
}
