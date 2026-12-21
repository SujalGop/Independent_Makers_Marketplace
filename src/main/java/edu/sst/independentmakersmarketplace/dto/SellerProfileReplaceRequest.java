package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank(message = "Shop name is required")
        @Size(max = 255, message = "Shop name must be at most 255 characters")
        String shopName,

        @NotBlank(message = "Contact email is required")
        @Email(message = "Contact email must be a valid email address")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Contact email must be a valid email address")
        @Size(max = 255, message = "Contact email must be at most 255 characters")
        String email,

        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        List<String> categories
) {
}
