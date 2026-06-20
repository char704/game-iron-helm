# 📋 FUNCTIONAL REQUIREMENTS SPECIFICATION (FRS)
## Iron Helm Mobile — Dungeon Card Game for Android

| Thuộc tính       | Giá trị                                     |
|-----------------|---------------------------------------------|
| **Dự án**       | Iron Helm Mobile                            |
| **Phiên bản**   | 1.0.0                                       |
| **Ngôn ngữ**    | Java (Android Native)                       |
| **UI Framework**| XML Layouts (ConstraintLayout)              |
| **Ngày tạo**    | 2026-04-23                                  |
| **Tác giả**     | Iron Helm Mobile Engineering Team          |

---

## 📌 Mục lục

1. [Tổng quan hệ thống](#1-tổng-quan-hệ-thống)
2. [Yêu cầu Màn hình Chính (Main Menu)](#2-yêu-cầu-màn-hình-chính-main-menu)
3. [Yêu cầu Chọn Nhân vật (Character Select)](#3-yêu-cầu-chọn-nhân-vật-character-select)
4. [Yêu cầu Vòng lặp Hầm ngục (Dungeon Loop)](#4-yêu-cầu-vòng-lặp-hầm-ngục-dungeon-loop)
5. [Yêu cầu Hệ thống Chiến đấu (Combat System)](#5-yêu-cầu-hệ-thống-chiến-đấu-combat-system)
6. [Yêu cầu Các Sự kiện Không chiến đấu (Non-Combat Events)](#6-yêu-cầu-các-sự-kiện-không-chiến-đấu-non-combat-events)
7. [Yêu cầu Hệ thống Phần thưởng (Reward System)](#7-yêu-cầu-hệ-thống-phần-thưởng-reward-system)
8. [Yêu cầu Hệ thống Nhân vật & Chỉ số (Player Stats)](#8-yêu-cầu-hệ-thống-nhân-vật--chỉ-số-player-stats)
9. [Yêu cầu Hệ thống Túi đồ & Trang bị (Inventory & Equipment)](#9-yêu-cầu-hệ-thống-túi-đồ--trang-bị-inventory--equipment)
10. [Yêu cầu Hệ thống Thành tựu (Achievement System)](#10-yêu-cầu-hệ-thống-thành-tựu-achievement-system)
11. [Yêu cầu Hệ thống Lưu & Tải (Save & Load)](#11-yêu-cầu-hệ-thống-lưu--tải-save--load)
12. [Yêu cầu Firebase & Leaderboard](#12-yêu-cầu-firebase--leaderboard)
13. [Yêu cầu Âm thanh (Sound System)](#13-yêu-cầu-âm-thanh-sound-system)
14. [Yêu cầu Giao diện & Hiệu ứng (UI/UX & Animation)](#14-yêu-cầu-giao-diện--hiệu-ứng-uiux--animation)
15. [Yêu cầu Phi chức năng (Non-Functional Requirements)](#15-yêu-cầu-phi-chức-năng-non-functional-requirements)

---

## 1. Tổng quan hệ thống

### 1.1 Mô tả chung
**Iron Helm Mobile** là một game thẻ bài/hầm ngục (Dungeon Crawl Card Game) dành cho nền tảng Android. Người chơi điều khiển một Nhân vật anh hùng khám phá các tầng hầm ngục bằng cách lật các lá bài **Cửa (Door Cards)**, đối mặt với quái vật, thu thập chiến lợi phẩm, và cuối cùng đánh bại **Final Boss** để hoàn thành một Run.

### 1.2 Kiến trúc hệ thống tổng quát
- **Single Activity Architecture:** `MainActivity` là Host duy nhất, điều hướng toàn bộ qua FragmentManager.
- **Fragment Navigation:** Các màn hình được biểu diễn bằng Fragment, lồng nhau (Nested Fragments) trong `GameMainFragment`.
- **Data-Driven Design:** Toàn bộ nội dung game (nhân vật, quái vật, vật phẩm...) được nạp từ file `game_data.json` trong `assets/`.
- **Persistence:** `SharedPreferences` + JSON (qua Gson) cho Save/Load và Achievement tracking.
- **Cloud:** Firebase Authentication + Firestore cho đăng nhập và Leaderboard.

### 1.3 Các Actor
| Actor | Mô tả |
|-------|--------|
| **Player** | Người chơi trực tiếp tương tác với UI |
| **System** | Logic game tự động (tính toán, AI quái vật, kiểm tra điều kiện) |
| **Firebase** | Dịch vụ đám mây (Auth, Firestore, Leaderboard) |

---

## 2. Yêu cầu Màn hình Chính (Main Menu)

### FR-MM-01: Hiển thị Menu Chính
- **Mô tả:** Khi ứng dụng khởi động, hệ thống phải hiển thị `MenuFragment` với các lựa chọn điều hướng.
- **Điều kiện kích hoạt:** Ứng dụng khởi động hoặc người chơi kết thúc một Run.
- **Kết quả mong đợi:** Hiển thị các nút: New Game, Continue, Card Library, History, Tutorial, Options.
- **Ghi chú:** BGM Theme ngẫu nhiên được phát từ pool `BGM_MAIN_THEME` (6 bài).

### FR-MM-02: Khởi tạo Dữ liệu Master khi mở app
- **Mô tả:** Khi `MainActivity.onCreate()` được gọi, hệ thống phải đọc và parse file `game_data.json` vào object `masterData` kiểu `GameDataModels.GameData`.
- **Điều kiện tiên quyết:** File `assets/game_data.json` tồn tại và hợp lệ.
- **Kết quả mong đợi:** `masterData` chứa đầy đủ danh sách: characters, monsters, doors, loots, skills, potions, plots, bosses, mini_bosses, environments.
- **Xử lý lỗi:** Nếu parse thất bại, game hiển thị thông báo lỗi và không cho tiếp tục.

### FR-MM-03: Nút New Game
- **Mô tả:** Nhấn "New Game" chuyển đến màn hình Chọn Nhân vật (`CharacterSelectFragment`).
- **Kết quả mong đợi:** `CharacterSelectFragment` được load, dữ liệu nhân vật hiển thị dựa trên `masterData.characters`.

### FR-MM-04: Nút Continue
- **Mô tả:** Nhấn "Continue" sẽ load dữ liệu đã lưu từ `SharedPreferences` (key: `SAVE_DATA`) và tiếp tục ván chơi.
- **Điều kiện tiên quyết:** Phải có dữ liệu đã lưu. Nếu không có, nút bị vô hiệu hóa (disabled) hoặc ẩn đi.
- **Kết quả mong đợi:** Khôi phục `Player`, các `Deck`, `dungeonLevel`, và điều hướng thẳng đến `GameMainFragment`.

### FR-MM-05: Nút Card Library
- **Mô tả:** Mở `CardLibraryFragment`, hiển thị tất cả vật phẩm (Loot, Potion, Skill) theo dạng lưới (Grid).
- **Kết quả mong đợi:** `CardLibraryAdapter` render tất cả card với ảnh, tên, mô tả hiệu ứng. Hỗ trợ scroll.

### FR-MM-06: Nút History
- **Mô tả:** Mở `HistoryFragment`, hiển thị danh sách các Run đã hoàn thành (thắng hoặc thua).
- **Kết quả mong đợi:** Mỗi mục `HistoryRecord` hiển thị: Nhân vật, Điểm số, Số tầng đã đến, Ngày chơi, Win/Loss.

### FR-MM-07: Nút Tutorial
- **Mô tả:** Mở `TutorialDialogFragment` hướng dẫn cách chơi.
- **Kết quả mong đợi:** Dialog cuộn được (scrollable) với hình ảnh và văn bản giải thích từng cơ chế game.

---

## 3. Yêu cầu Chọn Nhân vật (Character Select)

### FR-CS-01: Hiển thị danh sách Nhân vật
- **Mô tả:** `CharacterSelectFragment` phải hiển thị tất cả nhân vật từ `masterData.characters`.
- **Dữ liệu hiển thị mỗi nhân vật:**
  - Ảnh nhân vật (`imageName`)
  - Tên (`name`)
  - Chỉ số khởi đầu: HP, Energy, Ration, Gold, Weight Limit
  - Danh sách vật phẩm khởi đầu (`startingItems`)
  - Danh sách Skill khởi đầu (`skills`)

### FR-CS-02: Chọn Nhân vật
- **Mô tả:** Người chơi chọn 1 nhân vật. Nhân vật được chọn phải được highlight rõ ràng.
- **Kết quả mong đợi:** Object `Player` mới được tạo từ `CharacterData` đã chọn, gán vào `MainActivity.currentPlayer`.

### FR-CS-03: Chọn Boss (Final Boss)
- **Mô tả:** Người chơi phải chọn 1 Boss từ danh sách `masterData.bosses` trước khi bắt đầu.
- **Kết quả mong đợi:** `selectedBossId` trong `MainActivity` được gán. Boss đã chọn sẽ là kẻ thù cuối cùng ở Curse = 10.

### FR-CS-04: Tùy chọn Hệ thống Môi trường
- **Mô tả:** Màn hình Character Select có CheckBox cho phép bật/tắt hệ thống Environment.
- **Kết quả mong đợi:** Cờ `MainActivity.useEnvironmentSystem` được set đúng.

### FR-CS-05: Khởi tạo Bộ bài khi bắt đầu
- **Mô tả:** Sau khi xác nhận, hệ thống phải xây dựng và xáo trộn tất cả các bộ bài:
  - `doorDrawDeck` (từ `masterData.doors`)
  - `monsterDrawDeck` (từ `masterData.monsters`)
  - `lootDrawDeck`, `skillDrawDeck`, `potionDrawDeck`, `plotDrawDeck`
  - `bossDrawDeck`, `minibossDrawDeck`
  - `environmentDrawDeck` (nếu `useEnvironmentSystem = true`)
- **Thuật toán:** `Collections.shuffle()` để xáo bài ngẫu nhiên.
- **Kết quả mong đợi:** Tất cả Deck sẵn sàng, điều hướng đến `GameMainFragment`.

---

## 4. Yêu cầu Vòng lặp Hầm ngục (Dungeon Loop)

### FR-GL-01: Hiển thị HUD (Heads-Up Display)
- **Mô tả:** `GameMainFragment` phải liên tục hiển thị trạng thái người chơi trên HUD.
- **Các chỉ số hiển thị:**
  | Chỉ số | Icon | TextView |
  |--------|------|----------|
  | HP / MaxHP | ❤️ `ivHpIcon` | `tvHp` |
  | Energy | ⚡ `ivEnergyIcon` | `tvEnergy` |
  | Gold | 🪙 `ivGoldIcon` | `tvGold` |
  | Ration | 🍖 `ivRationIcon` | `tvRation` |
  | Poison | ☠️ `ivPoisonIcon` | `tvPoison` |
  | Blessing | ✨ `ivBlessingIcon` | `tvBlessing` |
  | Curse | 💀 `ivCurseIcon` | `tvCurse` |
  | Morality | ⚖️ `ivMoralityIcon` | `tvMorality` |
  | XP | 📊 `ivXpIcon` | `tvXp` |
  | Dungeon Level | 🗺️ `ivDungeonLevelIcon` | `tvDungeonLevel` |

- **Yêu cầu cập nhật:** HUD được refresh mỗi khi người chơi trở về `GameMainFragment` (trong `onResume()` hoặc sau khi Event Fragment đóng).

### FR-GL-02: HUD Animation khi chỉ số thay đổi
- **Mô tả:** Khi bất kỳ chỉ số nào thay đổi, hệ thống phải phát hiệu ứng flash màu:
  - **Tăng HP:** Icon và TextView nhấp nháy màu **xanh lá** (GREEN).
  - **Giảm HP:** Icon và TextView nhấp nháy màu **đỏ** (RED).
  - **Tăng Gold:** Flash màu **vàng** (YELLOW).
  - **Giảm Gold:** Flash màu **xám** (GRAY).
  - **Giảm Ration:** Flash màu **cam** (ORANGE).
- **Kỹ thuật:** `ObjectAnimator` trên `colorFilter` hoặc `background tint` của View.

### FR-GL-03: Hiển thị 2 Lá bài Cửa (Door Cards)
- **Mô tả:** Mỗi lượt, hệ thống bốc 2 lá bài từ `doorDrawDeck` và hiển thị mặt sau lên `imgDoor1` và `imgDoor2`.
- **Điều kiện tái bốc:** Khi `doorDrawDeck` hết bài, toàn bộ `doorDiscardDeck` được đưa trở lại, xáo trộn và dùng lại.
- **Hiển thị số bài còn lại:** `tvDungeonRemaining` (hoặc `imgDiscardPile`) hiển thị số lượng bài còn trong Deck.

### FR-GL-04: Lật Lá bài Cửa
- **Mô tả:** Người chơi chạm vào 1 trong 2 lá bài Cửa để lật.
- **Animation:** Hiệu ứng lật thẻ 3D (Flip Animation) bằng `ObjectAnimator` trên `rotationY` (0° → 90° → 0°).
- **Quy tắc:**
  - Chỉ được lật 1 lá trong 1 lượt (sau khi lật lá 1, lá 2 bị khóa cảm ứng).
  - Nếu đây là lần đầu của vòng, người chơi được chọn lá nào thì bỏ qua lá kia (Ignore cơ chế - xem FR-GL-05).
  - Sau khi giải quyết sự kiện, hệ thống bốc 2 lá mới.

### FR-GL-05: Bỏ qua lá bài đầu tiên (Ignore Mechanic)
- **Mô tả:** Nếu người chơi chưa lật lá nào trong vòng, họ có thể chạm vào 1 lá để bỏ qua nó và buộc phải giải quyết lá còn lại.
- **Kết quả:** Lá bị bỏ qua được đưa vào `doorDiscardDeck`. Lá còn lại phải được lật và giải quyết.

### FR-GL-06: Phân tích Sự kiện từ Lá bài Cửa
- **Mô tả:** Khi lá Cửa được lật, hệ thống đọc `eff1` của `DoorData` để quyết định sự kiện:

  | Giá trị `eff1` | Sự kiện | Fragment được mở |
  |---------------|---------|-----------------|
  | `"monster"` | Chiến đấu với Quái vật | `CombatFragment` |
  | `"mini_boss"` | Chiến đấu với Mini-Boss | `CombatFragment` |
  | `"merchant"` | Gặp Thương nhân | `MerchantFragment` |
  | `"camp"` | Nghỉ ngơi tại Doanh trại | `CampFragment` |
  | `"treasure"` | Tìm thấy Rương báu | `TreasureFragment` |
  | `"altar"` | Bàn thờ | `AltarFragment` |
  | `"archangel"` | Thiên thần Archangel | `ArchangelFragment` |
  | `"arrow_trap"` | Bẫy tên | `ArrowTrapFragment` |
  | `"labyrinth"` | Mê cung | `LabyrinthFragment` |
  | `"clearing"` | Khoảng trống | `ClearingFragment` |
  | `"mushroom_grove"` | Rừng nấm | `MushroomGroveFragment` |
  | `"mystical_fountain"` | Suối huyền bí | `MysticalFountainFragment` |
  | `"false_idol"` | Thần tượng giả | `FalseIdolFragment` |
  | `"plot"` | Sự kiện cốt truyện | Bốc từ `plotDrawDeck` |

### FR-GL-07: Chuyển cảnh Đóng/Mở Cửa gỗ (Door Transition)
- **Mô tả:** Khi mở bất kỳ Event Fragment nào, hệ thống phải thực hiện animation Cửa gỗ:
  1. `doorPanelLeft` trượt sang phải, `doorPanelRight` trượt sang trái → hai cánh khép lại (400ms - `DOOR_CLOSE_DURATION`).
  2. Khi cửa đã đóng hoàn toàn, Fragment mới được `replace()` vào `eventFragmentContainer`.
  3. Hai cánh cửa trượt mở ra (500ms - `DOOR_OPEN_DURATION`) + `eventFragmentContainer` thực hiện Scale (0.85 → 1.0) + Fade-in.
- **Bảo vệ:** Cờ `isTransitionRunning` ngăn chặn việc kích hoạt transition chồng chéo.

### FR-GL-08: Kết thúc Tầng Hầm ngục (End of Dungeon Level)
- **Mô tả:** Sau một số lượng cửa nhất định, hệ thống phải thực hiện chuyển tầng:
  - Tăng `player.dungeonLevel` lên 1.
  - Bốc thêm 1 lá bài **Environment** mới (nếu `useEnvironmentSystem = true`).
  - Hiển thị thông báo "Entering Level X" qua `tvBigMessage`.
  - Tự động lưu game (`autoSaveGame`).
- **Cơ chế Curse = 10:** Khi `player.curse = 10`, màn chơi khóa bốc cửa thường, thay vào đó kích hoạt luồng **Boss Fight**.

### FR-GL-09: Hiệu ứng Rung cửa (Door Ringing)
- **Mô tả:** Sau một khoảng thời gian idle (người chơi không tương tác), các lá Cửa chưa lật sẽ tự rung nhẹ để thu hút sự chú ý.
- **Kỹ thuật:** `ObjectAnimator` trên `translationX` với biên độ nhỏ, lặp lại vô hạn. Dừng khi người chơi tương tác.

### FR-GL-10: Tooltip HUD
- **Mô tả:** Nhấn giữ vào icon của bất kỳ chỉ số nào trên HUD phải hiển thị Tooltip giải thích ý nghĩa chỉ số đó.
- **Kỹ thuật:** `TooltipCompat.setTooltipText()` từ AndroidX.

---

## 5. Yêu cầu Hệ thống Chiến đấu (Combat System)

### FR-CMB-01: Khởi tạo Chiến đấu
- **Mô tả:** `CombatFragment` nhận Bundle chứa thông tin loại kẻ thù (Monster / Mini-Boss / Boss).
- **Phân nhánh khởi tạo:**
  - **Normal Monster:** Bốc từ `monsterDrawDeck` theo cơ chế **Floor Tiering** (quái phù hợp với `dungeonLevel`).
  - **Mini-Boss:** Load từ `minibossDrawDeck`, lưu vào `MainActivity.currentMiniBoss`. Chỉ xuất hiện nếu Mini-Boss hiện tại chưa bị tiêu diệt (`currentMiniBoss != null`).
  - **Final Boss:** Load từ `masterData.bosses` dựa trên `selectedBossId`. Kích hoạt **sau** khi xem qua `BossIntroFragment`.

### FR-CMB-02: Giới thiệu Boss (Boss Intro)
- **Mô tả:** Trước khi vào chiến đấu Final Boss, hệ thống phải hiển thị `BossIntroFragment` với:
  - Ảnh Boss
  - Tên Boss
  - Icon điểm yếu (`weakness`) tương ứng
  - Animation xuất hiện (Fade-in hoặc Scale)
- **Kết quả:** Sau khi người chơi xác nhận, mới chuyển sang `CombatFragment`.

### FR-CMB-03: Hiển thị thông tin Quái vật
- **Mô tả:** Trong `CombatFragment`, hệ thống phải hiển thị:
  - Ảnh quái vật
  - Tên quái vật
  - Thanh HP quái vật (HP hiện tại / HP tối đa)
  - Icon điểm yếu của quái vật (nếu có)
  - Hiệu ứng đặc biệt `eff1` (badge/text)

### FR-CMB-04: Lượt Người chơi (Player Turn)
- **Mô tả:** Trong lượt của mình, người chơi có các hành động:
  1. **Attack (Tấn công):** Tung xúc xắc, tính sát thương.
  2. **Use Skill (Dùng Skill):** Kích hoạt effect của 1 `SkillData` trong inventory.
  3. **Use Item (Dùng Vật phẩm):** Kích hoạt effect của 1 `PotionData` hoặc `LootData` dùng được trong chiến đấu.
  4. **Flee (Bỏ chạy):** Nếu nhân vật có khả năng bỏ trốn (tùy thuộc vào skill/item).
- **Điều kiện khóa:** Nút hành động bị vô hiệu hóa trong khi animation đang chạy.

### FR-CMB-05: Cơ chế Tung Xúc xắc 3D Toàn cục
- **Mô tả:** Khi tấn công, `CombatFragment` phải gọi `MainActivity.triggerGlobalDiceRoll(count, callback)`.
- **Luồng thực thi:**
  1. `MainActivity` show overlay `WebView` chứa engine 3D dice (Three.js).
  2. WebView tung `count` viên xúc xắc (thường là 1-3 viên tùy nhân vật/skill).
  3. Khi xúc xắc dừng lăn, JavaScript gọi `Android.onDiceResult(jsonResults)` qua `JavascriptInterface`.
  4. `MainActivity` forward kết quả về `CombatFragment` qua `globalDiceCallback`.
- **Hiển thị:** Người chơi nhìn thấy xúc xắc 3D đang lăn trong overlay toàn màn hình.

### FR-CMB-06: Tính Sát thương (Damage Calculation)
- **Mô tả:** Sau khi có kết quả xúc xắc, hệ thống tính sát thương:
  - `baseDamage = sum(diceResults)`
  - Cộng thêm bonus từ vũ khí đang trang bị (Primary/Off-Hand/Two-Hand).
  - Cộng thêm bonus từ Skills bị động (VD: Strength +X damage).
  - Áp dụng điểm yếu: Nếu loại tấn công khớp `monster.weakness`, nhân đôi sát thương.
  - Áp dụng hiệu ứng môi trường (nếu có).
- **Kết quả:** Trừ HP quái vật bằng `finalDamage`.

### FR-CMB-07: Animation Chiến đấu (Combat Animation)
- **Mô tả:** Sau khi tính toán xong, hệ thống phải thực hiện các animation theo thứ tự:
  1. **SlashView:** Vẽ 1-3 đường chém ngẫu nhiên lên Canvas, rồi fade-out.
  2. **Floating Damage Number:** Con số sát thương bay lên từ vị trí quái vật và mờ dần (`ObjectAnimator` trên `translationY` + `alpha`).
  3. **Thanh HP quái vật:** Animate giảm từ giá trị cũ sang giá trị mới.
  4. **Screen Shake (nếu cú đánh mạnh):** Rung màn hình ngắn bằng `translationX` oscillation.

### FR-CMB-08: Lượt Quái vật (Monster Turn)
- **Mô tả:** Sau lượt người chơi (hoặc khi quái vật phản công), hệ thống tự động tính lượt quái:
  1. Tính sát thương cơ bản: `monster.baseDamage` ± modifier ngẫu nhiên.
  2. Kiểm tra **các vật phẩm bị động của người chơi** theo thứ tự:
     - `Shield of Draining`: Hút HP từ sát thương nhận được.
     - `Shuriken`: Phản sát thương 1 phần về quái vật.
     - `Garlic`: Giảm sát thương từ quái.
     - **Wool Cloak** (`loot_84`): Chặn Poison lần đầu tiên mỗi tầng, nhận +2 Energy.
     - **Doombearer** (`loot_89`): Ngăn chết (set HP = 1) nếu có đủ Energy.
     - **Poisoned Blade** (`loot_79`): Khi nhận Poison, thay vào đó mất 1 HP.
  3. Áp dụng hiệu ứng đặc biệt `monster.eff1` (VD: Poison, Curse, Steal Gold...).
  4. Gọi `player.modifyHp(-finalDamage)`.
- **Animation:** `ClawSlashView` vẽ vết cào 3 móng lên người chơi + floating damage.

### FR-CMB-09: Kiểm tra Kết thúc Chiến đấu
- **Mô tả:** Sau mỗi đòn tấn công, hệ thống kiểm tra:
  - **Quái vật chết** (`monsterHp <= 0`): Kích hoạt Victory Flow.
  - **Người chơi chết** (`player.isGameOver()` trả `true`): Kích hoạt Game Over Flow.
- **`player.isGameOver()`:** Trả `true` nếu `currentHp <= 0` HOẶC `poison >= currentHp`.

### FR-CMB-10: Hiệu ứng Tử trận (Death Effect)
- **Mô tả:** Khi một bên bị tiêu diệt, `DeathCrossView` phải hiển thị chữ thập đỏ lên ảnh bên tử trận, kèm animation fade-in rồi fade-out.

### FR-CMB-11: Thắng Chiến đấu (Victory)
- **Mô tả:** Khi quái vật chết:
  1. Phát SFX chiến thắng.
  2. Hiển thị animation Victory (text hoặc confetti nhẹ).
  3. Thu thập loot: `lootGold` từ `MonsterData` được cộng vào `player.gold`.
  4. Thu thập XP: `monster.exp` cộng vào `player.xp`.
  5. Kiểm tra `rewardType` để quyết định mở loại phần thưởng gì (Chest / Direct Loot / None).
  6. Nếu `rewardType` yêu cầu, mở `ChestRevealDialogFragment`.
  7. Cập nhật Achievement (Overkill, Boss Breaker...).
  8. `CombatFragment` gọi `popEventWithTransition()` để trở về `GameMainFragment`.

### FR-CMB-12: Thua Chiến đấu (Defeat - Game Over)
- **Mô tả:** Khi người chơi chết:
  1. Phát SFX thất bại + BGM Game Over.
  2. Lưu `HistoryRecord` vào local SharedPreferences.
  3. Đẩy kết quả lên Firebase (nếu đã đăng nhập).
  4. Điều hướng đến `GameOverFragment`.

---

## 6. Yêu cầu Các Sự kiện Không chiến đấu (Non-Combat Events)

### FR-EVT-01: Merchant (Thương nhân) — `MerchantFragment`
- **Hiển thị:** 3-5 vật phẩm ngẫu nhiên từ Loot/Potion Deck với giá bán.
- **Mua hàng:** Người chơi nhấn vào vật phẩm, hệ thống kiểm tra `player.gold >= item.price`. Nếu đủ tiền, trừ gold và thêm item vào inventory.
- **Bán hàng:** Người chơi có thể bán vật phẩm trong túi để lấy gold (thường bằng 50% giá).
- **Kiểm tra tải trọng:** Sau khi mua, kiểm tra `player.isOverweight()`. Nếu quá tải, cảnh báo người chơi.

### FR-EVT-02: Camp (Doanh trại) — `CampFragment`
- **Lựa chọn:**
  - **Rest:** Hồi phục `X` HP (dựa trên Ration hiện có). Tiêu tốn Ration.
  - **Train:** Tăng chỉ số vĩnh viễn (MaxHP, Energy cap) bằng cách tiêu XP.
- **Điều kiện:** Nếu `ration = 0`, lựa chọn Rest bị vô hiệu hóa.

### FR-EVT-03: Treasure (Rương báu) — `TreasureFragment`
- **Mô tả:** Người chơi được nhận 1-2 vật phẩm ngẫu nhiên từ Loot Deck.
- **Kết quả:** Mở `ChestRevealDialogFragment` với animation Lottie đập rương.

### FR-EVT-04: Altar (Bàn thờ) — `AltarFragment`
- **Lựa chọn:**
  - **Pray (Cầu nguyện):** Tốn Gold hoặc HP, nhận Blessing. `player.modifyBlessing(+X)`. Tăng Morality.
  - **Desecrate (Phá hoại):** Nhận Gold hoặc loot, mất Blessing, giảm Morality.
- **Ảnh hưởng Morality:** `modifyMorality(+1)` khi Pray, `modifyMorality(-1)` khi Desecrate. Giới hạn [-5, +5].

### FR-EVT-05: Archangel — `ArchangelFragment`
- **Mô tả:** Sự kiện đặc biệt cho phép giảm Curse.
- **Điều kiện:** Chỉ xuất hiện nếu `player.curse > 0`.
- **Kết quả:** `player.modifyCurse(-X)`, X tùy thuộc vào lựa chọn/giá.

### FR-EVT-06: Arrow Trap (Bẫy tên) — `ArrowTrapFragment`
- **Mô tả:** Mini-game né tránh. Người chơi phải nhấn nút trong khoảng thời gian để né.
- **Thắng:** Né thành công, không nhận sát thương.
- **Thua:** Nhận `X` sát thương từ mũi tên.

### FR-EVT-07: Labyrinth (Mê cung) — `LabyrinthFragment`
- **Mô tả:** Người chơi chọn 1 trong 3 cửa không biết trước kết quả (may rủi).
- **Kết quả:** Random giữa: Phần thưởng (Gold/Loot), Trung lập, Bẫy (mất HP).

### FR-EVT-08: Clearing (Khoảng trống) — `ClearingFragment`
- **Mô tả:** Khu vực an toàn, không có sự kiện gì đặc biệt.
- **Kết quả:** Người chơi nhận 1 Ration hoặc hồi nhẹ HP.

### FR-EVT-09: Mushroom Grove (Rừng nấm) — `MushroomGroveFragment`
- **Mô tả:** Risk/Reward event. Ăn nấm có thể mang lại lợi ích hoặc hậu quả tiêu cực ngẫu nhiên.
- **Kết quả tiềm năng:** Hồi HP / Nhận Poison / Tăng MaxHP tạm thời / Ảo giác (Curse).

### FR-EVT-10: Mystical Fountain (Suối huyền bí) — `MysticalFountainFragment`
- **Mô tả:** Uống từ suối, nhận hiệu ứng ngẫu nhiên.
- **Kết quả tiềm năng:** Hồi đầy HP / Reset Poison / Tăng Blessing / Giảm MaxHP.

### FR-EVT-11: False Idol (Thần tượng giả) — `FalseIdolFragment`
- **Mô tả:** Người chơi quyết định thờ phụng hay bỏ qua thần tượng.
- **Thờ phụng:** Nhận bonus lớn nhưng tăng Curse.
- **Bỏ qua:** An toàn nhưng không nhận gì.

### FR-EVT-12: Plot Events (Sự kiện cốt truyện)
- **Mô tả:** Bốc 1 lá từ `plotDrawDeck`. Hiển thị text `description`, 2 nút lựa chọn (`bt1text`, `bt2text`).
- **Kết quả:** Mỗi lựa chọn (`bt1cont`, `bt2cont`) ánh xạ đến một hiệu ứng cụ thể (tăng/giảm Curse, HP, Morality...).
- **Curse System:** Mỗi PlotData có trường `curse` — khi lá bài được giải quyết, `player.modifyCurse(plot.curse)`.

---

## 7. Yêu cầu Hệ thống Phần thưởng (Reward System)

### FR-RWD-01: Chest Reveal Dialog — `ChestRevealDialogFragment`
- **Mô tả:** Dialog full-screen cho phép người chơi "đập" rương để mở.
- **Animation:** Lottie Animation của hành động đập rương phát khi người chơi nhấn.
- **Kết quả:** Sau animation, hiển thị các vật phẩm bên trong rương.
- **Trigger:** Được gọi từ `CombatFragment` (sau chiến thắng) hoặc `TreasureFragment`.

### FR-RWD-02: Reward Dialog — `RewardDialogFragment`
- **Mô tả:** Hiển thị toàn bộ phần thưởng từ chiến đấu (Card, Gold, XP).
- **Cơ chế bốc bài:** Bốc `N` lá từ `lootDrawDeck`/`potionDrawDeck`/`skillDrawDeck` tùy `rewardType`.
- **Hiển thị:** Grid các lá bài phần thưởng với animation lật từng lá (staggered delay).
- **Nhận thưởng:** Người chơi nhấn "Claim" để thêm tất cả vào inventory. Hệ thống kiểm tra tải trọng ngay lập tức.
- **Bỏ qua:** Người chơi có thể bỏ qua 1 số lá bài không muốn nhận.

### FR-RWD-03: Skill Selection Dialog — `SkillSelectionDialog`
- **Mô tả:** Khi phần thưởng có Skill card, hiển thị dialog cho phép chọn 1 trong N Skill.
- **Kết quả:** Skill được chọn thêm vào `player.inventory`, các Skill còn lại bỏ vào `skillDiscardDeck`.

### FR-RWD-04: Discard Dialog — `DiscardDialogFragment`
- **Mô tả:** Nếu sau khi nhận thưởng `player.isOverweight() = true`, hệ thống bắt buộc hiển thị Discard Dialog.
- **Yêu cầu:** Người chơi phải loại bỏ đủ vật phẩm để cân nặng về mức cho phép trước khi tiếp tục.

---

## 8. Yêu cầu Hệ thống Nhân vật & Chỉ số (Player Stats)

### FR-STAT-01: Chỉ số cơ bản (Base Stats)
| Chỉ số | Kiểu | Giới hạn | Mô tả |
|--------|------|----------|--------|
| `currentHp` | int | [0, maxHp] | HP hiện tại. Về 0 = chết |
| `maxHp` | int | ≥ 1 | HP tối đa |
| `energy` | int | ≥ 0 | Năng lượng dùng Skill |
| `ration` | int | ≥ 0 | Lương thực dùng tại Camp |
| `gold` | int | ≥ 0 | Tiền vàng |
| `poison` | int | ≥ 0 | Nếu `poison >= currentHp` → chết ngay |
| `blessing` | int | ≥ 0 | Phước lành (buff thụ động) |
| `curse` | int | [0, 10] | Lời nguyền — tiến đến Boss khi = 10 |
| `morality` | int | [-5, 5] | Đạo đức — ảnh hưởng một số sự kiện |
| `xp` | int | ≥ 0 | Kinh nghiệm tích lũy |
| `dungeonLevel` | int | ≥ 1 | Tầng hầm ngục hiện tại |

### FR-STAT-02: Chỉ số Tải trọng (Weight System)
- `maxWeight`: Giới hạn tải trọng, khởi tạo từ `CharacterData.weightMax`.
- **Large Backpack** (`loot_72`): Cộng thêm +2 `maxWeight` khi ở trong inventory.
- **Alchemy Satchel** (`loot_59`): Giảm tổng weight 1 điểm cho mỗi Potion trong inventory.
- **Fanny Pack** (`loot_66`): Giảm tổng weight 1 điểm cho mỗi Accessory, tối đa 5.
- **Equipment Slots:** Mỗi slot trang bị (Head, Body, PrimaryHand, OffHand) đang dùng cộng thêm +1 weight.

### FR-STAT-03: Cơ chế Tương tác giữa Chỉ số
- **Divinity** (`skill_04`): Mỗi lần hồi Energy → cũng hồi +1 HP (`modifyEnergy` trigger `modifyHp`).
- **Life Drain** (`skill_17`): Người chơi không thể nhận Blessing.
- **Torch** (`loot_20`): Mỗi lần nhận Curse, tối đa chỉ nhận 1 (dù source cho nhiều hơn).
- **Fate Coin** (`loot_52`): Mỗi lần nhận Curse → nhận thêm +1 Gold.
- **Keepsake** (`loot_29`): Cộng +2 Morality khi có trong túi (tính trong getter).

---

## 9. Yêu cầu Hệ thống Túi đồ & Trang bị (Inventory & Equipment)

### FR-INV-01: Inventory Fragment — `InventoryFragment`
- **Mô tả:** Người chơi có thể mở túi đồ bất cứ lúc nào khi đang ở `GameMainFragment` (ngoài chiến đấu).
- **Hiển thị:** Grid (`InventoryGridAdapter`) tất cả vật phẩm trong `player.inventory`.
- **Thông tin mỗi vật phẩm:** Ảnh, Tên, Slot, Cân nặng, Giá trị, Hiệu ứng.

### FR-INV-02: Trang bị Vật phẩm (Equip Item)
- **Điều kiện:** Chỉ các `LootData` có `slot` mới có thể trang bị.
- **Slot System:**
  | Slot | Mô tả |
  |------|--------|
  | `head` | Mũ (1 slot) |
  | `body` | Giáp (1 slot) |
  | `primary_hand` | Vũ khí chính (1 slot) |
  | `off_hand` | Vũ khí phụ / Khiên (1 slot) |
  | `two_hand` | Vũ khí 2 tay (chiếm cả `primary_hand` VÀ `off_hand`) |
  | `accessories` | Phụ kiện (lưu trong inventory, không cần equip) |
- **Thay thế:** Nếu slot đã có vật phẩm, vật phẩm cũ bị đưa về inventory trước.

### FR-INV-03: Bỏ trang bị (Unequip)
- **Mô tả:** Người chơi có thể bỏ trang bị vật phẩm từ slot, đưa về inventory.
- **Điều kiện:** Không vi phạm giới hạn tải trọng (nếu không còn chỗ trong inventory, cần Discard trước).

### FR-INV-04: Dùng vật phẩm (Use Item)
- **Potion:** Dùng trong hoặc ngoài chiến đấu, kích hoạt `eff1` (hồi HP, Energy, xóa Poison...).
- **Loot có thể dùng:** Một số vật phẩm có thể "activate" trong chiến đấu (VD: Scroll — dùng 1 lần).
- **Sau khi dùng:** Vật phẩm bị xóa khỏi inventory và đưa vào discard deck tương ứng.

---

## 10. Yêu cầu Hệ thống Thành tựu (Achievement System)

### FR-ACH-01: Danh sách 25 Thành tựu
| ID | Tên | Điều kiện Mở khóa | Loại |
|-----|-----|------------------|------|
| `ach_first_descent` | First Descent | Thắng 1 lần | One-time |
| `ach_untouched_victory` | Untouched Victory | Thắng với HP = MaxHP | One-time |
| `ach_last_breath` | Last Breath | Thắng với HP = 1 | One-time |
| `ach_minimalist` | Minimalist | Thắng với túi đồ rỗng | One-time |
| `ach_deep_explorer` | Deep Explorer | Đến tầng 6+ | One-time |
| `ach_slayer_initiate` | Slayer Initiate | Giết tổng cộng 50 quái (cross-run) | Cumulative |
| `ach_overkill` | Overkill | Giết quái bằng 1 đòn | One-time |
| `ach_boss_breaker` | Boss Breaker | Đánh bại Boss đầu tiên | One-time |
| `ach_hunter_of_legends` | Hunter of Legends | Đánh bại 10 Boss độc đáo | Cumulative |
| `ach_heavy_strike` | Heavy Strike | Gây 10+ sát thương 1 đòn | One-time |
| `ach_brutal_impact` | Brutal Impact | Nhận 10+ sát thương 1 đòn | One-time |
| `ach_toxic_body` | Toxic Body | Có 10+ Poison cùng lúc | One-time |
| `ach_divine_favor` | Divine Favor | Có 10+ Blessing cùng lúc | One-time |
| `ach_saint_path` | Saint Path | Morality +5 trong 1 run | One-time |
| `ach_dark_path` | Dark Path | Morality -5 trong 1 run | One-time |
| `ach_vitality_overflow` | Vitality Overflow | MaxHP ≥ 40 trong 1 run | One-time |
| `ach_energy_surge` | Energy Surge | Energy ≥ 30 cùng lúc | One-time |
| `ach_treasure_hoarder` | Treasure Hoarder | Gold ≥ 50 cùng lúc | One-time |
| `ach_fully_equipped` | Fully Equipped | Đầy đủ 4 slot trang bị | One-time |
| `ach_valuable_find` | Valuable Find | Nhận vật phẩm giá ≥ 10 gold | One-time |
| `ach_pack_rat` | Pack Rat | Có 10+ vật phẩm trong túi | One-time |
| `ach_skill_collector` | Skill Collector | Có 8+ Skill cùng lúc | One-time |
| `ach_ghost_walker` | Ghost Walker | Tránh chiến đấu 10+ lần trong 1 run | One-time |
| `ach_legendary_score` | Legendary Score | Tổng điểm ≥ 200 | One-time |
| `ach_completionist` | Completionist | Mở khóa tất cả 24 thành tựu khác | Auto-unlock |

### FR-ACH-02: Singleton Pattern
- **Mô tả:** `AchievementManager` phải là Singleton (`getInstance()`), không tạo nhiều instance.
- **Thread safety:** Instance được tạo lazily khi lần đầu gọi `getInstance()`.

### FR-ACH-03: Persistence (Lưu trữ)
- **File:** `SharedPreferences` với tên file `"IronHelmAchievements"`.
- **Format:** Mỗi achievement lưu dưới dạng `Boolean` với key = achievement ID.
- **Cumulative data:** `TOTAL_MONSTER_KILLS`, `UNIQUE_BOSS_KILLS` lưu dưới dạng `int`.

### FR-ACH-04: Achievement Toast Notification
- **Mô tả:** Khi achievement được mở khóa, hệ thống phải hiển thị custom Toast overlay:
  - Icon achievement
  - Tiêu đề "Achievement Unlocked!"
  - Tên achievement
- **Kỹ thuật:** View được inflate và thêm vào `Activity.window` qua `WindowManager` (overlay trên tất cả Fragment).
- **Queue System:** Nếu nhiều achievement được mở cùng lúc, Toast được xếp hàng (`LinkedList<Runnable> toastQueue`) và hiển thị lần lượt.
- **Animation:** Slide-in từ trên xuống + fade-out tự động sau 3 giây.

### FR-ACH-05: Grayscale UI cho Achievement chưa mở
- **Mô tả:** Trong `AchievementAdapter`, icon của achievement chưa mở phải hiển thị dưới dạng đen trắng mờ.
- **Kỹ thuật:**
  ```java
  ColorMatrix matrix = new ColorMatrix();
  matrix.setSaturation(0); // Đen trắng
  holder.ivIcon.setColorFilter(new ColorMatrixColorFilter(matrix));
  holder.ivIcon.setAlpha(0.5f);
  ```

### FR-ACH-06: Auto-check Completionist
- **Mô tả:** Mỗi khi unlock bất kỳ achievement nào (trừ Completionist), hệ thống phải tự động kiểm tra `checkCompletionist()`.
- **Điều kiện:** Nếu tất cả 24 achievement khác đã được unlock → tự động unlock `ach_completionist`.

### FR-ACH-07: Reset All Achievements
- **Mô tả:** Chức năng `resetAll(context)` xóa toàn bộ dữ liệu trong `IronHelmAchievements` SharedPreferences.
- **Điều kiện truy cập:** Chỉ có thể trong Developer Options hoặc Settings ẩn.

---

## 11. Yêu cầu Hệ thống Lưu & Tải (Save & Load)

### FR-SAVE-01: Cấu trúc GameState
- **Mô tả:** Object `GameState` là Memento Pattern, đóng gói toàn bộ trạng thái một Run:
  - `Player currentPlayer` — Đầy đủ thông tin nhân vật, inventory, stats.
  - Tất cả các Deck (Door Draw/Discard, Monster Draw/Discard, Loot, Skill, Potion, Plot, Boss...).
  - `dungeonLevel`, `currentEnvironment`, `selectedBossId`.
  - `useEnvironmentSystem`.

### FR-SAVE-02: Auto-Save
- **Trigger:** Tự động lưu sau mỗi khi kết thúc sự kiện (quay về GameMainFragment).
- **Đặc biệt:** Lưu bắt buộc khi kết thúc tầng (`handleEndOfDungeon`).
- **Storage:** Gson serialize `GameState` → JSON String → `SharedPreferences["SAVE_DATA"]`.

### FR-SAVE-03: GsonHelper — Polymorphic Serialization
- **Vấn đề:** List `player.inventory` chứa nhiều loại con của `Card` (LootData, PotionData, SkillData...). Gson mặc định không thể deserialize đúng loại.
- **Giải pháp:** `GsonHelper` đăng ký `RuntimeTypeAdapterFactory` cho class `Card` với `type` discriminator field.
- **Yêu cầu:** Tất cả serialization/deserialization liên quan đến `Card` phải đi qua `GsonHelper.getGson()`.

### FR-SAVE-04: Load Game
- **Mô tả:** `MainActivity.loadGame()` đọc JSON từ SharedPreferences, deserialize thành `GameState`, khôi phục `currentPlayer` và tất cả Deck.
- **Xử lý lỗi:** Nếu JSON null hoặc corrupted, xóa save và không cho Continue.

### FR-SAVE-05: History Records
- **Mô tả:** Mỗi khi kết thúc Run (Win hoặc Lose), tạo `HistoryRecord` lưu vào `SharedPreferences["HISTORY_DATA"]`.
- **Dữ liệu HistoryRecord:** `characterId`, `score`, `dungeonLevel`, `isWin`, `timestamp`, `bossDefeated`.
- **Giới hạn:** Giữ tối đa 20 records gần nhất.

---

## 12. Yêu cầu Firebase & Leaderboard

### FR-FB-01: Đăng nhập Firebase Authentication
- **Mô tả:** `LoginDialogFragment` cung cấp giao diện đăng nhập Google Sign-In và Anonymous Login.
- **Kết quả:** Sau khi đăng nhập, `FirebaseManager` lưu `userId` và `displayName`.

### FR-FB-02: Đẩy kết quả lên Firestore
- **Mô tả:** Khi kết thúc Run (Win hoặc Lose), `FirebaseManager.saveGameResult()` push data lên Firestore:
  - Collection: `game_results/{userId}/history`
  - Fields: `score`, `dungeonLevel`, `characterId`, `isWin`, `timestamp`.

### FR-FB-03: Leaderboard
- **Mô tả:** Màn hình Leaderboard (trong History hoặc Menu) fetch top 20 scores từ Firestore.
- **Query:** `orderBy("score", DESCENDING).limit(20)`.
- **Hiển thị:** Tên người chơi, Điểm số, Nhân vật sử dụng, Tầng đạt được.

### FR-FB-04: Đồng bộ dữ liệu
- **Conflict Resolution:** Nếu có dữ liệu local và cloud, ưu tiên record có `timestamp` mới nhất.
- **Offline mode:** Firestore SDK hỗ trợ cache offline — dữ liệu vẫn được lưu local khi không có mạng và sync khi có kết nối trở lại.

---

## 13. Yêu cầu Âm thanh (Sound System)

### FR-SND-01: SoundManager Architecture
- **Mô tả:** `SoundManager` quản lý toàn bộ âm thanh game.
- **BGM (Background Music):** Sử dụng `MediaPlayer`, phát liên tục, loop.
- **SFX (Sound Effects):** Sử dụng `SoundPool`, cho phép nhiều âm thanh phát đồng thời.

### FR-SND-02: BGM Pools
| Pool | File | Số bài |
|------|------|--------|
| Main Theme | `bgm_menu_theme1..6` | 6 bài ngẫu nhiên |
| Combat Normal | `bgm_combat_1..6` | 6 bài ngẫu nhiên |
| Combat Boss | `bgm_boss_1..6` | 6 bài ngẫu nhiên |

### FR-SND-03: SFX Key Events
| SFX ID | Khi nào phát |
|--------|-------------|
| `sfx_door_generic` | Mở cửa (Door Transition) |
| `sfx_complete_achievement` | Mở khóa Achievement |
| `sfx_attack_hit` | Đòn tấn công chạm mục tiêu |
| `sfx_player_hurt` | Người chơi nhận sát thương |
| `sfx_monster_die` | Quái vật tử trận |
| `sfx_victory` | Chiến thắng |
| `sfx_game_over` | Thua |
| `sfx_chest_open` | Mở rương |
| `sfx_item_equip` | Trang bị vật phẩm |
| `sfx_coin` | Nhặt/chi tiêu Gold |

### FR-SND-04: Volume Control
- **Mô tả:** `OptionsDialogFragment` phải cung cấp các thanh trượt (SeekBar) điều chỉnh âm lượng BGM và SFX riêng biệt.
- **Persistence:** Cài đặt âm lượng lưu vào SharedPreferences.

---

## 14. Yêu cầu Giao diện & Hiệu ứng (UI/UX & Animation)

### FR-UI-01: Immersive Mode
- **Mô tả:** Game phải chạy ở chế độ Full-screen Immersive (ẩn Status Bar và Navigation Bar).
- **Kỹ thuật:** `WindowInsetsControllerCompat.hide(WindowInsetsCompat.Type.systemBars())` + `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`.
- **Lớp cơ sở:** `BaseImmersiveDialogFragment` kế thừa bởi tất cả Dialog Fragment để tự động áp dụng immersive mode.

### FR-UI-02: Button Feedback
- **Mô tả:** Tất cả nút tương tác phải có hiệu ứng nhấn: Scale xuống 0.9f + tối màu nhẹ.
- **Kỹ thuật:** `UIUtils.addGameButtonEffect(view)` áp dụng `OnTouchListener`.

### FR-UI-03: Floating Damage Numbers
- **Mô tả:** Khi nhận/gây sát thương, một TextView hiển thị con số bay lên từ vị trí mục tiêu và mờ dần.
- **Màu sắc:**
  - Sát thương gây ra: **Đỏ** (RED)
  - Hồi phục: **Xanh lá** (GREEN)
  - Sát thương nhận: **Cam** (ORANGE)
- **Animation:** `ObjectAnimator` trên `translationY` (-200dp, 600ms) + `alpha` (1.0 → 0.0).

### FR-UI-04: SlashView — Vẽ Đường chém
- **Mô tả:** `SlashView` là custom `View` vẽ 1-3 đường thẳng ngẫu nhiên lên Canvas để mô phỏng đòn chém.
- **Tham số:** Độ dày, màu sắc (trắng/vàng/đỏ), góc ngẫu nhiên.
- **Vòng đời:** Xuất hiện tức thì → fade-out trong 300ms → `setVisibility(GONE)`.

### FR-UI-05: ClawSlashView — Vẽ Vết cào
- **Mô tả:** `ClawSlashView` vẽ 3 đường song song (vết cào móng vuốt) khi quái vật tấn công.

### FR-UI-06: DeathCrossView — Hiệu ứng Tử trận
- **Mô tả:** `DeathCrossView` vẽ chữ thập đỏ lên ảnh của bên bị tiêu diệt.
- **Animation:** Fade-in (200ms) → giữ (500ms) → fade-out (300ms).

### FR-UI-07: Lottie Animations
- **Mô tả:** Hệ thống sử dụng Lottie cho các animation phức tạp:
  - **Chest Opening:** Animation đập rương trong `ChestRevealDialogFragment`.
  - **Achievement Toast:** Particle effect khi notification hiện lên.

### FR-UI-08: Score Animation (GameOver)
- **Mô tả:** Trong `GameOverFragment`, tổng điểm được animate đếm từ 0 đến giá trị thực.
- **Kỹ thuật:** `ValueAnimator.ofInt(0, finalScore)` với `EaseOutQuad` interpolator trong 2 giây.

### FR-UI-09: Big Message Overlay
- **Mô tả:** `tvBigMessage` trong `GameMainFragment` dùng để hiển thị thông báo lớn mờ dần giữa màn hình (VD: "Level 2 Begins!", "The Cursed Path Awaits...").
- **Animation:** Fade-in (300ms) → giữ (1000ms) → fade-out (500ms).

### FR-UI-10: Door Card Flip Animation
- **Mô tả:** Lá bài Cửa lật với hiệu ứng 3D flip:
  - Phase 1: `rotationY` 0° → 90° (150ms) — ẩn mặt sau.
  - Swap image sang mặt trước của DoorData.
  - Phase 2: `rotationY` 90° → 0° (150ms) — hiện mặt trước.

### FR-UI-11: Environment Background
- **Mô tả:** Khi Environment thay đổi, `playAreaLayout` background được cập nhật với ảnh/tint tương ứng từ `EnvironmentData.imageName`.
- **Animation:** CrossFade giữa background cũ và mới (400ms).

---

## 15. Yêu cầu Phi chức năng (Non-Functional Requirements)

### NFR-01: Hiệu năng (Performance)
- **FPS:** Game phải duy trì ≥ 30 FPS trên thiết bị Android tối thiểu (API 26, RAM 2GB).
- **Memory:** Tránh Memory Leak — tất cả Fragment/Dialog phải giải phóng tài nguyên trong `onDestroyView()`.
- **Load time:** `game_data.json` phải được parse trong ≤ 500ms khi khởi động.

### NFR-02: Độ tin cậy (Reliability)
- **Auto-save:** Game phải tự lưu sau mỗi sự kiện để tránh mất tiến trình nếu app bị crash.
- **Null Safety:** Tất cả truy cập vào `masterData`, `currentPlayer`, `globalDiceWebView` phải có kiểm tra null.

### NFR-03: Khả năng mở rộng (Extensibility)
- **Data-driven:** Thêm nhân vật, quái vật, vật phẩm mới chỉ cần chỉnh sửa `game_data.json`, không cần thay đổi code.
- **Event System:** Thêm sự kiện mới bằng cách tạo Fragment mới và thêm mapping trong `openDoorEvent()`.

### NFR-04: Khả năng bảo trì (Maintainability)
- **Single Responsibility:** Mỗi Fragment chịu trách nhiệm cho 1 loại sự kiện duy nhất.
- **Naming Convention:** Tên class/method phải mô tả rõ chức năng (VD: `triggerGlobalDiceRoll`, `unlockAchievement`).
- **Logging:** Mỗi operation quan trọng có `Log.d(TAG, ...)` kèm giá trị trước/sau (VD: HP, Gold changes).

### NFR-05: Bảo mật (Security)
- **Firebase Rules:** Firestore Security Rules ngăn user đọc/ghi dữ liệu của user khác.
- **Save Data:** Dữ liệu save được encode qua Gson, không lưu thông tin nhạy cảm.

### NFR-06: Trải nghiệm người dùng (UX)
- **Feedback ngay lập tức:** Mọi hành động của người chơi phải nhận được phản hồi trong ≤ 100ms (visual hoặc audio).
- **Không có màn hình trắng:** Khi chuyển Fragment, Transition phải che phủ hoàn toàn bằng Door Animation.
- **Tooltip:** Mọi icon chỉ số phải có Tooltip khi nhấn giữ.

---

## 📎 Phụ lục A: Danh sách Fragment và Chức năng

| Fragment | Chức năng |
|----------|-----------|
| `MenuFragment` | Màn hình chính |
| `CharacterSelectFragment` | Chọn nhân vật & Boss |
| `GameMainFragment` | Bàn chơi chính, HUD, Door Cards |
| `CombatFragment` | Chiến đấu (Normal/Mini-Boss/Boss) |
| `BossIntroFragment` | Giới thiệu Boss với điểm yếu |
| `MerchantFragment` | Mua bán vật phẩm |
| `CampFragment` | Nghỉ ngơi và luyện tập |
| `TreasureFragment` | Mở rương báu |
| `AltarFragment` | Bàn thờ — Pray/Desecrate |
| `ArchangelFragment` | Giảm Curse |
| `ArrowTrapFragment` | Minigame né tên |
| `LabyrinthFragment` | Chọn cửa ngẫu nhiên |
| `ClearingFragment` | Vùng đất an toàn |
| `MushroomGroveFragment` | Risk/Reward nấm |
| `MysticalFountainFragment` | Suối huyền bí |
| `FalseIdolFragment` | Thần tượng giả |
| `InventoryFragment` | Quản lý túi đồ |
| `CardLibraryFragment` | Thư viện thẻ bài |
| `HistoryFragment` | Lịch sử các run |
| `GameOverFragment` | Màn hình kết thúc |
| `ChestRevealDialogFragment` | Animation mở rương |
| `RewardDialogFragment` | Hiển thị phần thưởng |
| `SkillSelectionDialog` | Chọn Skill |
| `DiscardDialogFragment` | Bỏ vật phẩm thừa |
| `OptionsDialogFragment` | Cài đặt âm thanh, Save, Quit |
| `LoginDialogFragment` | Đăng nhập Firebase |
| `TutorialDialogFragment` | Hướng dẫn chơi |

---

## 📎 Phụ lục B: Từ điển Thuật ngữ (Glossary)

| Thuật ngữ | Định nghĩa |
|-----------|------------|
| **Run** | Một ván chơi hoàn chỉnh từ khi chọn nhân vật đến khi Win/Lose |
| **Deck** | Xấp bài (Draw Deck = chưa bốc, Discard Deck = đã dùng) |
| **Door Card** | Lá bài Cửa — xác định sự kiện tiếp theo khi lật |
| **Curse** | Chỉ số lời nguyền, tăng qua các sự kiện, khi = 10 kích hoạt Boss |
| **Fragment** | Màn hình con trong Android Single Activity Architecture |
| **HUD** | Heads-Up Display — thanh thông số nhân vật |
| **Master Data** | Toàn bộ dữ liệu tĩnh từ `game_data.json` (không thay đổi trong run) |
| **Player State** | Trạng thái động của người chơi (thay đổi trong run) |
| **Floor Tiering** | Thuật toán chọn quái phù hợp tầng hầm ngục |
| **Polymorphic Deserialization** | Kỹ thuật Gson xử lý list chứa nhiều loại subclass |
| **Immersive Mode** | Chế độ full-screen ẩn thanh hệ thống |
| **Toast Overlay** | Thông báo Achievement hiện lên trên tất cả UI qua WindowManager |

---

*Tài liệu này được biên soạn dựa trên phân tích source code thực tế của dự án Iron Helm Mobile.*  
*Phiên bản: 1.0.0 | Cập nhật: 2026-04-23*  
*© Iron Helm Mobile Engineering Team*

