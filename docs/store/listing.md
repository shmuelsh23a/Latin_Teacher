# Play Store listing

Everything the Play Console asks for when the app is created, ready to paste.
The pictures are in [graphics/](graphics/). The steps are in
[release.md](release.md).

## Main store listing

**App name** (30 characters at most; this is 19)

    Cicero: Learn Latin

**Short description** (80 at most; this is 76)

    Learn Latin grammar properly, on real sentences from Roman authors. Offline.

**Full description** (4,000 at most)

    Cicero takes you from your first noun ending to reading Virgil. It works like the language apps you know, with short lessons, points and a daily streak, and it differs from them in two ways.

    IT TEACHES THE GRAMMAR
    Every unit begins with short cards that explain a rule in plain English, with the full table of forms and examples. Then you practise it. When you get something wrong, the app tells you why: which case the word is in, what that case is doing, which rule applies. The explanations follow Allen and Greenough's New Latin Grammar, and each unit names the sections it rests on.

    EVERY SENTENCE IS REAL LATIN
    Nothing is made up for the course. You practise on 3,029 sentences written by Seneca, Cicero, Ovid, Plautus, Virgil, Caesar, Pliny, Horace and others, and from the Latin Bible. Each one is printed as in its edition, with the place it comes from.

    WHAT IS IN IT
    • 53 units in seven stages: the cases and declensions, all six tenses, the passive, participles, the ablative absolute, indirect statement, the subjunctive and its uses, conditions, gerund and gerundive, and Latin verse
    • 254 lessons with ten kinds of exercise: name the form, fill the gap, build the sentence, find the word, say what a case is doing, write your own translation, scan a line of verse
    • 276 grammar cards and 199 tables of forms, all searchable in the Reference tab
    • 32 passages of continuous Latin to read, from the Gospels and Caesar to Cicero and the opening of the Aeneid, which open one by one as you go through the course: tap any word for its meaning and its form, and answer questions on what you read
    • Verse shown scanned, with long and short syllables marked and the feet divided
    • The Latin read aloud: nine texts in ten have a button to hear them, in a man's or a woman's voice as you choose. The voices are a machine's: Italian voices given the sounds of the restored classical pronunciation, which no Latinist has checked
    • A review tab that brings words, forms and constructions back just before you would forget them
    • A dictionary of every word in the course
    • A placement test, so that you can start further on if you already have some Latin

    NO PENALTIES
    There are no hearts or lives. A question you miss comes back later in the lesson until you get it right.

    PRIVATE AND OFFLINE
    The app works without the internet and has no permission to use it. There are no accounts, no advertising and no tracking. Your progress stays on your phone.

    FREE
    The app is free, with nothing to buy. It is built on openly licensed scholarship: the Perseus Digital Library, the Perseus and PROIEL treebanks, the LASLA corpus, Whitaker's Words, Allen and Greenough's grammar and the scansions of hypotactic.com. The voices are those of Kokoro, an openly licensed speech model. All of them are credited in the app, with their licences.

    A NOTE ON HOW IT WAS MADE
    Cicero was conceived and directed by Shmuel Shmuel. The app, the translations and the explanations were written by Claude, an AI model made by Anthropic, and checked against the grammar and the annotated sources; the Bible passages use the Douay-Rheims translation. They have not been reviewed by a teacher of Latin. If you find a mistake, please report it.

**App icon**: `graphics/icon-512.png` (512 × 512): the letters SPQR in a
laurel wreath, gold and cream on the app's red. `tools/make_icon.py` draws
it, and the launcher icon with it, from nothing but its own lines: no font
and no picture is used. The owner chose it on 2026-12-14 from eight
sketches; until then the icon was a dactyl, one long mark and two short.
The listing in the Play Console holds the new picture since
the same day; the old one still lies in the Console's asset library, where
it does no harm.

**Feature graphic**: `graphics/feature-1024x500.png` (1,024 × 500)

**Phone screenshots** (1,080 × 1,920 each; two to eight are allowed)

1. `graphics/phone-1-path.png`: the path of units
2. `graphics/phone-2-card.png`: a grammar card
3. `graphics/phone-3-exercise.png`: an exercise, a sentence to translate, with its button to listen
4. `graphics/phone-4-feedback.png`: an answer explained
5. `graphics/phone-5-reader.png`: a poem with a word looked up, and the choice to listen line by line
6. `graphics/phone-6-scanned.png`: the same poem scanned
7. `graphics/phone-7-tables.png`: the tables of forms
8. `graphics/phone-8-practice.png`: the review tab

**AI declaration.** When the listing is saved, the Console asks whether any
of these pictures was "created or edited using AI"; Google's help page says
a picture declared so is shown with an AI label on the store, and gives no
exceptions. The facts: the icon and the feature graphic were drawn by
Claude, and the screenshots are pictures of the app as a test renders it,
not made by an image generator. The answer is a declaration in your name:
on 2026-12-14 you said to label the icon and the feature graphic, and they
are declared so in the Console; the eight screenshots are not.

