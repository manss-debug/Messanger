package com.example.yetanotherchat.domain;

import java.time.Instant;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

@Entity
@Table(
        name = "group_memberships",
        uniqueConstraints = @UniqueConstraint(columnNames = {"group_chat_id", "user_id"})
)
public class GroupMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "group_chat_id", nullable = false)
    private GroupChat groupChat;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false, updatable = false)
    private Instant joinedAt;

    public GroupMembership() {
    }

    public GroupMembership(GroupChat groupChat, UserEntity user) {
        this.groupChat = groupChat;
        this.user = user;
    }

    @PrePersist
    public void prePersist() {
        if (joinedAt == null) {
            joinedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public GroupChat getGroupChat() {
        return groupChat;
    }

    public UserEntity getUser() {
        return user;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }
}
