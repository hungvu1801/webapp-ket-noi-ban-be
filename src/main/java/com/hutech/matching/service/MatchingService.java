package com.hutech.matching.service;

import com.hutech.matching.benchmark.BenchmarkScore;
import com.hutech.matching.benchmark.TextBenchmark;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.Role;
import com.hutech.matching.model.UserMatch;
import com.hutech.matching.repository.MatchingRepository;
import com.hutech.matching.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class MatchingService {

    @Autowired
    private MatchingRepository matchingRepository;

    @Autowired
    private UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /** Xóa bảng và chấm lại mọi cặp. Trả về số cặp. */
    @Transactional
    public int recalculateAll() {
        matchingRepository.deleteAllInBatch();
        entityManager.flush();
        List<Prepared> people = new ArrayList<>();
        for (AppUser user : userRepository.findAll()) {
            if (isAdmin(user) || !user.isEnabled()) {
                continue;
            }
            TextBenchmark.PreparedText text = TextBenchmark.prepare(TextBenchmark.profileText(user));
            people.add(new Prepared(user, text));
        }
        people.sort(Comparator.comparing(item -> item.user().getId()));
        LocalDateTime now = LocalDateTime.now();
        int pairs = 0;
        for (int i = 0; i < people.size(); i++) {
            for (int j = i + 1; j < people.size(); j++) {
                Prepared first = people.get(i);
                Prepared second = people.get(j);
                BenchmarkScore score = TextBenchmark.scorePrepared(first.text(), second.text());
                UserMatch row = new UserMatch();
                row.setUser1(first.user());
                row.setUser2(second.user());
                row.setSklearnScore(score.sklearn());
                row.setSpacyScore(score.spacy());
                row.setBertScore(score.bert());
                row.setMatchPercent(score.percent());
                row.setCalculatedAt(now);
                matchingRepository.save(row);
                pairs++;
            }
        }
        return pairs;
    }

    @Transactional
    public void removeUser(Long userId) {
        matchingRepository.deleteInvolving(userId);
    }

    @Transactional(readOnly = true)
    public List<MatchRow> allRows() {
        return matchingRepository.findAllByOrderByMatchPercentDesc().stream()
                .filter(row -> !involvesAdmin(row) && !involvesBanned(row))
                .map(row -> toRow(row, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MatchRow> rowsFor(Long userId) {
        return matchingRepository.findByUser1_IdOrUser2_IdOrderByMatchPercentDesc(userId, userId).stream()
                .filter(row -> !involvesAdmin(row) && !involvesBanned(row))
                .map(row -> toRow(row, userId))
                .toList();
    }

    /** Hồ sơ đối phương, xếp từ phần trăm cao xuống thấp. */
    @Transactional(readOnly = true)
    public List<SwipeCard> cardsFor(Long userId) {
        return matchingRepository.findByUser1_IdOrUser2_IdOrderByMatchPercentDesc(userId, userId).stream()
                .filter(row -> !involvesAdmin(row) && !involvesBanned(row))
                .map(row -> toCard(row, userId))
                .toList();
    }

    private static boolean isAdmin(AppUser user) {
        return user.getRole() != null && Role.ADMIN.equals(user.getRole().getName());
    }

    private static boolean involvesAdmin(UserMatch match) {
        return isAdmin(match.getUser1()) || isAdmin(match.getUser2());
    }

    private static boolean involvesBanned(UserMatch match) {
        return !match.getUser1().isEnabled() || !match.getUser2().isEnabled();
    }

    private MatchRow toRow(UserMatch match, Long focusUserId) {
        AppUser first = match.getUser1();
        AppUser second = match.getUser2();
        Long otherId = null;
        String otherName = null;
        if (focusUserId != null) {
            boolean focusIsFirst = focusUserId.equals(first.getId());
            otherId = focusIsFirst ? second.getId() : first.getId();
            otherName = focusIsFirst ? label(second) : label(first);
        }
        return new MatchRow(
                first.getId(), label(first),
                second.getId(), label(second),
                otherId, otherName,
                match.getSklearnScore(), match.getSpacyScore(), match.getBertScore(),
                match.getMatchPercent());
    }

    private SwipeCard toCard(UserMatch match, Long focusUserId) {
        boolean focusIsFirst = focusUserId.equals(match.getUser1().getId());
        AppUser other = focusIsFirst ? match.getUser2() : match.getUser1();
        String goalName = other.getGoal() == null ? null : other.getGoal().getName();
        return new SwipeCard(other.getId(), label(other), other.getAge(), other.getBio(),
                photoUrls(other), other.getCity(), goalName);
    }

    /** Ảnh chính đứng đầu, các ảnh còn lại theo thứ tự lưu. */
    private static List<String> photoUrls(AppUser user) {
        List<Photo> photos = user.getPhotos();
        if (photos == null || photos.isEmpty()) {
            return List.of();
        }
        Photo primary = user.getPrimaryPhoto();
        List<String> urls = new ArrayList<>();
        if (primary != null && primary.getUrl() != null && !primary.getUrl().isBlank()) {
            urls.add(primary.getUrl());
        }
        for (Photo photo : photos) {
            if (photo == primary || photo.getUrl() == null || photo.getUrl().isBlank()) {
                continue;
            }
            urls.add(photo.getUrl());
        }
        return urls;
    }

    private static String label(AppUser user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }

    private record Prepared(AppUser user, TextBenchmark.PreparedText text) { }
}
