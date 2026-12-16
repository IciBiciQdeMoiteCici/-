# УслугиБГ: what happens when a person deletes their account

Impact analysis of 16 December 2026, written before any code for it.

**State: approved by you on 16 December 2026, with the recommendations of section 9. Built and tested on the
computer.** The code and the new rules are in the project. **The rules are live since 16 December 2026, 14:49.** Nothing
else was changed in Firebase, and no phone has it yet. Section 13 says what came out differently and what was tested.
Reports, blocking, terms and the privacy policy are in `USER_SAFETY_PLAN.md`, and there, in section 8, the steps that
still need your yes.

This is not legal advice. Section 11 lists what a lawyer should confirm.

---

## 1. At a glance

- **Today** the app has no way to delete an account or to ask for it.
- **In the app:** Profile → "Акаунт" → "Изтриване на акаунта". The person confirms with Google once more
  and the app deletes their data at once. Nobody has to handle it by hand.
- **On the web:** a public page that explains the same steps and gives an e-mail address for people who no
  longer have the app. You answer these requests with a prepared tool.
- **Nearly everything is deleted.** Orders stay with the other person without the name, ID and text of the
  person who left. The log of the business directory, reports about the person and a short note that the
  account was deleted stay for 12 months.
- **Sign-in does not change.** The same Google window opens one more time, to make sure that the right
  person is deleting the account.
- **It needs seven changes of the security rules** (section 8). These are the database's own checks of who
  may read and change what. They are live since 16 December 2026. Before, nobody could delete a chat or take a name
  out of an order.

---

## 2. What Google Play asks for

Read on Google's own pages on 16 December 2026, in my own words:

- an easy way to ask for deletion inside the app, for example in the account settings;
- a web page where people can ask without installing the app again. It names the app or the developer and
  shows clearly how to ask. An e-mail address or a form is enough;
- the data that belongs to the account is deleted too. Switching the account off is not enough;
- data may stay for good reasons, such as security, preventing fraud or a legal duty, if people are told.

