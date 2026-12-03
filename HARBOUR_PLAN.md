# Harbour build plan

Harbour is a redesign of Free My TV. The design and the full spec live in
[wyattmtierney/harbour](https://github.com/wyattmtierney/harbour) (`docs/SPEC.md`; section numbers below point there).
Mockups: the Harbour design canvas (ask Wyatt for the link) and the Figma file `Harbour — Hisense TV launcher`.

This file is the to-do list for building it on the `harbour` branch. **Work one step at a time:** build, install on
the TV (192.168.4.24), tell Wyatt exactly what to look at on the TV, wait for his OK, then commit and push to
`harbour` with the step number in the message. Tick the box here in the same commit.

Follow `CLAUDE.md` throughout: no allocations in `onDraw`, no work on the UI thread, all text through
`Ui.tr`/`Ui.trf`, run `python3 tools/translate.py` after text changes, never commit `config.properties` or keys,
keep *Original* and the watchdog working. Android only for now; `web/` (LG, Samsung) catches up in step 10.

## Decisions already made (don't revisit)

- Recommendations stay on home (Explore, Movies, Shows, nine picks), with Harbour's Tonight card on game days.
- No phone pairing and no Continue watching row. Setups move between TVs by USB.
- Sports data from ESPN's public feeds (plus the CFL's own feed); the README doesn't name the source.
- Every sport and league ESPN offers must be selectable on the TV (step 3), not only in `config.properties`.
- No status chips (audio output, DNS) in the header.
- Dark is the default theme (`Prefs.theme()` now defaults to `"dark"`); Light and Automatic stay in Settings.
- Focus = white pill or white ring (4 px gap, 4 px ring). Selected/on = accent-tinted fill with a ✓ label, never a ring.
- Free My TV's own Home-screen switch (its ADB mode) replaces the spec's Accessibility "Home button override":
  it already makes Home open the launcher, and *Original* undoes it. Don't add the Accessibility override.

## Already done on this branch

- [x] Dark by default; white focus pill on the tabs; white ring on the focused shelf tile.
- [x] Tonight line beside "For You" (`HomeView.refreshTonight`).
- [x] Followed teams from `teams=` in `config.properties` (`Teams.java`), up to four; `tools/espn_teams.py`.

## Steps

### [ ] 0. Build and check what's here
Build and install the branch as it is. On the TV: dark look, white focus ring on the shelf, the theme setting in
Settings still switches Light/Automatic/Dark, the scores drawer shows the four default teams.
Run `python3 tools/espn_teams.py hockey nhl` and `--leagues soccer` once and fix the script if ESPN's answers differ
from what it expects (it was written without network access to ESPN).

### [ ] 1. Tonight card with *Watch live* (SPEC §5.1)
- On a game day (a followed team LIVE, or UP NEXT later today), the Explore tab's wide first card becomes the
  Tonight card: eyebrow `TONIGHT · 7:00 PM · <app>` in the accent colour, `Team vs Opponent` as the title, and two
  buttons, *Watch live* and *Remind me*. Other days, the card is a normal pick. Remove the Tonight text line from the
  title row once the card works.
- The card takes focus like the other cards (`Z_CARDS`); OK on *Watch live* opens the team's app.
- Add an optional 6th field to each `teams=` entry: the package to open (Sportsnet+, TSN+, …). Find the real package
  names on the TV with `adb shell pm list packages -3`. No package: open the shelf's first sports-looking app, or
  show "Set an app for <team> in Settings › Teams".
- *Remind me*: a notification (or a toast on the home screen) 10 minutes before start. Keep it simple; no alarms that
  survive a reboot.
- Check: on a game day the card shows and opens the app; on a non-game day nothing changes.

### [ ] 2. Accent colours and fonts (SPEC §3)
- `Prefs.accent()`: Sea glass `#7FD6C8` (default), Amber `#F2B66D`, Coral `#F08C7A`, Lilac `#B9A6F2`,
  Lime `#B8E07A`, Sky `#7FB8F2`. Use it for eyebrows, ✓ labels, the Tonight eyebrow and toggles. Focus stays white.
- Settings: an *Accent* row next to the theme row.
- Fonts: bundle Inter and Space Grotesk (both SIL OFL; add their licence files under `app/assets/fonts/`) and use
  Space Grotesk Bold for the big titles, Inter for the rest, through `Ui`. Check `Ui.LEGACY` TVs still keep 60 fps.
- Check: changing the accent in Settings recolours home without a restart.

### [ ] 3. Teams on the TV, every ESPN league (SPEC §5.7, §7.2)
- `Prefs.teams()`: the same text format as `teams=`; when set, it wins over `Config.TEAMS`. `Teams.list()` reads it
  (it has `Prefs.context()`), and changing teams clears `SportsScores`' cache and refetches.
- Settings › Teams: three columns, **Sport → League → Teams**, loaded live from ESPN's discovery feeds (what
  `tools/espn_teams.py` uses: `sports.core.api.espn.com/v2/sports`, `…/{sport}/leagues`, and
  `site.api.espn.com/apis/site/v2/sports/{sport}/{league}/teams`). Cache the catalogue for 7 days.
  Ship a small fallback list for first run offline.
