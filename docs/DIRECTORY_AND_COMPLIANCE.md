# УслугиБГ: places, search, listing sources and the business directory

Status on 16 December 2026. This document covers three requests:

- "Complete App Improvement, Legal Business Directory Integration & Verified Service Listings"
  (14 December): sections 2 to 6;
- "Real Provider Directory, AI Studio Firestore Integration & Premium Trust/Ranking System"
  (15 December): sections 7 to 14;
- user safety and privacy for Google Play (16 December): section 11 and the parts marked "user safety". What it
  does is described in `ACCOUNT_DELETION_IMPACT_ANALYSIS.md` and `USER_SAFETY_PLAN.md`. What only the owner can do
  is in `PLAY_CONSOLE_STEPS.md`.

The source reviews are a desk review of each source's published terms. They are not legal advice.

Full copies of the project from before each step:

- `D:\uslugi BG\услугибг (6) - backup 2026-12-14 before directory work`
- `D:\uslugi BG\услугибг (6) - backup 2026-12-15 before directory integration`
- `D:\uslugi BG\услугибг (6) - backup 2026-12-16 before user safety work`
- `D:\uslugi BG\услугибг (6) - backup 2026-12-16 before directory screens`

---

## 1. At a glance

| Area | State |
|---|---|
| Varna/Sofia place bug | Fixed. Covered by unit and screen tests on the computer. Not yet tried on a phone. |
| Places | One place catalogue drives onboarding, the profile, publishing, search and filters. It covers cities, districts and typed places. |
| Search and order | Filter for service mode, "Професии" shortcuts, and the orders "Препоръчани" (the default), "Най-много отзиви" and "Най-близо". A short note on screen explains the order. |
| Categories | All 16 requested categories are reachable inside the app's existing 16 categories. No database change was needed. |
| Profile | Completed-orders count, a "Пълен профил" mark, and a chats shortcut that opens messages. |
| Business directory in the app | **Built and connected in the code** to the AI Studio database: a front page, pages for every category and settlement, search, business pages, claims, corrections, reports, moderation, badges and the top three. Tested on the computer against Google's Firestore emulator. Phones show it **only after a new app version is published** (section 9). |
| Business directory in Firebase | **Live since 15 December 2026.** The companies, the security rules and the search index are in the AI Studio database. None of the 51 documents that were there before was changed by it. |
| Companies | **357 imported** from one approved source (Overture Maps). Another 16,845 records wait for a decision and 8,530 were rejected. |
| Security rules | `firestore.rules` has a new part for the directory and is **published**. In the text that was there before, two lines were changed with the owner's approval, to stop fake reviews (8.11). Since 16 December 2026, 14:49, the rules for user safety are **published** too. The live rules and the file in this project are the same. |
| User safety | Deleting an account, reports, blocking and accepting the terms are **built and tested on the computer.** Their security rules are live. **No phone has them yet:** that needs three public pages and a new app version (section 9). |
| Firebase configuration, keys, Gradle, manifest, sign-in | **Not changed** (section 12), with one exception: since 16 December the version for the store is built with R8 (section 11). |

---

## 2. The Varna/Sofia bug

### What caused it

Five separate problems, all confirmed in the backup copy:

1. **Fixed suggestion chips.** Onboarding showed the first 14 entries of one fixed place list, and
   the publish wizard the first 12. That list started with Sofia and Sofia's districts, whatever
   place the person had chosen.
2. **A placeholder shown as a choice.** The repository creates every new account with the city
   "София" as a placeholder. Onboarding then showed that placeholder as if the person had chosen it.
3. **Sofia as the default.** The profile and listing models, the ViewModel's stand-in profile, the
   profile editor, onboarding and the publish wizard all fell back to "София".
4. **Exact text matching.** The place filter compared text exactly. A "Варна" filter missed
   listings for "Варна — Приморски", and a district filter missed listings for the whole city.
5. **Sofia first in the picker.** The full place picker listed Sofia and its districts before
   anything else.

### What changed

- **Suggestions come from the person's own place.** The order is: their city, then its districts
  as an optional second row, then towns and centres in the same province, then the nearest regional
  centres. A Varna profile sees Varna and Varna's districts and is never offered Sofia's districts.
- **No place is ever filled in for the person.**
  - Onboarding starts with no place for a new account, and the person has to choose one.
  - The profile editor and the publish wizard never pre-fill a place.
  - Where a place is missing, the app shows "Не е посочено".
- **The filter understands the hierarchy.** A city covers its districts. A district filter also
  shows listings for the whole city. Listings marked "Цяла България" appear everywhere.
- **The picker starts at the person's place.** It opens on their city and its districts, then the
  province, nearby places, the regional centres and other towns.
- **No new database field.** A district is stored inside the existing place text, such as
  "Варна — Приморски". Older stored values such as "Всички градове", "Банкя" and
  "Варна - Приморски" are still understood.

### What was kept

The repository still creates new accounts with the placeholder "София"
(`FirestoreMarketplaceRepository.ensureUserProfileExists`). The Firestore rules require a non-empty
city, so the placeholder cannot simply be removed without changing them. The app now ignores the
placeholder until onboarding is finished. See section 9, item H.

---

## 3. Places

The catalogue is in `data/location/BulgarianLocations.kt`. It contains:

- **Provinces and towns:** all 28 provinces with their regional centres, and the main towns of
  each province.
- **Districts:** Sofia (24), Plovdiv (6) and Varna (5).
- **Special areas:**
  - "Всички населени места" is used only as a filter;
  - "Цяла България" is for nationwide work;
  - "Дистанционно" is for remote work.
- **Latin spelling:** search understands "varna", "sofia" and "plovdiv". It uses the official
  transliteration and also the older "u" for "ъ".
- **Typed places:** a place that is not in the list can be typed as 2–60 Cyrillic letters. It is
  saved exactly as typed and never swapped for a different place.
- **Distances:** approximate straight-line distances between province centres, used by the
  "Най-близо" order.

**Coverage.** The 28 regional centres and the main towns are covered. Smaller villages can be typed
in until the full official settlement list (НСИ ЕКАТТЕ) can be bundled; that needs written
confirmation from НСИ (section 9, item E). **No business is ever assigned to a place by
guesswork.** The import checks reject or flag places they cannot match (section 8).

---

## 4. Search, filters and order

**Filters**

- Keyword search reads the title, description, provider name and tags.
- The existing filters are unchanged: offers or requests, category and subcategories, price, and
  pricing type.
- New: service mode, "На място" or "Дистанционно". Remote mode shows remote work from anywhere;
  in-person mode hides remote-only work.
- New: the "Професии" row, shown when no category is chosen (section 5).
- The place filter now works by hierarchy (section 2).

**Orders**

