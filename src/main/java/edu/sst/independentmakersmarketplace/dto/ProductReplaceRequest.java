package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProductReplaceRequest(
        @NotBlank(message = "Product name is required")
        @TrimmedSize(min = 2, max = 100, message = "Product name must be between 2 and 100 characters after trimming")
        String name,

        @NotBlank(message = "Description is required")
        @TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
        String description,

        @NotNull(message = "Tags array is required")
        @Size(max = 10, message = "Tags must contain at most 10 items")
        List<@NotBlank(message = "Tag must not be blank")
                @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming") String> tags,

        @NotNull(message = "Owner ID is required")
        @Positive(message = "Owner ID must be a positive number")
        Long ownerId
) {
}
