# 0.21.0 완료 — 2026-10-25

원본 CAMP_REQUEST.ko.md 및 누적 USER_REQUEST.ko.md. canonical C:/Projects/PrimitiveSurvival에서만 작업했고 원래375PNG/기존세계/다른게임기능과설정을보존했다. 구현 ca9e537, 실제반납관찰 a5dda0f. 배포·해시·전체검증은PROGRESS.md, 상세초기오류/한계는TESTING.md.

- [x] native Structure/Piece 일반4문화5~7동/8~12명/1~4가축, 야만족2~4동/4~8명. 기존 작은 feature 자연생성퇴역, 저장ID/호환fixture유지.
- [x] 기존4문화ID·5필드개별외형·별도네안데르탈인 모델보존. 기존flagPNG를state로선택하고 삼림/초원/산악/강변색·등록블록조합 적용.
- [x] optional CampSites/기존CampLedger 관계·시설·사망tombstone·가축·습격저장, native실물containers/NPC개인stock/cargo, 중복생성·보충방지.
- [x] 역할별시설/문/야간귀가·먹이소비/탈출회수/가축보호/기존동물도주/실제활·투창/사체sourceUUID·칼마모·실물운반반환·native근접전. 원래집밖습격전투는캠프정책거리제한을사용.
- [x] 가까운활성캠프만희귀raid2~4/동시1/전투원6/30~60분간격/192거리/90초/피습1시간보호/실제식량8개·귀환. 먼캠프/청크티켓없음.
- [x] 양측실제소지품+받을거래칸4영역. 우클릭전체/좌집기후우1/숨은가치·개체성향/금화·재고유한영속. 원래정가buy제거. sourcecursor소유권/escrow·취소/죽음/거리/독점창/키·drag우회/포화/위조원자성 서버검사. 실제C2S검증.
- [x] 횃불root(20.5,12.5)로낮춤·1.35x1.25조금확대·손에들때상단탄검정, GUI/1인칭자세·기존90도팔꿈치/수직자루·불꽃유지.
- [x] 말/당나귀/노새주머니전용불투명texture/nativebody본/앞위치와연결끈. native조준양경로와서버근접/휩쓸기에서현재자기탈것보호.
- [x] 늑대9변종·성체새끼의기존홍채2px만native발광. 원본늑대18PNG정확보존. 어둠실측0/Iris ON OFF 및미설치/reload/diskreopen.
- [x] 실제4문화/native자연/역할·시설·사냥·도축·습격·협상/저장재접속·전체Validate73unit274server/cleanRelease64초·productionFabric/엄격0.20.2대비보존감사/문서/배포완료.

배포 dist/mods/primitive-survival-0.21.0.jar 및 dist/PrimitiveSurvival-0.21.0.mrpack. 새캠프는구조물ON인새청크. 사용법 BETA1.ko.md. 실제PC2대멀티나장시간군집부하를검사했다고주장하지않는다.
