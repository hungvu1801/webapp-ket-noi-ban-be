package com.hutech.matching.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Một cặp người dùng và phần trăm tương hợp.
 * user1 luôn là người có id nhỏ hơn, nên mỗi cặp chỉ có một dòng.
 */
@Entity
@Table(name = "matching", uniqueConstraints = @UniqueConstraint(columnNames = {"user1_id", "user2_id"}))
public class UserMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user1_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AppUser user1;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user2_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AppUser user2;

    @Column(name = "sklearn_score", nullable = false)
    private double sklearnScore;

    @Column(name = "spacy_score", nullable = false)
    private double spacyScore;

    @Column(name = "bert_score", nullable = false)
    private double bertScore;

    @Column(name = "match_percent", nullable = false)
    private double matchPercent;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AppUser getUser1() { return user1; }
    public void setUser1(AppUser user1) { this.user1 = user1; }
    public AppUser getUser2() { return user2; }
    public void setUser2(AppUser user2) { this.user2 = user2; }
    public double getSklearnScore() { return sklearnScore; }
    public void setSklearnScore(double sklearnScore) { this.sklearnScore = sklearnScore; }
    public double getSpacyScore() { return spacyScore; }
    public void setSpacyScore(double spacyScore) { this.spacyScore = spacyScore; }
    public double getBertScore() { return bertScore; }
    public void setBertScore(double bertScore) { this.bertScore = bertScore; }
    public double getMatchPercent() { return matchPercent; }
    public void setMatchPercent(double matchPercent) { this.matchPercent = matchPercent; }
    public LocalDateTime getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(LocalDateTime calculatedAt) { this.calculatedAt = calculatedAt; }
}
