package com.hutech.matching.model;

import com.hutech.matching.service.PhotoUrls;
import jakarta.persistence.*;

/**
 * Ảnh hồ sơ. Bảng photos có khóa ngoại user_id -> users.id (bắt buộc).
 */
@Entity
@Table(name = "photos")
public class Photo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "url", length = 255, nullable = false)
    private String url;

    @Column(name = "is_primary", nullable = false)
    private boolean primaryPhoto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    public Photo() { }

    public Photo(String url, boolean primaryPhoto) {
        this.url = url;
        this.primaryPhoto = primaryPhoto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    /** Path the browser should request. Older Floci URLs are rewritten; the column is left as stored. */
    public String getUrl() { return PhotoUrls.browserPath(url); }
    public void setUrl(String url) { this.url = url; }
    public boolean isPrimaryPhoto() { return primaryPhoto; }
    public void setPrimaryPhoto(boolean primaryPhoto) { this.primaryPhoto = primaryPhoto; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
}
