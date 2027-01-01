# OkHttp platform used only on JVM and when Conscrypt and other security providers are available.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Everything else is library-shipped consumer rules (Room 3, Koin, kotlinx-serialization, Ktor,
# cmp-* toolkit) — nothing here duplicates them.
#
# Removed 2026-12-25 (APK-size audit): a block of `-keep` rules for `template.core.base.security.*`,
# `org.mifos.core.database.utils.ChargeTypeConverters` and `org.bouncycastle.**`. The first two named
# packages that no longer exist (the code lives under `kpt.core.base.security` / `kpt.core.database`
# and has shipped minified without them), and BouncyCastle is not on the Android classpath — so the
# rules matched nothing, while reading as if the security module depended on reflection. If a fork
# genuinely needs a class kept, add the rule in `fork-proguard-rules.pro` with the reason beside it.