| Order | How it works |
|---|---|
| Препоръчани (default) | Listings in the chosen place come first. If no place is chosen, the person's own city is used. After those come listings from the same province, then nationwide and remote listings, then the rest. Within each group, listings with reviews come first. They are ranked by a weighted rating, an average pulled towards the overall average when there are only a few reviews, so one 5-star review does not outrank thirty reviews averaging 4.9. Newest comes after that. |
| Най-висок рейтинг | Real average rating, then the number of reviews. |
| Най-много отзиви | Number of reviews, then the average. |
| Най-близо | Distance from the chosen place, then reviews. |
| Най-нови | Newest first. |
| Най-ниска / Най-висока цена | Unchanged. |

**Ratings stay honest**

- Ratings come only from real reviews.
- A listing without reviews shows no rating.
- The weighted rating is used only for ordering and is never displayed.
- "Препоръчани" is not paid placement.
- The note above the results explains the current order in plain words.

People who never changed the order now get "Препоръчани" instead of "Най-висок рейтинг". A choice
someone has already saved is kept.

The Home screen's recommendations also rank listings in the person's own city higher.

---

## 5. Categories

The Firestore rules accept exactly 16 category values. A test checks the app against the rules
file, so the requested categories were placed inside those 16. Where a requested category is
narrower than an existing one, a "Професии" shortcut selects the existing category together with
its matching services. All of a shortcut's services already exist in the catalogue, and a test
checks this.

| Requested | In the app |
|---|---|
| Construction | Строителство и ремонти |
| Electricians | Електрически инсталации и водопровод · shortcut "Електротехник" |
| Plumbing | Електрически инсталации и водопровод · shortcut "Водопроводчик" |
| Heating & AC | Shortcuts "Отопление" and "Климатици" |
| Home repairs | Техника, климатици и домашни ремонти · shortcut "Домашен майстор" |
| Cleaning | Почистване и дезинфекция |
| Transport / moving | Транспорт, преместване и автоуслуги · shortcut "Преместване и хамали" |
| Furniture assembly | Shortcut "Сглобяване на мебели" |
| Gardening | Градинарство и озеленяване |
| Car services | Shortcut "Автоуслуги" |
| Beauty | Красота, грижа и здраве |
| Education | Частни уроци и обучения |
| IT | Програмиране и технологии |
| Design & photography | Графичен и интериорен дизайн · shortcut "Фотография и видео" |
| Events | Събития, фотография и кетъринг |
| Professional / business | Счетоводство, право и имоти · Маркетинг и дигитална реклама · Текстове, редакция и преводи |

Existing listings keep their categories, and no category was renamed or merged. Making any of
these a separate top-level category would need a rules change (section 9, item F).

---

## 6. Profile

**Already on the profile:**

- photo, name, headline and place;
- stats for listings, orders, favourites and chats;
- tabs for listings, favourites and reviews;
- the portfolio;
- the profile-completion prompt.

**Added:**

- the number of completed orders;
- a "Пълен профил" mark once nothing is missing;
- the chats stat now opens messages.

**Not added: a verification badge.** The app has no process that verifies marketplace users, so a
badge would be a false claim. A separate business-name field would need a rules change. See
section 9, items F and G.

---

## 7. Where each listing comes from

Three kinds of profile exist, and the screens say in plain words which one it is:

| Origin | Title shown | Verification shown | Reviews, orders, chat |
|---|---|---|---|
| Marketplace user | "Обява от потребител на УслугиБГ" | "Непроверено" | Yes, as before |
| Public directory profile | "Фирма от каталога" | "Проверено в източника" | **None.** The card states that the business is not registered in УслугиБГ and has not confirmed the data. |
| Claimed directory profile | "Фирмен профил, управляван от собственика" | "Потвърдено от собственика" | Only the reviews its owner received in УслугиБГ, a message button and a link to the owner's user profile. |

- A public directory profile is never an account. No Firebase Authentication account is created for
  any business.
- Every business page shows its source, the credit line, the licence and the date of the last check.
  The licence text is linked on the page "За фирмения каталог".

---

## 8. The business directory

### 8.1 Database

| | |
|---|---|
| Database | `ai-studio-android-04d6b6ff-2aa4-415d-a84c-0f8aecbd6f02` |
| Project, edition, place | `uslugibg-278e1`, Enterprise edition in Native mode, europe-west3, free plan |
| Never used | the `(default)` database |

- **The ID in the request had two letters swapped** (`…0f8aecdb6f02`). No such database exists. The
  owner confirmed the real one above.
- **The app's own data is in the same AI Studio database**, not in `(default)`. The app has never
  opened `(default)`. The owner decided to keep the directory there too, in new collections only.
- `(default)` was left alone: its data was never opened, and its rules are still those of 11 December.
- The directory has its own connection in the code (`DirectoryDatabase`). It accepts this one ID,
  refuses every other ID including `(default)`, and has no fallback. The marketplace keeps its own
  repository and settings, unchanged.

### 8.2 Collections

Only six were needed:

| Collection | Holds | Who can read it | Who can write it |
|---|---|---|---|
| `directory_providers` | The businesses | Signed-in people: published ones only. Moderators: all. | The import tool creates. The verified owner edits contacts and text. Moderators decide. |
| `directory_claim_requests` | "This is my business" | The person who sent it, moderators | The same person creates or withdraws; moderators decide |
| `directory_moderation` | Corrections, objections, removals, reports | The person who sent it, moderators | The same person creates or deletes; moderators decide |
| `directory_audit_logs` | Who did what and when, and which fields changed (never the values) | Moderators | Added together with each change. Nobody can edit or delete it. |
| `directory_import_batches` | One document per import | Moderators | The import tool only |
| `directory_moderators` | One document per moderator | That person (own document only) | The project owner only, outside the app |

Claims, requests and moderators appear in Firebase when the first one is saved.

User safety adds `reports`, `moderation_logs`, `account_deletions` and two private lists inside `users`. They are
described in `USER_SAFETY_PLAN.md`, section 6, and `ACCOUNT_DELETION_IMPACT_ANALYSIS.md`, section 8.

Not created, because nothing needs them:

- `directory_categories`, `directory_locations`, `directory_source_registry`: these lists are part
  of the app, so reading them costs nothing.
- `directory_verification`: the result is a field of the business; the process is in the claims.
- `directory_featured`: the top three are worked out when they are shown, so they can never be out
  of date or edited by hand.

### 8.3 What is stored for a business

- **Facts:** name, category, services, city, district, province, where it works, phone with the legal
  basis for showing it, website, the owner's own description.
- **Source:** source, its record ID and link, licence, permission to reuse, day of collection, import
  batch, what the review found (service stated on the website or in the name).
- **State:** status, verification, owner and day of verification, day of the last check, last log
  entry, times of creation and change.
- **Search keys:** short texts made from the facts, so one index answers every search.

A street address is not stored, because the owner's decision allows only name, service, city, website
and landline. Texts, photos and ratings from other places are never stored.

Statuses: `APPROVED_TO_PUBLISH` (shown), `PENDING_REVIEW`, `RESTRICTED` (hidden while something is
checked) and `REJECTED` (also the empty shell of an erased business). Records that are still pending
are **not uploaded at all**; they stay in the files on the owner's computer.