- Sports without teams (racing, golf, tennis, MMA): show *Follow <league>* instead of a team grid; following a league
  shows its events on Tonight (`SportsScores` needs a league scoreboard fetch for these:
  `site.api.espn.com/apis/site/v2/sports/{sport}/{league}/scoreboard`).
- Search across teams with the on-screen keyboard or the remote's voice button.
- Up to four followed entries (the drawer's scoreboard fits four rows). Pinning a fifth explains the limit.
- Selected teams: accent-tinted fill with "✓ Following". Focus: the white ring.
- Check: follow a soccer team in another league and see its next game in the drawer.

### [ ] 4. Settings › Personalize (SPEC §5.10)
- Toggles for the home parts Free My TV has: Tonight card, recommendations, the scores card and the weather card in
  the drawer. (Free My TV's layout is fixed, so no reordering; note it in SPEC §11.)
- *Restore the TV's original home* = the existing *Original* mode.
- About: version, MIT licence, `github.com/wyattmtierney/harbour`.

### [ ] 5. First-run setup (SPEC §5.5–5.9)
- `SetupActivity`, opened by `HomeActivity` once (`Prefs.setupDone()` false) and from Settings › *Run setup again*.
  Same look as Settings (big title on the left, list on the right).
- Steps: 1 Welcome (*Set up fresh* · *Load my setup from USB* · *Just visiting*), 2 Apps (pin up to six to the shelf;
  reuse `Prefs.setShelf`), 3 Teams (reuse step 3's picker; *Skip* allowed), 4 Look (accent, theme, clock 12/24 h),
  5 Home and privacy (step 4's toggles, then explain Free My TV's Home-screen switch and offer to open it).
- Progress bar of five, Back on every step, nothing applied until the step's *Continue*.
- Check: open it with `adb shell am start -n io.freemytv/.SetupActivity` (don't `pm clear` the app to get a first
  run: that wipes its ADB key and the TV would ask to allow debugging again).

### [ ] 6. Save and load a setup by USB (SPEC §5.11, §7.1, §7.3)
- Export `harbour-setup.json` (shelf, teams, look, toggles; schema `harbour.setup/1`, see SPEC §7.1) to the USB
  stick's app folder, `<stick>/Android/data/io.freemytv/files/`, from `Context.getExternalFilesDirs(null)` (the
  entries after the first are removable volumes). That folder needs no storage permission on Android 8–14, and
  Harbour on another TV reads the same path. (The spec said the stick's root; this is the permission-free version.)
- Import: list `harbour-setup*.json` on every removable volume, validate, show the summary from SPEC §5.11 (what
  didn't match this TV, e.g. inputs) with *Use as guest* and *Make it this TV's setup*.
- Listen for the stick being plugged in (`Intent.ACTION_MEDIA_MOUNTED`) while the screen is open.
- Never put API keys in the file.
- Check: save on this TV, look at the stick on the Mac, load it back.

### [ ] 7. Guest mode (SPEC §5.12)
- A guest setup lives in its own SharedPreferences file that `Prefs` reads first while guest mode is on; nothing
  from it touches the TV's own setup. Exit (or 4 h without a key press) deletes it.
- Amber banner on home: `Guest mode · <Name>'s setup from USB`, *Keep for tonight* (until 3 AM), *Exit guest mode*
  (undo for 10 s).
- Pinned apps not installed: dimmed, "Not on this TV · Get it" (opens the Play Store listing).
- Check: load the stick's setup as a guest, exit, and confirm the TV's own shelf and teams are back.

### [ ] 8. Empty and error states (SPEC §5.13–5.16)
- No internet (`ConnectivityManager` callback): a banner with *Try again* and *Network settings*; inputs and the
  shelf keep working; picks and Tonight hide.
- Scores failed: the scoreboard card shows the saved results greyed out with `Saved at <time> · may be out of date`
  (`SportsScores.updatedAt`, `failedAt`).
- No apps found (setup step 2): popular apps for the region with *Open the Play Store*, and the HDMI inputs found.
- No teams followed: no Tonight card, and a one-time tip in the drawer: "Follow a team to see its games here".
- Check: unplug the router (or `adb shell svc wifi disable` only if Wyatt OKs it) and see the banner.

### [ ] 9. Translations and checks
- `python3 tools/translate.py`; translate the new strings at least for Portuguese, Spanish, German and Russian (hand
  translations are the reference; the others can use `--fill`).
- `tools/check.sh` passes (note: `translate.py --check` already failed on `main` because of earlier untranslated
  strings; fix those too).

### [ ] 10. LG and Samsung (`web/`)
- Mirror the home-screen changes in `web/home.js` (ES5, no CSS variables): dark default, focus ring, Tonight card,
  accent. Setup/USB/guest can stay Android-only; say so in the README.

### [ ] 11. Docs
- Update `README.md` (what Harbour adds), `CLAUDE.md` (new settings and screens) and the progress table in
  `harbour/docs/SPEC.md` §11.
