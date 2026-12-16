# Google Play: what only you can do

Written on 16 December 2026 after reading Google's own pages (links at the end). It prepares your answers. It is
**not** a promise that Google approves the app, and it is not legal advice.

---

## 1. The short list

**Before anything can go online, I need from you:**

1. A **public e-mail address** for УслугиБГ. Not your private one: it is shown to everybody.
2. The **name** of the person or company behind the app, exactly as in your Google Play account, and an address.
3. **From what age** the app may be used. I wrote 18 in the drafts, because people make agreements in it.
4. Is the app **free to use**? I wrote so in the draft of the terms.
5. A **lawyer's check** of the three drafts in `docs/web/`. The questions are in section 6.

**Then, each with your own yes:**

6. The first **moderator**. Somebody has to open "Модерация" every day. `MODERATOR_GUIDE_BG.md` is for them.
7. The **three pages** go online and their addresses into the app.
8. The new security rules: **done on 16 December 2026.** They are live.
9. The **new app version** comes out of your existing AI Studio app.

**Only you, in the Play Console:** section 2.

> **The order matters.** The deletion, the reports and the blocking need the new rules. These are live, so the app
> version can follow. Do not release the app before all three addresses are filled in: until then it shows no privacy
> policy and asks nobody to accept the terms.

---

## 2. Play Console, form by form

Most of them are under **Monitor and improve → Policy and programs → App content**.

| Form | Your answer |
|---|---|
| Privacy policy | The address of the page "Политика за поверителност" |
| Ads | **No.** The app has no ads. |
| Sign-in details | Section 3. Without it Google cannot look into the app and refuses it. |
| Target audience | **18 and over** only, the same as in the terms. Do not tick any age group of children. |
| Content ratings | Answer truthfully: people write to each other and publish their own content: **yes**. Moderation, reporting and blocking: **yes**. Digital purchases: **no**. Violence, gambling, drugs: **no**. |
| Data safety | Section 4 |
| Everything else under "Needs attention" | Answer what is asked. The app has no news, no health functions, no loans, banking or payments, and is not from a government. |
| Category (Store settings) | "Business" or "House & Home". **Not** "Social" or "Dating": these have extra duties for child safety. |
| Trader status (account, not app) | Declare until **1 February 2027**. If you earn or plan to earn money with the app, you are probably a trader. Then your name, address and phone are shown in the store. Ask the lawyer. |
| Closed test | If your account is personal and was created after 13 November 2023: at least **12 testers for 14 days without a break** before the app can be public. |

---

## 3. Sign-in details for the reviewers

Google's people need a way in that always works.

- Create a **separate Google account only for this**. Not yours: the reviewers see everything in it.
- Without two-step verification, and sign in to the app once yourself.
- Give it a listing and a chat, so there is something to look at. This is test data in the live database, so it
  needs your decision. Delete nothing in it while Google is checking.

Text for the form, in English:

> The whole app needs sign-in with Google. There is no other way to sign in.
>
> 1. Open the app and tap "Продължи с Google" (Continue with Google).
> 2. Add and choose the test account given above.
> 3. If the app shows the terms, tick "Приемам Общите условия" (I accept the terms) and tap "Продължи" (Continue).
>
> Where to find things:
> – Delete the account: "Профил" (Profile) → "Акаунт" (Account) → "Изтриване на акаунта". The last step deletes
>   the account at once. Please do not confirm it with this account.
> – Report a listing: "Подай сигнал" (Report) on the page of the listing. Report a review: the flag beside it.
> – Report or block a person: the three dots at the top of the person's profile or of a chat → "Подай сигнал"
>   (Report) or "Блокирай" (Block). In a chat you can choose the message that you report.
> – Answers to reports: "Профил" → "Моите сигнали". Blocked people: "Профил" → "Блокирани хора".
> – Privacy policy and terms: on the sign-in page and in "Профил" → "Акаунт".
>
> The app does not process payments. People agree on and pay for services outside the app.

