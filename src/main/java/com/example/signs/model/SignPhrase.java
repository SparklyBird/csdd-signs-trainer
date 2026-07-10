package com.example.signs.model;

import jakarta.persistence.*;

/** One localized string attached to a sign: its name, a meaning paraphrase,
 *  or an explanation paraphrase, in a given language. */
@Entity
@Table(name = "sign_phrase")
public class SignPhrase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sign_id", nullable = false)
    private RoadSign sign;

    /** ISO code: "lv", "en" or "ru". */
    @Column(nullable = false, length = 4)
    private String lang;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PhraseType type;

    @Column(nullable = false, length = 1024)
    private String text;

    protected SignPhrase() {
        // for JPA
    }

    public SignPhrase(RoadSign sign, String lang, PhraseType type, String text) {
        this.sign = sign;
        this.lang = lang;
        this.type = type;
        this.text = text;
    }

    public Long getId() {
        return id;
    }

    public RoadSign getSign() {
        return sign;
    }

    public String getLang() {
        return lang;
    }

    public PhraseType getType() {
        return type;
    }

    public String getText() {
        return text;
    }
}
