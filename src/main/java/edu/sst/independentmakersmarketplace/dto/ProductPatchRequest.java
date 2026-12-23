package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import edu.sst.independentmakersmarketplace.validation.ValidProductPatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update payload for a product listing.
 * Omitted fields remain unchanged; explicit null values are rejected with HTTP 400.
 * Passing an empty list [] for tags clears existing tags.
 */
@ValidProductPatch
public class ProductPatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "Product name must be between 2 and 100 characters after trimming")
    private String name;
    @JsonIgnore
    private boolean namePresent;

    @TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
    private String description;
    @JsonIgnore
    private boolean descriptionPresent;

    @Size(max = 10, message = "Tags must contain at most 10 items")
    private List<@NotBlank(message = "Tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming") String> tags;
    @JsonIgnore
    private boolean tagsPresent;

    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;
    @JsonIgnore
    private boolean ownerIdPresent;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    public boolean isNamePresent() {
        return namePresent;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsPresent = true;
    }

    public boolean isTagsPresent() {
        return tagsPresent;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    public boolean isOwnerIdPresent() {
        return ownerIdPresent;
    }
}
