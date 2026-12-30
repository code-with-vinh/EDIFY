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
@Table(name = "user_avatar_equipment")
public class UserAvatarEquipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AvatarCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private AvatarItem item;

    @Column(name = "equipped_at", nullable = false)
    private Instant equippedAt = Instant.now();

    protected UserAvatarEquipment() {
    }

    public UserAvatarEquipment(User user, AvatarCategory category, AvatarItem item) {
        this.user = user;
        this.category = category;
        this.item = item;
    }

    public void replaceWith(AvatarItem item) {
        this.item = item;
        this.equippedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public AvatarCategory getCategory() { return category; }
    public AvatarItem getItem() { return item; }
    public Instant getEquippedAt() { return equippedAt; }
}