### 8.4 Sources

The importer refuses every source that is not marked as approved in `SourceRegistry.kt`.

| Source | Licence | Verdict | Import enabled | Conditions and reasons |
|---|---|---|---|---|
| Overture Maps Places | CDLA-Permissive-2.0 and Apache-2.0, a few records CC0 | Suitable with conditions | **Yes, since 15 December 2026** | Only clear companies (ООД, ЕООД, АД, ЕАД) whose service is stated on their website or in their name. Only name, service, city, website and landline. Credit line required. Not mixed with OSM. |
| The business itself | The business's consent | Suitable | **Yes** | Only through a claimed profile, after a moderator checked who runs the business. |
| Wikidata | CC0 1.0 | Suitable | No | Query limits; images are licensed file by file; living-people policy. |
| Търговски регистър (data.egov.bg) | CC0 for this dataset | Suitable with conditions | No | No contact data. Names of sole traders and managers are personal data. |
| НСИ ЕКАТТЕ | НСИ licence v2.0 | Suitable with conditions | No | НСИ must first clarify the "derivative or collective works" clause in writing. |
| OpenStreetMap | ODbL 1.0 | Suitable with conditions | No | Share-alike may reach our own listings if they are mixed. |
| Foursquare OS Places | Apache-2.0 | Suitable with conditions | No | Access terms not reviewed. |
| Businesses' own websites | Different on each site | Unclear, needs permission | No | Opened only to check that a company offers the service. Nothing was copied from them. |
| Google Places | Maps Platform EEA terms | **Not suitable** | No | Storing names, addresses or reviews is prohibited. |
| OLX.bg, ALO.bg, Златни страници | Their own terms | **Not suitable** | No | Collecting or extracting data is prohibited. |
| Bazar.bg | Its own terms | Unclear, needs permission | No | Copying other people's texts and photos is prohibited. |

### 8.5 Which records are approved

| Status | Records |
|---|---|
| `APPROVED_TO_PUBLISH` | 357 |
| `PENDING_REVIEW` | 16,845 |
| `RESTRICTED` | 0 |
| `REJECTED` | 8,530, of which 1,543 duplicates |
| All researched records | 25,732 |

- Counts by city, province and profession are in
  `D:\uslugi BG\USLUGIBG_DIRECTORY_DATA\directory-import\DRY_RUN_REPORT.md`.
- **The target of 20 per profession and place is not met anywhere.** The 357 companies cover 56 places
  and 179 profession and place pairs. Nine professions have no approved company yet. Nothing was
  invented to fill the gaps.
- **Individual workers were not added.** No source gives their consent, and the owner's decision leaves
  private persons out. They join by signing in and publishing their own listing. A text to invite them
  is in `docs/INVITATION_FOR_WORKERS_BG.txt`.
- Most pending records name no company form, so they may be private persons. Publishing them needs
  consent or a lawyer's answer (section 10).
- The approval covers the licence, the company form and the stated service. It is the owner's own
  check, not a lawyer's opinion, and says nothing about the quality of the work.

### 8.6 Duplicates

- Same registration number, source record, phone or website: the same business. The second record is
  not imported.
- Similar name in the same place: a **possible** duplicate that a person must decide. Nothing is
  merged automatically.
- Record IDs are built from the source's own ID, and the import tool only creates documents that do
  not exist. Running an import twice adds nothing twice.
- A removed business keeps its source ID and one-way hashes of its phone and website, so a later
  import cannot bring it back.

### 8.7 The marks

| Mark | Icon | Meaning | Given when |
|---|---|---|---|
| **APPROVED** | star | The data may be shown to the public. It is no opinion about the business and no check of its owner. | All of these are true: the record is published; its source is in the app's list of accepted sources and has an attribution text; the licence is named and allows the use; the facts were checked against the source; the app's own publication checks find no error. |
| **Потвърден** | check | The owner proved that they run the business | A moderator accepted the claim |
| **TRUSTED** | shield with a check, filled | Proven owner and a good, recent record in УслугиБГ | The record is APPROVED, the owner is verified for at least 30 days, there is a phone or a website, at least 10 reviews in УслугиБГ, average 4.5 or more, and a review from the last 365 days |

A place among the first three is not a mark. It is shown as a medal (8.8).

The 357 imported companies were checked one by one against fixed rules by the AI assistant that prepared the
list, and the owner approved the whole list. No human moderator did this, so the app does not say so.

The marks are worked out on the phone from the stored record and the reviews. There is no field in the database
in which anybody, a moderator included, could switch one on. A moderator takes them away through the decision
behind them: hiding a record ends APPROVED, taking the management back ends "Потвърден" and TRUSTED. A mark that is
switched by hand would need a new field and new security rules, and so a separate yes of the owner.

They look the same on the cards, in the search, in "Препоръчани" and on the page of the business. A card with TRUSTED
leaves "Потвърден" out, because TRUSTED includes it. An unclaimed business keeps the label "Публичен запис".

### 8.8 How the top three are chosen

1. **Group:** businesses of one service, or of one category, in one city, town or village.
2. **Who can take part:** verified owner, own description, a phone or a website, at least 3 reviews,
   average 4.0 or more, and a review from the last 365 days.
3. **Score** = (5 × 3.5 + sum of the ratings) ÷ (5 + number of reviews) + 0.15 × share of reviews from
   the last year + 0.10 × completeness of the profile. The five starting reviews of 3.5 keep one
   perfect review from beating many very good ones.
4. **Equal scores:** more reviews first, then the name.
5. **Fewer than three qualify:** fewer are shown. Nobody is added to fill the places.

The first three get a gold, silver or bronze medal with "Първо място", "Второ място" or "Трето място" and the
service it is for. On the front page and on Home a business shows its best place.

**Completed orders** count through the reviews. The database accepts a review of a business's owner only after both
sides confirmed in the chat that the job is finished, and only one per client. So the number of reviews is also a number
of finished jobs. The orders themselves cannot be counted: only the two people of an order may read it, and that stays so.

Only reviews written in УслугиБГ count, and never the owner's own. The order is worked out again every time it is
shown, so a new review counts at once. The app explains all this on the page "За фирмения каталог".

**On the first day there will be 0 medals and 0 TRUSTED businesses**, because nobody has claimed a profile yet and
there are no reviews. The app says "Още няма първи три" and why.

### 8.9 Claiming, editing, corrections and removal

**Claiming.** The person chooses how to prove that they run the business and gets a code:

- the code is placed on the business's website;
- a moderator calls the landline in the record and asks for the code;
- a moderator writes to the e-mail address on the business's website and gets the code back;
- a moderator compares the details with the Commercial Register and asks for the code through the
  contact registered there.

The app sends no codes by itself. A mobile number from a source is never used. A waiting claim changes
nothing in the business and is seen only by its author and the moderators. Nobody can decide their own
claim.

