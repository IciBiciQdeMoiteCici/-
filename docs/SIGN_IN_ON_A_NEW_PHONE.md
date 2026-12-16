# УслугиБГ: staying signed in on a new phone

Impact analysis of 16 December 2026, written before any code for it.

**State: waiting for your decision (section 3). Nothing was changed for this: not the app, not its Gradle files, not
Firebase, not Google Play.**

This is not legal advice, and no promise that Google will accept the app. Google has announced more details, so
everything here is as of 16 December 2026.

---

## 1. At a glance

- **The rule applies to УслугиБГ.** From April 2027, a person who moves to a new Android phone and brings their data
  along should find the app signed in there, without a tap. Google Play calls it "Zero-Tap Sign-In restoration".
- **What the app does today is not enough.** Google Play writes that "Sign in with Google" alone does not count. It
  wants a special key, the restore key, that travels to the new phone.
- **A server has to check this key,** and the app has no server of its own. But Firebase, the Google service that
  already handles the app's sign-in, plans to build the key in. Google names the first quarter of 2027 as the target and
  writes that apps then only need a newer version of Firebase.
- **My recommendation: wait for Firebase.** Change nothing now, and look again on 1 February and 1 March 2027.
- **Cost:** probably no money. Firebase has not confirmed that yet.
- **Biggest risk:** Firebase is late. If it has nothing by 1 March 2027, you decide again. The second way is a small
  server of your own.

---

## 2. What Google Play asks for

Read on Google's own pages on 16 December 2026, in my own words:

- It is about apps in which people can or must sign in, on phones and tablets with Android 9 or newer.
- Somebody gets a new phone and brings their data along, directly from the old phone or from the backup in their Google
  account. When they open the app there, they are already signed in. No window, no button.
- Whoever was signed out on the old phone is signed out on the new one too.
- Google checks whether the key is really fetched on the new phone and the person is signed in with it. An app that
  fails gets a notice.
- The rule is not optional. Missing it can affect how visible the app is in Google Play, and whether updates can be
  published.
- There are exceptions, for example for games, for private company apps and for apps under strict laws, such as banking
  and health. None of them fits УслугиБГ. An older Google service for the same purpose, Block Store, counts only for
  apps that had it by 30 September 2026.
- Google names no exact day in April.

**How the key works.** The person sees nothing of it:

1. They sign in on the old phone. Google's software on the phone makes a key in two halves. The secret half stays in the
   phone, the public half goes to the server.
2. When their data moves to the new phone, the secret half moves along, encrypted.
3. On the new phone, the server asks a question that only the secret half can answer.
4. The server checks the answer with the public half and signs the person in.

---

## 3. The options, and your decision

| | Way | Does it fit the rule? | Cost | Biggest risk |
|---|---|---|---|---|
| **A** | **Wait for Firebase, then a small update of the app (recommended)** | Yes, if it comes as announced | Probably no money. One update, with its own yes from you | Firebase is late, or brings something different |
| B | A small server of your own, now | Yes, if it is built correctly | Firebase's paid plan with a payment card, the most work, and lasting care | A mistake in it can open every account |
| C | A key without a server | Probably not | No money | One form is unsafe, the other still needs a tap (4.2) |
| D | Leave everything as it is | No | Nothing | From April 2027 the app can become less visible, and updates can be affected |

**Why A.** Firebase already keeps the accounts and knows which ones are deleted or stopped. So it is the right place to
check the key. Google Play's own page names this way for apps with Firebase and says that a newer version of the Firebase
library is enough, without work of our own on the key. As far as it is known today, you get nothing new to protect or to
pay. Until then the app works as it does now.

**Why not B now.**

- Such a server has the right to sign in as any person. It would be the most sensitive part of the whole project, and
  probably no longer needed a few months later.
- It needs Firebase's paid plan ("Blaze"). The server itself would cost little for a small app. But today the whole app
  simply pauses when the free amount of the day is used up. In the paid plan it goes on and costs money. A fixed upper
  limit can be set for such a server, but not for the database. Leaving the free plan is an open decision anyway
  (`DIRECTORY_AND_COMPLIANCE.md`, section 9, D), but this key alone is no good reason for it.
- It needs a list of keys in the database, and deleting an account would have to cover that list too.
- A free server at another company is no way around this. The strongest key of your Firebase project would have to lie
  there.

**Your decision:** do we wait for Firebase's own solution (A)? Then nothing changes now. As soon as Firebase has released
it, the exact changes come to you as a new question, because they touch a Gradle file and the sign-in.

---

## 4. The five questions

### 4.1 Does the rule apply, and is today's automatic choice enough?

