# ShopFair — Auto Quote Reviewer

**Check mechanic labor hours, overlapping tear-down work, and parts markups in seconds.**

ShopFair is an offline-first Android workbench built for car owners at the repair counter. Enter or scan a mechanic estimate to benchmark labor hours against 120+ standard flat-rate jobs, flag overlapping tear-down labor on shared assemblies, compare OEM vs. Aftermarket vs. Reman parts pricing, and generate clear questions to ask your service advisor.

## Key Features
- **Interactive Dual-Arc Labor & Markup Tachometer**: Custom Compose Canvas gauge visualizing labor-hour load and parts markup multiplier in real time with haptic shop-rate detents.
- **120+ Offline Flat-Rate Benchmarks**: Instant lookup across Brakes, Engine & Timing, Electrical, Suspension, Cooling & A/C, Drivetrain, Exhaust & Fuel, and Maintenance.
- **Overlapping Labor Detector**: Automatically flags shared-assembly double billing (such as front brake pads + rotors or timing belt + water pump).
- **OEM vs. Aftermarket Slider & Regional Matrix**: Compare Independent, Franchise Dealer, National Chain, and Rural shop totals side by side.
- **ShopFair Pro**: Multimodal Gemini 2.5 Flash paper/PDF quote scanner, Second-Opinion PDF comparison sheet export, and optional multi-device cloud sync via Google Sign-In.
- **Native Android Integrations**: Glance Home Screen Widget, static & dynamic App Shortcuts, and Android Share Sheet PDF/photo receiver.

## Build & Verify
```bash
./gradlew assembleDebug testDebugUnitTest
```

## Privacy & Support
- Developer: **Northfield Software LTD** (`89 Queens Head Road, Birmingham, UK`)
- Support: `maanindersinghsidhu@gmail.com`
- Privacy Policy: [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
