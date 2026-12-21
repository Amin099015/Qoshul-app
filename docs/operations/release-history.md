# Release Tarixçəsi (APK — GitHub Releases)

> Spesifikasiya §8.8/§13.4. Hər release: tag + APK + qeydlər. Repo: github.com/Amin099015/Qoshul-app/releases

| Tag | versionCode | Tarix | Əsas dəyişiklik | DB miqrasiya |
|---|---|---|---|---|
| **v0.105.0** | **116** | **2026-12-12** | **Delivery-spec uyğunluq: arxitektura sənədləri (12 fayl), m4 health/live+ready, m4 0.21.0** | — |
| v0.104.0 | 115 | 2026-12-11 | Faza 6-a: köhnə Kəşf silindi (1398 sətir ölü kod); Axın yeganə ana səth | — |
| v0.103.0 | 114 | 2026-12-11 | Faza 5: V3 Axın axtarışı (Axın daxili nəticələr; insan→söhbət) | 0044 |
| v0.102.0 | 113 | 2026-12-10 | Faza 4: canlı kamera stories (SnapCameraSheet Axından) | 0043* |
| v0.101.0 | 112 | 2026-12-10 | Faza 3: şərh CommentsSheet (axın daxili), repost | — |
| v0.100.0 | 111 | 2026-12-10 | Faza 1-2: V3 axın (cursor feed + stories bar + offline keş) | 0040-0042* |
| v0.99.0 | 110 | 2026-12-09 | V3 infrastruktur (V3Api/repo), axtarış keçidi qeydi | — |
| v0.98.0 – v0.96.0 | 107-109 | 2026-12 | Turlar/Tərəfdaşlar/Tədbirlər mərhələləri | — |
| v0.104.1-beta / v0.104.2-beta | — | 2026-12 | V2 master-spec mərhələsi | — |
| v0.95.0-beta … | — | 2026-11 | V1 loops (1-50): engine, xəritə, söhbət, kupon, QR, XP | 0000-0039 |

(*dəqiq miqrasiya nömrələri `supabase/migrations/` tarixçəsi ilə uzlaşdırılır — `_qoshul_migrations` qeydi serverdə avtoritetdir.)

## Versiya əlaqəsi

- **APK**: semver-a bənzər `0.MINOR.PATCH` + monoton `versionCode`.
- **DB**: miqrasiya № (avtoritet: `_qoshul_migrations`).
- **M4**: `service/Cargo.toml` versiyası (hazırda 0.20.0) — APK-dan müstəqil.
- Yeni release qaydası: DB additiv → m4 → APK (bax: deployment.md §1).
