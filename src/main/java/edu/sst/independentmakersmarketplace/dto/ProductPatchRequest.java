package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

/**
 * Partial update payload for a product listing.
 * Both omitted fields and explicit null values leave the existing value unchanged.
 */
public record ProductPatchRequest(
        String name,
        String description,
        List<String> tags,
        Long ownerId
) {
}
