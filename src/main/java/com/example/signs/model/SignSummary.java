package com.example.signs.model;

/** View of a sign for the catalog/picker grid: code, image, localized name, a short
 *  localized description (its main meaning) and the category key for filtering. */
public class SignSummary {

    private final String code;
    private final String image;
    private final String name;
    private final String description;
    private final String categoryKey;

    public SignSummary(String code, String image, String name, String description, String categoryKey) {
        this.code = code;
        this.image = image;
        this.name = name;
        this.description = description;
        this.categoryKey = categoryKey;
    }

    public String getCode() { return code; }
    public String getImage() { return image; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategoryKey() { return categoryKey; }
}
