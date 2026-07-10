# CSDD Road Sign Trainer

A Spring Boot web app for drilling **the full Latvian road-sign set** for the category-B
licence exam, trilingual (Latvian default, English, Russian).

## What it does

- **Home = sign catalog (browse only)** — every sign with its image, name and a short
  description. Filter by **category** or search by name/number.

<img width="3801" height="1853" alt="image" src="https://github.com/user-attachments/assets/6facbe26-33c0-4742-8460-463e45c61d60" />

- **Top menu** has the two test types: **Custom test** and **Random test**.
  - **Custom test** — the same grid with checkboxes: filter/search, tick the signs you want,
    and start a test on exactly those.

<img width="3839" height="1852" alt="image" src="https://github.com/user-attachments/assets/07465c0c-e521-4058-bdfe-88afab7fae72" />

  - **Random test** — type how many questions you want, or hit **All signs**.

<img width="3839" height="1848" alt="image" src="https://github.com/user-attachments/assets/f574b722-955c-48c1-b3bd-a6b59f36ed64" />

- **Answers translate mid-test** — switch language during a test and the four options change
  language too, not just the surrounding text.
- **Smart distractors** — the correct option is a real meaning of the shown sign; the wrong
  options are real meanings of *other* signs, preferring the **same category**. Options are also
  de-duplicated by wording, so signs that legitimately share a meaning (lane-direction signs,
  level-crossing countdown posts, parking-layout panels) never appear twice in one question.

<img width="3839" height="1842" alt="image" src="https://github.com/user-attachments/assets/c23a0b6f-5d77-406a-ad8f-b922094bed66" />

<img width="3839" height="1840" alt="image" src="https://github.com/user-attachments/assets/86d2e32c-df4e-427b-9493-f7b7fad1524c" />

## Sign coverage

The dataset is the **complete official catalogue — 316 signs across all 8 categories**, taken
from **Annex 4 of the Latvian Road Traffic Regulations (MK noteikumi Nr. 279 "Ceļu satiksmes
noteikumi")**:

| Category (LV) | English | Codes | Count |
|---|---|---|---|
| Brīdinājuma zīmes | Warning | 101–143 | 43 |
| Priekšrocības zīmes | Priority | 201–209 | 9 |
| Aizlieguma zīmes | Prohibitory | 301–334 | 34 |
| Rīkojuma zīmes | Mandatory | 401–427 | 27 |
| Norādījuma zīmes | Information | 501–556 | 56 |
| Servisa zīmes | Service | 601–634 | 34 |
| Virzienu rādītāji | Direction indicators | 701–753 | 53 |
| Papildzīmes | Additional panels | 801–860 | 60 |

- **Sign images are the official regulation artwork**, served by URL from `likumi.lv`
  (`.../BILDES/N_279/IMAGENNN.JPG`). This means the app **needs an internet connection** to show
  the sign images.
- **All three languages are complete for every sign.** Latvian names + meanings are authoritative
  (from the regulation); English and Russian are provided for all 316 signs. The Russian text comes
  from the official Russian edition of the same CSN catalogue.

## Accuracy note

Names and meanings follow the official CSN wording (regulation consolidated to 2015-06-02, image
set N_279). Meanings are written concisely as quiz answers, not as full legal text. This is a
study aid — always confirm against the current CSN / CSDD materials before your exam. A few
higher-numbered direction/panel signs share a generic meaning by design; the image is what
distinguishes them.

## Requirements

- Java 17 or newer
- Maven 3.9+ (or import into IntelliJ / Eclipse / VS Code)
- **Internet connection** (sign images load from likumi.lv)

## Run

```bash
cd csdd-signs-trainer
mvn spring-boot:run
```

Open <http://localhost:8080>.

> On very new JDKs you may see a harmless Tomcat `System::load` warning at startup; silence it
> with the JVM arg `--enable-native-access=ALL-UNNAMED`.

## Add or edit signs

Everything lives in `src/main/resources/data/signs.json` — no code changes needed:

```json
{
  "code": "323",
  "category": "prohibitory",
  "image": "https://likumi.lv/wwwraksti/2015/121/BILDES/N_279/IMAGE125.JPG",
  "names":        { "lv": "Maksimālā ātruma ierobežojums", "en": "Maximum speed limit" },
  "meanings":     { "lv": ["Aizliegts pārsniegt norādīto ātrumu"], "en": ["Do not exceed the posted speed"] },
  "explanations": { "lv": ["..."], "en": ["..."] }
}
```

- `category` — one of `warning`, `priority`, `prohibitory`, `mandatory`, `information`,
  `service`, `direction`, `panels` (add a `category.<key>` line in `messages*.properties`
  to introduce a new one).
- `meanings` are the answer options; `explanations` show after answering.
- `image` — a full URL (regulation image) or a local `/img/signs/NNN.svg` path.
- LV is authoritative; EN/RU are optional and fall back automatically.

The H2 database is in-memory and reseeded on every start, so edits apply on the next run.

## Project layout

```
src/main/java/com/example/signs
  config/  WebConfig (LV/EN/RU locale), DataSeeder (loads signs.json)
  model/   RoadSign, SignPhrase (JPA); QuizQuestion (+OptionRef) language-independent;
           RenderedQuestion (localized for the view); QuizAttempt; SignSummary
  repo/    RoadSignRepository, SignPhraseRepository
  service/ QuizService (builds questions, same-category + de-duplicated distractors)
  web/     HomeController (catalog), QuizController (custom/random/lifecycle), LanguageController
src/main/resources
  data/signs.json              the full 316-sign dataset (edit to add signs)
  messages*.properties         UI strings + category labels (en / lv / ru)
  templates/                   catalog, custom, random, question, result, fragments/
  static/css/app.css, static/img/signs/401-412.svg (legacy offline arrows, unused by default)
```

## 📝 License

Personal use only — see [LICENSE](https://github.com/SparklyBird/csdd-signs-trainer/blob/main/LICENSE.txt) for details.
