package com.example.signs.service;

import com.example.signs.model.*;
import com.example.signs.model.QuizQuestion.OptionRef;
import com.example.signs.repo.RoadSignRepository;
import com.example.signs.repo.SignPhraseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates practice questions and resolves their text for a given language.
 *
 *  - A question's correct answer is a paraphrase of the TARGET sign's meaning.
 *  - Distractors are paraphrases of OTHER real signs, so every wrong option is a
 *    genuine meaning belonging to some other sign - training you to tell confusable
 *    signs apart rather than spot a fake.
 *  - Questions are built language-independently (they store sign + paraphrase indices).
 *    Text is resolved at render time, so switching language mid-test re-translates
 *    the options too.
 */
@Service
public class QuizService {

    private static final int OPTIONS_PER_QUESTION = 4;
    private static final List<String> FALLBACK = List.of("en", "lv");
    private static final List<String> CATEGORY_ORDER = List.of("warning", "priority", "prohibitory", "mandatory", "information", "service", "direction", "panels", "markings");

    private final RoadSignRepository signRepo;
    private final SignPhraseRepository phraseRepo;

    public QuizService(RoadSignRepository signRepo, SignPhraseRepository phraseRepo) {
        this.signRepo = signRepo;
        this.phraseRepo = phraseRepo;
    }

    // --- catalog -------------------------------------------------------------

    /** All signs as catalog rows (code, image, name, description, group) in the given language. */
    @Transactional(readOnly = true)
    public List<SignSummary> summaries(String lang) {
        List<SignSummary> out = new ArrayList<>();
        for (RoadSign s : sortedSigns()) {
            String desc = first(meaningsOf(s, lang));
            out.add(new SignSummary(s.getCode(), s.getImage(), nameOf(s, lang), desc, s.getCategoryKey()));
        }
        return out;
    }

    /** Distinct category keys present, in official order - for the filter dropdown. */
    @Transactional(readOnly = true)
    public List<String> categoryKeys() {
        Set<String> present = new HashSet<>();
        for (RoadSign s : signRepo.findAll()) {
            present.add(s.getCategoryKey());
        }
        List<String> out = new ArrayList<>();
        for (String k : CATEGORY_ORDER) {
            if (present.remove(k)) {
                out.add(k);
            }
        }
        List<String> rest = new ArrayList<>(present);
        Collections.sort(rest);
        out.addAll(rest);
        return out;
    }

    public long signCount() {
        return signRepo.count();
    }

    // --- test builders (language-independent) --------------------------------

    @Transactional(readOnly = true)
    public QuizAttempt buildRandom(int count) {
        List<RoadSign> all = sortedSigns();
        List<RoadSign> pool = new ArrayList<>(all);
        Collections.shuffle(pool);
        int n = Math.max(1, Math.min(count, pool.size()));
        List<RoadSign> selected = new ArrayList<>(pool.subList(0, n));
        return new QuizAttempt(questionsFor(selected, all), "mode.random.title");
    }

    @Transactional(readOnly = true)
    public QuizAttempt buildCustom(List<String> codes) {
        List<RoadSign> all = sortedSigns();
        List<RoadSign> selected = signRepo.findByCodeIn(codes == null ? List.of() : codes);
        if (selected.isEmpty()) {
            selected = new ArrayList<>(all); // safety net: nothing picked -> everything
        }
        Collections.shuffle(selected);
        return new QuizAttempt(questionsFor(selected, all), "mode.custom.title");
    }

    // --- rendering (language-dependent) --------------------------------------

    @Transactional(readOnly = true)
    public RenderedQuestion renderCurrent(QuizAttempt attempt, String lang) {
        return render(attempt.current(), lang, signMap());
    }

    @Transactional(readOnly = true)
    public List<RenderedQuestion> renderAll(QuizAttempt attempt, String lang) {
        Map<String, RoadSign> map = signMap();
        List<RenderedQuestion> out = new ArrayList<>();
        for (QuizQuestion q : attempt.getQuestions()) {
            out.add(render(q, lang, map));
        }
        return out;
    }

    private RenderedQuestion render(QuizQuestion q, String lang, Map<String, RoadSign> map) {
        RoadSign target = map.get(q.getTargetCode());
        List<String> options = new ArrayList<>();
        for (OptionRef ref : q.getOptions()) {
            options.add(pick(meaningsOf(map.get(ref.getSignCode()), lang), ref.getMeaningIndex()));
        }
        String explanation = pick(explanationsOf(target, lang), q.getExplanationIndex());
        return new RenderedQuestion(target.getCode(), target.getImage(),
                nameOf(target, lang), options, q.getCorrectIndex(), explanation);
    }

