package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import edu.sst.independentmakersmarketplace.validation.ValidSellerProfilePatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update payload for a seller profile.
 * Omitted fields remain unchanged; explicit null values are rejected with HTTP 400.
 * Passing an empty list [] for categories clears existing tags.
 */
@ValidSellerProfilePatch
public class SellerProfilePatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "Shop name must be between 2 and 100 characters after trimming")
    private String shopName;
    @JsonIgnore
    private boolean shopNamePresent;

    @Email(message = "Contact email must be a valid email address")
    @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Contact email must be a valid email address")
    @Size(max = 254, message = "Contact email must be at most 254 characters")
    private String email;
    @JsonIgnore
    private boolean emailPresent;

    @TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
    private String description;
    @JsonIgnore
    private boolean descriptionPresent;

    @Size(max = 10, message = "Categories must contain at most 10 items")
    private List<@NotBlank(message = "Category must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Each category must be between 1 and 40 characters after trimming") String> categories;
    @JsonIgnore
    private boolean categoriesPresent;

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
        this.shopNamePresent = true;
    }

    public boolean isShopNamePresent() {
        return shopNamePresent;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public boolean isEmailPresent() {
        return emailPresent;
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

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
        this.categoriesPresent = true;
    }

    public boolean isCategoriesPresent() {
        return categoriesPresent;
    }
}
