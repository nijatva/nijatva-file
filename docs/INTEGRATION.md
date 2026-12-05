# Suite integration

Which Nijatva repositories this app uses today, and which it does not yet.

| Repository | Used? | How |
| --- | --- | --- |
| **nijatva-core** | yes | `:signature` is vendored under `app/src/main/java/com/nijatva/signature/` — the Appearance and Developer screens every app carries. The `in.nijatva.action.*` contract from `INTEROP.md` is honoured: `ACTION_VIEW` is declared for image, video, audio, text, PDF and folders. |
| **nijatva-design** | yes | `icons/files/res/` is copied into `app/src/main/res/` — adaptive icon (foreground, background, monochrome) plus the `mipmap-anydpi-v26` wiring, so the launcher icon and the Android 13 themed icon come from the suite. |
| **nijatva-suite** | yes | Registered in `nijatva-core/tools/apps.json` as `Fi · Files · nijatva-file · com.nijatva.file`, which is what the suite index reads. |
| **nijatva-qa** | now yes | `.github/workflows/qa.yml` builds the APK and runs `njqa.py apk … --class utility`. Run locally: `python3 .qa/njqa.py apk app-release.apk --class utility`. Current result: **1 violation**, the documented `MANAGE_EXTERNAL_STORAGE` exception (see `docs/PERMISSIONS.md`). |
| **nijatva-interop-tests** | yes (contract) | The only requirement for this app is `ACTION_VIEW`, served by "any (gallery, file, photo-editor)". Declared in the manifest since v33. |
| **nijatva-templates** | partly | The `CHANGELOG.md` and the `qa` workflow follow the generated layout. The rest of the template (Copier, design-sync and permission-gate scripts) is not applied, because this app predates the generator. |

## Removed from the suite

`nijatva-guard` and `no-gms-check` were deleted from the organisation. Nothing here depended on
them: the plugin was never applied (it was never published to the Gradle Plugin Portal), so this
repository and its CI are unaffected. The intent they carried — no Google Play Services, no
Firebase — still holds and is checked on every build by `njqa.py`, which reports
`banned SDKs: none` for this APK.

## What changed to satisfy the policy

`njqa.py` flagged five permissions. Four were removed:

- `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` — redundant: `MANAGE_EXTERNAL_STORAGE` already grants read access to every file, and `Fm.hasStorageAccess()` now short-circuits on all-files access.
- `QUERY_ALL_PACKAGES` — replaced with narrow `<queries>` entries: launcher intents (for the App Manager, which now uses `queryIntentActivities(ACTION_MAIN/CATEGORY_LAUNCHER)`) and the VIEW/SEND MIME types the app actually handles.
