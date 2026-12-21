package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "seller_profiles")
public class SellerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shop_name", nullable = false)
    private String shopName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "description", length = 2000)
    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "seller_profile_categories",
            joinColumns = @JoinColumn(name = "seller_profile_id")
    )
    @Column(name = "category", nullable = false)
    private Set<String> categories = new LinkedHashSet<>();

    public SellerProfile() {
    }

    public SellerProfile(String shopName, String email, String description, Set<String> categories) {
        this.shopName = shopName;
        this.email = email;
        this.description = description;
        this.categories = categories == null ? new LinkedHashSet<>() : new LinkedHashSet<>(categories);
    }

    public Long getId() {
        return id;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getCategories() {
        return categories;
    }

    public void setCategories(Set<String> categories) {
        this.categories = categories == null ? new LinkedHashSet<>() : new LinkedHashSet<>(categories);
    }
}