Sources: [account deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111),
[user data policy](https://support.google.com/googleplay/android-developer/answer/10144311).

---

## 3. What happens to each kind of data

"New" means that the rules before 16 December 2026 forbid it. The number is the change in section 8.

| Data | What happens | Why | Rules |
|---|---|---|---|
| **Profile** (`users`): name, city, phone, texts, photos, interests | Deleted | It is the account | Allowed today |
| **Public profile** (`publicProfiles`): the copy other people see | Deleted, as the very first step | Nobody should find the person any more | Allowed today |
| **Listings** (`services`): texts, photos, name, phone | Deleted | They advertise a person who has left | Allowed today |
| **Reviews under these listings**, written by others | Deleted | The listing is gone. Today such reviews stay behind unseen when a listing is deleted. | New (5) |
| **Orders** (`orders`) | **Made anonymous.** The name becomes "Изтрит потребител". The person's ID and the text they wrote are removed. An unfinished order becomes "Отменена". If both people have left, the order is deleted. | The other person needs their own record of the service, price and days | New (4) |
| **Chats** (`threads`) with **all messages** | Deleted **for both people** | Messages hold phones and addresses. The chat's own address in the database contains the person's ID, so a chat cannot be made anonymous. | New (3) |
| **Reviews the person wrote**, about people and listings | Deleted | They carry the person's name and words | Allowed today |
| **Reviews about the person** (`profileReviews`) | Deleted | The profile they describe is gone | New (5) |
| **Favourites** | Deleted | Private | Allowed today |
| **Notification tokens** (`fcmTokens`) | Deleted. The phone's own token is cancelled too. | So that no notification arrives any more | Allowed today |
| **Notifications the person received** | Deleted | Private | Allowed today |
| **Notifications the person caused**, in other people's inboxes | Deleted | They hold the person's name and up to 400 characters of each message | New (6) |
| **"This is my business"** (`directory_claim_requests`) | Deleted | Role, note and verification code are personal | Allowed today. An approved one only after (7). |
| **Corrections, objections and reports to the directory** (`directory_moderation`) | Deleted, also those that still wait | The person wrote them | Allowed today |
| **Businesses the person manages** (`directory_providers`) | Taken back, with the same result as the moderators' "Отнеми управлението": the phone, website and description they supplied disappear, and the business is hidden until a moderator has checked it | The business is not the person's private data, but what they supplied is | New (7) |
| **Log of the directory** (`directory_audit_logs`) | Stays for 12 months after the entry, then is deleted | It shows who changed what, if there is a dispute or fraud. It holds the person's technical ID, the action and the time, but no name, phone or e-mail. | No change |
| **Entry as a moderator** (`directory_moderators`) | Removed by you by hand | Only you add and remove moderators | No change |
| **Google sign-in record** (Firebase Authentication): name, e-mail, photo link, ID | Deleted, as the very last step | Until then the person must still be signed in, so that the database accepts the deletion | Not part of the rules |
| **On the phone:** app settings and saved copies of the data | Cleared | Nothing should stay behind on a shared phone | Not part of the rules |

If the other parts are approved, the blocked list, the accepted terms and the reports the person sent are
deleted too.

Four of the seven profiles also hold a few values of an earlier app version: whether the phone number was confirmed,
the state and the end of a subscription, and a promo code. They are deleted together with the profile.

Other people's favourites may still point to a deleted listing. They hold only the listing's number. The
list of favourites already leaves such listings out today; only the number on the Home page still counts
them.

The app uses no analytics, no crash reporting and no separate storage for photos, so there is nothing to
delete elsewhere.

---

## 4. What stays, and for how long

| What | How long | Why | Who removes it |
|---|---|---|---|
| The anonymous order at the other person | Until that person deletes their account too | It is their record. The title of the service stays, also when the person who left wrote it. | The app |
| Log entries of the directory | 12 months after the entry | Disputes and fraud | You, with the tool |
| Reports about the person, and the moderators' decisions | 12 months after the decision | Repeated abuse and fraud | You, with the tool |
| The note that the account was deleted: technical ID, start, end | 12 months | It stops an old session or another phone from bringing the data back, and shows that the deletion was done | You, with the tool |
| Google's copies of the sign-in record | Up to 180 days ([Google](https://firebase.google.com/support/privacy)) | Google's own backups | Google |
| Your backup of 15 December (51 documents with private data, in Cloud Shell) | Proposal: no backup older than 30 days, so until 14 January 2027 | It still holds the data of people who leave later | You. Make a new one first if you want to keep a backup. |

Twelve months is my proposal. The privacy policy has to name the final periods.

Android may also keep a copy of the app's data in the person's own Google account. Only that person can
reach it.

---

## 5. What other people notice

- The profile, its listings and its reviews disappear at once.
- The chat disappears from their list. If they write from a page that is still open, the app says that the
  person no longer uses УслугиБГ.
- Their orders stay, with "Изтрит потребител". Unfinished ones are shown as "Отменена". No notification is
  sent about it, because it would put the person's ID back into the database.
- A provider loses the reviews of clients who delete their accounts, so the average rating can change.

---

## 6. How it works in the app

1. **One page explains** what is deleted, what stays and how many orders are still unfinished.
2. The person ticks "Разбирам, че това е окончателно" and presses the red button.
3. **Google's window opens** and the same account has to be chosen. Until then nothing has changed, and
   "Отказ" leaves everything as it was. Firebase itself asks for a fresh sign-in before it deletes an account
   ([Firebase](https://firebase.google.com/docs/auth/android/manage-users)).
4. The profile disappears and the deletion note is saved, both in one step.
5. The app deletes the rest and shows its progress. Usually this takes seconds, with thousands of messages
   a few minutes.
6. Last, the sign-in record is deleted and the phone is cleared. A page says that the account is deleted.

**If it is interrupted** (lost connection, closed app), the app continues at the next start and shows only
the deletion page. Without a connection the deletion does not begin.

**A second phone with the same account.** After a deletion an old session can work for up to one hour
([Firebase](https://firebase.google.com/docs/auth/admin/manage-sessions)). Today the app creates a missing
profile again when it starts, so a second phone could bring the profile back. The deletion note stops this.

**Other people's phones.** Today a new message to a person who has left would create the chat again, with
their name. The deletion note stops this too.

**The same person later.** They can sign in again with the same Google account and get a new, empty
account. Nothing of the old one comes back.

People who have signed in but not finished the first setup can delete the account too.

---

## 7. On the web

- A public page in Bulgarian, "Изтриване на акаунт в УслугиБГ": the steps in the app, the e-mail address
  for requests, what is deleted, what stays and for how long, and the time limit.
- **Proof:** the request has to come from the e-mail address of the Google account that is used in the app.
- **Time limit:** the page promises an answer within 30 days.
- **The tool** runs in Google Cloud Shell under your own account, like the tool for the directory.
  It finds the account by e-mail address, shows how much would be deleted, and deletes only after a
  second command. It also lists deletions that were started and not finished, and removes what is older
  than 12 months.
- The page needs your public contact address (9A in `DIRECTORY_AND_COMPLIANCE.md`) and a place on the web.
  See `USER_SAFETY_PLAN.md`, section 5.

---

## 8. Needed changes of the security rules, in plain words

1. **A list of accounts being deleted** (new collection `account_deletions`: technical ID, start, end). A
   person can add only themselves, and only together with deleting their own profile. Nobody can take an
   entry back.
2. **An account on this list** can no longer create a profile or publish and edit listings, and nobody can
   open a new chat with it.
3. It may delete its own chats with all messages in them.
4. It may take its own name, ID and text out of its orders and close the unfinished ones. Everything else
   in an order stays as it is. If both people have left, it may delete the order.
5. It may delete the reviews about itself and the reviews under its own listings.
6. It may find and delete the notifications it caused in other people's inboxes.
7. **The verified owner of a business may give it up.** The result is the same as "Отнеми управлението",
   which today only a moderator can do, and the log records it. Then their approved claim can be deleted.

**Why the list comes first.** Without it, a person with a modified app could delete bad reviews about
themselves and carry on. With it, the special rights 3 to 6 open only after the profile is gone for good.

Nobody gets the right to read other people's chats. For everyone who is not deleting an account, nothing
changes. The app versions people have today keep working.

---

## 9. Your decisions

| Question | My recommendation | The other way, and what it means |
|---|---|---|
| Who deletes? | **The app, at once** | The app only sends a request, and you delete by hand within 30 days. Fewer new rules, but steady work for you, and mistakes are easy. |
| Chats | **Deleted for both** | The other person keeps the chat. They keep what was agreed, but phones, addresses and the ID of the deleted person stay in the database. |
| Orders | **Anonymous** | Deleted for both. Simpler, but the other person loses the record of service and price. |
| How long the log, the reports and the note stay | **12 months** | Shorter leaves less proof in a dispute. Longer is harder to justify. |
| On the web | **A page with an e-mail address** | A page that deletes by itself after a Google sign-in. No work for you, but more to build and a change in the Firebase console. It can come later. |

---

## 10. Risks and limits

- **It cannot be undone.** That is why there are two confirmations, the tick and the Google window.
- **A dishonest person can delete the account to remove a chat.** The order stays with the other person,
  and a report about a message keeps a copy that the database has compared with the real one.
- **A person can come back without their old bad reviews.** This cannot be prevented without keeping data
  about people who left.
- **With a modified app** somebody could start the deletion, remove the reviews about themselves and leave old
  listings up. Nobody can order from these listings or open a chat about them. The reviews under them cannot be
  removed while they are up, and a moderator can hide them.
- **A person may never finish an interrupted deletion.** The tool shows such accounts and you finish them.
- **Restoring the backup would bring deleted people back.** After a restore, everyone on the deletion list
  has to be deleted again.
- **The shared free quota.** Deleting counts as writing, and all AI Studio databases share 40,000 a day. An
  account with thousands of messages uses a visible part of it.
- **A business stays hidden** after its owner leaves, until a moderator publishes it again. There is no
  moderator yet. At the moment nobody manages a business either.
- **`promo_codes`:** the live database also has this collection. Neither the app nor the rules use it, so no phone can
  read it. It holds one code with its settings (active or not, how many days, how often it may be used and was used)
  and no personal data.

---

## 11. For a lawyer

1. The 12 months in section 4, and what the privacy policy says about them.
2. Deleting chats for both people. Can there be a duty to keep something, for example for traders?
3. Keeping the anonymous order, including the title of the service.
4. The 30 days and the check by e-mail address for requests on the web.

---

## 12. Tests before anything goes live

- **Rules on the emulator:** each new right for the right person; refused for everybody else, without the
  deletion note, while the profile still exists, and for other people's chats, orders and reviews.
- **The whole deletion on the emulator** with invented people: afterwards no document contains the name, ID
  or text of the person, except what section 4 lists. The other people's data is unchanged.
- **Interruption** after every step, then continuing.
- **A second phone** and **other people's phones** that try to bring the data back.
- **Screens** drawn on the computer and looked at.
- **On a phone, before the release:** a real Google confirmation with a test account. It cannot be tested on
  this computer.

---

## 13. The result

It works as described above. These small things came on top. All of them are stricter or clearer:

- **An account that is being deleted can only take down and delete.** It cannot write, order, review, report, block
  or save anything, also not from a second phone, where the old sign-in works for up to an hour. Nobody can order
  from it or send it a notification. This goes further than point 2 of section 8, which names the profile, listings
  and new chats.
- **The reviews under a listing go only after the listing was taken down**, and then it cannot be put up again.
  Point 5 of section 8 did not say so. Without it somebody with a modified app could start a deletion, remove the
  bad reviews and keep the listing.
- The accepted terms can be deleted only together with the account, so nobody can say that they never agreed.
- **Requests by e-mail:** a sender's address can be forged. So the first answer goes to the address of the Google
  account and waits for a confirmation from there. The web page says so.
- The tool also removes an entry as a moderator. The entries of the import in the directory's log name no
  person and stay after 12 months.

**What can stay behind in rare cases:**

- Somebody else may have the person on their blocked list. The technical ID stays there until they remove it. Only
  they can see that list.
- A review that is written in the very second in which its listing is deleted can stay behind. Nobody sees it.
- A moderator stays on the list of moderators until you remove them.
- Google may ask for a second confirmation at the very end. If the person closes the app instead, all data is gone
  and only the sign-in record is left, until they sign in again or you finish it with the tool.

**What was tested, with Google's Firestore emulator on this computer and invented people:**

| Test | Result |
|---|---|
| Security rules: each right for the right person, refused for everybody else | 111 of 111 passed, the older tests included |
| The app's own code deletes an account with 163 documents | Passed, in about half a second. Afterwards only the documents of section 4 are left, and other people's data is unchanged. |
| The deletion is interrupted and continued | Passed, also when it was cut off nine times in a row |
| Somebody else fills the shared orders, chats, messages, notifications and reviews with odd values, 225 documents. The rules before let them in, also 132 with a value of a wrong kind; the new ones refuse those | Passed. The deletion still finishes, and nothing of the person stays. |
| A second phone, and other people's phones that try to bring the data back | Refused |
| Everybody leaves, one after the other | Passed. The shared orders disappear with the last person. |
| Somebody who is not leaving tries to use the special rights | Refused |
| The app versions from before this work, with the new rules | Passed. Everything works as it did with the rules before. |
| The tool for requests by e-mail | 14 of 14 passed. The result is the same as the app's, document by document, also when the tool is stopped after each of its changes. |

**A second look.** Before the files went into the project, a separate review tried to cheat the new parts. It found
gaps in my first version. The worst one: with a modified app somebody could have stopped another person's deletion
for ever. These gaps are repaired, each with a test that fails without the repair. One is accepted: a moderator who
gives up an own business can still decide about it. With a single moderator, a rule against it would lock the business
for good, so the moderators' guide asks them to leave it to somebody else. Two things the review found were older. After
your second yes they were closed too, and since 16 December 2026, 14:49, also in the live rules. Section 14 of
`DIRECTORY_AND_COMPLIANCE.md` explains them.

**Not tested:** Google's own window, the deletion of a real sign-in record, and clearing a real phone. For that the
new app version has to run on a phone with a test account.
