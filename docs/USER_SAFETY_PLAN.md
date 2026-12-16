# УслугиБГ: reports, blocking, terms and the privacy policy

Plan of 16 December 2026. It goes with `ACCOUNT_DELETION_IMPACT_ANALYSIS.md`, which covers the deletion of
accounts.

**State: approved by you on 16 December 2026. Built and tested on the computer.** The code, the new rules and the
drafts are in the project. **The new rules are live since 16 December 2026, 14:49.** Nothing else was changed in
Firebase, no web page is online, and no phone has it yet. Section 9 says what came out differently. This is not legal
advice.

---

## 1. What Google Play asks for, and what the app has

| Google Play asks for | Today | Plan |
|---|---|---|
| Deleting an account, in the app and on the web | Missing | The other document |
| Reporting content and people | Only for the business directory | Section 2 |
| Acting on reports | No moderator yet | Section 2, and you choose the first one |
| Blocking people | Missing | Section 3 |
| **Terms that people accept before they can post anything** | Missing. **New: it was not on our list.** | Section 4 |
| A privacy policy on a public page and in the app | Missing | Section 5 |

Read on Google's own pages on 16 December 2026:
[user content](https://support.google.com/googleplay/android-developer/answer/9876937),
[what it means in practice](https://support.google.com/googleplay/android-developer/answer/12923286),
[user data and privacy policy](https://support.google.com/googleplay/android-developer/answer/10144311).

---

## 2. Reports

**Where:** "Подай сигнал" on a listing, on a person's profile, on a review and in the menu of a chat.

**How:** the person chooses a reason from a list and can add a text. There is one report per person and item
until it is answered. The answer appears in the person's profile under "Моите сигнали".

**Chats stay private.** Moderators cannot open them. In a chat the person picks the one message that is the
problem. A copy of it goes with the report, and the database accepts the copy only if it equals the real
message. So nobody can invent a quote.

**Where reports go:** into the existing page "Модерация", in a section of its own.

**What a moderator can do:**

- refuse the report with a reason, or close it;
- hide a listing. Its owner sees the reason and can delete the listing, but cannot switch it on again. The
  moderator can show it again;
- remove a review.

Every decision goes into a log that nobody can edit, as in the business directory. Nobody decides about
themselves.

**Stopping a whole account** stays with you: Firebase → Authentication → Users → Disable account. The steps
will be in the instructions for moderators.

---

## 3. Blocking

**Where:** in the menu of a chat and on a person's profile. Undo: Profile → "Блокирани хора".

**What it does:**

- The blocked person cannot write to the other one, order from them or cause notifications. The database
  refuses it, not only the app. They are not told that they are blocked.
- The person who blocked no longer sees the other one's listings, chats and notifications.
- Orders that are already open stay visible, so they can be finished.
- **Reviews after a finished job stay possible.** Otherwise a provider could avoid a bad review by blocking
  the client.

**Limits:** the blocked person still sees public listings and the phone number in them. Somebody who comes
back with another Google account is not blocked.

---

## 4. Terms of use

- **One page before the first use**, for new people and once for everybody who is already registered: a few
  short rules about what is not allowed, the link to the full terms and a tick "Приемам Общите условия".
- Without the tick the app cannot be used. Signing out and deleting the account stay possible.
- The database keeps which version was accepted and when. Only that person can see it.
- I write the text as a **draft**. A lawyer has to approve it.

---

## 5. Privacy policy

- **Links** on the sign-in page, on the page with the terms, and in Profile → "Акаунт".
- It needs a **public web address**. I recommend Firebase Hosting in the same project: free up to 10 GB of
  traffic a month ([Firebase](https://firebase.google.com/docs/hosting/usage-quotas-pricing)), a secure
  address, and no new account. Three pages go there: privacy policy, terms, deletion of accounts. Your own
  domain or Google Sites would work too.
- I write the Bulgarian text as a **draft**. Before it can go online it needs your public contact address, the
  name of the person or company responsible for the data, and a lawyer's approval.
- The three addresses are kept in one place in the app. Until they are known, the links are not shown. The
  app must not be released before that.

---

## 6. Changes of the security rules, in plain words

Numbers 1 to 7 are in the analysis of account deletion. These come on top:

8. **Reports** (new collection `reports`). A signed-in person can report an item that exists, once, with a
   true quote. They see and can delete only their own reports. Moderators see all and answer them.
9. **Log of the moderators** (new collection `moderation_logs`). Who decided what and when. Only moderators
   read it. Nobody can edit or delete it from the app.
10. **Moderators can hide a listing** and show it again, and they can open hidden listings. While a listing is
    hidden, its owner can only delete it. This adds a few fields to a hidden listing, among them the reason.
11. **Moderators can remove a review**, but never one that they wrote or that is about them.
12. **Blocked list** (new, `users/…/blocked`). Only the person sees and changes their own list. It holds only
    the technical ID and the time.
13. **A blocked person cannot** open a chat with the one who blocked them, write in an existing one, order from
    them or cause notifications.
14. **Accepted terms** (new, `users/…/consents`). The version and the time. Only the person can add and see
    them.

**Two more after your second yes** on 16 December. They close two older gaps that the review found:

15. **Every value must be of the right kind and not endless**, in everything that other people's phones read:
    listings, public profiles, orders, chats, messages, notifications and reviews. Before, one number in the place of
    a text could break the list of listings for everybody. IDs may hold only Latin letters, digits, `-` and `_`.
16. **A chat belongs to its two people.** It can only be made in their own place, by one of them, and it can name
    nobody else. Before, somebody could take that place first, and the two could never write to each other.

No one gets the right to read other people's chats. For ordinary use nothing is taken away, and the app
versions people have today keep working.

**Cost:** each chat message causes three more small reads, to check for a block. 1,000 messages a day would be
3,000 of the 50,000 free reads.

---

## 7. Files

**Changed:** `firestore.rules`, `MainActivity`, `MarketplaceViewModel`, `DirectoryViewModel`,
`FirestoreMarketplaceRepository` and `FirestoreModels`, `FirestoreDirectoryRepository` and
`DirectoryWorkflows`, `UserPreferencesRepository`, the screens for sign-in, first setup, profile, public
profile, listing, chats, orders and moderation, and the cards for reviews.
`GoogleAuthManager` gets one new function for the confirmation before a deletion. The existing functions for
sign-in stay as they are.

**New:** the pages for deletion, reports, blocked people and terms, the tests, the three web pages as drafts,
and the tool for requests on the web, which lies outside the project.

**Not touched:** `google-services.json`, `firebase.json`, `firebase-blueprint.json`, the Gradle files, the
manifest, signing keys and fingerprints, and the `(default)` database.

A full copy of the project from before this work is next to it:
`услугибг (6) - backup 2026-12-16 before user safety work`.

---

## 8. The order of the steps

Every live step asks for its own yes again.

| Step | Who | Live change? |
|---|---|---|
| 1. Build and test everything in a separate copy, then put it into the project | **Done on 16 December 2026** | No |
| 2. Give a public contact address, and let a lawyer check the three texts | You | No |
| 3. Choose the first moderator | You | Yes |
| 4. Put the three web pages online | Claude, after your yes | Yes |
| 5. Publish the new security rules, after a check in the console's simulator and a look for broken entries. Both were fine (`DIRECTORY_AND_COMPLIANCE.md`, section 13) | **Done on 16 December 2026, 14:49** | Yes |
| 6. Publish a new app version from the existing AI Studio app, with the same rules there | You, with instructions | Yes |
| 7. Fill in the forms in the Play Console | You, with prepared answers | Yes |

**Step 5 came before steps 2 to 4**, because it does not need them. The older app versions work the same with the new
rules, and the two gaps of points 15 and 16 are closed since then.

**Important for AI Studio: upload the ZIP before anything is published there.** It holds the rules that are live (last
line number 1,259). AI Studio itself still has older rules, and a publish from there could bring them back.

**Reports need a person.** Somebody has to open "Модерация" regularly and answer. Without a moderator the
report button works, but nothing happens with the reports.

**AI Studio:** `1-upload-first-to-AI-Studio.zip` in `D:\USLUGIBG_DIRECTORY_RELEASE` holds everything since 12 December, the
business directory and this plan together, except the two files for R8 (`2-upload-second-R8.zip`). Do not use the older
ZIPs on your desktop any more. It is a fixed copy, so later changes are not in it. You can try the new version on your own phone as soon as AI Studio has
built it. For Google Play the order in the table above stays.

---

## 9. The result

The texts and drafts:

| File | For whom |
|---|---|
| `web/privacy.html`, `web/terms.html`, `web/delete-account.html` | Drafts of the three public pages, in Bulgarian. What is missing is marked in orange. Open them in a browser. |
| `MODERATOR_GUIDE_BG.md` | Your moderators, in Bulgarian. The last part, how to stop an account, is for you. |
| `PLAY_CONSOLE_STEPS.md` | You: what only you can do, with prepared answers for Google's forms |
| `D:\uslugi BG\USLUGIBG_USER_SAFETY\account-tool` | You: the tool for deletion requests by e-mail, with instructions |

What is a little different from the plan, or was not in it:

- **The terms page and the links appear only when all addresses are known.** They are in one file,
  `data/safety/LegalLinks.kt`. Until then the app works as today and asks nobody.
- **"Модерация" now has four sections** instead of three: "Сигнали", "Профили", "Заявки", "Скрити".
- **A moderator who is reported** sees the report without the name of the sender, and somebody else has to decide.
  The app hides the name. Technically it still reaches a moderator's phone, so choose people you trust.
- **A listing that was deleted or hidden** now says "Обявата не се отвори". Before, the page loaded for ever.
- **A blocked person cannot confirm a finished job in the chat any more.** The one who blocked can still confirm and
  rate a job that the other one had already marked as done. While somebody is blocked, the app asks for nothing new.
- **The author of a removed review gets no message.** The reason is in the moderators' log. A question for the lawyer.
- **More than the cost in section 6:** a chat message causes up to seven small reads instead of three, because the
  rules also ask whether one of the two people is deleting the account. 1,000 messages a day are 7,000 of the 50,000
  free reads.
- **Stricter than point 11 of section 6:** moderators also cannot answer a report about a review that is about them or
  stands under their own listing. They could have refused it, and the review would have stayed.
- **A new listing, review or message cannot have an odd ID:** at most 100 Latin letters, digits, `-` and `_`. The
  app's own have 20. With another one nobody could have reported or removed it.
- **A huge photo is not shown.** It could have closed the app for everybody who sees the listing. The app now reads
  the size of a picture before the picture itself.
- **A keyword of a listing is cut after 120 characters**, like the app's other fields.
- **What an account may do while it is being deleted:** see section 13 of the other document.
- **Files:** `DirectoryViewModel` did not have to change. The exact list is in section 12 of
  `DIRECTORY_AND_COMPLIANCE.md`.
