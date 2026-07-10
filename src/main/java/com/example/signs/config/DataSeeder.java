package com.example.signs.config;

import com.example.signs.model.PhraseType;
import com.example.signs.model.RoadSign;
import com.example.signs.model.SignPhrase;
import com.example.signs.repo.RoadSignRepository;
import com.example.signs.repo.SignPhraseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** On first startup, loads {@code resources/data/signs.json} into the H2 database.
 *  Edit that JSON file to add signs or extra correct/incorrect paraphrases -
 *  no code changes needed. */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RoadSignRepository signRepo;
    private final SignPhraseRepository phraseRepo;
    private final ObjectMapper mapper;

    public DataSeeder(RoadSignRepository signRepo, SignPhraseRepository phraseRepo, ObjectMapper mapper) {
        this.signRepo = signRepo;
        this.phraseRepo = phraseRepo;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (signRepo.count() > 0) {
            return;
        }

        SignsFile file = mapper.readValue(new ClassPathResource("data/signs.json").getInputStream(), SignsFile.class);

        int signs = 0;
        int phrases = 0;
        for (SignData d : file.signs()) {
            RoadSign sign = signRepo.save(new RoadSign(d.code(), d.category(), d.image()));
            signs++;

            phrases += saveSingle(sign, d.names(), PhraseType.NAME);
            phrases += saveList(sign, d.meanings(), PhraseType.MEANING);
            phrases += saveList(sign, d.explanations(), PhraseType.EXPLANATION);
        }
        log.info("Seeded {} signs and {} localized phrases into the database.", signs, phrases);
    }

    private int saveSingle(RoadSign sign, Map<String, String> byLang, PhraseType type) {
        if (byLang == null) {
            return 0;
        }
        int n = 0;
        for (Map.Entry<String, String> e : byLang.entrySet()) {
            phraseRepo.save(new SignPhrase(sign, e.getKey(), type, e.getValue()));
            n++;
        }
        return n;
    }

    private int saveList(RoadSign sign, Map<String, List<String>> byLang, PhraseType type) {
        if (byLang == null) {
            return 0;
        }
        int n = 0;
        for (Map.Entry<String, List<String>> e : byLang.entrySet()) {
            for (String text : e.getValue()) {
                phraseRepo.save(new SignPhrase(sign, e.getKey(), type, text));
                n++;
            }
        }
        return n;
    }

    // --- JSON parsing shapes ---

    record SignsFile(List<SignData> signs) {
    }

    record SignData(
            String code,
            String category,
            String image,
            Map<String, String> names,
            Map<String, List<String>> meanings,
            Map<String, List<String>> explanations
    ) {
    }
}
