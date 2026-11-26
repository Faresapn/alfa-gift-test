# Programme: a TMDB movie browser

A native Android app (Kotlin, Jetpack Compose) that lists movies from [TMDB](https://www.themoviedb.org/documentation/api),
designed like a printed cinema programme. Design decisions and their reasons are in [DESIGN.md](DESIGN.md).

## Setup

1. Add your TMDB v3 API key to `local.properties` (git-ignored):
   ```properties
   TMDB_API_KEY=your_key_here
   ```
   A `TMDB_API_KEY` environment variable also works (handy for CI).
2. Open in Android Studio and run the `app` configuration (minSdk 29).

## User stories and where they live

| # | Story | Where |
|---|-------|-------|
| 1 | Poster grid on the main screen | `ui/home/HomeScreen.kt`: tabs for Popular, Now playing, Top rated, Upcoming, swipeable |
| 2 | Movie info screen | `ui/detail/DetailScreen.kt`: backdrop, poster (shared-element transition), meta, score ledger, genres, tagline, synopsis |
| 3 | User reviews | Reviews section: first page arrives with the detail call, "More reviews" pages on demand, long reviews expand |
| 4 | YouTube trailer | `ui/detail/TrailerCard.kt`: thumbnail first, embedded player on tap, "Watch on YouTube" fallback |
| 5 | Endless scrolling | Paging 3 + `MovieRemoteMediator` (network to Room to UI) |
| 6 | Positive / negative cases | See below |

## Architecture

MVVM with a repository, Hilt for DI, coroutines/Flow throughout.

```
ui/ (Compose screens + ViewModels, StateFlow UI state)
 └─ data/repository/MovieRepository   ← single source of truth
     ├─ data/remote  (Retrofit + kotlinx.serialization, API key via interceptor)
     ├─ data/local   (Room: movies per category, paging keys, detail JSON cache)
     └─ data/paging  (RemoteMediator)
core/ (AppError mapping, DataResult, NetworkMonitor)
```

- **Detail in one request**: `append_to_response=videos,reviews`.
- **Errors never leak as exceptions**: `Throwable.toAppError()` turns them into `NoConnection`, `Timeout`,
  `Unauthorized`, `NotFound`, `Server(code)` or `Unknown`, and each has its own copy on screen.

## Online / offline

- The grid only reads from Room. The mediator tops it up, so whatever was browsed stays available offline.
  The cache is considered fresh for 1 hour. After that the app refreshes on launch.
- Movie details are cached as JSON. The cached copy shows instantly, then the network result replaces it.
  If the refresh fails, the cached copy stays, with a notice strip.
- Posters use a 250 MB Coil disk cache.
- A `NetworkMonitor` (a ConnectivityManager callback exposed as a Flow) drives the offline line under the title.
  Failed loads retry by themselves when the connection returns.

### Cases covered
Loading skeletons • append loader • pull-to-refresh • no connection with nothing cached (full error + retry) •
stale data shown when refresh fails • append failure (inline retry) • end of list • empty list •
timeout • 401 bad key • 404 • 5xx • malformed JSON • missing poster/backdrop/trailer/reviews/synopsis •
duplicate movies across TMDB pages (de-duplicated by Room key) • TMDB's 500-page cap.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

All tests run on the JVM; Robolectric is used for Room and Compose.

- `AppErrorTest`, `MappersTest`, `FormattersTest`: pure unit tests.
- `TmdbApiTest`: Retrofit + serialization + interceptor against MockWebServer.
- `MovieRemoteMediatorTest`, `DefaultMovieRepositoryTest`: integration tests against an in-memory Room database
  (offline-first detail flow, paging, de-duplication).
- `DetailViewModelTest`: state transitions, auto-retry on reconnect, review pagination.
- `ScreensUiTest`: Compose UI tests for the grid, error, offline, skeleton and detail states.

## Notes

- The API key is injected through `BuildConfig`, so it still ships inside the APK. For production it should go
  through a backend proxy.

## Fonts

Literata and Plus Jakarta Sans are bundled under the SIL Open Font License 1.1. See `licenses/`.