    // --- internals -----------------------------------------------------------

    private List<QuizQuestion> questionsFor(List<RoadSign> targets, List<RoadSign> full) {
        List<QuizQuestion> qs = new ArrayList<>();
        for (RoadSign target : targets) {
            qs.add(buildQuestion(target, targets, full));
        }
        return qs;
    }

    private QuizQuestion buildQuestion(RoadSign target, List<RoadSign> pool, List<RoadSign> full) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        OptionRef correct = new OptionRef(target.getCode(), rnd.nextInt(Math.max(1, meaningCount(target))));

        List<RoadSign> donors = new ArrayList<>();
        addOthers(donors, pool, target);
        addOthers(donors, full, target);
        Collections.shuffle(donors);
        // Prefer distractors from the same *semantic group* (place-name plates, tunnel signs,
        // lane-direction arrows, dimension limits, ...) so the wrong options stay plausible and the
        // question actually tests recognition rather than reading. A group may span categories.
        // Then fall back to the same category, then to anything. Stable sort keeps the shuffle random
        // within each tier, and the meaning-text dedup below still prevents duplicate-looking options.
        String cat = target.getCategoryKey();
        String grp = groupOf(target.getCode());
        donors.sort(Comparator
                .comparingInt((RoadSign s2) -> groupOf(s2.getCode()).equals(grp) ? 0 : 1)
                .thenComparingInt((RoadSign s2) -> s2.getCategoryKey().equals(cat) ? 0 : 1));

        List<OptionRef> refs = new ArrayList<>();
        refs.add(correct);
        // Track option wording (in a stable reference language) so no two options read identically -
        // many signs share a meaning (lane-direction, level-crossing countdown, parking-layout panels).
        Set<String> usedTexts = new HashSet<>();
        usedTexts.add(pick(meaningsOf(target, "lv"), correct.getMeaningIndex()));
        for (RoadSign d : donors) {
            if (refs.size() >= OPTIONS_PER_QUESTION) {
                break;
            }
            int idx = rnd.nextInt(Math.max(1, meaningCount(d)));
            if (!usedTexts.add(pick(meaningsOf(d, "lv"), idx))) {
                continue; // identical wording already used - skip to avoid a duplicate option
            }
            refs.add(new OptionRef(d.getCode(), idx));
        }

        Collections.shuffle(refs);
        int correctIndex = refs.indexOf(correct);
        int explanationIndex = rnd.nextInt(Math.max(1, explanationCount(target)));