**The verified owner** can change the phone, website, description and area. Name, service and place go
through a correction that a moderator checks, because they decide where the business is found.

**An owner who deletes their account** gives the business up. The result is the same as "Отнеми управлението": the
phone, website and description they supplied disappear, and the business is hidden until a moderator has checked
it. This is part of user safety: the rules for it are live, but no phone has it yet.

**Anyone signed in** can ask for a correction, object, ask for removal or send a report from the
business page. Their requests and the answers are in "Моите заявки", where they can also be deleted. A
correction can take a phone number or a text down, but only the owner can supply one.

**Moderators** (Profile → "Модерация") approve or refuse claims, apply corrections, hide, publish, take
a profile back, or erase a business. Every decision needs the record as it is stored now and adds a log
entry in the same step. Erasing keeps only the source's ID and the hashes.

### 8.10 Where it appears in the app

- **Home:** "Фирми в …" with up to eight businesses of the person's city. "Към каталога" opens the front page.
- **Front page, "Фирмен каталог":** search, the place, popular services, "Най-добре оценени", "Препоръчани",
  "Скоро добавени", all categories with the number of businesses, and what the marks mean. It starts with the place of the
  person's profile. Without a place it asks for one. A row appears only when real records fill it.
- **Page of a category** and **page of a settlement:** the place, the service and the order ("По име",
  "По оценка", "Най-нови", "Най-пълни данни"), 20 at a time.
- **Търси:** the tab "Фирми" beside the listings, with the same search box, category and place, plus
  services, the order and "Работят дистанционно". It finds by service, category, city, district, town or village,
  and name, in Bulgarian or Latin letters.
- **Business page, claim form, request form, owner's editor, "Моите заявки", "За фирмения каталог",
  "Модерация".**
- **Profile:** a card with "Имате фирма?", "Моите заявки" and, for moderators, "Модерация".

**The chosen place decides every result.** When it has fewer than six matches, businesses from nearby places follow
under a title of their own, never mixed in.

**"Препоръчани"** are ordered by: a place among the first three, TRUSTED, a verified owner, how complete the data is.
Equal ones take turns every day.

All of them have loading, empty, error and "not available" states. Without a connection the app shows what it saved on
the phone earlier and says so.

### 8.11 Security rules

The directory part is at the end of `firestore.rules`, below the existing rules.

- Only signed-in people can read, and only published businesses. Lists are limited to 50.
- The app can neither create nor delete a business.
- Every change is checked field by field and must come with a new, true log entry in the same
  transaction: the person, the time, the action and the changed fields.
- The verified owner can change only the contacts, text and area of their own published business.
- Nobody can moderate their own business or decide their own claim. An erased business stays erased.
- Claims and requests are private to their author and the moderators. Their author cannot decide them.
- The log and the import batches cannot be changed from the app. Moderators are added only by the
  project owner, outside the app.

They need no change to Firebase Authentication. How they were tested is in section 13.

**Two lines of the existing rules were changed**, with the owner's approval. Before, one person with a
modified app could write both names into `completionConfirmedBy` of a chat and then leave a review
without a finished job. Now a person can add only their own ID. The normal flow works as before.

**First published on 15 December 2026 at 23:37,** to the AI Studio database only. The text was downloaded again
afterwards and equals the tested file (SHA-256 `a8beee48668c7df877ee7db76f21854386c65eee24692c507d75f8b22c9515e1`).

**Published again on 16 December 2026 at 14:49,** after the owner's yes, and again to the AI Studio database only. The
live text was loaded again afterwards and equals the `firestore.rules` of this project (SHA-256
`4b5625d29a989fbd3c4f0730d6d4489d3921d6d8da2c6884fe2f71b5bd29dc82`). It also holds the rules for user safety
and closes two older gaps (section 14). Section 13 says what was checked before and after.

**How to tell them apart:** the last line of the rules that are live now is number 1,259. In the rules of 15 December
it is number 805.

**To go back,** publish the text of 15 December again. It is in the list of versions on the Rules page of the Firebase
console and in the backup of 16 December. The directory works the same with it, but the two gaps are open again, and in the new app version deleting an account, reports and blocking
stop working. The text of 12 December would also hide the directory.

### 8.12 Cost and limits of the free plan

- AI Studio databases share one free quota: 50,000 reads, 40,000 writes and 50,000 real-time updates a
  day. When it is used up, **the whole app pauses** until about 10:00 in Bulgaria the next day.
- The directory saves reads: it searches only when the person opens it, shows 20 at a time and
  remembers answers for five minutes.
- **The index is in place:** `status` ascending, `searchKeys` (arrays), `sortName` ascending, `__name__`
  ascending.

Measured on the live database with Google's own report:

| Question the app asks | Companies read | Read units |
|---|---|---|
| One page of results (car repair, whole country) | 21, through the index | 23 |
| The filter "Работят дистанционно", which has no index | all 357 | 117 |

- The front page reads one settlement, at most 150 businesses: 34 for Varna, 46 for Plovdiv, 132 for Sofia. The numbers beside
  the categories come from these records; when a settlement has more than were read, the numbers are left out. The answer is
  kept for five minutes.
- The orders other than "По име" also read up to 150, because the database can only give businesses by name. Above that the
  app says that only the shown ones are ordered. A direct question for the newest would need one more index.
- One search sends one to four such questions: the page of results and, when they apply, the typed name,
  the verified companies for the top three, and nearby places.
- The filter "Работят дистанционно" finds nothing today, because all 357 companies are local. When the
  list grows it needs its own index (`status`, `serviceArea`).

---

## 9. What is live, what is open, and other decisions

**Done in December 2026,** each step after the owner's approval:

| Time | Step | Result |
|---|---|---|
| 15 December, 23:03 | Backup of the AI Studio database | 51 documents in one private file. Read a second time: all 51 are the same. |
| 15 December, 23:25 | Import | 357 companies, 357 log entries, 1 batch document. Nothing existing was changed or deleted. |
| 15 December, 23:37 | Security rules published | The live text equals the tested file. |
| 15 December, 23:43 | Search index created | Ready, and used by the app's search. |
| 16 December, 14:49 | Security rules published again, now also for user safety | Before: the stored entries were read, none is broken. After: the live text equals the tested file. No stored entry was changed. |

**Open:**