## Store settings

| Field | Answer |
|---|---|
| App or game | App |
| Category | Education |
| Tags | Education, Language education (the names the Console offers) |
| Free or paid | Free |
| Contact email | yours: Play shows it publicly. The address you chose was saved in the Console on 2026-12-14; it is not written here |
| Website | https://github.com/shmuelsh23a/latin_teacher (optional) |
| Privacy policy | https://github.com/shmuelsh23a/latin_teacher/blob/main/docs/privacy.md |

The privacy policy address only works for visitors if the repository is
public. It is: GitHub said so on 2026-12-13. Should it be made private, publish `docs/privacy.md` somewhere public (GitHub
Pages will do) and give that address instead. The policy's contact section
points at the repository's issues, which a visitor cannot open either while
a repository is private: the contact email on the store page then has to
serve, and the policy says so.

## App content declarations

| Declaration | Answer |
|---|---|
| Ads | No, the app contains no ads |
| App access | All functionality is available without special access (no login) |
| Target audience | 13 and over. Choosing an age group under 13 brings in Google's Families policy, which this listing has not been prepared for |
| News app | No |
| Health, financial, government features | None |
| Advertising ID: does the app use one? | No. The release manifest has no advertising permission and no Google Play services |
| Data safety: does the app collect or share user data? | No |
| Data safety: is data encrypted in transit? | Not applicable: nothing is sent |
| Data safety: can users ask for data to be deleted? | Not applicable: nothing is collected. Progress, and a lesson half done, are kept on the device only (Android's own backup of the phone, if the user has switched it on, may include the progress record: see the privacy policy) |

**Content rating questionnaire** (category: All Other App Types; the
Console offers only that, "Game" and "Social or Communication"). It was
filled in and saved on 2026-12-14, with the contact address you named and
your agreement to the terms of use of the International Age Rating
Coalition. These are the questions the Console asked and the answers given:

| Question | Answer |
|---|---|
| Does the app contain any ratings-relevant content (sex, violence, language) in its package? | No. The texts mention war and death, as Roman literature does, with no graphic description and no pictures; obscene passages were left out when the sentences were chosen |
| Can users interact or exchange content with other users? | No |
| Does the app feature or promote content that is not part of the download but can be reached from it? | No. The app has no connection of its own; the addresses of the sources on its Sources screen are credits, and open the phone's browser |
| Does it promote or sell age-restricted products or activities? | No |
| Does it share the user's precise location with other users? | No |
| Can users buy digital goods? | No |
| Cash rewards, gift cards, play-to-earn, cryptocurrency? | No |
| Is it a web browser or search engine? | No |
| Is it primarily a news or educational product? | Yes |

The ratings given are the lowest: Everyone (ESRB), PEGI 3, USK 0, L in
Brazil, 3+ from IARC and from Google Play. The first and the third answer
are a reading of the question; if you read either otherwise, "Start new
questionnaire" on the Content ratings page takes new answers.

## What the pictures show, for the record

The screenshots are produced by the test `theMainScreensAtStoreSize`, which
runs the real app at 1,080 × 1,920 pixels without a device. They were not
taken on a phone.

They were made again on 2026-12-13, from version 1.0-rc19, at the owner's
word that the listing show the reading aloud (decision 24 of the plan).
The test now runs with the sound of the course on the phone, as every
build with the reading aloud carries it (decision 23), and writes its
pictures to `app/build/outputs/screens/store-*.png`; the eight here are
copies, all from one run of the test, of
`store-path`, `store-card`, `store-exercise-TilesExercise`,
`store-feedback-wrong`, `store-reader-word`, `store-reader-scanned`,
`store-tables` and `store-practice`. (A later run draws another lesson
by chance, so its third and fourth pictures differ from these.) The
third picture used to be a question about a word's form, which has no
button to listen until it is answered; it is now a sentence to
translate, which has one from the start. Three of the eight show the
reading aloud: the third, and the fifth and sixth with "Listen line by
line". In the fifth that row pushes the poem down, so its second line is
half hidden by the word's panel: the real app, and a matter of taste. The description was brought up to
date the same day: the reading aloud and the voices' source were added,
and the counts of cards, tables and passages corrected (276, 199, 32).
The feature graphic and the icon are as they were.

The same evening the fourth picture showed a fault of the course: the
explanation under the answer quoted its Latin in upright letters ("The
ending -o (or -m in sum)"). Version 1.0-rc20 marks the Latin in the
explanations, and the pictures were made once more, again all eight
from one run of the test. The fourth changed for that reason; the third
changed only because the run drew another lesson; the other six came
out as the same files as before.
