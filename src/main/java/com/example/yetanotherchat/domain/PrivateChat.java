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
        name = "private_chats",
        uniqueConstraints = @UniqueConstraint(columnNames = {"participant_one_id", "participant_two_id"})
)
public class PrivateChat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "participant_one_id", nullable = false)
    private UserEntity participantOne;

    @ManyToOne(optional = false)
    @JoinColumn(name = "participant_two_id", nullable = false)
    private UserEntity participantTwo;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public PrivateChat() {
    }

    public PrivateChat(UserEntity participantOne, UserEntity participantTwo) {
        this.participantOne = participantOne;
        this.participantTwo = participantTwo;
    }

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UserEntity getParticipantOne() {
        return participantOne;
    }

    public UserEntity getParticipantTwo() {
        return participantTwo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
