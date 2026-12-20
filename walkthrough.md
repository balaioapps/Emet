# Security Summary

**Reviewed Files**: 77
**Issues Resolved**: 5

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Dynamic SQL Identifiers | `app/src/main/java/com/example/domain/OfflineDbImporter.kt` | 52, 471, 538, 605, 669, 1455 | Table and column names read from user-selected `.sqlite`/`.db` files were interpolated directly into raw SQLite `SELECT` and `PRAGMA` queries without identifier quoting. | High | Fixed | Added `quoteSqlIdentifier()` rejecting empty/NUL strings and wrapping identifiers in double quotes with `""` escaping on every dynamic query. |
| Unbounded Archive Extraction & Filename Sanitization | `app/src/main/java/com/example/domain/OfflineDbImporter.kt` | 59, 67, 214, 347, 1471 | GZIP/ZIP Bible imports and temporary cache writes copied unbounded streams and did not strip path-traversal or dotfile patterns from entry names. | High | Fixed | Added `copyBounded()` (250 MB per-file, 500 MB total ZIP, 64 ZIP entries max) and `sanitizeTempFilename()` stripping slashes, `..`, and leading/trailing dots. |
| Unvalidated HTTP Redirects & Unbounded Downloads | `app/src/main/java/com/example/domain/VoiceModelManager.kt`, `app/src/main/java/com/example/domain/GitHubLibraryDownloader.kt`, `app/src/main/java/com/example/domain/NetworkSecurityValidator.kt` | 22, 300, 1328 | Remote voice model and GitHub library downloaders followed HTTP redirects without checking for HTTPS downgrade or private/loopback IPs, and fell back to unbounded platform redirect following after 5 hops. | High | Fixed | Added `NetworkSecurityValidator` enforcing HTTPS-only targets, rejecting credentials in URLs and private/loopback/link-local IPs before connecting and on every redirect, capped redirects strictly, and bounded download sizes. |
| Notification Permission Guard & Lint Compliance | `app/src/main/java/com/example/domain/DailyReadingReminderScheduler.kt` | 230, 282 | `NotificationManagerCompat.notify()` relied on an indirect helper check without an inline `checkSelfPermission` check or `SecurityException` handler. | Medium | Fixed | Added explicit inline `POST_NOTIFICATIONS` permission checks (`SDK >= 33`) and `SecurityException` handling directly around both notification calls. |
| Unconditional Screen Wake Lock & Stale Unit Test | `app/src/main/java/com/example/MainActivity.kt`, `app/src/test/java/com/example/ExampleRobolectricTest.kt` | 27, 19 | `MainActivity` unconditionally forced `FLAG_KEEP_SCREEN_ON` across all tabs regardless of user reading settings, and `ExampleRobolectricTest` asserted the old placeholder app name `"My Application"`. | Low | Fixed | Removed global `FLAG_KEEP_SCREEN_ON` from `MainActivity` (managed per-screen in `BibleReaderScreen` and `PulpitModeScreen`), updated `ExampleRobolectricTest` to assert `"Emet"`, and added `AuditSecurityUnitTest`. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Permissions & Storage Access | `app/src/main/AndroidManifest.xml` | Declares only `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, and `RECEIVE_BOOT_COMPLETED`. Uses Android Storage Access Framework (`OpenMultipleDocuments`, `CreateDocument`) with zero broad media/storage permissions. |
| Exported Components & PendingIntents | `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/domain/DailyReadingReminderScheduler.kt` | `DailyReadingReminderReceiver` and `FileProvider` are `exported="false"`. All notification and alarm `PendingIntent` instances use `FLAG_IMMUTABLE`. |
| FileProvider Path Scope | `app/src/main/res/xml/file_paths.xml` | Exposes only `<cache-path name="exported_pdfs" path="exports/" />`, preventing shared URI access to internal app databases or private files. |
| Incoming Study PDF/JSON Imports | `app/src/main/java/com/example/domain/CollaborativeStudyCodec.kt` | Enforces `MAX_STUDY_FILE_BYTES` (16 MB) in `readBoundedBytes()` before parsing shared `.pdf` or `.json` files from `ACTION_VIEW` / `ACTION_SEND`. |
| Voice Archive Extraction | `app/src/main/java/com/example/domain/VoiceModelManager.kt` | Validates canonical destination paths against `profileDir.canonicalPath` and `espeakRoot.canonicalPath`, skips `..` segments, and restricts extraction to `.onnx`, `tokens.txt`, `.onnx.json`, and `espeak-ng-data` files. |
| Dynamic Code Loading & WebViews | Application codebase | Zero `WebView`, zero `DexClassLoader`, zero runtime executable downloads (`.dex`/`.jar`/`.so`), and zero hardcoded API keys or cleartext `http://` URLs. |

## PoC Verification

### Unquoted Dynamic SQLite Identifiers in Local Importer

#### Summary
| Field | Value |
|---|---|
| Issue Type | Dynamic SQL Identifier Injection in Local SQLite Importer |
| Impact | High |
| Affected File | `app/src/main/java/com/example/domain/OfflineDbImporter.kt:52` |
| Test Scenario | Imported `.sqlite` containing a verse table named `my"verses; DROP TABLE x--` or a column name containing embedded quotes or NUL bytes. |

