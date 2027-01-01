# Privacy Policy — MifosXDroid

**Effective date:** December 8, 2026

This policy explains what the **MifosXDroid** app (`com.mifos.mifosxdroid`) does with information, on
Android, iOS, macOS, desktop and the web. It is published by Mifos Initiative ("we", "us").

## 1. The short version

- You do not need an account. There is no sign-in.
- These stay **on your device** and we never receive them: settings and preferences; downloaded public data.
- **Usage analytics** are off until you switch them on in **Settings → Privacy**, and you can change that at any time.
- **Crash reports** are off until you switch them on in **Settings → Privacy**, and you can change that at any time.
- To show public data, the app requests it from the services in section 5. Those requests do not contain your entries.
- We do not sell your information, share it for advertising or track you across other apps and websites.

## 2. Who is responsible

Mifos Initiative decides how information in the app is handled (the "controller" under the GDPR and UK GDPR,
the "Data Fiduciary" under India's Digital Personal Data Protection Act 2023).

- Contact: **team@mifos.org**
- Grievance officer (India) and privacy contact: Privacy team, Mifos Initiative — **team@mifos.org**

## 3. Information that stays on your device

| Information | Examples | Why | Where | Kept |
|---|---|---|---|---|
| Settings and preferences | theme, language, app-lock setting, privacy choices | To remember your settings | The app's on-device settings storage | Until you clear the app's data or uninstall the app |
| Downloaded public data | exchange rates, interest-rate series, country indicators | So screens work offline | The app's on-device cache | Replaced as it is refreshed; removed when you clear the app's data or uninstall the app |

We cannot see this information and it is not sent to us. Removing the app, or clearing its data,
deletes it.

## 4. Information sent from your device

| Information | What is sent | Why | Received by | Your choice |
|---|---|---|---|---|
| Usage analytics | which screens and features are used, app version, device model, operating system, an app-instance identifier, and the approximate country or region derived from the request | To understand which features are used and improve the app | Google Firebase | Off by default — Settings → Privacy → Share usage analytics |
| Crash reports | stack trace, app version, device model, operating system and a crash-reporting installation identifier | To find and fix crashes | Google Firebase | Off by default — Settings → Privacy → Send crash reports |

Usage analytics are never used for advertising, advertising identifiers or tracking you across other apps and websites.
When you switch crash reports off, reports that have not been sent yet are deleted.

## 5. Services the app connects to

Like any internet request, each request reveals your device's IP address and basic technical details
(such as the app version) to the service that receives it. Please also read each service's own policy.

| Service | Used for | What it receives | Privacy policy |
|---|---|---|---|
| Supabase | Reading the app's public server configuration | No personal data; the service sees your IP address | https://supabase.com/privacy |
| Google Firebase | Usage analytics and crash reports, only if you switch them on | See the usage analytics and crash reports rows above | https://policies.google.com/privacy |
| Cloudflare (web version only) | Hosting the web version and relaying its public-data requests (see below) | Your IP address and the request; Cloudflare does not receive your entries | https://www.cloudflare.com/privacypolicy/ |

**Web version:** Some services do not accept requests from a web browser, so the web version sends those public-data requests through the website's own relay, run by Cloudflare on the same site. No other company sees them. The Android, iOS, macOS and desktop apps call the services directly.

## 6. Permissions

The app asks only for the permissions below. Where your device lets you, you can refuse or withdraw a
permission in its settings; only the feature that needs it stops working.

| Platform | Permission | Why |
|---|---|---|
| Android | `android.permission.INTERNET` | To download public data |
| Android | `android.permission.POST_NOTIFICATIONS` | To show the bill reminders you set; asked for on Android 13 and later, and you can refuse |
| iOS / macOS | `NSPhotoLibraryAddUsageDescription` | To save an image to your photo library when you choose to; the app never reads your library |
| iOS / macOS | `NSBluetoothAlwaysUsageDescription` | Declared because a bundled library can request it; the app does not use Bluetooth |
| iOS / macOS | `NSContactsUsageDescription` | Declared because a bundled library can request it; the app does not access your contacts |
| iOS / macOS | `NSLocationWhenInUseUsageDescription` | Declared because a bundled library can request it; the app does not access your location |

## 7. Why we process information (legal bases)

| Information | Legal basis |
|---|---|
| Settings and preferences | None needed — it stays on your device and we never receive it |
| Downloaded public data | None needed — it stays on your device and we never receive it |
| Usage analytics | Your consent (GDPR / UK GDPR Art. 6(1)(a); DPDP Act s.6). You can withdraw it at any time, as easily as you gave it. |
| Crash reports | Your consent (GDPR / UK GDPR Art. 6(1)(a); DPDP Act s.6). You can withdraw it at any time, as easily as you gave it. |

We do not make decisions about you by automated means that have legal or similarly significant effects.

## 8. How long information is kept

- **Settings and preferences:** Until you clear the app's data or uninstall the app.
- **Downloaded public data:** Replaced as it is refreshed; removed when you clear the app's data or uninstall the app.
- **Usage analytics:** Kept by Google for up to 2 months (the Google Analytics data-retention setting).
- **Crash reports:** Kept by Google for 90 days.

## 9. How information is protected

- All connections use HTTPS.
- Release builds do not log network request or response contents, and credentials and keys are masked in any logs.
- Your app-lock passcode is never stored. Only a salted one-way hash of it (PBKDF2-HMAC-SHA256) is kept, so it cannot be read back from the device.
- On Android and iOS, your passcode hash and sign-in state are kept in the platform's protected storage (a key held by Android Keystore, the Apple Keychain), never in plain settings.
- When the app erases your data, it deletes the encryption key, the protected settings and the database files, and does not report success if any of them could not be deleted.
- Analytics and crash reporting start switched off, and nothing is sent before your choice is read.

No method of storage or transmission is completely secure. If you lose your device, your device's own
screen lock and encryption protect the information stored on it.

## 10. International transfers

Some services in section 5 process information outside your country:

- **Google Firebase** (United States and other countries where Google operates) — protected by Google's Standard Contractual Clauses and its certification under the EU-U.S. Data Privacy Framework (and its UK and Swiss extensions).
- **Cloudflare (web version only)** (Global network) — protected by Cloudflare's Standard Contractual Clauses and its certification under the EU-U.S. Data Privacy Framework.

## 11. Your rights

**Everyone.** You can ask us what information we hold about you, and ask us to correct or delete it.
You can withdraw consent at any time in the app, without affecting what was done before. We answer
within 30 days and will not treat you differently for using your rights. Because
most information never leaves your device, we usually hold nothing that identifies you; where a
service in section 5 holds information on our behalf (for example Google, for analytics), we will
pass your request on.

**European Economic Area and United Kingdom (GDPR, UK GDPR).** You also have the right to access,
rectify, erase, restrict and port your data, and to object to processing based on legitimate
interests. You can complain to your local data-protection authority — in the UK, the Information
Commissioner's Office (ico.org.uk).

**California and other US states (CCPA/CPRA and similar laws).**
The categories of personal information that may be collected are those in section 4 (such as
identifiers, internet or other electronic network activity, and diagnostic information), for the
purposes listed there, and only if you opt in.
We do not sell personal information and do not share it for
cross-context behavioural advertising. You have the right to know, delete and correct, and to use an
authorised agent. We do not use or disclose sensitive personal information.

**India (DPDP Act 2023).** You have the right to information about your data and its processing, to
correction, completion, updating and erasure, to grievance redressal, and to nominate someone to
exercise your rights if you die or become incapable. Contact the grievance officer in section 2
first; if you are not satisfied, you can complain to the Data Protection Board of India.

**Elsewhere** (for example Brazil's LGPD, Canada's PIPEDA, Australia's Privacy Act). You have the
rights your local law gives you; contact us and we will honour them.

To make a request, email **team@mifos.org**. We may ask for information to confirm the request
is yours.

## 12. Children

MifosXDroid is intended for people aged 18 and over. It is not directed at children,
and we do not knowingly collect information from anyone under 18. If you believe a
child has sent us information, contact us and we will delete it.

## 13. Security incidents

If an incident affects information we are responsible for, we will notify the relevant authority and
affected people as the law requires — under the GDPR and UK GDPR within 72 hours of becoming aware
where required, and under India's DPDP Act to the Data Protection Board and each affected person.

## 14. Changes to this policy

We will update the effective date above when this policy changes. If a change materially affects how
your information is used, we will tell you in the app or in the release notes before it takes effect,
and ask for your consent again where the law requires it.

## 15. Contact

**Mifos Initiative**
Email: team@mifos.org
Website: https://mifos.org
Support: https://github.com/openMF/mifos-x-field-officer-app

Governing law: United States. This does not limit any rights the law of your country gives
you.