---

## 4. Data safety form

**First questions**

| Question | Answer |
|---|---|
| Does the app collect or share user data? | Yes |
| Is all of it encrypted in transit? | Yes |
| Can people create an account? | Yes, with a Google account |
| Can they ask for deletion? | Yes, in the app and on the web. Address: the page "Изтриване на акаунт" |
| Can they delete single data without deleting the account? | Yes: listings, favourites, their reviews of people, reports and requests, profile fields |

**Data types.** Everywhere: **collected: yes. Shared: no. Processed only for a moment ("ephemerally"): no.** Google
stores the data for you as a service provider, and that does not count as sharing. What people publish
themselves does not count either.

| Type in the form | What it is here | Required or optional | Purposes to tick |
|---|---|---|---|
| Location → **Approximate location** | The city in the profile. Google counts "the city a user is in". | Required | App functionality, Personalization |
| Personal info → **Name** | Profile, listings, reviews | Required | App functionality, Account management |
| Personal info → **Email address** | From the Google sign-in | Required | Account management |
| Personal info → **User IDs** | Technical ID of the account | Required | App functionality, Account management, Fraud prevention |
| Personal info → **Phone number** | In the profile and in listings | Optional | App functionality |
| Personal info → **Other info** | Skills, price per hour, interests, role in a business | Optional | App functionality, Personalization |
| Financial info → **Purchase history** | Orders: service, price, days. Paid outside the app. | Optional | App functionality |
| Messages → **Other in-app messages** | Chats | Optional | App functionality |
| Photos and videos → **Photos** | Photos in listings and portfolios, and the picture of the Google account | Required, because the Google picture comes with the sign-in | App functionality |
| App activity → **Other user-generated content** | Descriptions, listings, reviews, reports, requests | Optional | App functionality, Fraud prevention |
| App activity → **Other actions** | Favourites, blocked people, accepted terms | Required, because the terms are | App functionality, Fraud prevention |
| **Device or other IDs** | The notification number of the phone | Required | App functionality |

**Do not tick:** precise location, contacts, payment info, files, calendar, audio, video, health, browsing
history, installed apps, crash logs. The app has no analytics, ads or crash reporting.

**In-app search history:** not stored. A search for a company goes to the database and is answered, nothing more. If
the form asks about it, choose "processed ephemerally".

If the app changes later, for example with analytics or push messages from a server, this form and the privacy
policy have to change first.

---

## 5. Until 15 February 2027: code size and memory

Google announced new technical requirements on 9 December 2026. An app that misses them can be shown less or be
stopped from updating.

