package com.edify.api.avatar;

import java.time.Instant;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_avatar_items")
public class UserAvatarItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private AvatarItem item;

    @Column(name = "purchased_at", nullable = false)
    private Instant purchasedAt = Instant.now();

    @Column(name = "purchase_price", nullable = false)
    private int purchasePrice;

    protected UserAvatarItem() {
    }

    public UserAvatarItem(User user, AvatarItem item, int purchasePrice) {
        this.user = user;
        this.item = item;
        this.purchasePrice = purchasePrice;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public AvatarItem getItem() { return item; }
    public Instant getPurchasedAt() { return purchasedAt; }
    public int getPurchasePrice() { return purchasePrice; }
}
