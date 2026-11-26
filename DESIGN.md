# Design direction

Status: chosen by the developer for this take-home test. Nobody supplied a brand guide.

## Idea

A printed cinema programme. The posters and backdrops are the content, so the interface steps back and lets
the studios' artwork carry the colour.

## Decisions and why

| Decision | Reason |
|---|---|
| Dark warm-black ground (`#0E0D0B`), cream text | Poster art reads best on a dark, neutral ground, as in a cinema. The black is warm so it doesn't look like a code-editor default. |
| One accent, tungsten amber (`#E9A23B`) | Used only for ratings, the selected tab and the single primary action on a screen (Try again, Play). Nowhere else. |
| Literata for movie titles and section titles | Google's reading typeface for Play Books, built for Android screens. Its optical-size axis gives large titles a display cut (opsz 60) and small poster captions a sturdier text cut (opsz 16). |
| Plus Jakarta Sans for body, controls and figures | Drawn by Tokotype, an Indonesian foundry, for Jakarta's city identity. That fits an Indonesian retail company's test. Figures use tabular numerals (`tnum`) so years and ratings line up, so the app needs no monospace face. |
| Sentence case everywhere | Material's convention for buttons and labels, and easier to read than letter-spaced capitals. |
| Hairlines, 2 to 3 dp corners, no shadows or glow | Printed-page feel. Depth comes from the artwork, not effects. |
| Posters lead the grid, title and year below | Letterboxd-style poster-first browsing, with text kept because this app has no other way to show the title. |

## Copy rules

- Plain words, no exclamation marks, no em dashes.
- Errors name the cause and the fix in one or two sentences.
- No invented numbers. Every figure on screen comes from TMDB or from the app's own config (for example, the 20 second timeout).

## Accessibility

- Text contrast is at least 4.5:1 on both background tones. The faintest text colour, `#8E8678`, measures 5.0:1.
- Touch targets are at least 48 dp.
- Looping animations (shimmer and loader) stop when the system animation scale is set to 0.

## Layout across widths

- Grid: `GridCells.Adaptive(150.dp)` gives 2 columns on phones, 3 to 4 on small tablets and more on wide screens.
- Detail: the backdrop runs full width, and the text column is capped at 720 dp so lines stay readable on tablets.
