package com.example.signs.repo;

import com.example.signs.model.PhraseType;
import com.example.signs.model.RoadSign;
import com.example.signs.model.SignPhrase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SignPhraseRepository extends JpaRepository<SignPhrase, Long> {

    List<SignPhrase> findBySignAndLangAndType(RoadSign sign, String lang, PhraseType type);
}
