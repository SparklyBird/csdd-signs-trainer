package com.example.signs.model;

import jakarta.persistence.*;

@Entity
@Table(name = "road_sign")
public class RoadSign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Official CSDD sign number, e.g. "401". Unique. */
    @Column(nullable = false, unique = true, length = 16)
    private String code;

    /** Official category key: warning / priority / prohibitory / mandatory / information ...
     *  Human-readable labels live in messages*.properties as category.&lt;key&gt;. */
    @Column(name = "category_key", nullable = false, length = 32)
    private String categoryKey;

    /** Image location - a full URL, a local static path, or an inline SVG data URI
     *  (data:image/svg+xml;base64,...) for the road-marking icons, hence the large length. */
    @Column(nullable = false, length = 100000)
    private String image;

    protected RoadSign() {
        // for JPA
    }

    public RoadSign(String code, String categoryKey, String image) {
        this.code = code;
        this.categoryKey = categoryKey;
        this.image = image;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getCategoryKey() {
        return categoryKey;
    }

    public String getImage() {
        return image;
    }
}
