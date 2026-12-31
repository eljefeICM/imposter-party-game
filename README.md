# Imposter

A pass-the-phone party game for Android. Everyone gets the same secret word, except the imposters, who only get a hint. Say related words, work out who is bluffing, then vote.

**[Download the APK](https://github.com/eljefeICM/imposter-party-game/releases/latest/download/Imposter.apk)** (Android 8.0 or newer)

![Setting up players, seeing a card, taking turns to talk, and the result](docs/screenshots.png)

## How to play

1. **Set up.** Name 3 to 20 players and drag them into the order the phone will be passed. Choose how many imposters there are, up to half the group.
2. **See your card.** Each player holds the button to see their word, or their hint if they're an imposter. Letting go hides it. Then tap for the next player and pass the phone on.
3. **Talk.** The game picks a random player to start. Go round the group twice, so everyone says two words related to the secret word.
4. **Vote.** Pass the phone round again. Everyone secretly picks as many suspects as there are imposters.
5. **Result.** The group wins if every imposter is voted out. If a tie decides the last place, nobody in that tie is voted out.

The game works offline, needs no permissions, and has over 250 words. Words don't repeat until all of them have been used.

## Installing

Open the downloaded APK on your phone. Android will ask you to allow installs from your browser or file manager the first time.

## Building

Needs JDK 17 or newer and the Android SDK.

```
./gradlew testDebugUnitTest assembleDebug
```

Release builds are signed only if a `keystore.properties` file with `storeFile`, `storePassword`, `keyAlias` and `keyPassword` is present. It is not included here.
