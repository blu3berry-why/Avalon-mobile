# Google Play store listing (board #71)

Default language: **Hungarian (hu-HU)**, with **English (en-US)** as a translation. Limits: name 30, short description 80, full description 4000 characters. The counts below were checked with `len()`.

## Hungarian (hu-HU)

**App name** (6): `Avalon`

**Short description** (69):
> Titkos szerepek, küldetések, árulók – Avalon az asztalnál, telefonon.

**Full description:**
> Az Avalon segéd a népszerű szerepjátékot viszi az asztalhoz: mindenki a saját telefonján kapja meg a titkos szerepét, és ott is szavaz – kártyák és papír nélkül.
>
> **Így működik**
> • Egy játékos lobbit nyit, a többiek a kóddal csatlakoznak (5–10 fő).
> • Mindenki titokban megnézi a szerepét: Merlin, Percival, Arthur hű szolgája – vagy Mordred egyik csatlósa.
> • A király csapatot jelöl a küldetésre, az asztal megszavazza.
> • A küldetésen titkos kártyával döntesz: siker vagy kudarc.
> • Ha a jó oldal teljesít három küldetést, a bérgyilkos még megnevezheti Merlint.
>
> **Amiért jó**
> • A szerepet csak te látod, és egy koppintással el is rejted.
> • A küldetéssáv mindig mutatja az állást és az elutasított csapatokat.
> • Opcionális szerepek: Bérgyilkos, Mordred, Morgana, Oberon, Percival, Arnold.
> • Vendégként is beléphetsz, regisztráció nélkül.
> • Világos és sötét téma.
>
> Az alkalmazás nem helyettesíti a beszélgetést – a gyanúsítgatás az asztalnál marad. Reklám nincs.

## English (en-US)

**App name** (6): `Avalon`

**Short description** (67):
> Secret roles, quests and traitors: Avalon at your table, on phones.

**Full description:**
> The Avalon companion brings the social deduction game to your table: everyone gets their secret role on their own phone and votes there too – no cards, no paper.
>
> **How it works**
> • One player opens a lobby; the others join with the code (5–10 players).
> • Everyone checks their role in secret: Merlin, Percival, a loyal servant of Arthur – or one of Mordred's minions.
> • The king proposes a team for the quest, and the table votes on it.
> • On the quest you play a secret card: success or fail.
> • If good completes three quests, the assassin still gets one guess at Merlin.
>
> **Why it's nice**
> • Only you see your role, and one tap hides it again.
> • The quest track always shows the score and the rejected teams.
> • Optional roles: Assassin, Mordred, Morgana, Oberon, Percival, Arnold.
> • Play as a guest, no sign-up needed.
> • Light and dark theme.
>
> The app doesn't replace the table talk – the accusations stay with you. No ads.

## Graphics

| Asset | Status |
|---|---|
| App icon 512 × 512 | Export from the launcher icon (#55). **Owner** |
| Feature graphic 1024 × 500 | **Missing.** Required. Board item for the visual identity (#82), or a plain one with the title |
| Phone screenshots (2–8) | `screenshots/1-lobby.png` … `7-game-over.png`, 1080 × 2160 (2:1, dark theme). Rendered by `StoreScreenshotTest`; re-run `./gradlew :composeApp:desktopTest --tests "*StoreScreenshotTest"` after UI changes and copy them from `composeApp/build/store/` |

## Other fields

| Field | Value |
|---|---|
| Category | Games → Board |
| Tags | Board, Party, Social deduction |
| Contact email | **Owner** (shown publicly; the privacy policy points to it) |
| Privacy policy | `https://avalon.blu3berry.com/privacy` (backend PR, board #69) |

"Avalon" is the name of a published board game (The Resistance: Avalon). Before production, check that the app name and description don't suggest an official app. A title like "Avalon társasjáték-segéd" may be safer. **Owner decision.**
