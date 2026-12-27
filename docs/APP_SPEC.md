# ShopFair (`shopfair`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #41 of 150 (Wave 2 · Position #11/30)
- **Package ID:** `com.northfield.shopfair`
- **Google Play Title (`<= 30` chars):** `ShopFair: Auto Quote Reviewer`
- **Cluster & Pillar:** `B1` — Contracts, Bills, Estimates, Policies & Fine-Print Multimodal AI Decoders (Pillar B — Multimodal AI Scanner, Vision, Audio & Document Studios)
- **Research Rubric Score:** **91/100**
- **Firebase Blaze Project:** `fleet-03-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `shopfair-d3v78`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `shopfair`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#shopfair`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Check mechanic labor hours, overlapping work, and parts markups fast.
- **Competitor Gap Verified:** Existing Play Store auto estimate apps are predominantly B2B mechanic invoicing suites (Joist, ARI, QuoteProof) or rough damage-photo estimators that push spammy lead-gen forms, lack transparent labor-hour vs. shop-rate checks, and fail to distinguish OEM vs. aftermarket parts markup or overlapping labor operations.
- **Primary ASO Keyword:** `auto repair estimate checker`
- **Secondary ASO Keywords:** `mechanic quote fairness app`, `car repair labor hour lookup`, `oem aftermarket parts cost check`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Split-Pane Estimate Workbench & Labor-Rate Gauge**
- **Design Archetype:** Tactile Instrument (Garage Spec Sheet with Amber Caliper Accents)
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F5F4F0` · Dark Surface: `#141518`
  - Primary Accent: `#D97706` · Secondary Accent: `#2563EB`
- **Typography Pairing:** Space Grotesk (Display) + Roboto Mono (Tabular Hours & Currency) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Compose Canvas Dual-Arc Labor-Hour & Parts-Markup Tachometer Gauge responding to shop-rate and OEM/aftermarket toggles with detent haptics
- **Native Android Superpower:** Static & Dynamic App Shortcuts for quick "Check Brake Quote" / "Scan New Estimate" at the repair counter + Android Share Sheet PDF/photo receiver
- **Permissions Policy:** `android.permission.CAMERA`

## 3. Core Pure-Kotlin Domain Engine
Deterministic auto repair quote fairness engine: parses mechanic estimate lines into Labor Hours, Shop Hourly Rate, Parts (OEM/Aftermarket/Reman), Shop Supplies %, and Hazmat/Core fees; benchmarks labor hours against an embedded offline flat-rate job reference table (brakes, timing belt, alternator, suspension, AC), detects overlapping tear-down labor (e.g., charging full labor twice on shared assembly), and calculates parts markup ratio.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline mechanic quote calculator checking shop-rate totals, shop-supply percentage caps, and tax math with zero ads or login
- Offline common-repair flat-rate labor benchmark reference for 120+ standard maintenance and repair jobs
- Single-estimate OEM vs. Aftermarket parts cost slider and overlapping-labor flagger
- Plain-text service-advisor question checklist & CSV breakdown share

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`shopfair_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`shopfair_pro_yearly`): `$27.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`shopfair_pro_lifetime`): `$49.99`
- **Pro Features:**
- Multimodal Gemini 2.5 Flash crumpled-estimate & PDF decoder extracting structured JSON labor-hour fairness ratings and service-advisor scripts
- Cloud quote history & multi-vehicle comparison sync via Firebase Auth (Google Sign-In + Identity Platform Tenant) and named Cloud Firestore DB
- Client/Second-Opinion PDF Estimate Comparison Sheet ready to email competing shops for competing bids
- Regional labor-rate presets (dealer vs. independent) & multi-shop side-by-side quote comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal Firebase AI Logic (gemini-2.5-flash) paper/PDF mechanic estimate scanner returning structured JSON of every part/labor row, flagged overlapping labor, OEM vs. aftermarket price spread, and prioritized questions to ask the service advisor.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`repair_estimates`, `estimate_lines`, `vehicle_quotes`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-offline-labor-rate-benchmark.yaml`
- `.maestro/02-oem-aftermarket-toggle-check.yaml`
- `.maestro/03-pro-ai-quote-scan-and-pdf.yaml`