        return new QuizQuestion(target.getCode(), refs, correctIndex, explanationIndex);
    }

    /** Fine-grained semantic cluster for a sign, used to pick plausible distractors.
     *  Signs a learner could realistically confuse share a group, and a group may span
     *  categories (e.g. place-name plates, or tunnel-related signs from several categories). */
    private static String groupOf(String code) {
        int n;
        try {
            n = Integer.parseInt(code);
        } catch (NumberFormatException e) {
            return "code-" + code;
        }
        // Cross-category clusters take priority.
        switch (n) {
            case 519: case 520: case 521: case 522: case 555: case 556:
            case 749: case 750: case 751:
                return "placename";                 // "this plate names a place / area / country"
            case 544: case 545: case 554: case 632: case 633: case 752: case 753:
                return "tunnel";                    // tunnel + emergency-exit / phone / extinguisher
            case 535: case 536: case 729:
                return "pedestrian";                // pedestrian crossing / underpass info signs
            default:
                break;
        }
        if (n >= 101 && n <= 143) return "warning";
        if (n >= 201 && n <= 209) return "priority";
        if (n >= 301 && n <= 334) {
            if (n <= 309 || n >= 331) return "prohib-ban";        // who may not drive/enter/walk, stop, dangerous goods
            if (n <= 314) return "prohib-dimensions";             // width/height/mass/axle/length limits
            if (n <= 322 || n == 325) return "prohib-maneuver";   // turn/overtake/distance/horn bans + ends
            if (n == 323 || n == 324) return "prohib-speed";      // max speed + end
            return "prohib-stopping";                             // 326-330 stopping/parking bans + all-ends
        }
        if (n >= 401 && n <= 427) {
            if (n <= 412) return "mandatory-direction";           // arrows / roundabout / obstacle side
            if (n <= 422) return "mandatory-path";                // cycle / pedestrian / shared paths + ends
            if (n <= 424) return "mandatory-minspeed";
            return "mandatory-danger";                            // 425-427 dangerous goods direction
        }
        if (n >= 501 && n <= 556) {
            if (n <= 504) return "info-oneway";
            if (n <= 510) return "info-buslane";
            if (n <= 518) return "info-lanedir";
            if (n >= 523 && n <= 532) return "info-zone";
            if (n <= 534) return "info-livingzone";               // 533-534
            if (n >= 537 && n <= 540) return "info-parking";
            if (n <= 543) return "info-stops";                    // 541-543 bus/tram/taxi stop
            if (n == 546) return "info-stopplace";
            if (n >= 547 && n <= 551) return "info-border";
            return "info-expressway";                             // 552-553
        }
        if (n >= 601 && n <= 634) return "service";
        if (n >= 701 && n <= 753) {
            if (n <= 709) return "dir-indicator";                 // direction/distance boards, water name, scheme
            if (n <= 713) return "dir-obstacle";                  // obstacle avoidance + dead-end
            if (n <= 722) return "dir-lane";                      // lane begin/end/directions/merge-to-main + U-turn place
            if (n <= 725) return "dir-info";                      // U-turn place, LV limits, recommended speed
            if (n <= 728) return "dir-truckroute";
            if (n <= 734) return "dir-detour";                    // detour scheme/direction/end
            if (n <= 738) return "dir-merge";                     // zipper-merge advance indicators
            if (n <= 745) return "dir-roadnum";                   // km marker + road numbers + number&direction
            return "dir-reversible";                              // 746-748
        }
        if (n >= 801 && n <= 860) {
            if (n <= 817) return "panel-zonedist";                // distance-to-object + action zone/direction arrows
            if (n <= 824) return "panel-vehicle";                 // vehicle type
            if (n <= 829) return "panel-time";                    // days + times
            if (n <= 839) return "panel-parklayout";              // parking-position layout
            if (n >= 854 && n <= 858) return "panel-velo";        // cycle info + routes
            return "panel-misc";                                  // 840-853, 859-860
        }
        if (n >= 901 && n <= 950) return "markings";
        return "code-" + code;
    }

    private void addOthers(List<RoadSign> dst, List<RoadSign> source, RoadSign target) {
        Set<String> seen = new HashSet<>();
        for (RoadSign s : dst) {
            seen.add(s.getCode());
        }
        for (RoadSign s : source) {
            if (!s.getCode().equals(target.getCode()) && seen.add(s.getCode())) {
                dst.add(s);
            }
        }
    }

    private Map<String, RoadSign> signMap() {
        Map<String, RoadSign> map = new HashMap<>();
        for (RoadSign s : signRepo.findAll()) {
            map.put(s.getCode(), s);
        }
        return map;
    }

    private List<RoadSign> sortedSigns() {
        List<RoadSign> all = signRepo.findAll();
        all.sort(Comparator.comparing(RoadSign::getCode));
        return all;
    }

    private int meaningCount(RoadSign s) {
        return meaningsOf(s, "lv").size();
    }

    private int explanationCount(RoadSign s) {
        return explanationsOf(s, "lv").size();
    }

    private String nameOf(RoadSign s, String lang) {
        List<SignPhrase> p = phrasesWithFallback(s, lang, PhraseType.NAME);
        return p.isEmpty() ? s.getCode() : p.get(0).getText();
    }

    private List<String> meaningsOf(RoadSign s, String lang) {
        return texts(phrasesWithFallback(s, lang, PhraseType.MEANING));
    }

    private List<String> explanationsOf(RoadSign s, String lang) {
        return texts(phrasesWithFallback(s, lang, PhraseType.EXPLANATION));
    }

    private List<SignPhrase> phrasesWithFallback(RoadSign s, String lang, PhraseType type) {
        List<SignPhrase> p = phraseRepo.findBySignAndLangAndType(s, lang, type);
        if (!p.isEmpty()) {
            return p;
        }
        for (String fb : FALLBACK) {
            if (!fb.equals(lang)) {
                p = phraseRepo.findBySignAndLangAndType(s, fb, type);
                if (!p.isEmpty()) {
                    return p;
                }
            }
        }
        return List.of();
    }

    private static List<String> texts(List<SignPhrase> phrases) {
        List<String> out = new ArrayList<>(phrases.size());
        for (SignPhrase p : phrases) {
            out.add(p.getText());
        }
        return out;
    }

    private static String pick(List<String> xs, int i) {
        if (xs == null || xs.isEmpty()) {
            return "";
        }
        return xs.get(Math.min(i, xs.size() - 1));
    }

    private static String first(List<String> xs) {
        return (xs == null || xs.isEmpty()) ? "" : xs.get(0);
    }
}