| Step | Why |
|---|---|
| 1. Upload `1-upload-first-to-AI-Studio.zip` from `D:\USLUGIBG_DIRECTORY_RELEASE` to the AI Studio project | It holds everything that changed since 12 December in one file, except the two files for R8: the business directory with its new pages, user safety, the repaired rating and the `firestore.rules` that are live (last line 1,259). The older `uslugibg-for-ai-studio.zip` on the desktop does not have the new pages; do not use it any more. Do this before anything is published in AI Studio. Otherwise a publish from there can bring older rules back: the two gaps of section 14 would be open again, and deleting, reporting and blocking would not work. With the rules that AI Studio had on 12 December nobody could even open the directory. |
| 2. Publish a new app version from this project | Older versions do not show the directory. It has to come from the **existing** AI Studio app. Google sign-in works only with the two signing keys that are registered in Firebase, and a phone accepts an update only with the same key as before. The key of this PC is not registered, and a new AI Studio project would get a new key. See below. If 1.4 (5) was already uploaded to Google Play, the version number must go up first. |
| 3. Download the backup and keep it private | It is only in the owner's Google Cloud Shell folder `~/uslugibg/`. Google deletes that folder after about 120 days without use. |
| 4. Choose the first moderator | Until then claims, corrections and reports wait. `MODERATOR_GUIDE_BG.md` explains the work in Bulgarian. |
| 5. User safety: pages, app version, Play Console | The rules are live since 16 December. The order of the other steps is in `USER_SAFETY_PLAN.md`, section 8. Every live step needs its own yes. |

**Getting the changed files into the existing AI Studio app.** Checked on 16 December 2026 in the owner's AI
Studio, only by looking. Nothing has been uploaded yet.

- **The app:** https://ai.studio/apps/04d6b6ff-2aa4-415d-a84c-0f8aecbd6f02. It opens only with the Google
  account that created it. The owner's second account, which is also a member of the Firebase project, sees
  an empty AI Studio.
- **Its state is the state this project started from.** The current version is from 12 December 2026, 13:31.
  The 92 file names are the same as in the downloaded `услугибг (6).zip` (the ZIP adds a `README.md`). The
  contents of 32 files were compared, and all 32 are the same. They include `firestore.rules` and all 25
  files that were changed here. So nothing newer would be overwritten.
- **It has an upload:** file explorer, `+`, "Upload Zip file". By AI Studio's own page code it replaces a file
  whose path already exists, adds it when it does not, and deletes nothing. A ZIP with only the changed and
  new files is enough.