It applies: nobody can use the app without signing in, and the app runs on Android 9 and newer.

Today's automatic choice is not enough. If nobody is signed in when the app starts, it asks Google for an account that was
used here before (`attemptAutoSignIn`). Google chooses it without a tap only if this account was already used in the app
**on this phone**. On a new phone that is never the case. There Google shows a window with the account at best, and the
person has to tap.

Android's own backup does not help either. It brings Firebase's saved sign-in along, but encrypted with a key that stays
in the old phone. The new phone cannot read it.

### 4.2 Does the key need a server? What is possible without one?

Yes. Somebody other than the phone has to check the answer. A phone that checks itself proves nothing, because a
manipulated app can claim anything.

I looked at two ways without a server. Neither fits:

- **A sign-in ticket inside the key** (Google's name for it is `largeBlob`). The new phone takes the ticket out and uses
  it. Google advises against storing tickets this way. If it is done at all, a server must be able to cancel and replace
  them. Firebase has no such ticket for the app: the ones that the app can get are valid for one hour. The lasting one
  stays inside Firebase's library. In the wrong hands it would open the account until that is deleted or stopped.
- **A key that nobody checks, plus today's automatic choice.** This would be as safe as today, because Firebase would
  still check Google's confirmation. But on a new phone it needs a tap (4.1), so it does not fit the rule. The key would
  be there only for show.

### 4.3 What happens with the key?

| When | What has to happen | What it means for the app |
|---|---|---|
| The person signs out | The key is deleted too. Otherwise the new phone would sign them in again. | Today's two clean-up steps would leave the key untouched. They need one more call, unless Firebase does it by itself. |
| The person deletes their account | The same. Firebase must refuse an old key, and the new phone must not create a new, empty account. | The same. This needs its own test. |
| You stop an account in Firebase ("Disable account") | Firebase must refuse the key, as it refuses every other sign-in of a stopped account. Where the person is already signed in, it can take up to an hour, as it does today. | Probably no change. This needs its own test. |
| The person signs out without internet | The key in the phone is gone. The copy in the backup stays until the phone is online again, at the latest until 57 days after the last backup. | The app can do nothing about it. Until then a new phone could still sign the person in from their own backup. |
| The app is removed from the old phone | The key in this phone is gone. | No change |

Each app has one key, for the account that is signed in.

### 4.4 What changes for people, and in the texts?

**For people:**

- Whoever brings their data along opens the app on the new phone and is signed in. Everybody else signs in as today.
- The copy in the backup exists only if Android's backup is switched on and the phone has a screen lock. Without them, the
  key moves only directly from phone to phone.
- One small new risk: whoever has the old phone and knows its screen lock can move everything to another phone, and then
  also the sign-in to УслугиБГ. This is so in every app that follows the rule.

**Privacy policy** (`web/privacy.html`): two short entries, only when the function is in the app. My draft, to be compared
with the finished function and to be shown to the lawyer with the rest:

> **Какви данни и за какво → Ключ за вход на нов телефон:** За да останете в акаунта си, когато прехвърлите данните си на
> нов телефон. Тайната част на ключа е само в телефона ви и в криптираното резервно копие. Ние не можем да я прочетем.
>
> **Колко време ги пазим → Ключ за вход на нов телефон:** Докато не излезете от акаунта си или не го изтриете. В
> резервното копие на Android ключът може да остане до 57 дни, но с изтрит акаунт не отваря нищо.

**Data safety form** (`PLAY_CONSOLE_STEPS.md`, section 4): probably no new tick. "User IDs" is already there, with "Account
management". The copy in the backup does not have to be named, because nobody else can read it. Firebase publishes a list
of what it collects. The key is not in it yet, so this answer has to be checked again when the new version is out.

### 4.5 Which files change, and what can be tested without a phone?

For option A, as far as it is known today. The Kotlin files are in `app/src/main/java/com/example/`:

| File | What changes |
|---|---|
| `gradle/libs.versions.toml` | A newer Firebase version, today it is 35.1.0. Perhaps also a newer `credentials`, today 1.5.0. That one already knows the key. |
| `MainActivity.kt`, from line 395 | First the restore, then today's automatic choice. Never both at the same time. |
| `auth/GoogleAuthManager.kt`, line 281, and `data/safety/OwnAccount.kt`, line 98 | The clean-up steps from 4.3 |
| `docs/web/privacy.html`, `docs/PLAY_CONSOLE_STEPS.md` | The texts from 4.4 |
| `app/src/main/AndroidManifest.xml` | Only if the sign-in should be back before the app is opened for the first time. Google describes both ways. |

As announced, nothing else is needed. So the security rules, the stored data and `google-services.json` should stay as
they are.

| On this computer | Only with a phone |
|---|---|
| The app can be built with the new version, also the small one for the store (R8) | The key is really made, moved and deleted |
| The right order at the start, at sign-out and at deletion, with a stand-in for the key | The person is signed in on the new phone without a tap |
| Everything else still works. The test bench of the code-size work runs the app with screens, a local database and an invented Google sign-in | Signed out, deleted and stopped accounts stay outside, and notifications reach the new phone |

**One phone is enough** for the right column: make a backup, remove the app, install it again, bring the backup back. Google
describes the steps. The phone needs Android 9 or newer, a Google account and a screen lock. It has to be the app from AI
Studio, because the sign-in does not work in a copy built on this computer. The Android Studio here is too old for the
comfortable way (2023.2, needed is 2025.2.1). Google's command-line tool `adb` is here and can do it as well.

---

## 5. The plan for option A

| When | What | Who |
|---|---|---|
| Now | Your decision. Nothing changes in the app. | You |
| 1 February 2027 | Look for news: in Firebase's release notes under "Authentication", and on Google's page about the rule. The version for 15 February (code size) goes out on its own and does not wait. | Claude |
| When Firebase has released it | The exact changes and a new question to you. After your yes: change, build and test. | Claude, then you |
| 1 March 2027 | If Firebase still has nothing: decide again, B or wait longer. About a month is left then. | You |
| Before the release | Upload to AI Studio, "Internal testing" in Google Play, the phone test from 4.5 | You, with a list of steps |
| April 2027 | The rule starts. | |

Claude does not look by itself. It needs a reminder for the two dates, or you ask.

---

## 6. What nobody knows yet

- **Whether Firebase keeps the date.** Its support for passkeys, a close relative of the restore key, was first expected
  in the first half of 2024. Now it is planned as a preview for the first half of 2027. The newest Firebase version on
  16 December 2026 (35.3.0 of 9 December) has nothing for the restore key.
- **What it costs, and what it needs.** For passkeys, Firebase's product manager wrote on 8 December 2026 that they will
  not be tied to the larger version of the service (Identity Platform). For the restore key there is no such sentence. A
  switch in the Firebase console may be needed.
- **Whether people who are already signed in get a key by themselves,** or only at their next sign-in.
- **Whether Firebase deletes the key by itself** in the cases of 4.3.
- **How Google judges** a new app or one with few users, and how much time is left after a notice. УслугиБГ has not been
  published in Google Play yet, so nothing is at risk today.

---

## 7. Seen on the way, not part of this decision

Android's backup of the app takes everything along today: the settings, and also the phone's copy of the chats. The rules
for it in the project (`app/src/main/res/xml/`) are still empty samples. This does not matter for the restore key, which
travels separately. If the chats should stay out of the backup, that is a small change of its own, with its own yes.

---

## 8. Sources

All read on 16 December 2026.

**The rule:** [Google Play's technical requirements](https://support.google.com/googleplay/android-developer/answer/17492799)
(section "Zero-Tap Sign-In restoration", most of it is folded up),
[announcement of 26 August 2026](https://android-developers.googleblog.com/2026/08/app-quality-memory-optimization-secure-onboarding.html).

**The key:** [overview](https://developer.android.com/identity/sign-in/restore-credentials),
[how to build it, and the way without a server](https://developer.android.com/identity/sign-in/restore-credentials-implementation),
[how to test it](https://developer.android.com/identity/sign-in/test-restore-credentials),
[when Google's automatic choice works](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation),
[Android's backup](https://developer.android.com/identity/data/autobackup).

**Firebase:** [release notes](https://firebase.google.com/support/release-notes/android),
[why the saved sign-in does not survive a move](https://github.com/firebase/firebase-android-sdk/issues/7111),
[how long a sign-in is valid](https://firebase.google.com/docs/auth/admin/manage-sessions),
[sign-in tickets from an own server](https://firebase.google.com/docs/auth/admin/create-custom-tokens),
[servers need the paid plan](https://firebase.google.com/docs/functions/get-started),
[prices](https://firebase.google.com/pricing),
[what the two plans include](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans),
[limits for costs](https://firebase.google.com/docs/projects/billing/avoid-surprise-bills).
The passkey dates: [wish list of Firebase](https://firebase.uservoice.com/forums/948424-general/suggestions/46647016-support-authentication-with-passkeys),
[answer of 8 December 2026](https://github.com/firebase/firebase-ios-sdk/issues/11548).

**Data safety:** [Google's help for the form](https://support.google.com/googleplay/android-developer/answer/10787469),
[what Firebase collects](https://firebase.google.com/docs/android/play-data-disclosure).
