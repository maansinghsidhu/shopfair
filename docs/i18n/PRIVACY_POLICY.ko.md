# 개인정보 처리방침 — ShopFair

**발효일：** 2026년 12월 27일  
**개발자：** Northfield Software LTD (89 Queens Head Road, Birmingham, UK)  
**연락처：** maanindersinghsidhu@gmail.com  
**온라인 URL：** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#shopfair

## 1. 오프라인 우선 설계
ShopFair는 모든 정액 공임 벤치마크, 중복 탈거 감지, 부품 마진 분석, CSV/PDF 내보내기를 기기 내에서 로컬로 수행합니다. ShopFair를 사용하는 데 계정 등록이 필요하지 않습니다.

## 2. 선택적 기능 및 데이터 처리
- **카메라 및 공유 파일(`CAMERA` 권한 / 공유 시트):** 스캔을 위해 정비소 견적을 촬영하거나 공유하기로 선택한 경우에만 엄격하게 사용됩니다. 사진과 PDF는 명시적인 작업 시에만 처리됩니다.
- **AI 견적 스캐너(Pro):** 온라인 상태에서 사용자가 시작한 경우에만, 선택한 견적 이미지, PDF 또는 붙여넣은 텍스트가 구조화된 정비 항목을 추출하기 위해 Firebase AI Logic(Gemini 2.5 Flash)으로 전송됩니다.
- **선택적 클라우드 동기화(Pro):** 설정에서 Google 계정으로 자발적으로 로그인하는 경우, 저장된 정비 견적과 설정은 테넌트 격리된 사용자 레코드(Cloud Firestore: `fleet-03-maani` / `shopfair`) 아래에 저장됩니다. 언제든지 로그아웃하거나 동기화를 중지할 수 있습니다.
- **Google Play 결제:** 구독 및 평생 소장 상품은 Google Play를 통해 안전하게 처리됩니다. ShopFair는 결제 카드 번호를 수집하거나 저장하지 않습니다.

## 3. 광고 및 서드파티 추적기 없음
ShopFair에는 광고 SDK나 행동 광고 추적기가 포함되어 있지 않으며, 개인 데이터를 데이터 브로커에 판매하거나 공유하지 않습니다.

## 4. 데이터 삭제 및 연락처
앱 내에서 로컬 견적을 직접 삭제하거나 앱 저장소를 지울 수 있습니다. 선택적 클라우드 동기화 기록의 삭제를 요청하려면 `maanindersinghsidhu@gmail.com`으로 이메일을 보내주세요.