- **It has a way back:** "Versions" lists every version and has "Restore version".
- **A second way:** the app is connected to a private GitHub repository and was in sync with it. Google's
  [documentation](https://ai.google.dev/gemini-api/docs/aistudio-android) and a
  [forum answer](https://discuss.ai.google.dev/t/skypulse-android-app-opens-but-build-mode-chat-fails-with-an-internal-error/200502)
  say that Android projects do not have this, so do not rely on it.
- **It has not been published** to Google Play's internal testing from AI Studio.

Known only after a try: whether AI Studio's own build accepts the files (the build on this PC does). Do not
create a new project for this, because a new project gets a new signing key. Check after the upload that the last line
of `firestore.rules` there is number 1,259.

**Two uploads.** First `1-upload-first-to-AI-Studio.zip`. It holds every file of the older ZIPs in its newest form, so it can
also go on top of one of them. When AI Studio has built that version, `2-upload-second-R8.zip` with the two files for R8.
Never upload an older ZIP afterwards: it would bring older code back.

The commands, also for undoing the import, are in
`D:\uslugi BG\USLUGIBG_DIRECTORY_DATA\directory-import\README.md`. Publishing the rules of 12 December hides the
whole directory at once.

**Other open decisions:**

- **A. A contact address** for people without an account: correction, removal and data-protection
  requests. It is also needed for the privacy policy, the terms and the page about deleting accounts.
- **B. The 16,845 pending records.** They need consent from the businesses or a lawyer's answer.
- **C. Google Places UI Kit.** The only lawful way to show Google's business data, only live, and paid.
- **D. Leaving the free plan** before many people use the app: own quota and automatic backups.
- **E. Full settlement list (ЕКАТТЕ).** Needs НСИ's written confirmation.
- **F. New database fields** for marketplace users, such as a separate district or business name, and new
  top-level categories. Needs a rules change.
- **G. Verification for marketplace users.** They have no badge, because no process verifies them.
- **H. The placeholder city "София"** for new accounts. The rules require a city, so removing it needs
  a rules change. The app ignores it until onboarding is finished.

---

## 10. Legal review items (for a lawyer)

1. **Legal basis.** Publishing company data from an outside source needs a basis, such as a
   legitimate-interests assessment. The approved list leaves out sole traders and private persons, but a
   company name can still contain a person's name.
2. **Notice to businesses (GDPR Art. 14)** for records that concern identifiable people: timing, wording
   and exemptions.
3. **Objection and erasure.** Confirm the flow in 8.9 and the basis for keeping the source ID and hashes
   after a removal.
4. **Retention periods** for claims, requests, decision notes and the log, which holds user IDs. The drafts say
   12 months for the log. Claims and requests stay until their author deletes them or the account.
5. **Privacy policy and terms:** the directory, its sources, the ranking criteria, claims and reviews. Drafts of
   both are in `docs/web/`.
6. **Ranking transparency.** EU rules for online platforms may require the terms to describe the ranking.
   The app explains it on screen, and the draft of the terms describes it too.
7. **Reviews.** What must be said about whether reviews come from real clients.
8. **Licence packaging.** Overture's credit line is in the app. Confirm whether the licence texts must be
   included too.
9. **The pending records** (9B), especially sole traders.
10. **User safety.** The questions are in `PLAY_CONSOLE_STEPS.md`, section 6.

---

## 11. Google Play and privacy review

**No claim of Google Play compliance is made.** What is built was tested on the computer only. "Not on phones yet"
means that it needs a new app version (section 9); its security rules are live since 16 December 2026. The requirements
were read on Google's own pages on 16 December 2026.

| Area | What there is | State |
|---|---|---|
| Privacy policy | Links on the sign-in page, on the page with the terms and in Profile → "Акаунт". A draft of the text in `web/privacy.html`, with the directory, claims and requests in it. The links stay hidden until the page has an address. | Link built. **Public page missing:** it needs 9A, the responsible person or company, a lawyer and a place on the web |
| Terms accepted before posting | A page before the first use. The database keeps the version and the time. A draft of the text is in `web/terms.html`. It also stays hidden until the pages have addresses. | Built. **Public page missing** |
| Account deletion | In the app: Profile → "Акаунт" → "Изтриване на акаунта". On the web: a draft of the page in `web/delete-account.html` and a tool for requests by e-mail. | Built, not on phones yet. **Public page missing** |
| Reporting content | "Подай сигнал" on listings, people, reviews and chat messages, and on the directory as before. Answers in "Моите сигнали". | Built, not on phones yet. The part for the directory was there before. |
| Blocking users | In a chat and on a person's profile. The database refuses messages, orders and notifications from a blocked person. Undo in Profile → "Блокирани хора". | Built, not on phones yet |
| Moderation of user content | Moderators can hide a listing and remove a review, each with an entry in a log. The owner can stop an account in Firebase. Nothing is checked before it appears, the same as before. | Built, not on phones yet. **No moderator yet** |
| Public directory data and user data | Separate collections, separate rules, different labels. A directory record never becomes an account. | Done |
| Correction and removal | In the app, for signed-in people. For people without an account: needs 9A. | Partly |
| Secure handling | Encrypted in transit by Firebase. Rules as in 8.11. No service account key in the app. | Done. The live rules are the ones of this project |
| Data safety form | Prepared answers in `PLAY_CONSOLE_STEPS.md`, section 4 | To fill in |
| Permissions | Still only INTERNET and POST_NOTIFICATIONS. "Обади се" opens the dialler and needs none. | Done |
| App access for review | Sign-in is only with Google. A text for the reviewers is in `PLAY_CONSOLE_STEPS.md`, section 3. | **Test account missing** |
| Store questionnaires | Prepared answers for content rating, audience and ads in `PLAY_CONSOLE_STEPS.md`, section 2 | To fill in |
| Trader status and closed test | New rules of Google that depend on the owner's account. Explained in `PLAY_CONSOLE_STEPS.md`, section 2. | To check in the Play Console |
| Code size and memory, from 15 February 2027 | Google announced it on 9 December 2026. Apps with more than 10 MB of program code need at least 25% in removing, optimising and renaming code, and the memory for pictures has a limit. The version for the store is now built with R8: 61 MB of code became 6.8 MB, and R8 reports about 87% in each of the three. With the owner's yes two files changed for it on 16 December, `app/build.gradle.kts` and `app/proguard-rules.pro`. Both also have to go into the upload to AI Studio. Explained in `PLAY_CONSOLE_STEPS.md`, section 5. | Built and tested on the computer. **Not tried on a phone, not built by AI Studio, not counted by Google yet** |
| Sign-in on a new phone, from April 2027 | Google Play wants a person who brings their data to a new Android phone to be signed in there without a tap ("Zero-Tap Sign-In restoration"). "Sign in with Google" alone does not count. It needs a special key that a server checks. Firebase plans to build this in, with the first quarter of 2027 as the target. Explained in `SIGN_IN_ON_A_NEW_PHONE.md`. | Analysis only, nothing was changed for it. **Waiting for the owner's decision.** Recommended: wait for Firebase, look again on 1 February and 1 March 2027 |

**Sign-in was not changed.** Deleting an account asks for the same Google window once more. For the directory it
does the three things that were open here:

1. it deletes the person's documents in `directory_claim_requests` and `directory_moderation`;
2. it gives up the businesses they manage, with the same result as "Отнеми управлението", so the phone, website
   and text they supplied disappear;
3. the log keeps their technical ID for 12 months after each entry. A lawyer should confirm the period
   (section 10, item 4).

Until this is on the phones, a moderator and the person can do 1 and 2 by hand.

---

## 12. Files

**Not changed.** The SHA-256 of each file is the same as in the backup of 15 December:

- `app/google-services.json`, `firebase.json`, `firebase-blueprint.json`, `.env.example`, `metadata.json`;
- both `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`. One exception
  since 16 December: two small changes in `app/build.gradle.kts`, for R8 (section 11);
- `app/src/main/res/values/firebase_applet_config.xml`, `app/src/main/AndroidManifest.xml`;
- the 16 categories.

The marketplace repository (`FirestoreMarketplaceRepository.kt`) and its models were not changed for the directory.
They were changed later, for user safety (below).

**Extended for the directory:** `firestore.rules`. Two lines in the part for `threads` were changed (8.11) and the
directory part was added at the end. Everything else is the old text.

**New tests:** `firestore.directory.test.js` and `firestore.reviews.test.js` for the rules, and the test classes of
the directory under `app/src/test/`.

**New for the directory** (under `app/src/main/java/com/example/`):

- `data/directory/`: `DirectoryDatabase`, `DirectoryDocument`, `DirectoryFinder`, `DirectoryProfession`,
  `DirectoryRanking`, `DirectoryRepository`, `DirectorySearch`, `FirestoreDirectoryRepository`;
- `ui/`: `DirectoryNavigation`, `DirectoryViewModel`, `components/FormComponents`;
- `ui/screens/`: `BusinessResults`, `BusinessScreen`, `DirectoryForms`, `DirectoryInfoScreens`,
  `DirectoryModerationScreen`.

**Changed for the directory:** `MainActivity`, `HomeScreen`, `ExploreScreen`, `ProfileScreen`,
`SharedComponents`, `DirectoryComponents`, and in `data/directory/` `DirectoryImporter`,
`DirectoryModels`, `DirectoryQuality`, `DirectoryWorkflows`, `SourceRegistry`.

**For the front page, the pages of a category and a settlement, the marks and the medals, 16 December:**

- new: `ui/DirectoryFeed`, `ui/screens/DirectoryBrowseScreens`, the test `ui/screens/DirectoryBrowseScreensTest`;
- changed: `MainActivity`; in `data/directory/` `DirectoryDocument`, `DirectoryFinder`, `DirectoryModels`,
  `DirectoryRanking`, `DirectoryRepository`, `DirectorySearch`, `FirestoreDirectoryRepository`; in `ui/`
  `DirectoryNavigation`, `DirectoryViewModel`, `components/DirectoryComponents`; in `ui/screens/` `BusinessResults`,
  `BusinessScreen`, `DirectoryForms`, `DirectoryInfoScreens`, `ExploreScreen`, `HomeScreen`;
- changed tests: `DirectoryFinderTest`, `DirectoryRankingTest`, `FakeDirectory`, `ImportDocumentsTest`,
  `DirectoryNavigationTest`, `DirectoryViewModelTest`, `DirectoryScreensTest`.

The database, its rules and index, Gradle, the manifest and the keys were not changed for this.

**Outside the project:** `D:\uslugi BG\USLUGIBG_DIRECTORY_DATA\directory-import` with the approved list,
the import file, the tools and their README. The research files there were not changed.

The list of files from 14 December is in the backup's copy of this document.

**For user safety, 16 December.** They are in the ZIP for AI Studio, together with the files of the directory. Always
take all of them, also the tests: older tests do not compile with the new code.

New in the app, under `app/src/main/java/com/example/`:

- `data/remote/`: `MarketplaceDocument`
- `data/safety/`: `AccountEraser`, `FirestoreSafetyRepository`, `LegalLinks`, `OwnAccount`, `ReportWorkflow`,
  `SafetyModels`, `SafetyRepository`, `TermsMemory`
- `ui/`: `AccountDeletionViewModel`, `SafetyNavigation`, `SafetyViewModel`
- `ui/components/`: `SafetyComponents`
- `ui/screens/`: `AccountDeletionScreens`, `ReportScreens`, `SafetyScreens`

Changed in the app, in the same folder:

- `MainActivity`
- `auth/`: `GoogleAuthManager`
- `data/directory/`: `DirectoryDocument`, `DirectoryRepository`, `DirectoryWorkflows`,
  `FirestoreDirectoryRepository`
- `data/local/`: `UserPreferencesRepository`
- `data/remote/`: `FirestoreMarketplaceRepository`, `FirestoreModels`
- `ui/`: `DirectoryNavigation`, `MarketplaceViewModel`
- `ui/components/`: `DesignSystem`, `ImageUtils`, `ProfileReviewComponents`, `SharedComponents`
- `ui/screens/`: `AuthScreen`, `DirectoryForms`, `DirectoryInfoScreens`, `DirectoryModerationScreen`,
  `OnboardingScreen`, `OrdersAndChatScreen`, `OrdersAndNotificationsScreens`, `ProfileScreen`,
  `PublicProfileScreen`, `ServiceDetailScreen`

New tests, under `app/src/test/java/com/example/`:

- `AppPagesTest`
- `auth/`: `IdentityCheckTest`
- `data/remote/`: `MarketplaceDocumentTest`
- `data/safety/`: `FakeSafety`, `ReportWorkflowTest`, `SignInRemovalTest`
- `ui/`: `AccountDeletionViewModelTest`, `BlockedPeopleFilterTest`, `SafetyNavigationTest`, `SafetyViewModelTest`
- `ui/components/`: `ImageUtilsTest`
- `ui/screens/`: `AccountDeletionScreensTest`, `PersonSafetyScreensTest`, `SafetyScreensTest`

Changed tests, in the same folder:

- `data/directory/`: `DirectoryDocumentTest`, `FakeDirectory`
- `data/remote/`: `FirestoreCompatibilityTest`

Rules and their tests: `firestore.directory.test.js`, `firestore.rules` (changed), `firestore.safety.test.js` (new).

Documents in `docs/`: `MODERATOR_GUIDE_BG.md`, `PLAY_CONSOLE_STEPS.md` and the folder `web/` with
  `delete-account.html`, `privacy.html`, `style.css`, `terms.html` (new), `ACCOUNT_DELETION_IMPACT_ANALYSIS.md`,
  `DIRECTORY_AND_COMPLIANCE.md`, `USER_SAFETY_PLAN.md` (changed).

**Outside the project:** `D:\uslugi BG\USLUGIBG_USER_SAFETY\account-tool` with the tool for deletion requests by
e-mail and its README.

---

## 13. Tests

**On the computer, 15 and 16 December 2026.** The project was tested in a copy, because Android's build tools
refuse a path with Cyrillic letters on Windows.

| Test | Result |
|---|---|
| All app tests (`:app:testDebugUnitTest`) | 235 tests on 16 December, after the last change of the code: **234 passed**, 1 failed. The failed one is `ExampleRobolectricTest`, which needs Java 21. They ran in three parts: 225 passed in the full run, five need the import file, and four need the emulator (next row). 170 of the tests belong to the project; the other 65 are screen and emulator checks kept outside it. |
| The app's own code against the emulator with the import file | **4 of 4 passed** on 16 December, with the rules of 15 December. All 357 companies were found by service (42), by service and place (179 pairs) and by name. Claim, edit, correction, report, hide, publish, take back and erase work. |
| The import file, written again by the final code | Byte for byte the same as the one that was uploaded |
| Security rules on the emulator, with the text of 15 December | **51 of 51 passed:** 14 existing tests, 35 for the directory, 2 for the reviews |
| The fake review against the old rules | It succeeded, so the gap was real. With the new rules it is refused. |
| Import tool on the emulator | Import, second import, check and undo work. Other documents stayed the same. |
| Backup and restore on the emulator, with sample data | 331 of 331 documents restored |
| Screens | 26 drawn on the computer and looked at |

**On the live database, 15 and 16 December 2026:**

| Check | Result |
|---|---|
| Backup | Read twice: 51 of 51 documents are the same, and the numbers equal the database's own counts |
| Import | 357 companies and 357 log entries stored exactly as in the file |
| Documents that were there before | All 51 unchanged after the import |
| Rules | The downloaded text equals the tested file. The rules of `(default)` are still those of 11 December. |
| Reading without sign-in | Refused for all 12 collections tried |
| Google's simulator with the rules of 15 December | **8 of 8 as expected.** A signed-in person may open a published company. Refused: without sign-in, the log, the import batch, another person's moderator entry, creating or deleting a company, making oneself a moderator. |
| The app's search | The question for car repair in the whole country gave the same 21 companies, in the same order, as calculated from the import file. It used the index. |

**Not tested:**

- a phone, and Google sign-in;
- a list search by a signed-in person on the live database. The simulator cannot do it; on the emulator it
  works with the same rules;
- restoring the backup into the live database.

The tests of 14 December for places, search and categories are among the 170.

**User safety, 16 December 2026, on the computer.** Invented people and Google's emulator. "The rules before" are those
of 15 December.

| Test | Result |
|---|---|
| Security rules on the emulator, all four test files | **111 of 111 passed** |
| All app tests, built from a copy of the finished project folder | 298 tests: **297 passed**, 1 failed. The failed one is `ExampleRobolectricTest`, which needs Java 21 and failed before this work too. |
| The app's own code against the emulator with the new rules | **24 of 24 passed.** Among them: a whole deletion of 163 documents, interruptions, two phones at the same time, a second phone that tries to bring something back, everybody leaves, a deletion among 225 odd documents, 132 of them with a value of a wrong kind that the rules before let in, blocking, reports, decisions of a moderator. |
| Attacks on the new parts, from a separate review | What got through in the first version is refused now, with one exception: a moderator who gives up an own business can still decide about it. The moderators' guide tells them to leave it to somebody else. |
| The two older gaps (section 14) | Tested with the database code of the version of 12 December: under the rules before, one wrong entry turned each of five lists into an error, and a taken chat place blocked the first message. Under the new rules all of this is refused. The new app also shows its lists when such an entry was saved earlier. |
| Older app versions with the new rules | **Passed.** The database code of the version of 12 December went through 107 steps, also with its longest texts and with odd signs, once with the rules before and once with the new ones: the same answers and the same documents in the end. The directory code of 15 December passed its 4 tests too. |
| The directory with all 357 companies against the new rules | **4 of 4 passed.** The same tests as above: finding every company, claim, edit, correction, report, hide, publish, take back and erase |
| The tool for requests by e-mail | **14 of 14 passed.** The same result as the app's own deletion, document by document. |
| Screens | Drawn on the computer and looked at, also with large letters, on a narrow phone and in landscape |
| The three web pages | No sideways scrolling from 320 to 1280 pixels, all links and tags checked |

**Front page, pages of categories and settlements, marks and medals, 16 December 2026, evening, on the computer.**
The rules, the index and the stored data were not changed for this.

| Test | Result |
|---|---|
| All app tests | 316 tests: **314 passed**, 1 skipped, 1 failed. The skipped one writes the import file and needs the import data; it passed in the run of the next row. The failed one is `ExampleRobolectricTest`, which needs Java 21 and failed before too. |
| The app's own code against the emulator with the live rules and all 357 companies | **39 of 39 passed.** All 357 companies are found by name, by service (42) and on the pages of their 56 settlements, and all of them have exactly the mark APPROVED. First place from real reviews, TRUSTED after a claim, and both gone after it is taken back. Without sign-in nothing can be read. |
| Security rules on the emulator | **111 of 111 passed** |
| The version for the store, unsigned | Builds. 6.8 MB of program code; R8's three values are 87%, 87% and 87% (Google wants 25%). |
| The compiled store version, running on the computer with an invented sign-in and a local database of 120 of the companies | **The whole walk of 13 parts passed:** sign-in, profile, listing, order, chat, report, review, notifications, favourites, search, company, moderation, publishing, settings, blocking, two people, deleting the account. Two more parts for the new pages passed as well, also after the app was ended and started again. No crash. |
| The APK for trying out | Builds and is signed with Android's standard test key. It names the project `uslugibg-278e1` and the AI Studio database. |
| Screens | Drawn with real companies and looked at, also with large letters on a narrow phone |

**Not tested:** installing on a phone or an Android emulator (neither was connected to this computer), Google's real sign-in,
and the new pages against the live database by a signed-in person.

**Publishing the new rules, 16 December 2026, on the live database.** Nothing was written into it.

| Check | Result |
|---|---|
| Before: the stored entries, read in the Firebase console | 5 listings, 7 public and 7 private profiles, 4 chats with 10 messages, 1 order and 9 notifications. **None is broken,** and all of them fit the new rules. Nobody has taken the place of a chat between two others. There are no reviews yet. Favourites and notification tokens were not opened: for what is stored there the new rules ask the same as before. The 357 companies were not read again: the import file was tested with the new rules on the emulator. |
| Before: the six functions that the rules did not use until then (`join`, `split`, `concat`, `values`, `removeAll`, `toMillis`), in Google's simulator | **All six work** and give the right values, also with Cyrillic letters, an empty list and an empty text |
| Before: the new rules in Google's simulator, with invented entries | **As expected.** Allowed: an ordinary listing with all its 32 fields, a new chat, a notification about a message. Refused: a listing with an odd ID, a chat in a wrong place or between two other people, a notification for somebody else's inbox. The checks of the contents were called one by one from a test block in the draft. They refused a number, a yes/no value, an empty value, a list and a map among texts, a text that is too long, a number as a picture and a number as a name. |
| A weakness of the simulator | It hands dates over in a wrong form, so every check of a date fails there. The rules before have the same checks, and the app works with them. So the lines with dates were switched off for these tests, in the unpublished draft only. Before publishing, the draft was again exactly the tested file. |
| After: the live text, loaded again | Equals the file of this project. The rules of `(default)` are still those of 11 December. |
| After: the live rules in Google's simulator, ten readings of stored entries | **10 of 10 as expected.** A signed-in person may open a listing, a public profile and a company. A stranger may not open a chat, an order or a private profile; the person they belong to may. Without sign-in a listing stays closed. |

**Not tested:** a phone, Google's own window, the deletion of a real sign-in record, the tool against Google's real
services, and AI Studio's own build. With the live database's own evaluation of the rules (Google's emulator has no
Enterprise mode) only the cases in the last table were tried. Messages, orders, reviews, changes of stored entries,
reports, blocking and the deletion of an account ran on the emulator.

---

## 14. Not done, and known limits

- **Not on phones yet.** The directory needs a new app version, and the live search was never tried on a
  phone with a real sign-in.
- **No medals, no TRUSTED and no "Потвърден" yet.** There are no claims, no reviews of companies and no moderator. The app
  then shows "Още няма първи три" and explains why. Nothing is made up to fill the places.
- **A moderator cannot give a mark by hand.** The marks follow from the facts: hiding a record ends APPROVED, taking back the
  ownership ends TRUSTED. A switch for each mark would need a new field and new rules.
- **A company that is not in the directory cannot be added in the app.** The rules allow nobody to create a company.
- **User safety is not on phones yet.** Its rules are live since 16 December 2026. Until the new app version is on the
  phones, people cannot delete their account, report a person or block somebody. The known limits are in
  `ACCOUNT_DELETION_IMPACT_ANALYSIS.md`, sections 10 and 13, and `USER_SAFETY_PLAN.md`, sections 3 and 9.
- **Two older gaps are closed since 16 December 2026, 14:49.** They were found the same day. Both needed a modified app
  and a Google account. There is no sign that anybody used them: none of the stored entries is broken (section 13).
  1. One listing with a value of a wrong kind could break the list of listings for everybody. The same worked against
     one person's chats, orders and notifications, and against the reviews under a listing.
     *Now:* the rules check the kind and length of every value that other people's phones read, also in public
     profiles. An ID may hold only Latin letters, digits, `-` and `_`. And the new app version reads every value for
     itself: a wrong one is left out, the list stays, and the entry can be opened, reported and hidden.
  2. Somebody could take the place of a chat that two other people had not started yet. Then these two could never write
     to each other.
     *Now:* a chat can only be made in the place that belongs to its two people, and only by one of them. A chat and
     its messages can name nobody else.
- **A photo could do harm like gap 1.** A short text can hold a picture of any size, and showing a huge one can close
  the app. The rules cannot look into a photo, so this is repaired in the app: it reads the size first and does not
  show a picture with more than 4,096 pixels on a side. The app's own photos have at most 640. Older app versions
  stay open to this.
- **Leftovers in four of the seven profiles.** An earlier version of the app saved a few more values there: whether the
  phone number was confirmed, the state and the end of a subscription, and, only in the private profile, a promo code.
  The app in this project neither uses nor shows them, and no app can change them, with the rules before or now. Saving
  and deleting such a profile works (tested on the emulator with both rules). The values in the public profile can
  technically be read by everybody who is signed in. They go when the account is deleted. Removing them earlier would be
  a change of stored data and needs its own yes.
- **Smaller weaknesses that stay.** Each needs a modified app and a Google account. Somebody can review a listing,
  also an own one, without an order, send an order that names the wrong provider, or put a notification into
  anybody's inbox. Reporting and blocking help against these. And a profile can use a photo from a foreign web
  server, which then sees the internet addresses of the people who look at the profile.
- **No moderator yet.** Claims, corrections and reports wait until the first one is chosen. One moderator
  cannot decide about their own business.
- **Few companies.** 357 records, none of the places reaches 20 per profession, nine professions have
  none, and 56 companies have neither a website nor a landline to show.
- **Rules tested on the standard emulator.** Google's emulator has no Enterprise mode. On the live
  database the simulator confirmed the most important cases (section 13).
- **No notification** when a claim or request is decided; the person sees it in "Моите заявки".
- **No limit across businesses:** one account can send requests about many different businesses.
- **Claims and requests keep the business's name** until their author deletes them, also after the
  business was erased.
- **One backup.** It is a single private file from before the import. There are no automatic backups on the
  free plan.
- **Shared free quota.** At the daily limit the whole app pauses, not only the directory (8.12).
- **District and village filters** match only records that name the place; one approved record has a
  district.
- **Old test.** The project's `ExampleRobolectricTest` needs Java 21 and cannot run with the Java 17 used
  here. It fails the same way without these changes.
