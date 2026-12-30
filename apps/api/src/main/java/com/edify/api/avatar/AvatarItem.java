package com.edify.api.avatar;

import java.time.Instant;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "avatar_items")
public class AvatarItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AvatarCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AvatarRarity rarity;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AvatarCollection collection;

    @Column(nullable = false)
    private int price;

    @Column(name = "asset_url", nullable = false, columnDefinition = "text")
    private String assetUrl;

    @Column(name = "preview_url", columnDefinition = "text")
    private String previewUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AvatarItemStatus status = AvatarItemStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AvatarItem() {
    }

    public AvatarItem(String name, AvatarCategory category, AvatarRarity rarity, int price, String assetUrl, String previewUrl, AvatarItemStatus status, User createdBy) {
        this(name, category, rarity, price, null, assetUrl, previewUrl, status, createdBy);
    }

    public AvatarItem(String name, AvatarCategory category, AvatarRarity rarity, int price, AvatarCollection collection, String assetUrl, String previewUrl, AvatarItemStatus status, User createdBy) {
        update(name, category, rarity, price, collection, assetUrl, previewUrl);
        this.status = status;
        this.createdBy = createdBy;
    }

    public void update(String name, AvatarCategory category, AvatarRarity rarity, int price, String assetUrl, String previewUrl) {
        update(name, category, rarity, price, this.collection, assetUrl, previewUrl);
    }

    public void update(String name, AvatarCategory category, AvatarRarity rarity, int price, AvatarCollection collection, String assetUrl, String previewUrl) {
        if (status != AvatarItemStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft avatar items can be edited");
        }
        this.name = name;
        this.category = category;
        this.rarity = rarity;
        this.price = price;
        this.collection = collection;
        this.assetUrl = assetUrl;
        this.previewUrl = previewUrl;
        this.updatedAt = Instant.now();
    }

    public void activate() {
        if (status != AvatarItemStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft avatar items can be activated");
        }
        this.status = AvatarItemStatus.ACTIVE;
        this.updatedAt = Instant.now();
    }

    public void archive() {
        if (status == AvatarItemStatus.ARCHIVED) {
            throw new IllegalArgumentException("Avatar item is already archived");
        }
        this.status = AvatarItemStatus.ARCHIVED;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public AvatarCategory getCategory() { return category; }
    public AvatarRarity getRarity() { return rarity; }
    public AvatarCollection getCollection() { return collection; }
    public int getPrice() { return price; }
    public String getAssetUrl() { return assetUrl; }
    public String getPreviewUrl() { return previewUrl; }
    public AvatarItemStatus getStatus() { return status; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