- **Code size: done in the files since 16 December 2026, not yet tried on a phone.** Apps with more than 10 MB of
  program code need at least 25% in three things: unused code removed, the rest optimised, names shortened
  ([how Google counts](https://support.google.com/googleplay/android-developer/answer/18852573)). The version for the
  store is now built with R8, Google's own tool for this. On the computer the code went from **61 MB to 6.8 MB**, and
  R8 reports about 87% in each of the three. Two files changed for it: `app/build.gradle.kts` (one word, and one line
  that leaves out a step this app does not need) and `app/proguard-rules.pro`.
- **Memory:** from the same date Google looks at how much memory an app takes, and how much of it is pictures while the
  app is in the background (the limit there is 200 MB). By its code this app should stay below that: it keeps at most
  32 MB of listing photos, and profile pictures take at most a fifth of what the phone allows an app. That is not
  measured on a phone. The real numbers appear in the Play Console under "Android vitals" when people use the app.

**Tested on the computer, 16 December.** The smaller app ran beside the app without R8, with the same 176 actions, from
the sign-in to deleting the account. The screens and the saved data were the same. 297 of the 298 app tests pass; the
last one needs a newer Java and failed before too. The package for the store could be built, without signing it.
**Not tested:** a phone, a signed version, AI Studio's own build, and Google's real sign-in window and messages. One
check of Google's tools (lint) could not run here, because its files are not on this computer. AI Studio runs it when it
builds the version for the store. It has nothing to do with R8.

**In this order:**

1. Upload `1-upload-first-to-AI-Studio.zip` from `D:\USLUGIBG_DIRECTORY_RELEASE` to AI Studio first and let it build the app.
   The two files for R8 are not in that ZIP. They follow in `2-upload-second-R8.zip`. If a build fails then, the cause is
   clear. The first one also holds `FirestoreMarketplaceRepository.kt`: until now a client who rated a finished order saw an
   error although the rating was saved, and the other person was not told about it. Do not use the older ZIPs on the
   desktop any more.
2. Release the new version to **Internal testing** first, not to everybody. The preview in AI Studio is not enough for
   this: the setting counts only for the version for the store.
3. Install it from the link of the test on a **real phone** and try: sign in with Google, open a listing with photos,
   publish one with a photo, send an order, write in the chat, get a notification, sign out and in again.
4. In the Play Console open the new version in the **App bundle explorer** and look for the three values for
   optimisation. Google counts for itself, so only these numbers decide.

If AI Studio cannot build the version for the store after the second upload, or if something works in the preview but
not in this version, write `false` again instead of `true` behind `isMinifyEnabled` in `app/build.gradle.kts` and build
it once more. The app is then as large as before and works as before. Nothing in the database depends on this setting.

---

## 6. Questions for the lawyer

1. The three drafts, above all liability, the legal bases and the **12 months** for reports, logs and notes.
2. **Data that goes to the USA** with the Google sign-in.
3. **Chats are deleted for both people.** May that be, also for traders who have to keep records?
4. **Orders stay without a name** for the other person, with the title of the service.
5. **The EU Digital Services Act.** The app already gives reasons to the owner of a hidden listing and answers the
   person who reported. The author of a removed review is not told. Is that enough? Who is the contact point?
6. **Trader or private person?** EU consumer rules may ask a marketplace to show which one a provider is. The app
   does not ask that today.
7. **The order of results and the reviews:** is the description in the terms enough?
8. **Accounts that nobody uses** for years: must they be deleted after some time?
9. **The business directory:** the questions in section 10 of `DIRECTORY_AND_COMPLIANCE.md`.
10. **Age 18**, or lower with a parent's consent.
11. **Leftovers of an earlier app version** in four of the seven profiles: the state and the end of a subscription,
    whether the phone number was confirmed, and a promo code. The app does not use them. Must they go before the
    release, or be named in the privacy policy? Removing them needs your yes.

---

## 7. What the texts promise in your name

Read this before you agree to the drafts. Each is a duty:

- you answer privacy questions within one month and delete accounts requested by e-mail within 30 days;
- every report is looked at by a person;
- you write the reason by e-mail when you stop an account;
- you look again at a decision when somebody objects;
- you do not open people's chats without a reason;
- you delete logs, reports and notes after 12 months and backups after 30 days. The tool helps with it;
- nobody can pay to be higher in the results.

---

## 8. Sources

Read on 16 December 2026:
[preparing for review](https://support.google.com/googleplay/android-developer/answer/9859455),
[account deletion](https://support.google.com/googleplay/android-developer/answer/13327111),
[user data](https://support.google.com/googleplay/android-developer/answer/10144311),
[user content](https://support.google.com/googleplay/android-developer/answer/9876937),
[data safety form](https://support.google.com/googleplay/android-developer/answer/10787469),
[what Firebase collects](https://firebase.google.com/docs/android/play-data-disclosure),
[sign-in details](https://support.google.com/googleplay/android-developer/answer/15748846),
[trader status](https://support.google.com/googleplay/android-developer/answer/17594752),
[closed test](https://support.google.com/googleplay/android-developer/answer/14151465),
[child safety standards](https://support.google.com/googleplay/android-developer/answer/14747720),
[code size and memory](https://support.google.com/googleplay/android-developer/answer/19029379).
