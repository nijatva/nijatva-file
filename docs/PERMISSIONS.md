# Permissions

Nijatva File Manager declares three permissions, all of them storage:

| Permission | Why |
| --- | --- |
| `MANAGE_EXTERNAL_STORAGE` | A file manager cannot browse or write the filesystem through SAF alone. This is the permission Google grants file managers; the user turns it on explicitly from Settings. |
| `READ_EXTERNAL_STORAGE` | Pre-Android 11 devices, where `MANAGE_EXTERNAL_STORAGE` does not exist. |
| `WRITE_EXTERNAL_STORAGE` | Pre-Android 11 devices, same reason. |

No `INTERNET`. No location. No contacts, camera, microphone or SMS. No `QUERY_ALL_PACKAGES`:
package visibility is declared narrowly in `<queries>` (launcher intents and the VIEW/SEND
MIME types the app handles).

## Known policy note

`nijatva-qa` reports one violation for this app: `MANAGE_EXTERNAL_STORAGE` is on its global
banned list, which is right for a calculator and wrong for a file manager. The suite has no
`files` class in `SECURITY-POLICY.md` §2.4 yet. Until it does, this app is the documented
exception, and `njqa.py apk … --class utility` exits 1 on that single line.
