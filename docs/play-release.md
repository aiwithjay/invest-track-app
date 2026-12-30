# Preparing an InvestTrack Play release

The Play Store bundle is built by the **Build signed Play Store bundle** workflow.
This project does not include an upload keystore or signing passwords. Never commit
those credentials to this repository.

## Upload-key setup

Create an upload keystore on a trusted computer and keep a secure backup. For example:

```sh
keytool -genkeypair -v -keystore investtrack-upload.jks -keyalg RSA \
  -keysize 2048 -validity 10000 -alias investtrack-upload
```

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret**
and add:

- `ANDROID_KEYSTORE_BASE64`: the keystore file encoded as one base64 string
- `ANDROID_KEYSTORE_PASSWORD`: the keystore password
- `ANDROID_KEY_ALIAS`: the alias (for the example above, `investtrack-upload`)
- `ANDROID_KEY_PASSWORD`: the key password

On a trusted computer, encode the keystore without adding line breaks:

```sh
base64 -w 0 investtrack-upload.jks
```

Do not paste the keystore or passwords into an issue, chat, source file, or workflow log.
Then run **Actions → Build signed Play Store bundle → Run workflow**. Download
`InvestTrack-Play-Store-AAB` and upload its `.aab` file to the Play Console.

## Before publishing

- The app targets Android API 36 to meet current target-API expectations for Play
  submissions. Recheck Play Console's current target API requirement before upload.
- In the repository, open **Settings → Pages**. Under **Build and deployment**, choose
  **Deploy from a branch**, select `main` and `/docs`, then save. Use
  `https://aiwithjay.github.io/invest-track-app/privacy-policy.html` as the privacy
  policy URL after confirming it loads publicly.
- Complete the Play Console Data safety and app-access disclosures accurately.
  Notification content and investment details are sensitive data even though the app
  stores them locally and does not transmit them.
- Request Notification access only after the in-app disclosure. Users can decline and
  still use manual investment tracking.
- Complete Play Console testing, store listing, and review requirements. A successful
  AAB build does not itself publish the app or guarantee Play approval.