#### How It Was Fixed
Added `OfflineDbImporter.quoteSqlIdentifier()` and applied it to every table and column name passed into `PRAGMA table_info(...)` and `SELECT ... FROM ...` in `importSqliteFile()`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Malicious `.sqlite` table name enters `importSqliteFile()` via `sqlite_master` at `OfflineDbImporter.kt:445` | Identifier enters table/column resolution |
| 2 | `getColumnNames()` (`OfflineDbImporter.kt:1455`) and `importSqliteFile()` (`OfflineDbImporter.kt:471-677`) pass all identifiers through `quoteSqlIdentifier()` | Embedded `"` doubled to `""`, whole name wrapped in `"..."`, empty/NUL strings rejected |
| 3 | Unit test `AuditSecurityUnitTest.quoteSqlIdentifier_escapesDoubleQuotesAndRejectsInvalidNames` executes | **Handled Safely** |

#### Conclusion
**Fix Verified** - Dynamic SQLite table and column names from untrusted local databases are strictly quoted and cannot alter query syntax.

---

### Unbounded Archive Extraction & Cache Filename Traversal

#### Summary
| Field | Value |
|---|---|
| Issue Type | Unbounded Decompression (Zip/Gzip Bomb) & Unsafe Cache Naming |
| Impact | High |
| Affected File | `app/src/main/java/com/example/domain/OfflineDbImporter.kt:59` |
| Test Scenario | Compressed `.gz`/`.zip` containing an entry named `../../etc/passwd`, `///...`, or expanding beyond allowed disk bounds. |

#### How It Was Fixed
Added `sanitizeTempFilename()` (stripping directory separators, `..`, unsafe characters, and leading/trailing dots) and `copyBounded()` enforcing 250 MB per extracted file, 500 MB per ZIP archive, and 64 ZIP entries maximum.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Entry metadata arrives in `importZipFromFile()` (`OfflineDbImporter.kt:330`) or GZIP handler (`OfflineDbImporter.kt:214`) | Entry name and stream enter extractor |
| 2 | Entry name passes through `sanitizeTempFilename()` (`OfflineDbImporter.kt:59`) and stream copies through `copyBounded()` (`OfflineDbImporter.kt:67`) | Traversal/dot entries normalize safely; oversized streams abort immediately |
| 3 | Unit tests `sanitizeTempFilename_removesTraversalAndSpecialChars` and `copyBounded_enforcesMaximumByteLimit` pass | **Handled Safely** |

#### Conclusion
**Fix Verified** - Oversized compressed files and crafted archive filenames cannot exhaust internal cache storage or write outside `cacheDir`.

---

### Unvalidated HTTP Redirects & Private Network Access

#### Summary
| Field | Value |
|---|---|
| Issue Type | Unsafe Redirect Resolution & Private/Loopback Network Access |
| Impact | High |
| Affected File | `app/src/main/java/com/example/domain/NetworkSecurityValidator.kt:22` |
| Test Scenario | Redirect `Location` pointing to `http://objects.githubusercontent.com/...` (HTTPS downgrade) or `https://169.254.169.254/latest/meta-data/` (link-local metadata). |

#### How It Was Fixed
Added `NetworkSecurityValidator.validateHttpsUrl()` and `resolveSafeRedirectUrl()`, wired into `VoiceModelManager.downloadToFile()` and `GitHubLibraryDownloader.openFollowingRedirects()`, removing the unbounded `instanceFollowRedirects = true` fallback and bounding downloaded bytes.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Initial URL or HTTP `3xx` `Location` header is received in `VoiceModelManager.kt:319` or `GitHubLibraryDownloader.kt:1344` | Target enters `resolveSafeRedirectUrl()` |
| 2 | `NetworkSecurityValidator.validateHttpsUrl()` checks HTTPS scheme, empty userInfo, host blocklist, and `isPublicRoutableAddress()` | Non-HTTPS, credentialed, loopback, private, and link-local hosts throw `IllegalArgumentException` before socket open |
| 3 | Unit tests `networkValidator_acceptsHttpsAndBlocksHttpAndLocalTargets`, `networkValidator_blocksDowngradeAndPrivateRedirects`, and `networkValidator_ipClassificationBlocksPrivateAndAllowsPublic` pass | **Handled Safely** |

#### Conclusion
**Fix Verified** - Remote catalog and voice downloads only connect over HTTPS to public routable hosts within strict redirect and size limits.

---

### Notification Permission & Global Wake Lock Safeguards

#### Summary
| Field | Value |
|---|---|
| Issue Type | Missing Inline Permission Check Before Notification & Unconditional Keep-Screen-On |
| Impact | Medium |
| Affected File | `app/src/main/java/com/example/domain/DailyReadingReminderScheduler.kt:230`, `app/src/main/java/com/example/MainActivity.kt:27` |
| Test Scenario | Scheduled reminder firing on Android 13+ after permission revocation, or user keeping `keepReaderScreenOn = false` while using non-reading tabs. |

#### How It Was Fixed
Added inline `ContextCompat.checkSelfPermission(POST_NOTIFICATIONS)` and `SecurityException` guards right around both `NotificationManagerCompat.notify()` calls, and removed global `FLAG_KEEP_SCREEN_ON` from `MainActivity`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Reminder broadcast enters `DailyReadingReminderReceiver.onReceive()` or app launches `MainActivity.onCreate()` | Pre-notification check and window setup run |
| 2 | Inline permission check + `try/catch (SecurityException)` wraps `.notify()` at lines 230 & 282; `MainActivity` delegates wake-lock control to `BibleReaderScreen` and `PulpitModeScreen` | Revoked permission fails safely without crash; battery is preserved outside reading/pulpit modes |
| 3 | Full Gradle build compiles cleanly via `compile_applet` | **Handled Safely** |

#### Conclusion
**Fix Verified** - Notifications respect runtime permissions without crash risk, and screen wake-lock behavior honors user preferences.
