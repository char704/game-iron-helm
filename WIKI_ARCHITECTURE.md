# 🏰 Iron Helm Mobile - Senior Technical Wiki & Architecture Report

Tài liệu này cung cấp cái nhìn toàn diện về kiến trúc hệ thống, luồng dữ liệu và các cơ chế kỹ thuật cốt lõi của dự án **Iron Helm Mobile**. Được biên soạn dành cho đội ngũ Senior Developers và Architects.

---

## 📌 Table of Contents
1. [🚀 Architecture Overview](#1-architecture-overview)
2. [📂 Project Structure](#2-project-structure)
3. [🎬 Global Transition System](#3-global-transition-system)
4. [⚔️ Core Game Loop & Combat](#4-core-game-loop--combat)
5. [🏆 Achievement System](#5-achievement-system)
6. [🎁 Reward System](#6-reward-system)
7. [🔥 Save System & Firebase Integration](#7-save-system--firebase-integration)
8. [✨ Juice & Feedback System](#8-juice--feedback-system)

---

## 1. 🚀 Architecture Overview
Dự án áp dụng mô hình **Single-Activity Architecture**, một chuẩn mực trong phát triển Android hiện đại giúp tối ưu hóa việc quản lý tài nguyên và chuyển cảnh.

*   **Host Activity (`MainActivity`):** Đóng vai trò là "Service Locator" và điều phối viên trung tâm. Quản lý các dịch vụ toàn cục như `SoundManager`, ném xúc xắc 3D (`WebView`), và lưu trữ Master Data.
*   **Fragment Navigation:** Sử dụng `FragmentContainerView` để host các màn hình. Các Fragment sự kiện (Combat, Merchant, Altar) được lồng (nested) trong `GameMainFragment`.
*   **Language & UI:** 100% Java Native, giao diện xây dựng trên `ConstraintLayout` linh hoạt, kết hợp với Lottie cho các hiệu ứng phức tạp.

---

## 2. 📂 Project Structure
Dưới đây là sơ đồ cây thư mục chính và vai trò của các package:

```text
app/src/main/java/com/example/ironhelmmobile/
├── 🏛️ Core Architecture
│   ├── MainActivity.java              # Host Activity & Global Controller
│   │   └── Chứa: masterData, currentPlayer, SoundManager, WebView Dice
│   │   └── Methods: initDecks(), saveGame(), loadGame(), handleEndOfDungeon()
│   ├── GameMainFragment.java          # Dungeon Navigation Hub (2-Door System)
│   │   └── Quản lý: HUD, Door Flip Animation, Event Fragment Container
│   │   └── Methods: drawNewDoors(), navigateEvent(), updateHUD()
│   └── GameState.java                 # Memento Pattern cho Save/Load
│       └── Chứa: Player + 14 Decks (Draw/Discard)
│
├── 📊 Data Models & State
│   ├── GameDataModels.java            # POJO Classes cho JSON Mapping
│   │   ├── Card (abstract base)       # Base class với getWeight(), getEquipSlot()
│   │   ├── CharacterData              # HP, Energy, Ration, startingItems[], skills[]
│   │   ├── MonsterData                # HP, baseDamage, weakness, rewardType
│   │   ├── DoorData                   # eff_1, eff_2 (event triggers)
│   │   ├── LootData                   # eff_1, slot, price, weight
│   │   ├── SkillData                  # eff_1, eff_2 (passive abilities)
│   │   ├── PotionData                 # eff_1, slot (combat/consumable)
│   │   ├── BossData                   # Extends MonsterData với weakness icon
│   │   ├── PlotData                   # Story events với choices
│   │   └── EnvironmentData            # Background effects cho mỗi floor
│   └── Player.java                    # Player State Model
│       ├── Stats: HP, Energy, Gold, Ration, Poison, Blessing, Curse, Morality, XP
│       ├── Equipment: head, body, primaryHand, offHand (4 slots)
│       └── Methods: modifyHp(), addToInventory(), hasSkill(), getCurrentWeight()
│
├── ⚔️ Combat & Event Fragments (14 total)
│   ├── CombatFragment.java            # Turn-based Combat Engine
│   │   └── Modes: Normal Monster, Mini-Boss, Final Boss
│   │   └── Features: Dice rolling, Skill activation, Monster AI
│   ├── BossIntroFragment.java         # Boss portrait + weakness display
│   ├── MerchantFragment.java          # Shop với GridView (Buy/Sell)
│   ├── CampFragment.java              # Rest (heal HP) hoặc Train (gain XP)
│   ├── TreasureFragment.java          # Chest với Lottie animation
│   ├── AltarFragment.java             # Blessing vs Curse choice
│   ├── ArchangelFragment.java         # Remove Curse event
│   ├── FalseIdolFragment.java         # Morality choice event
│   ├── MysticalFountainFragment.java  # Random stat boost
│   ├── MushroomGroveFragment.java     # Poison risk/reward
│   ├── LabyrinthFragment.java         # Navigation puzzle
│   ├── ArrowTrapFragment.java         # Dodge minigame
│   ├── ClearingFragment.java          # Plot story events
│   └── GameOverFragment.java          # Win/Loss screen với animated score
│
├── 🎨 Custom UI Components
│   ├── SlashView.java                 # Canvas vẽ đường chém
│   ├── ClawSlashView.java             # 3 đường móng vuốt parallel
│   ├── DeathCrossView.java            # Red cross khi chết
│   ├── SquareFrameLayout.java         # 1:1 aspect ratio container
│   └── BaseImmersiveDialogFragment    # Preserve fullscreen cho Dialog
│
├── 🏆 Managers & Systems
│   ├── AchievementManager.java        # Singleton - 24 Achievements
│   │   └── Methods: unlockAchievement(), checkStatAchievements()
│   │   └── Storage: SharedPreferences với cumulative tracking
│   ├── SoundManager.java              # Dual BGM channels + SoundPool SFX
│   │   ├── envPlayer (persistent)     # Menu/Environment themes
│   │   ├── combatPlayer (temporary)   # Combat/Boss themes
│   │   └── SFX Pool: 30+ sound effects
│   ├── FirebaseManager.java           # Cloud services
│   │   ├── Auth: Email/Password + Anonymous
│   │   ├── Firestore: users/{uid}/profile, results, leaderboard
│   │   └── Methods: saveGameResult(), fetchLeaderboard()
│   └── GsonHelper.java                # Polymorphic Card serialization
│       └── CardAdapter: Thêm "_card_type" field cho deserialize
│
├── 🛠️ Utilities & Helpers
│   ├── UIUtils.java                   # Game feel effects
│   │   └── addGameButtonEffect(): Scale(0.9) + Darken on touch
│   ├── TooltipHelper.java             # Show/hide tooltips
│   ├── GameDialogHelper.java          # Confirm dialogs
│   └── HudAnimationHelper (implicit)  # Animate stat changes
│
├── 📋 Dialogs & Overlays
│   ├── RewardDialogFragment.java      # Loot reveal với scroll view
│   ├── ChestRevealDialogFragment.java # Tap-to-open Lottie animation
│   ├── InventoryFragment.java         # Backpack GridView
│   ├── SkillSelectionDialog.java      # Choose skill reward
│   ├── DiscardDialogFragment.java     # Discard pile viewer
│   ├── OptionsDialogFragment.java     # Settings (Music, SFX, Reset)
│   ├── LoginDialogFragment.java       # Firebase auth
│   └── TutorialDialogFragment.java    # First-time help
│
└── 📦 Adapters & ViewHolders
    ├── InventoryGridAdapter.java      # RecyclerView cho inventory
    ├── AchievementAdapter.java        # Achievement list với grayscale
    ├── SelectionAdapter.java          # Generic card selection
    ├── CardLibraryAdapter.java        # Card encyclopedia
    └── DoorDiscardAdapter.java        # Discard pile cards

📁 Assets (app/src/main/assets/)
├── game_data.json                     # Master data (2000+ lines)
├── dice_3d.html                       # WebView 3D dice với Three.js
├── three.min.js, cannon.min.js        # Physics engine
└── slash_effect.json                  # Lottie animation

📁 Resources (app/src/main/res/)
├── layout/ (40+ XML files)
├── drawable/ (200+ images: cards, icons, backgrounds)
├── raw/ (15+ BGM tracks, 30+ SFX files)
└── anim/ (XML animations)
```

### 🎯 Vai trò Chi tiết của MainActivity

MainActivity không chỉ là Activity host - nó là **State Container** và **Service Provider**:

**Global State Management:**
```java
// 14 Decks (Draw + Discard)
List<DoorData> doorDrawDeck, doorDiscardDeck;
List<MonsterData> monsterDrawDeck, monsterDiscardDeck;
List<LootData> lootDrawDeck, lootDiscardDeck;
List<SkillData> skillDrawDeck, skillDiscardDeck;
List<PotionData> potionDrawDeck, potionDiscardDeck;
List<PlotData> plotDrawDeck, plotDiscardDeck;
List<BossData> bossDrawDeck, bossDiscardDeck;
List<MonsterData> minibossDrawDeck, minibossDiscardDeck;
List<EnvironmentData> environmentDrawDeck, environmentDiscardDeck;

// Current State
Player currentPlayer;
String selectedBossId;
EnvironmentData currentEnvironment;
boolean useEnvironmentSystem;
```

**Service Providers:**
```java
SoundManager soundManager;           // Audio engine
WebView globalDiceWebView;           // 3D dice overlay
DiceResultCallback globalDiceCallback; // Async dice results
```

---

## 3. 🎬 Global Transition System
Hệ thống chuyển cảnh cốt lõi (được gọi là `navigateEvent` trong `GameMainFragment`) sử dụng cơ chế đóng/mở cửa gỗ để che giấu việc thay đổi Fragment.

### 🔄 Luồng hoạt động (Transition Data Flow):
1. **Trigger:** Người chơi chọn một cánh cửa -> `openDoorEvent(doorData)`.
2. **Animation Đóng:** `doorPanelLeft` và `doorPanelRight` trượt vào giữa (400ms).
3. **SFX:** `SoundManager` phát `sfx_door_generic`.
4. **Replace:** Khi cửa đã khít (`DOOR_CLOSE_DURATION`), thực hiện `getChildFragmentManager().replace(...)`.
5. **Animation Mở:** Cửa mở ra đồng thời `eventFragmentContainer` thực hiện hiệu ứng **Scale (0.85 -> 1.0)** và **Fade-in** để tạo chiều sâu.

### 📝 Code Snippet: Transition Logic
```java
// Trong GameMainFragment.java
public void navigateEvent(Fragment newFragment) {
    if (TRANSITION_BLACKLIST.contains(newFragment.getClass())) {
        // Chuyển trực tiếp cho các màn hình Menu/Options
        getChildFragmentManager().beginTransaction().replace(...).commit();
        return;
    }
    // Phát Animation cửa trượt đóng -> Replace Fragment -> Mở cửa
    doorPanelLeft.animate().translationX(-halfWidth).setDuration(400).start();
    doorPanelRight.animate().translationX(halfWidth).setDuration(400).withEndAction(() -> {
        getChildFragmentManager().beginTransaction().replace(...).commit();
        // Mở cửa và Zoom-in Fragment mới
    }).start();
}
```

---

## ⚔️ 4. Core Game Loop & Combat

### 🔄 Vòng lặp Gameplay chính

```
1. GameMainFragment hiển thị 2 Door Cards
   ├─ Hidden (mặt úp): Random event khi flip
   └─ Revealed (mặt ngửa): Biết trước event type

2. Player chọn 1 Door → Flip Animation (3D rotate)
   └─ Đọc doorData.eff_1, eff_2 để xác định event

3. Spawn Event Fragment tương ứng:
   ├─ "skirmish" / "ambush" → CombatFragment
   ├─ "merchant" → MerchantFragment  
   ├─ "camp" → CampFragment
   ├─ "treasure" → TreasureFragment
   ├─ "altar" → AltarFragment
   └─ [10+ event types khác...]

4. Event Resolution
   ├─ Cập nhật Player stats (HP, Gold, Inventory)
   ├─ Discard door card vào doorDiscardDeck
   └─ popEventFragment() → Back to step 1

5. Check End of Dungeon Level
   └─ doorDrawDeck.isEmpty() → handleEndOfDungeon()
       ├─ dungeonLevel++
       ├─ Consume 1 Ration (or -3 HP)
       ├─ Check Curse threshold
       │   ├─ Curse >= 10 → FINAL BOSS
       │   └─ Curse >= 5 → MINI-BOSS (once per run)
       └─ Reshuffle doorDrawDeck từ discard

6. Boss Fight
   ├─ BossIntroFragment (hiển thị portrait + weakness)
   └─ CombatFragment (isBossFight=true)
       ├─ Win → GameOverFragment (Victory)
       └─ Lose → GameOverFragment (Defeat)

7. Game Over
   ├─ Calculate totalScore
   ├─ Save HistoryRecord
   ├─ Firebase sync leaderboard
   ├─ Check Win Achievements
   └─ Return to MenuFragment
```

### 📈 Luồng dữ liệu Combat (Damage Data Flow):

```mermaid
sequenceDiagram
    participant User
    participant MA as MainActivity (Dice)
    participant CF as CombatFragment
    participant P as Player Model
    participant HUD as GameMain HUD
    participant AM as AchievementManager
    
    User->>CF: Click Attack (spend Energy)
    CF->>CF: Validate energy cost
    CF->>MA: triggerGlobalDiceRoll(count, isEnemy=false)
    MA->>MA: Show WebView (VISIBLE)
    MA->>MA: Execute JS: rollDice(count)
    MA-->>User: 3D Dice Animation (Physics)
    User-->>MA: Watch dice settle
    MA->>CF: onDiceResult([3, 5, 2])
    CF->>CF: calculateTotalDamage()
    Note over CF: Apply bonuses: Weapon, Skills, Blessings
    CF->>CF: Animate slash (SlashView)
    CF->>P: Monster.modifyHp(-damage)
    CF->>AM: checkPlayerDamage(damage)
    
    alt Monster Dies
        CF->>CF: playDeathAnimation()
        CF->>P: addGold(monster.lootGold)
        CF->>P: addXp(monster.exp)
        CF->>AM: addMonsterKill(1)
        CF->>CF: Show ChestRevealDialog
    else Monster Survives
        CF->>CF: Monster Turn
        CF->>MA: triggerGlobalDiceRoll(enemyDice, isEnemy=true)
        MA-->>CF: onDiceResult([4, 6])
        CF->>CF: Apply monster damage
        Note over CF: Check player reactions: Shield, Counter Strike
        CF->>P: Player.modifyHp(-finalDamage)
        CF->>HUD: updateHUD() with flash animation
        CF->>AM: checkMonsterDamage(damage)
        
        alt Player Dies
            CF->>CF: GameOverFragment(isWin=false)
        else Combat Continues
            CF->>CF: Reset turn, enable buttons
        end
    end
```

### 👾 Chi tiết Phân nhánh Combat

#### 🔹 Normal Monster Combat (Curse < 5)
```java
// CombatFragment.drawMonsterFromDeck()
1. Check monsterDrawDeck size
2. If empty: Reshuffle discard → draw
3. Remove(0) → currentMonster
4. Calculate bonus stats:
   - HP bonus: (dungeonLevel - 1) * 2
   - Damage bonus: dungeonLevel - 1
   - Door type modifier:
     * "ambush": +2 HP, +1 Damage
     * "skirmish": Normal stats
   - Revealed penalty: -1 HP (player có thời gian chuẩn bị)
```

#### 🔹 Mini-Boss Encounter (Curse >= 5, once per run)
```java
// MainActivity.handleEndOfDungeon()
if (currentCurse >= 5 && minibossDiscardDeck.isEmpty()) {
    // Trigger Mini-Boss
    BossIntroFragment intro = newInstance(0, "MINIBOSS");
    
    // In BossIntroFragment.onEnterBossRoom():
    MonsterData miniBoss = minibossDrawDeck.remove(0);
    minibossDiscardDeck.add(miniBoss); // Mark as used
    
    CombatFragment combat = new CombatFragment();
    combat.isMiniBossFight = true;
    combat.currentMonster = miniBoss;
    
    // Victory: Normal monster rewards (Gold + XP)
    // No game ending - continue to next floor
}
```

#### 🔹 Final Boss Battle (Curse >= 10)
```java
// MainActivity.handleEndOfDungeon()
if (currentCurse >= 10) {
    // Find boss by selectedBossId
    BossData boss = null;
    for (BossData b : bossDrawDeck) {
        if (selectedBossId.equals(b.id)) {
            boss = b;
            break;
        }
    }
    
    // Show BossIntroFragment
    BossIntroFragment intro = newInstance(bossImageRes, selectedBossId);
    
    // In BossIntroFragment → CombatFragment:
    combat.isBossFight = true;
    combat.currentBossData = boss;
    combat.currentMonster = (MonsterData) boss; // Cast for compatibility
    
    // Display weakness icon
    combat.ivWeakness.setImageResource(getWeaknessIcon(boss.weakness));
    
    // Victory: GameOverFragment(isWin=true)
    // Defeat: GameOverFragment(isWin=false)
}
```

### 🎲 Combat Mechanics Chi tiết

#### Energy System
```java
// Player có 3 lựa chọn mỗi turn:
btnEnergy0: Attack with 0 energy (1 dice)
btnEnergy1: Attack with 1 energy (2 dice) ← Standard
btnEnergy2: Attack with 2 energy (3 dice) ← Power attack

// Special: Some skills modify dice count
skill_bloodlust: +1 dice if HP < 50%
skill_focus: Reroll once per turn
```

#### Damage Calculation
```java
int totalDamage = 0;
for (int diceValue : results) {
    totalDamage += diceValue;
}

// Apply weapon bonus
if (player.equipment.primaryHand != null) {
    totalDamage += getWeaponBonus(primaryHand);
}

// Apply two-hand bonus
if (player.equipment.primaryHand == player.equipment.offHand) {
    totalDamage += 2; // Two-hand weapon bonus
}

// Apply skill bonuses
if (player.hasSkill("berserker") && player.currentHp < player.maxHp/2) {
    totalDamage += 3;
}

// Apply blessing
totalDamage += player.blessing;

// Check weakness (Boss only)
if (isBossFight && checkWeakness()) {
    totalDamage = (int)(totalDamage * 1.5); // +50% damage
}
```

#### Monster AI Turn
```java
void monsterTurn() {
    // Check special abilities first
    if ("Undead Archer".equals(monsterName)) {
        ignorePlayerDefense = true; // Bypass armor
    }
    
    if ("Spider".equals(monsterName) && !spiderWebDebuff) {
        spiderWebDebuff = true; // Next attack costs +1 energy
        showMessage("Spider web slows you down!");
        return; // Skip damage this turn
    }
    
    // Roll enemy dice (red color)
    triggerGlobalDiceRoll(enemyDiceCount, true);
    
    // In callback:
    int monsterDamage = calculateEnemyDamage(results);
    
    // Check player reactions
    if (player.hasEquipped("Shield of Draining")) {
        monsterDamage -= 2;
        player.modifyHp(-1); // Drain cost
    }
    
    if (player.hasSkill("Counter Strike") && !hasEnemyAttacked) {
        dealDamageToMonster(3); // Reflect
    }
    
    if (player.hasItem("Garlic") && monsterType.equals("Vampire")) {
        monsterDamage = 0; // Nullify
    }
    
    // Apply defense (if not bypassed)
    if (!ignorePlayerDefense) {
        int defense = calculateDefense(); // Armor + skills
        monsterDamage = Math.max(0, monsterDamage - defense);
    }
    
    player.modifyHp(-monsterDamage);
    animateDamageToPlayer(monsterDamage);
}
```

---

## 🏆 5. Achievement System

Hệ thống thành tựu hoạt động độc lập, tracking mọi hành vi của người chơi qua **Observer Pattern**.

### 🏅 Danh sách 24 Achievements

#### 🥇 Category 1: Victory Conditions (4)
```java
ACH_FIRST_DESCENT      // Win first dungeon run
ACH_UNTOUCHED_VICTORY  // Win with HP = maxHP (flawless)
ACH_LAST_BREATH        // Win with exactly 1 HP
ACH_MINIMALIST         // Win with empty inventory (no items equipped)
```

#### 🗺️ Category 2: Exploration (2)
```java
ACH_DEEP_EXPLORER      // Reach dungeon level >= 6
ACH_GHOST_WALKER       // Avoid combat 10+ times in single run
```

#### ⚔️ Category 3: Combat Mastery (5)
```java
ACH_SLAYER_INITIATE    // Kill 50 enemies (cumulative across all runs)
ACH_OVERKILL           // Kill enemy in single blow (damage >= maxHP)
ACH_BOSS_BREAKER       // Defeat first boss
ACH_HUNTER_OF_LEGENDS  // Defeat 10 unique bosses (cumulative)
ACH_HEAVY_STRIKE       // Deal 10+ damage in single hit
ACH_BRUTAL_IMPACT      // Take 10+ damage from single enemy hit
```

#### 📊 Category 4: Stats Threshold (7)
```java
ACH_TOXIC_BODY         // Have 10+ poison stacks at once
ACH_DIVINE_FAVOR       // Have 10+ blessing stacks at once
ACH_SAINT_PATH         // Reach morality >= +5 in single run
ACH_DARK_PATH          // Reach morality <= -5 in single run
ACH_VITALITY_OVERFLOW  // Reach maxHP >= 40
ACH_ENERGY_SURGE       // Have energy >= 30 at once
ACH_TREASURE_HOARDER   // Have gold >= 50 at once
```

#### 🎒 Category 5: Collection (4)
```java
ACH_FULLY_EQUIPPED     // Equip all 4 slots (head, body, primary, off-hand)
ACH_VALUABLE_FIND      // Obtain item worth 10+ gold
ACH_PACK_RAT           // Have 10+ items in inventory at once
ACH_SKILL_COLLECTOR    // Have 8+ skills simultaneously
```

#### 🏅 Category 6: Meta (2)
```java
ACH_LEGENDARY_SCORE    // Achieve total score >= 200
ACH_COMPLETIONIST      // Unlock all other 24 achievements
```

### 🛠️ Cơ chế kỹ thuật:

#### Singleton Pattern
```java
public class AchievementManager {
    private static AchievementManager instance;
    
    public static AchievementManager getInstance() {
        if (instance == null) {
            instance = new AchievementManager();
        }
        return instance;
    }
    
    // Queue hệ thống để hiển thị tuần tự nhiều toast
    private final Queue<Runnable> toastQueue = new LinkedList<>();
    private boolean isShowingToast = false;
}
```

#### Persistence Layer
```java
// SharedPreferences file: "IronHelmAchievements"

// Boolean achievements (one-time unlock)
prefs.putBoolean("ach_first_descent", true);

// Cumulative tracking
prefs.putInt("TOTAL_MONSTER_KILLS", count); // For Slayer Initiate

// Set tracking (unique bosses)
Set<String> uniqueBosses = new HashSet<>();
uniqueBosses.add("boss_01");
uniqueBosses.add("boss_dragon");
prefs.putStringSet("UNIQUE_BOSS_KILLS", uniqueBosses);

// Per-run tracking (resets on new game)
prefs.putInt("RUN_AVOID_COUNT", avoidCount); // For Ghost Walker
```

#### Unlock Flow
```java
public void unlockAchievement(Context context, String achievementId) {
    // 1. Check if already unlocked
    SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    if (prefs.getBoolean(achievementId, false)) {
        return; // Already unlocked
    }
    
    // 2. Save unlock state
    prefs.edit().putBoolean(achievementId, true).apply();
    Log.d(TAG, "🏆 UNLOCKED: " + achievementId);
    
    // 3. Find achievement data (title, icon)
    String title = "Achievement";
    int iconRes = R.drawable.icon_achievement_1;
    for (AchievementItem item : getAllAchievements(context)) {
        if (item.id.equals(achievementId)) {
            title = item.title;
            iconRes = item.iconRes;
            break;
        }
    }
    
    // 4. Show custom toast overlay
    showAchievementToast(context, title, iconRes);
    
    // 5. Play SFX
    try {
        MainActivity ma = (MainActivity) context;
        ma.soundManager.playSFX("sfx_complete_achievement");
    } catch (Exception ignored) {}
    
    // 6. Check Completionist auto-unlock
    if (!ACH_COMPLETIONIST.equals(achievementId)) {
        checkCompletionist(context);
    }
}
```

#### Auto-Check Completionist
```java
private void checkCompletionist(Context context) {
    SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    if (prefs.getBoolean(ACH_COMPLETIONIST, false)) return;
    
    String[] allIds = { /* 24 achievement IDs */ };
    
    for (String id : allIds) {
        if (!prefs.getBoolean(id, false)) {
            return; // Chưa đủ
        }
    }
    
    // Tất cả 24 đã unlock → Auto unlock Completionist
    unlockAchievement(context, ACH_COMPLETIONIST);
}
```

### 📝 Check Points trong Code

#### GameOverFragment - Win Achievements
```java
if (isWin) {
    AchievementManager.getInstance().checkWinAchievements(context, player, true);
    // → Checks: First Descent, Untouched Victory, Last Breath, Minimalist
}
```

#### CombatFragment - Combat Achievements
```java
// After dealing damage
AchievementManager.getInstance().checkPlayerDamage(
    context, 
    damage, 
    monsterHpBefore, 
    monsterMaxHp
);
// → Checks: Heavy Strike, Overkill

// After taking damage
AchievementManager.getInstance().checkMonsterDamage(context, damage);
// → Checks: Brutal Impact

// After monster dies
AchievementManager.getInstance().addMonsterKill(context, 1);
// → Checks: Slayer Initiate (cumulative)

// Boss victory
AchievementManager.getInstance().addUniqueBossKill(context, bossId);
// → Checks: Boss Breaker, Hunter of Legends
```

#### GameMainFragment / Event Fragments - Stat Achievements
```java
// After any stat change
AchievementManager.getInstance().checkStatAchievements(context, player);
// → Checks: Deep Explorer, Toxic Body, Divine Favor, Saint Path, Dark Path,
//           Vitality Overflow, Energy Surge, Treasure Hoarder, Fully Equipped,
//           Pack Rat, Skill Collector

// After obtaining valuable item
AchievementManager.getInstance().checkValuableItem(context, itemPrice);
// → Checks: Valuable Find

// After avoiding combat (Door event = non-combat)
AchievementManager.getInstance().addCombatAvoid(context);
// → Checks: Ghost Walker
```

#### GameOverFragment - Score Achievement
```java
int totalScore = calculateTotalScore();
AchievementManager.getInstance().checkScoreAchievement(context, totalScore);
// → Checks: Legendary Score
```

### 📝 Code Snippet: Grayscale Logic
```java
// In AchievementAdapter.onBindViewHolder()
if (!item.isUnlocked) {
    // Grayscale filter
    ColorMatrix matrix = new ColorMatrix();
    matrix.setSaturation(0); // 0 = grayscale, 1 = full color
    ColorMatrixColorFilter filter = new ColorMatrixColorFilter(matrix);
    
    holder.ivIcon.setColorFilter(filter);
    holder.ivIcon.setAlpha(0.5f); // Semi-transparent
    
    // Lock icon overlay
    holder.ivLock.setVisibility(View.VISIBLE);
} else {
    holder.ivIcon.setColorFilter(null); // Clear filter
    holder.ivIcon.setAlpha(1.0f);
    holder.ivLock.setVisibility(View.GONE);
}
```

### 🔔 Custom Toast Overlay System

#### Toast Queue Management
```java
private void showAchievementToast(Context context, String title, int iconRes) {
    if (!(context instanceof Activity)) return;
    Activity activity = (Activity) context;
    
    // Enqueue toast (support multiple rapid unlocks)
    toastQueue.add(() -> displayToastOverlay(activity, title, iconRes));
    
    if (!isShowingToast) {
        processNextToast();
    }
}

private void processNextToast() {
    Runnable next = toastQueue.poll();
    if (next != null) {
        isShowingToast = true;
        next.run();
    } else {
        isShowingToast = false;
    }
}
```

#### Toast Animation
```java
private void displayToastOverlay(Activity activity, String title, int iconRes) {
    // 1. Inflate custom layout
    View toastView = LayoutInflater.from(activity)
            .inflate(R.layout.layout_toast_achievement, null);
    
    ImageView ivIcon = toastView.findViewById(R.id.ivAchievementIcon);
    TextView tvTitle = toastView.findViewById(R.id.tvAchievementTitle);
    
    ivIcon.setImageResource(iconRes);
    tvTitle.setText(title);
    
    // 2. Add to Activity's DecorView (topmost layer)
    ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT,
        FrameLayout.LayoutParams.WRAP_CONTENT
    );
    params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
    params.topMargin = 48; // Below status bar
    
    toastView.setLayoutParams(params);
    toastView.setAlpha(0f);
    toastView.setTranslationY(-80f);
    decorView.addView(toastView);
    
    // 3. Animate IN (slide down + fade in)
    toastView.animate()
        .alpha(1f)
        .translationY(0f)
        .setDuration(400)
        .setInterpolator(new DecelerateInterpolator())
        .withEndAction(() -> {
            // 4. Hold for 2 seconds
            toastView.postDelayed(() -> {
                // 5. Animate OUT (slide up + fade out)
                toastView.animate()
                    .alpha(0f)
                    .translationY(-60f)
                    .setDuration(400)
                    .withEndAction(() -> {
                        decorView.removeView(toastView);
                        processNextToast(); // Show next queued toast
                    })
                    .start();
            }, 2000);
        })
        .start();
}
```

### 📡 Luồng dữ liệu Thành tựu:
```
Event Trigger (VD: Monster Death)
    ↓
AchievementManager.addMonsterKill(context, 1)
    ↓
Read SharedPreferences ("TOTAL_MONSTER_KILLS")
    ↓
Increment: totalKills = oldValue + 1
    ↓
Save: prefs.putInt("TOTAL_MONSTER_KILLS", totalKills)
    ↓
Check threshold: if (totalKills >= 50)
    ↓
unlockAchievement(context, ACH_SLAYER_INITIATE)
    ↓
Save unlock: prefs.putBoolean(ACH_SLAYER_INITIATE, true)
    ↓
Show Toast Animation (WindowManager Overlay)
    ↓
Play SFX ("sfx_complete_achievement")
    ↓
Check Completionist (auto-unlock if all 24 done)
```

---

## 🎁 6. Reward System

Hệ thống phần thưởng sử dụng cơ chế "Anticipation" (dự đoán) để tăng hưng phấn cho người chơi.

### 📦 Luồng dữ liệu Reward Flow

```
Combat Victory
    ↓
Determine Rewards (based on monster.rewardType)
    ├─ rewardType 0: 1 Loot + Gold + XP
    ├─ rewardType 1: 1 Loot + 1 Potion + Gold + XP
    ├─ rewardType 2: 2 Loots + Gold + XP
    └─ rewardType 3: 1 Skill + Gold + XP
    ↓
ChestRevealDialogFragment.newInstance(lootCount, potionCount, gold, xp)
    ↓
Player taps chest 4 times (Lottie progress 0→0.25→0.5→0.75→1.0)
    ↓
ChestReveal.dismiss() → Pass rewards to RewardDialogFragment
    ↓
RewardDialogFragment.onCreateView()
    ├─ Draw cards from MainActivity decks
    ├─ Display in HorizontalScrollView
    └─ Show gold icons (repeat gold/10 times)
    ↓
Player clicks "CLAIM REWARDS"
    ├─ Add items to player.inventory
    ├─ Check weight limit
    │   └─ If overweight: Open InventoryFragment (force discard)
    ├─ Add gold & XP to player stats
    └─ Update HUD with animations
    ↓
RewardDialog.dismiss() → popEventFragment() → Back to GameMainFragment
```

### 🎲 Reward Calculation Detail

#### Monster Reward Types
```java
// In GameDataModels.MonsterData
public int rewardType;  // 0-3
public int lootGold;    // Base gold amount
public int exp;         // XP reward

// Reward logic in CombatFragment
private void calculateRewards() {
    int lootCount = 0;
    int potionCount = 0;
    int skillCount = 0;
    
    switch (currentMonster.rewardType) {
        case 0: // Standard
            lootCount = 1;
            break;
        case 1: // Loot + Potion
            lootCount = 1;
            potionCount = 1;
            break;
        case 2: // Double Loot
            lootCount = 2;
            break;
        case 3: // Skill reward
            skillCount = 1;
            break;
    }
    
    // Boss bonus (if applicable)
    if (isBossFight || isMiniBossFight) {
        lootCount += 1;
        potionCount += 1;
    }
    
    int goldAmount = currentMonster.lootGold;
    int xpAmount = currentMonster.exp;
    
    // Skill modifiers
    if (player.hasSkill("Greed")) {
        goldAmount = (int)(goldAmount * 1.5); // +50% gold
    }
    
    showChestRevealDialog(lootCount, potionCount, goldAmount, xpAmount);
}
```

### 🎁 ChestRevealDialogFragment

#### Tap-to-Open Mechanism
```java
public class ChestRevealDialogFragment extends BaseImmersiveDialogFragment {
    private LottieAnimationView lottieChest;
    private TextView tvTapHint;
    private float currentProgress = 0f;
    private static final float PROGRESS_INCREMENT = 0.25f;
    private boolean isOpened = false;
    
    @Override
    public View onCreateView(...) {
        View view = inflater.inflate(R.layout.fragment_chest_reveal, container, false);
        
        lottieChest = view.findViewById(R.id.lottieChest);
        tvTapHint = view.findViewById(R.id.tvTapHint);
        
        lottieChest.setAnimation(R.raw.chest_animation);
        lottieChest.setProgress(0f);
        
        lottieChest.setOnClickListener(v -> onChestTapped());
        
        return view;
    }
    
    private void onChestTapped() {
        if (isOpened) return;
        
        currentProgress += PROGRESS_INCREMENT;
        
        // Animate Lottie progress
        ValueAnimator progressAnim = ValueAnimator.ofFloat(
            lottieChest.getProgress(), 
            currentProgress
        );
        progressAnim.addUpdateListener(anim -> {
            lottieChest.setProgress((Float) anim.getAnimatedValue());
        });
        progressAnim.setDuration(300);
        progressAnim.start();
        
        // SFX
        MainActivity ma = (MainActivity) requireActivity();
        ma.soundManager.playSFX("sfx_chest_tap");
        
        // Update hint
        int tapsRemaining = (int)((1.0f - currentProgress) / PROGRESS_INCREMENT);
        tvTapHint.setText("Tap " + tapsRemaining + " more times!");
        
        if (currentProgress >= 1.0f) {
            isOpened = true;
            tvTapHint.setVisibility(View.GONE);
            ma.soundManager.playSFX("sfx_chest_open");
            
            // Delay before showing rewards
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                dismiss();
                showRewardDialog();
            }, 500);
        }
    }
    
    private void showRewardDialog() {
        RewardDialogFragment rewardDialog = RewardDialogFragment.newInstance(
            lootCount, potionCount, goldAmount, xpAmount, false
        );
        rewardDialog.show(getParentFragmentManager(), "REWARD");
    }
}
```

### 💎 RewardDialogFragment

#### Card Drawing & Display
```java
public class RewardDialogFragment extends BaseImmersiveDialogFragment {
    private int lootCount, potionCount, goldAmount, xpAmount;
    private List<GameDataModels.Card> drawnCards = new ArrayList<>();
    
    @Override
    public View onCreateView(...) {
        View view = inflater.inflate(R.layout.dialog_reward, container, false);
        
        // Draw cards from MainActivity decks
        drawRewardCards();
        
        // Display cards in horizontal scroll
        LinearLayout layoutCards = view.findViewById(R.id.layoutRewardCards);
        for (GameDataModels.Card card : drawnCards) {
            View cardView = createCardView(card);
            layoutCards.addView(cardView);
        }
        
        // Display gold icons
        LinearLayout layoutGold = view.findViewById(R.id.layoutGoldIcons);
        int goldIconCount = Math.min(goldAmount / 10, 10); // Max 10 icons
        for (int i = 0; i < goldIconCount; i++) {
            ImageView ivGold = new ImageView(requireContext());
            ivGold.setImageResource(R.drawable.icon_gold);
            layoutGold.addView(ivGold);
        }
        
        // Display XP icons
        LinearLayout layoutXp = view.findViewById(R.id.layoutXpIcons);
        int xpIconCount = Math.min(xpAmount / 5, 10);
        for (int i = 0; i < xpIconCount; i++) {
            ImageView ivXp = new ImageView(requireContext());
            ivXp.setImageResource(R.drawable.icon_xp);
            layoutXp.addView(ivXp);
        }
        
        TextView tvGold = view.findViewById(R.id.tvGoldAmount);
        tvGold.setText("+" + goldAmount + " Gold");
        
        TextView tvXp = view.findViewById(R.id.tvXpAmount);
        tvXp.setText("+" + xpAmount + " XP");
        
        Button btnClaim = view.findViewById(R.id.btnClaimRewards);
        btnClaim.setOnClickListener(v -> claimRewards());
        
        return view;
    }
    
    private void drawRewardCards() {
        MainActivity ma = (MainActivity) requireActivity();
        
        // Draw Loots
        for (int i = 0; i < lootCount; i++) {
            if (!ma.lootDrawDeck.isEmpty()) {
                GameDataModels.LootData loot = ma.lootDrawDeck.remove(0);
                drawnCards.add(loot);
            } else if (!ma.lootDiscardDeck.isEmpty()) {
                // Reshuffle if draw deck empty
                ma.lootDrawDeck.addAll(ma.lootDiscardDeck);
                ma.lootDiscardDeck.clear();
                Collections.shuffle(ma.lootDrawDeck);
                
                if (!ma.lootDrawDeck.isEmpty()) {
                    drawnCards.add(ma.lootDrawDeck.remove(0));
                }
            }
        }
        
        // Draw Potions
        for (int i = 0; i < potionCount; i++) {
            if (!ma.potionDrawDeck.isEmpty()) {
                GameDataModels.PotionData potion = ma.potionDrawDeck.remove(0);
                drawnCards.add(potion);
            } else if (!ma.potionDiscardDeck.isEmpty()) {
                ma.potionDrawDeck.addAll(ma.potionDiscardDeck);
                ma.potionDiscardDeck.clear();
                Collections.shuffle(ma.potionDrawDeck);
                
                if (!ma.potionDrawDeck.isEmpty()) {
                    drawnCards.add(ma.potionDrawDeck.remove(0));
                }
            }
        }
        
        // Achievement: Check valuable items
        for (GameDataModels.Card card : drawnCards) {
            if (card instanceof GameDataModels.LootData) {
                int price = ((GameDataModels.LootData) card).price;
                AchievementManager.getInstance().checkValuableItem(requireContext(), price);
            }
        }
    }
    
    private void claimRewards() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        // Add cards to inventory
        for (GameDataModels.Card card : drawnCards) {
            player.addToInventory(card);
        }
        
        // Add gold & XP
        player.modifyGold(goldAmount);
        player.modifyXp(xpAmount);
        
        // Check weight limit
        if (player.getCurrentWeight() > player.getMaxWeight()) {
            Toast.makeText(requireContext(), 
                "⚠️ Overweight! Discard items.", 
                Toast.LENGTH_LONG).show();
            
            // Force open inventory to discard
            dismiss();
            
            Fragment parent = getParentFragment();
            if (parent instanceof GameMainFragment) {
                ((GameMainFragment) parent).openInventoryForced();
            }
        } else {
            // Update HUD
            Fragment parent = getParentFragment();
            if (parent instanceof GameMainFragment) {
                ((GameMainFragment) parent).updateHUD();
            }
            
            // SFX
            ma.soundManager.playSFX("sfx_reward_claim");
            
            // Check achievements
            AchievementManager.getInstance().checkStatAchievements(requireContext(), player);
            
            // Dismiss and pop event
            dismiss();
            
            if (parent instanceof GameMainFragment) {
                ((GameMainFragment) parent).popEventWithTransition();
            }
        }
    }
    
    private View createCardView(GameDataModels.Card card) {
        View cardView = getLayoutInflater().inflate(R.layout.item_selection_card, null);
        
        ImageView ivCard = cardView.findViewById(R.id.ivCardImage);
        TextView tvCardName = cardView.findViewById(R.id.tvCardName);
        
        int imageRes = getResId(card.imageName);
        ivCard.setImageResource(imageRes);
        tvCardName.setText(card.name);
        
        // Click to preview
        cardView.setOnClickListener(v -> {
            MainActivity ma = (MainActivity) requireActivity();
            ma.showImagePreviewDialog(imageRes);
        });
        
        return cardView;
    }
}
```

### 🎁 Special Reward: Skill Selection

Khi bốc được Skill reward, người chơi được chọn 1 trong 3 skills ngẫu nhiên:

```java
// In RewardDialogFragment (when skillCount > 0)
private void showSkillSelectionDialog() {
    MainActivity ma = (MainActivity) requireActivity();
    
    // Draw 3 random skills
    List<GameDataModels.SkillData> choices = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
        if (!ma.skillDrawDeck.isEmpty()) {
            choices.add(ma.skillDrawDeck.remove(0));
        }
    }
    
    SkillSelectionDialog dialog = SkillSelectionDialog.newInstance(choices);
    dialog.setOnSkillSelectedListener(selectedSkill -> {
        // Add chosen skill to inventory
        ma.currentPlayer.addToInventory(selectedSkill);
        
        // Return other 2 to discard
        for (GameDataModels.SkillData skill : choices) {
            if (skill != selectedSkill) {
                ma.skillDiscardDeck.add(skill);
            }
        }
        
        // Check achievements
        AchievementManager.getInstance().checkStatAchievements(requireContext(), ma.currentPlayer);
    });
    
    dialog.show(getChildFragmentManager(), "SKILL_SELECT");
}
```

---

## 🔥 7. Save System & Firebase Integration

### 💾 Local Save System (Continue Mode)

Game tự động lưu trạng thái tại các checkpoint quan trọng:
- ✅ Sau mỗi tầng hầm ngục (`handleEndOfDungeon`)
- ✅ Sau mỗi event resolution
- ✅ Khi người chơi thoát về menu

#### GameState Structure
```java
public class GameState {
    // Player state
    public Player currentPlayer;
    
    // All 14 Decks (Draw + Discard)
    public List<DoorData> doorDrawDeck;
    public List<DoorData> doorDiscardDeck;
    public List<MonsterData> monsterDrawDeck;
    public List<MonsterData> monsterDiscardDeck;
    public List<LootData> lootDrawDeck;
    public List<LootData> lootDiscardDeck;
    public List<SkillData> skillDrawDeck;
    public List<SkillData> skillDiscardDeck;
    public List<PotionData> potionDrawDeck;
    public List<PotionData> potionDiscardDeck;
    public List<PlotData> plotDrawDeck;
    public List<PlotData> plotDiscardDeck;
    public List<BossData> bossDrawDeck;
    public List<BossData> bossDiscardDeck;
    public List<MonsterData> minibossDrawDeck;
    public List<MonsterData> minibossDiscardDeck;
    public List<EnvironmentData> environmentDrawDeck;
    public List<EnvironmentData> environmentDiscardDeck;
    
    // Settings
    public boolean useEnvironmentSystem;
}
```

#### Save Process
```java
// MainActivity.saveGame()
public void saveGame() {
    Log.d(TAG, "--- SAVING GAME ---");
    
    // Step 1: Return visible doors to deck
    Fragment currentFrag = getSupportFragmentManager()
        .findFragmentById(R.id.fragment_container);
    if (currentFrag instanceof GameMainFragment) {
        ((GameMainFragment) currentFrag).returnCurrentDoorsToDeck();
    }
    
    // Step 2: Create GameState snapshot
    GameState gameState = new GameState();
    gameState.currentPlayer = currentPlayer;
    gameState.doorDrawDeck = doorDrawDeck;
    gameState.doorDiscardDeck = doorDiscardDeck;
    // ... assign all 14 decks
    gameState.useEnvironmentSystem = useEnvironmentSystem;
    
    // Step 3: Serialize to JSON using GsonHelper
    String json = GsonHelper.getGson().toJson(gameState);
    Log.d(TAG, "GameState JSON length: " + json.length());
    
    // Step 4: Save to SharedPreferences
    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    prefs.edit().putString(SAVE_KEY, json).apply();
    
    Toast.makeText(this, "✅ Game saved!", Toast.LENGTH_SHORT).show();
}
```

#### Load Process
```java
// MainActivity.loadGame()
public boolean loadGame() {
    Log.d(TAG, "--- LOADING GAME ---");
    
    // Step 1: Read JSON from SharedPreferences
    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    String json = prefs.getString(SAVE_KEY, null);
    
    if (json == null || json.isEmpty()) {
        Log.e(TAG, "No save file found!");
        return false;
    }
    
    try {
        // Step 2: Deserialize using GsonHelper
        GameState gameState = GsonHelper.getGson().fromJson(json, GameState.class);
        
        if (gameState == null || gameState.currentPlayer == null) {
            Log.e(TAG, "Corrupted save data!");
            return false;
        }
        
        // Step 3: Restore all state to MainActivity
        currentPlayer = gameState.currentPlayer;
        doorDrawDeck = gameState.doorDrawDeck != null ? gameState.doorDrawDeck : new ArrayList<>();
        doorDiscardDeck = gameState.doorDiscardDeck != null ? gameState.doorDiscardDeck : new ArrayList<>();
        // ... restore all 14 decks
        useEnvironmentSystem = gameState.useEnvironmentSystem;
        
        Log.d(TAG, "✅ Loaded player: " + currentPlayer.getName());
        Log.d(TAG, "✅ Door deck: " + doorDrawDeck.size() + " cards");
        
        Toast.makeText(this, "✅ Game loaded!", Toast.LENGTH_SHORT).show();
        return true;
        
    } catch (Exception e) {
        Log.e(TAG, "Error parsing save data: " + e.getMessage());
        e.printStackTrace();
        return false;
    }
}

public boolean hasSaveData() {
    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    String json = prefs.getString(SAVE_KEY, null);
    return json != null && !json.isEmpty();
}

public void clearSaveGame() {
    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    prefs.edit().remove(SAVE_KEY).apply();
    Log.d(TAG, "✅ Save cleared");
}
```

### 🔄 GsonHelper - Polymorphic Serialization

**Problem:** `List<Card>` chứa nhiều kiểu con (LootData, SkillData, PotionData...). Gson mặc định không biết deserialize abstract class về đúng kiểu con.

**Solution:** Custom TypeAdapter thêm field `_card_type` để phân biệt.

```java
public class GsonHelper {
    private static final String CARD_TYPE_FIELD = "_card_type";
    private static Gson configuredGson;
    
    public static Gson getGson() {
        if (configuredGson == null) {
            configuredGson = new GsonBuilder()
                .registerTypeHierarchyAdapter(GameDataModels.Card.class, new CardAdapter())
                .create();
        }
        return configuredGson;
    }
    
    private static class CardAdapter implements 
            JsonSerializer<GameDataModels.Card>,
            JsonDeserializer<GameDataModels.Card> {
        
        private final Gson rawGson = new Gson(); // No adapter to prevent recursion
        
        @Override
        public JsonElement serialize(GameDataModels.Card src, Type typeOfSrc,
                                     JsonSerializationContext context) {
            // Serialize all fields
            JsonObject json = rawGson.toJsonTree(src, src.getClass()).getAsJsonObject();
            
            // Add type discriminator field
            json.addProperty(CARD_TYPE_FIELD, src.getClass().getSimpleName());
            
            return json;
        }
        
        @Override
        public GameDataModels.Card deserialize(JsonElement json, Type typeOfT,
                                                JsonDeserializationContext context) 
                throws JsonParseException {
            JsonObject obj = json.getAsJsonObject();
            
            if (!obj.has(CARD_TYPE_FIELD)) {
                throw new JsonParseException("Missing '" + CARD_TYPE_FIELD + "' field");
            }
            
            String typeName = obj.get(CARD_TYPE_FIELD).getAsString();
            
            // Map type name to concrete class
            switch (typeName) {
                case "TrappingData": // Backward compatibility
                case "LootData":
                    return rawGson.fromJson(json, GameDataModels.LootData.class);
                case "SkillData":
                    return rawGson.fromJson(json, GameDataModels.SkillData.class);
                case "PotionData":
                    return rawGson.fromJson(json, GameDataModels.PotionData.class);
                case "PlotData":
                    return rawGson.fromJson(json, GameDataModels.PlotData.class);
                case "MonsterData":
                    return rawGson.fromJson(json, GameDataModels.MonsterData.class);
                case "DoorData":
                    return rawGson.fromJson(json, GameDataModels.DoorData.class);
                case "CharacterData":
                    return rawGson.fromJson(json, GameDataModels.CharacterData.class);
                case "BossData":
                    return rawGson.fromJson(json, GameDataModels.BossData.class);
                default:
                    throw new JsonParseException("Unknown Card type: " + typeName);
            }
        }
    }
}
```

**Example JSON Output:**
```json
{
  "currentPlayer": {
    "name": "Knight",
    "currentHp": 15,
    "maxHp": 20,
    "inventory": [
      {
        "_card_type": "LootData",
        "id": "loot_sword",
        "name": "Iron Sword",
        "slot": "Primary hand",
        "weight": 3
      },
      {
        "_card_type": "SkillData",
        "id": "skill_focus",
        "name": "Focus"
      }
    ]
  },
  "doorDrawDeck": [...],
  "lootDrawDeck": [...]
}
```

### ☁️ Firebase Cloud Integration

#### Firestore Structure
```
firestore/
├── users/{uid}/
│   ├── profile (Document)
│   │   ├── displayName: string
│   │   ├── email: string
│   │   ├── totalWins: number
│   │   ├── totalDefeats: number
│   │   ├── highestScore: number
│   │   └── lastPlayed: timestamp
│   │
│   └── results/ (Subcollection)
│       └── {runId} (Document)
│           ├── characterName: string
│           ├── bossName: string
│           ├── dungeonLevel: number
│           ├── isWin: boolean
│           ├── totalScore: number
│           └── timestamp: timestamp
│
└── leaderboard/ (Collection)
    └── {docId} (Document)
        ├── playerName: string
        ├── characterName: string
        ├── bossName: string
        ├── score: number
        ├── timestamp: timestamp
        └── uid: string
```

#### Authentication Flow
```java
// FirebaseManager.java (Singleton)
public class FirebaseManager {
    private static FirebaseManager instance;
    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mFirestore;
    
    public static FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }
    
    private FirebaseManager() {
        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();
    }
    
    // Email/Password login
    public void loginWithEmail(String email, String password, AuthCallback callback) {
        mAuth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(result -> {
                FirebaseUser user = result.getUser();
                callback.onSuccess(user);
            })
            .addOnFailureListener(e -> {
                callback.onFailure(e.getMessage());
            });
    }
    
    // Anonymous login
    public void loginAnonymously(AuthCallback callback) {
        mAuth.signInAnonymously()
            .addOnSuccessListener(result -> {
                callback.onSuccess(result.getUser());
            })
            .addOnFailureListener(e -> {
                callback.onFailure(e.getMessage());
            });
    }
    
    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }
    
    public void signOut() {
        mAuth.signOut();
    }
}
```

#### Save Game Result to Cloud
```java
// Called from GameOverFragment
public void saveGameResult(HistoryRecord record, SaveCallback callback) {
    FirebaseUser user = getCurrentUser();
    if (user == null) {
        callback.onFailure("Not logged in");
        return;
    }
    
    String uid = user.getUid();
    
    // Prepare result document
    Map<String, Object> resultData = new HashMap<>();
    resultData.put("characterName", record.characterName);
    resultData.put("bossName", record.bossName);
    resultData.put("dungeonLevel", record.dungeonLevel);
    resultData.put("isWin", record.isWin);
    resultData.put("totalScore", record.totalScore);
    resultData.put("timestamp", FieldValue.serverTimestamp());
    
    // Save to users/{uid}/results
    mFirestore.collection("users").document(uid)
        .collection("results")
        .add(resultData)
        .addOnSuccessListener(docRef -> {
            Log.d(TAG, "Result saved: " + docRef.getId());
            
            // Update profile stats
            updateProfileStats(uid, record.isWin, record.totalScore);
            
            // Save to global leaderboard (if score > 0)
            if (record.totalScore > 0) {
                saveToLeaderboard(record, uid);
            }
            
            callback.onSuccess();
        })
        .addOnFailureListener(e -> {
            Log.e(TAG, "Error saving result: " + e.getMessage());
            callback.onFailure(e.getMessage());
        });
}

private void updateProfileStats(String uid, boolean isWin, int score) {
    DocumentReference profileRef = mFirestore.collection("users").document(uid).collection("profile").document("data");
    
    Map<String, Object> updates = new HashMap<>();
    if (isWin) {
        updates.put("totalWins", FieldValue.increment(1));
    } else {
        updates.put("totalDefeats", FieldValue.increment(1));
    }
    updates.put("lastPlayed", FieldValue.serverTimestamp());
    
    profileRef.update(updates);
    
    // Update high score if needed
    profileRef.get().addOnSuccessListener(doc -> {
        if (doc.exists()) {
            long currentHigh = doc.getLong("highestScore") != null ? doc.getLong("highestScore") : 0;
            if (score > currentHigh) {
                profileRef.update("highestScore", score);
            }
        }
    });
}

private void saveToLeaderboard(HistoryRecord record, String uid) {
    Map<String, Object> leaderboardEntry = new HashMap<>();
    leaderboardEntry.put("playerName", record.playerName != null ? record.playerName : "Anonymous");
    leaderboardEntry.put("characterName", record.characterName);
    leaderboardEntry.put("bossName", record.bossName);
    leaderboardEntry.put("score", record.totalScore);
    leaderboardEntry.put("timestamp", FieldValue.serverTimestamp());
    leaderboardEntry.put("uid", uid);
    
    mFirestore.collection("leaderboard")
        .add(leaderboardEntry)
        .addOnSuccessListener(docRef -> {
            Log.d(TAG, "✅ Leaderboard entry saved");
        })
        .addOnFailureListener(e -> {
            Log.e(TAG, "❌ Leaderboard save failed: " + e.getMessage());
        });
}
```

#### Fetch Leaderboard
```java
public void fetchLeaderboard(int limit, LeaderboardCallback callback) {
    mFirestore.collection("leaderboard")
        .orderBy("score", Query.Direction.DESCENDING)
        .limit(limit)
        .get()
        .addOnSuccessListener(querySnapshot -> {
            List<LeaderboardEntry> entries = new ArrayList<>();
            
            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                LeaderboardEntry entry = new LeaderboardEntry();
                entry.playerName = doc.getString("playerName");
                entry.characterName = doc.getString("characterName");
                entry.score = doc.getLong("score").intValue();
                entry.timestamp = doc.getDate("timestamp");
                
                entries.add(entry);
            }
            
            callback.onSuccess(entries);
        })
        .addOnFailureListener(e -> {
            callback.onFailure(e.getMessage());
        });
}
```

### 📜 History System (Local)

Game lưu lịch sử tất cả các run (Win/Loss) vào SharedPreferences:

```java
// MainActivity.saveHistoryRecord()
public void saveHistoryRecord(boolean isWin, int totalScore) {
    clearSaveGame(); // Clear current save
    
    if (currentPlayer == null) return;
    
    // Resolve player name
    String playerName = LoginDialogFragment.getPlayerName(this);
    
    // Resolve boss name
    String bossName = selectedBossId;
    for (GameDataModels.BossData b : bossDiscardDeck) {
        if (selectedBossId.equals(b.id)) {
            bossName = b.name;
            break;
        }
    }
    
    // Create record
    HistoryRecord newRecord = new HistoryRecord(
        playerName,
        currentPlayer.getName(),
        bossName,
        currentPlayer.dungeonLevel,
        isWin,
        totalScore
    );
    
    // Load existing history
    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    String historyJson = prefs.getString(HISTORY_KEY, null);
    
    Type type = new TypeToken<List<HistoryRecord>>(){}.getType();
    List<HistoryRecord> historyList;
    
    if (historyJson != null && !historyJson.isEmpty()) {
        historyList = new Gson().fromJson(historyJson, type);
    } else {
        historyList = new ArrayList<>();
    }
    
    // Add new record at top
    historyList.add(0, newRecord);
    
    // Save updated list
    String updatedJson = new Gson().toJson(historyList, type);
    prefs.edit().putString(HISTORY_KEY, updatedJson).apply();
    
    Log.d(TAG, "✅ History saved: " + (isWin ? "WIN" : "LOSS") + " | Score: " + totalScore);
}
```

---

## ✨ 8. Juice & Feedback System

Game "Juice" là các chi tiết nhỏ tạo nên cảm giác phản hồi tức thời và thỏa mãn cho người chơi. Iron Helm đầu tư mạnh vào lĩnh vực này.

### 🎮 UI Touch Feedback

#### UIUtils.addGameButtonEffect()
```java
public static void addGameButtonEffect(View view) {
    view.setOnTouchListener((v, event) -> {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                // Scale down to 90%
                animateScale(v, 0.9f, 100);
                // Apply darken filter
                applyDarkenFilter(v);
                break;
                
            case MotionEvent.ACTION_UP:
                // Scale back to 100%
                animateScale(v, 1.0f, 100);
                // Clear filter
                clearDarkenFilter(v);
                // Trigger click
                v.performClick();
                return true;
                
            case MotionEvent.ACTION_CANCEL:
                animateScale(v, 1.0f, 100);
                clearDarkenFilter(v);
                return true;
        }
        return true;
    });
    
    // Hover effect (for devices with pointer)
    view.setOnHoverListener((v, event) -> {
        switch (event.getAction()) {
            case MotionEvent.ACTION_HOVER_ENTER:
                animateScale(v, 0.95f, 100);
                break;
            case MotionEvent.ACTION_HOVER_EXIT:
                animateScale(v, 1.0f, 100);
                break;
        }
        return false;
    });
}

private static void animateScale(View view, float scale, long duration) {
    view.animate()
        .scaleX(scale)
        .scaleY(scale)
        .setDuration(duration)
        .setInterpolator(new DecelerateInterpolator())
        .start();
}

private static void applyDarkenFilter(View view) {
    if (view instanceof ImageView) {
        ImageView iv = (ImageView) view;
        iv.setColorFilter(Color.rgb(150, 150, 150), PorterDuff.Mode.MULTIPLY);
    }
}
```

### 📊 HUD Animation System

#### HP Change Animation
```java
// In GameMainFragment.updateHUD()
private int lastDisplayedHp = -1;

public void updateHUD() {
    int currentHp = player.getCurrentHp();
    
    if (lastDisplayedHp != -1 && currentHp != lastDisplayedHp) {
        if (currentHp < lastDisplayedHp) {
            // Damage taken - Flash red
            animateHpDecrease();
        } else {
            // Healed - Flash green
            animateHpIncrease();
        }
    }
    
    tvHp.setText(currentHp + "/" + player.getMaxHp());
    pbPlayerHp.setProgress(currentHp);
    pbPlayerHp.setMax(player.getMaxHp());
    
    lastDisplayedHp = currentHp;
}

private void animateHpDecrease() {
    // Flash red
    tvHp.setTextColor(Color.RED);
    
    // Shake animation
    ObjectAnimator shake = ObjectAnimator.ofFloat(tvHp, "translationX", 
        0f, -10f, 10f, -10f, 10f, 0f);
    shake.setDuration(300);
    shake.start();
    
    // Fade back to white
    tvHp.postDelayed(() -> {
        tvHp.setTextColor(Color.WHITE);
    }, 500);
}

private void animateHpIncrease() {
    // Flash green
    tvHp.setTextColor(Color.GREEN);
    
    // Scale bounce
    tvHp.animate()
        .scaleX(1.3f)
        .scaleY(1.3f)
        .setDuration(200)
        .withEndAction(() -> {
            tvHp.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(200)
                .start();
        })
        .start();
    
    // Fade back to white
    tvHp.postDelayed(() -> {
        tvHp.setTextColor(Color.WHITE);
    }, 500);
}
```

#### Gold Change Animation
```java
private int lastDisplayedGold = -1;

private void animateGoldChange() {
    int currentGold = player.getGold();
    
    if (lastDisplayedGold != -1 && currentGold > lastDisplayedGold) {
        // Gold gained - Flash yellow & scale
        tvGold.setTextColor(Color.rgb(255, 215, 0)); // Gold color
        
        tvGold.animate()
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(150)
            .withEndAction(() -> {
                tvGold.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(150)
                    .start();
            })
            .start();
        
        // SFX
        ((MainActivity) requireActivity()).soundManager.playSFX("sfx_coin");
        
        // Fade back
        tvGold.postDelayed(() -> {
            tvGold.setTextColor(Color.WHITE);
        }, 500);
    }
    
    tvGold.setText(String.valueOf(currentGold));
    lastDisplayedGold = currentGold;
}
```

### 🎬 Combat Animations

#### Slash Effect
```java
// SlashView.java - Custom View vẽ lên Canvas
public class SlashView extends View {
    private Paint slashPaint;
    private float startX, startY, endX, endY;
    private boolean isAnimating = false;
    
    public void triggerSlash() {
        // Random slash angle
        Random random = new Random();
        startX = random.nextInt(getWidth());
        startY = random.nextInt(getHeight());
        endX = random.nextInt(getWidth());
        endY = random.nextInt(getHeight());
        
        isAnimating = true;
        invalidate(); // Trigger onDraw()
        
        // Auto-hide after 300ms
        postDelayed(() -> {
            isAnimating = false;
            invalidate();
        }, 300);
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (isAnimating) {
            canvas.drawLine(startX, startY, endX, endY, slashPaint);
        }
    }
}
```

#### Floating Damage Numbers
```java
// In CombatFragment
private void showFloatingDamage(int damage, boolean isPlayer) {
    TextView tvDamage = new TextView(requireContext());
    tvDamage.setText("-" + damage);
    tvDamage.setTextColor(isPlayer ? Color.RED : Color.YELLOW);
    tvDamage.setTextSize(32);
    tvDamage.setTypeface(null, Typeface.BOLD);
    
    // Position above target
    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
        LayoutParams.WRAP_CONTENT,
        LayoutParams.WRAP_CONTENT
    );
    params.gravity = Gravity.CENTER;
    
    ViewGroup container = requireActivity().findViewById(R.id.fragment_container);
    container.addView(tvDamage, params);
    
    // Animate: Float up + Fade out
    tvDamage.animate()
        .translationY(-200f)
        .alpha(0f)
        .setDuration(1000)
        .withEndAction(() -> {
            container.removeView(tvDamage);
        })
        .start();
}
```

#### Screen Shake
```java
// Heavy hit causes screen shake
private void shakeScreen() {
    View rootView = requireView();
    
    ObjectAnimator shakeX = ObjectAnimator.ofFloat(rootView, "translationX",
        0f, -15f, 15f, -15f, 15f, -10f, 10f, 0f);
    shakeX.setDuration(400);
    shakeX.start();
}
```

### 🎵 Sound System Details

#### SoundManager Architecture
```java
public class SoundManager {
    // Dual BGM channels
    private MediaPlayer envPlayer;      // Persistent (Menu, Environment)
    private MediaPlayer combatPlayer;   // Temporary (Combat, Boss)
    
    // SFX pool
    private SoundPool soundPool;
    private Map<String, Integer> sfxMap;
    
    // Preferences
    private SharedPreferences prefs;
    private boolean isMusicEnabled;
    private boolean isSfxEnabled;
    
    public void loadAllSFX() {
        soundPool = new SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_GAME)
                .build())
            .build();
        
        // Load all SFX files
        sfxMap.put("sfx_btn_click", soundPool.load(context, R.raw.sfx_btn_click, 1));
        sfxMap.put("sfx_sword_slash", soundPool.load(context, R.raw.sfx_sword_slash, 1));
        sfxMap.put("sfx_door_open", soundPool.load(context, R.raw.sfx_door_open, 1));
        // ... 30+ more SFX
    }
    
    public void playSFX(String sfxName) {
        if (!isSfxEnabled) return;
        
        Integer soundId = sfxMap.get(sfxName);
        if (soundId != null) {
            soundPool.play(soundId, 1.0f, 1.0f, 0, 0, 1.0f);
        }
    }
    
    public void playEnvironmentBGM(int[] bgmArray) {
        if (!isMusicEnabled) return;
        
        // Stop existing environment music
        if (envPlayer != null) {
            envPlayer.stop();
            envPlayer.release();
        }
        
        // Pick random track from array
        int randomIndex = new Random().nextInt(bgmArray.length);
        int resId = bgmArray[randomIndex];
        
        envPlayer = MediaPlayer.create(context, resId);
        envPlayer.setLooping(true);
        envPlayer.start();
    }
    
    public void playCombatBGM(int[] combatBgmArray) {
        if (!isMusicEnabled) return;
        
        // Pause environment music
        if (envPlayer != null && envPlayer.isPlaying()) {
            envPlayer.pause();
            envWasPlayingBeforeCombat = true;
        }
        
        // Start combat music
        int randomIndex = new Random().nextInt(combatBgmArray.length);
        int resId = combatBgmArray[randomIndex];
        
        combatPlayer = MediaPlayer.create(context, resId);
        combatPlayer.setLooping(true);
        combatPlayer.start();
    }
    
    public void stopCombatBGM() {
        // Release combat player
        if (combatPlayer != null) {
            combatPlayer.stop();
            combatPlayer.release();
            combatPlayer = null;
        }
        
        // Resume environment music
        if (envPlayer != null && envWasPlayingBeforeCombat) {
            envPlayer.start();
            envWasPlayingBeforeCombat = false;
        }
    }
}
```

### 🎲 3D Dice Animation

#### WebView Setup
```java
// MainActivity.onCreate()
globalDiceWebView = findViewById(R.id.globalDiceWebView);
WebSettings ws = globalDiceWebView.getSettings();
ws.setJavaScriptEnabled(true);
ws.setAllowFileAccess(true);
ws.setDomStorageEnabled(true);

globalDiceWebView.setBackgroundColor(Color.TRANSPARENT);

globalDiceWebView.addJavascriptInterface(new Object() {
    @JavascriptInterface
    public void onWebviewReady() {
        runOnUiThread(() -> {
            isGlobal3DReady = true;
            globalDiceWebView.setVisibility(View.GONE);
        });
    }
    
    @JavascriptInterface
    public void onDiceRolled(String resultsCsv) {
        runOnUiThread(() -> {
            if (globalDiceCallback != null) {
                String[] parts = resultsCsv.split(",");
                int[] results = new int[parts.length];
                for (int i = 0; i < parts.length; i++) {
                    results[i] = Integer.parseInt(parts[i].trim());
                }
                globalDiceCallback.onDiceResult(results);
            }
        });
    }
}, "AndroidBridge");

globalDiceWebView.setVisibility(View.INVISIBLE);
globalDiceWebView.loadUrl("file:///android_asset/dice_3d.html");
```

#### Trigger Dice Roll
```java
public void triggerGlobalDiceRoll(int count, DiceResultCallback callback, boolean isEnemy) {
    this.globalDiceCallback = callback;
    
    if (globalDiceWebView != null) {
        globalDiceWebView.bringToFront();
        globalDiceWebView.setTranslationZ(200f);
        globalDiceWebView.setVisibility(View.VISIBLE);
        
        final int n = Math.max(1, Math.min(10, count));
        globalDiceWebView.post(() -> {
            globalDiceWebView.evaluateJavascript(
                "javascript:rollDice(" + n + ", " + isEnemy + ");", 
                null
            );
        });
    }
}
```

### 🎁 Reward Reveal Animation

#### Lottie Chest Opening
```java
// ChestRevealDialogFragment
LottieAnimationView lottieChest;
float currentProgress = 0f;
final float PROGRESS_INCREMENT = 0.25f; // 4 taps to open

lottieChest.setOnClickListener(v -> {
    if (isOpened) return;
    
    currentProgress += PROGRESS_INCREMENT;
    
    // Animate progress
    ValueAnimator animator = ValueAnimator.ofFloat(
        lottieChest.getProgress(), 
        currentProgress
    );
    animator.addUpdateListener(anim -> {
        lottieChest.setProgress((Float) anim.getAnimatedValue());
    });
    animator.setDuration(300);
    animator.start();
    
    // Play tap SFX
    soundManager.playSFX("sfx_chest_tap");
    
    if (currentProgress >= 1.0f) {
        isOpened = true;
        soundManager.playSFX("sfx_chest_open");
        
        // Show reward after delay
        new Handler().postDelayed(() -> {
            dismiss();
            showRewardDialog();
        }, 500);
    }
});
```

### 🏆 Score Count Animation
```java
// GameOverFragment - Animate số điểm từ 0 → totalScore
ValueAnimator scoreAnimator = ValueAnimator.ofInt(0, totalScore);
scoreAnimator.setDuration(1500);
scoreAnimator.setInterpolator(new DecelerateInterpolator());

scoreAnimator.addUpdateListener(animation -> {
    int currentScore = (int) animation.getAnimatedValue();
    tvTotalScore.setText(String.valueOf(currentScore));
});

// SFX tick sound during animation
scoreAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
    private int lastPlayedScore = 0;
    
    @Override
    public void onAnimationUpdate(ValueAnimator animation) {
        int currentScore = (int) animation.getAnimatedValue();
        
        // Play tick every 10 points
        if (currentScore - lastPlayedScore >= 10) {
            soundManager.playSFX("sfx_score_tick");
            lastPlayedScore = currentScore;
        }
    }
});

scoreAnimator.start();
```

### 🎨 Door Flip Animation
```java
// GameMainFragment - 3D flip effect
private void flipDoorCard(ImageView doorImage, DoorData doorData) {
    // Front-to-back rotation
    ObjectAnimator flipOut = ObjectAnimator.ofFloat(doorImage, "rotationY", 0f, 90f);
    flipOut.setDuration(200);
    
    flipOut.addListener(new AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd(Animator animation) {
            // Change image at 90 degrees (invisible)
            int revealedImageRes = getResId(doorData.imageName);
            doorImage.setImageResource(revealedImageRes);
            
            // Back-to-front rotation
            ObjectAnimator flipIn = ObjectAnimator.ofFloat(doorImage, "rotationY", 90f, 0f);
            flipIn.setDuration(200);
            flipIn.start();
        }
    });
    
    flipOut.start();
    soundManager.playSFX("sfx_card_flip");
}
```

---

## 🌍 9. Environment System

Hệ thống Environment tạo ra sự đa dạng cho mỗi tầng hầm ngục bằng cách áp dụng passive effects và thay đổi giao diện.

### 🎨 Environment Mechanics

#### Flow
```
Start new dungeon level
    ↓
Check useEnvironmentSystem flag
    ↓ (if enabled)
MainActivity.drawEnvironmentForNewLevel()
    ↓
Check environmentDrawDeck.isEmpty()
    ├─ If empty: Reshuffle from discard
    └─ Draw 1 EnvironmentData
    ↓
Set MainActivity.currentEnvironment
    ↓
Apply immediate effects (if any)
    ↓
GameMainFragment.updateEnvironmentUI()
    ├─ Change background image
    ├─ Apply color tint to playArea
    └─ Update tooltip icon
```

#### Environment Data Model
```java
public static class EnvironmentData extends Card {
    @SerializedName("id")
    public String id;               // "environment_01"
    
    @SerializedName("name")
    public String name;             // "The Sanctum"
    
    @SerializedName("image_name")
    public String imageName;        // "bg_sanctum"
    
    @SerializedName("eff_1")
    public String eff1;             // Effect description
    
    @SerializedName("background_tint")
    public String backgroundTint;   // "#FFAA5500" (hex color)
}
```

#### Draw Environment
```java
// MainActivity.drawEnvironmentForNewLevel()
public void drawEnvironmentForNewLevel() {
    // Reshuffle if needed
    if (environmentDrawDeck.isEmpty()) {
        if (!environmentDiscardDeck.isEmpty()) {
            environmentDrawDeck.addAll(environmentDiscardDeck);
            environmentDiscardDeck.clear();
            Collections.shuffle(environmentDrawDeck);
            Log.d(TAG, "♻️ Reshuffled Environment deck");
        } else {
            Log.w(TAG, "⚠️ No environments available!");
            return;
        }
    }
    
    // Draw first card
    currentEnvironment = environmentDrawDeck.remove(0);
    Log.d(TAG, "🌍 Drew Environment: " + currentEnvironment.name);
    
    // Apply immediate effects
    if (currentPlayer != null) {
        if ("environment_01".equals(currentEnvironment.id)) {
            // The Sanctum: +1 Blessing immediately
            currentPlayer.modifyBlessing(1);
            Log.d(TAG, "✨ The Sanctum: +1 Blessing");
            Toast.makeText(this, "✨ The Sanctum: +1 Blessing!", Toast.LENGTH_SHORT).show();
            
        } else if ("environment_09".equals(currentEnvironment.id)) {
            // The Watch: +1 Curse immediately
            currentPlayer.modifyCurse(1);
            Log.d(TAG, "💀 The Watch: +1 Curse");
            Toast.makeText(this, "💀 The Watch: +1 Curse!", Toast.LENGTH_SHORT).show();
        }
    }
}

// Discard current environment before drawing new
public void discardCurrentEnvironment() {
    if (currentEnvironment != null) {
        environmentDiscardDeck.add(currentEnvironment);
        Log.d(TAG, "📤 Discarded Environment: " + currentEnvironment.name);
        currentEnvironment = null;
    }
}
```

#### Update UI
```java
// GameMainFragment.updateEnvironmentUI()
public void updateEnvironmentUI() {
    MainActivity ma = (MainActivity) requireActivity();
    
    if (ma.currentEnvironment == null) {
        imgEnvironmentBack.setVisibility(View.GONE);
        playAreaLayout.setBackgroundColor(Color.parseColor("#2B1F1F")); // Default
        return;
    }
    
    // Show background image
    imgEnvironmentBack.setVisibility(View.VISIBLE);
    int bgRes = getResId(ma.currentEnvironment.imageName);
    if (bgRes != 0) {
        imgEnvironmentBack.setImageResource(bgRes);
    }
    
    // Apply color tint
    if (ma.currentEnvironment.backgroundTint != null) {
        try {
            int tintColor = Color.parseColor(ma.currentEnvironment.backgroundTint);
            playAreaLayout.setBackgroundColor(tintColor);
        } catch (Exception e) {
            Log.e(TAG, "Invalid tint color: " + ma.currentEnvironment.backgroundTint);
        }
    }
    
    // Tooltip for environment effect
    ivEnvironmentIcon.setOnClickListener(v -> {
        showTooltip(v, ma.currentEnvironment.name + "\n" + ma.currentEnvironment.eff1);
    });
}
```

### 📋 List of Environments (Examples)

1. **The Sanctum** - +1 Blessing khi bắt đầu tầng
2. **Dark Forest** - Tất cả quái +1 HP
3. **Lava Cavern** - Player takes 1 damage mỗi combat turn
4. **Ice Halls** - Energy costs +1
5. **Blessed Chamber** - Healing effects x2
6. **Cursed Tomb** - All loot items -1 price
7. **Mushroom Grove** - Potion effects +50%
8. **Crystal Cave** - XP rewards +2
9. **The Watch** - +1 Curse khi bắt đầu tầng
10. **Ancient Library** - Skill rewards more common

---

## 🎪 10. Event Fragments Deep-dive

Có 14 loại Event Fragment khác nhau, mỗi loại có mechanics riêng biệt.

### ⚔️ CombatFragment
Đã mô tả chi tiết ở Section 4.

### 🛒 MerchantFragment

#### Mechanics
- Hiển thị 6 items ngẫu nhiên từ lootDrawDeck
- Player có thể **Buy** (spend Gold) hoặc **Sell** inventory items
- Mỗi item có price (hiển thị ở góc)

```java
public class MerchantFragment extends Fragment {
    private List<GameDataModels.LootData> merchantStock = new ArrayList<>();
    
    @Override
    public void onViewCreated(...) {
        // Draw 6 random loots for sale
        MainActivity ma = (MainActivity) requireActivity();
        
        for (int i = 0; i < 6 && !ma.lootDrawDeck.isEmpty(); i++) {
            merchantStock.add(ma.lootDrawDeck.remove(0));
        }
        
        // Display in GridView
        MerchantGridAdapter adapter = new MerchantGridAdapter(merchantStock);
        gridView.setAdapter(adapter);
        
        adapter.setOnItemClickListener((item, position) -> {
            showBuyDialog(item);
        });
        
        btnSell.setOnClickListener(v -> {
            openInventoryForSell();
        });
    }
    
    private void showBuyDialog(GameDataModels.LootData item) {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        if (player.getGold() < item.price) {
            Toast.makeText(requireContext(), "Not enough gold!", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Confirm purchase
        new AlertDialog.Builder(requireContext())
            .setTitle("Buy " + item.name + "?")
            .setMessage("Price: " + item.price + " gold")
            .setPositiveButton("BUY", (dialog, which) -> {
                player.modifyGold(-item.price);
                player.addToInventory(item);
                merchantStock.remove(item);
                
                // Don't return to deck
                Toast.makeText(requireContext(), "Purchased!", Toast.LENGTH_SHORT).show();
                
                updateDisplay();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
```

### ⛺ CampFragment

#### Mechanics
Player chọn 1 trong 2 hành động:
- **REST:** Heal HP (amount based on Ration count)
- **TRAIN:** Gain XP

```java
public class CampFragment extends Fragment {
    
    @Override
    public void onViewCreated(...) {
        btnRest.setOnClickListener(v -> performRest());
        btnTrain.setOnClickListener(v -> performTrain());
    }
    
    private void performRest() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        // Heal amount = 3 + (Ration count)
        int healAmount = 3 + player.getRation();
        
        player.modifyHp(healAmount);
        
        ma.soundManager.playSFX("sfx_heal");
        Toast.makeText(requireContext(), 
            "💚 Rested! +" + healAmount + " HP", 
            Toast.LENGTH_SHORT).show();
        
        // Resolve event
        resolveAndPop();
    }
    
    private void performTrain() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        int xpGain = 5;
        player.modifyXp(xpGain);
        
        Toast.makeText(requireContext(), 
            "📚 Trained! +" + xpGain + " XP", 
            Toast.LENGTH_SHORT).show();
        
        resolveAndPop();
    }
    
    private void resolveAndPop() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).popEventWithTransition();
        }
    }
}
```

### 💎 TreasureFragment

#### Mechanics
- Player clicks chest → ChestRevealDialog → RewardDialog
- No combat required
- Fixed rewards based on dungeon level

```java
public class TreasureFragment extends Fragment {
    
    @Override
    public void onViewCreated(...) {
        imgChest.setOnClickListener(v -> openChest());
    }
    
    private void openChest() {
        MainActivity ma = (MainActivity) requireActivity();
        
        // Calculate treasure rewards
        int lootCount = 1;
        int potionCount = 0;
        int goldAmount = 10 + (ma.currentPlayer.dungeonLevel * 5);
        int xpAmount = 3;
        
        // Random bonus
        Random random = new Random();
        if (random.nextBoolean()) {
            potionCount = 1;
        }
        
        // Show chest reveal
        ChestRevealDialogFragment chestDialog = 
            ChestRevealDialogFragment.newInstance(
                lootCount, potionCount, goldAmount, xpAmount, true
            );
        
        chestDialog.show(getChildFragmentManager(), "CHEST");
    }
}
```

### ⛪ AltarFragment

#### Mechanics
Player chọn 1 trong 2:
- **PRAY:** +1 Blessing, +1 Morality
- **DESECRATE:** +1 Curse, -1 Morality, gain Gold

```java
public class AltarFragment extends Fragment {
    
    @Override
    public void onViewCreated(...) {
        btnPray.setOnClickListener(v -> performPray());
        btnDesecrate.setOnClickListener(v -> performDesecrate());
    }
    
    private void performPray() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        player.modifyBlessing(1);
        player.modifyMorality(1);
        
        ma.soundManager.playSFX("sfx_pray");
        Toast.makeText(requireContext(), 
            "✨ Blessed! +1 Blessing, +1 Morality", 
            Toast.LENGTH_SHORT).show();
        
        AchievementManager.getInstance().checkStatAchievements(requireContext(), player);
        resolveAndPop();
    }
    
    private void performDesecrate() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        player.modifyCurse(1);
        player.modifyMorality(-1);
        player.modifyGold(15);
        
        ma.soundManager.playSFX("sfx_curse");
        Toast.makeText(requireContext(), 
            "💀 Desecrated! +1 Curse, -1 Morality, +15 Gold", 
            Toast.LENGTH_SHORT).show();
        
        AchievementManager.getInstance().checkStatAchievements(requireContext(), player);
        resolveAndPop();
    }
}
```

### 😇 ArchangelFragment

#### Mechanics
- Remove all Curse (cost: 10 Gold per Curse)
- +1 Morality

```java
public class ArchangelFragment extends Fragment {
    
    private void performCleansing() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        int curseCount = player.getCurse();
        int totalCost = curseCount * 10;
        
        if (player.getGold() < totalCost) {
            Toast.makeText(requireContext(), 
                "Not enough gold! Need " + totalCost, 
                Toast.LENGTH_SHORT).show();
            return;
        }
        
        player.modifyGold(-totalCost);
        player.setCurse(0); // Remove all curse
        player.modifyMorality(1);
        
        Toast.makeText(requireContext(), 
            "😇 Cleansed! All Curse removed", 
            Toast.LENGTH_LONG).show();
        
        resolveAndPop();
    }
}
```

### 🍄 MushroomGroveFragment

#### Mechanics
Player ăn nấm ngẫu nhiên:
- 50% chance: +5 HP
- 50% chance: +3 Poison

```java
public class MushroomGroveFragment extends Fragment {
    
    private void eatMushroom() {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        Random random = new Random();
        
        if (random.nextBoolean()) {
            // Good mushroom
            player.modifyHp(5);
            Toast.makeText(requireContext(), 
                "🍄 Delicious! +5 HP", 
                Toast.LENGTH_SHORT).show();
        } else {
            // Poisonous
            player.modifyPoison(3);
            Toast.makeText(requireContext(), 
                "☠️ Poisonous! +3 Poison", 
                Toast.LENGTH_SHORT).show();
        }
        
        AchievementManager.getInstance().checkStatAchievements(requireContext(), player);
        resolveAndPop();
    }
}
```

### 🎯 ArrowTrapFragment

#### Mechanics
Player rolls dice để dodge:
- Roll >= 4: No damage
- Roll < 4: Take damage

```java
public class ArrowTrapFragment extends Fragment {
    
    private void attemptDodge() {
        MainActivity ma = (MainActivity) requireActivity();
        
        ma.triggerGlobalDiceRoll(1, results -> {
            ma.hideGlobalDice();
            
            int roll = results[0];
            Player player = ma.currentPlayer;
            
            if (roll >= 4) {
                Toast.makeText(requireContext(), 
                    "🎯 Dodged! (Rolled " + roll + ")", 
                    Toast.LENGTH_SHORT).show();
            } else {
                int damage = 5;
                player.modifyHp(-damage);
                Toast.makeText(requireContext(), 
                    "💔 Hit! -" + damage + " HP (Rolled " + roll + ")", 
                    Toast.LENGTH_LONG).show();
            }
            
            resolveAndPop();
        });
    }
}
```

### 🌀 LabyrinthFragment

#### Mechanics
Player chọn 1 trong 3 cửa:
- 1 cửa: Safe exit
- 2 cửa: Traps (lose HP or gain Curse)

```java
public class LabyrinthFragment extends Fragment {
    private int safeDoorIndex; // Randomized
    
    @Override
    public void onViewCreated(...) {
        Random random = new Random();
        safeDoorIndex = random.nextInt(3); // 0, 1, or 2
        
        btnDoor1.setOnClickListener(v -> chooseDoor(0));
        btnDoor2.setOnClickListener(v -> chooseDoor(1));
        btnDoor3.setOnClickListener(v -> chooseDoor(2));
    }
    
    private void chooseDoor(int index) {
        MainActivity ma = (MainActivity) requireActivity();
        Player player = ma.currentPlayer;
        
        if (index == safeDoorIndex) {
            Toast.makeText(requireContext(), 
                "✅ Safe exit!", 
                Toast.LENGTH_SHORT).show();
        } else {
            // Trap
            if (new Random().nextBoolean()) {
                player.modifyHp(-3);
                Toast.makeText(requireContext(), 
                    "⚠️ Spike trap! -3 HP", 
                    Toast.LENGTH_SHORT).show();
            } else {
                player.modifyCurse(1);
                Toast.makeText(requireContext(), 
                    "💀 Cursed door! +1 Curse", 
                    Toast.LENGTH_SHORT).show();
            }
        }
        
        resolveAndPop();
    }
}
```

---

## 🎯 11. Best Practices & Design Patterns

### 📐 Architecture Patterns Used

#### 1. **Single Activity Architecture**
- ✅ **Benefits:** Dễ quản lý lifecycle, shared ViewModel, smooth transitions
- ✅ **Implementation:** MainActivity + Fragment navigation
- ❌ **Trade-off:** Fragment complexity tăng

#### 2. **Singleton Pattern**
```java
// Used in:
- AchievementManager.getInstance()
- FirebaseManager.getInstance()
- SoundManager (via MainActivity reference)

// Pros: Global access, single source of truth
// Cons: Testing difficulty, tight coupling
```

#### 3. **Observer Pattern**
```java
// AchievementManager observes game events
CombatFragment.onMonsterDeath() 
    → AchievementManager.addMonsterKill()
    → Check thresholds
    → Unlock if met
```

#### 4. **State Pattern**
```java
// Player state encapsulation
Player {
    currentHp, maxHp, energy, gold...
    inventory, equipment
    modifyHp(), addToInventory()...
}

// Game state for save/load
GameState {
    Player + all Decks
}
```

#### 5. **Strategy Pattern**
```java
// Different combat strategies based on monster type
if (monster.name.equals("Undead Archer")) {
    ignorePlayerDefense = true;
}

if (monster.name.equals("Spider")) {
    spiderWebDebuff = true;
}
```

#### 6. **Memento Pattern**
```java
// Save/Load system
saveGame() → Create GameState memento → Serialize to JSON
loadGame() → Deserialize JSON → Restore GameState
```

### 🛡️ Code Quality Practices

#### Null Safety
```java
// Always check isAdded() before Fragment operations
if (!isAdded()) return;

// Null-safe player access
MainActivity ma = (MainActivity) requireActivity();
if (ma.currentPlayer == null) {
    Log.e(TAG, "Player is null!");
    return;
}
```

#### Resource Management
```java
// Clean up in onDestroy()
@Override
protected void onDestroy() {
    super.onDestroy();
    
    // Release MediaPlayers
    if (soundManager != null) {
        soundManager.releaseAll();
    }
    
    // Clear Handlers to prevent memory leaks
    handler.removeCallbacksAndMessages(null);
    
    // Release WebView
    if (globalDiceWebView != null) {
        globalDiceWebView.destroy();
    }
}
```

#### Immersive Mode Preservation
```java
// BaseImmersiveDialogFragment for all dialogs
public class BaseImmersiveDialogFragment extends DialogFragment {
    
    @Override
    public void onResume() {
        super.onResume();
        
        // Re-apply immersive mode when dialog shows
        MainActivity ma = (MainActivity) requireActivity();
        ma.hideSystemUI();
        
        // Preserve in dialog window
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            WindowInsetsControllerCompat controller = 
                new WindowInsetsControllerCompat(dialog.getWindow(), dialog.getWindow().getDecorView());
            controller.hide(WindowInsetsCompat.Type.systemBars());
        }
    }
}
```

### 🎨 UI/UX Principles

#### 1. **Feedback on Every Action**
```java
// Button press: Scale animation + Darken effect
UIUtils.addGameButtonEffect(button);

// Stat change: Flash color + Shake/Bounce
animateHpChange(oldHp, newHp);

// Combat damage: Floating numbers + Screen shake
showFloatingDamage(damage, isPlayer);
```

#### 2. **Animation Sequencing**
```java
// Use Handler.postDelayed() for timing
handler.postDelayed(() -> {
    // Next animation step
}, DELAY_MS);

// Use AnimatorListener for chaining
animator.addListener(new AnimatorListenerAdapter() {
    @Override
    public void onAnimationEnd(Animator animation) {
        // Start next animation
    }
});
```

#### 3. **Sound Design**
```java
// Every significant action has SFX
soundManager.playSFX("sfx_btn_click");    // UI interactions
soundManager.playSFX("sfx_sword_slash");  // Combat actions
soundManager.playSFX("sfx_coin");         // Rewards
soundManager.playSFX("sfx_achievement"); // Milestones
```

#### 4. **Progressive Disclosure**
```java
// Don't show everything at once
// ChestReveal (anticipation) → RewardDialog (reveal)
// BossIntro → CombatFragment
// Tutorial tooltips on first encounter
```

---

## 📊 12. Summary & Conclusion

### 🎯 Key Achievements

Iron Helm Mobile là một dự án game Android phức tạp với kiến trúc được thiết kế cẩn thận:

✅ **Single Activity** với Fragment navigation  
✅ **14 Decks** quản lý bằng Draw/Discard pattern  
✅ **24 Achievements** với comprehensive tracking system  
✅ **Firebase** integration cho leaderboard & cloud save  
✅ **Custom animations** và juice effects everywhere  
✅ **Polymorphic serialization** cho robust save system  
✅ **Environment system** với passive effects  
✅ **Boss progression** với Curse mechanics  
✅ **14+ Event types** với unique mechanics  
✅ **Global 3D Dice** system với WebView + Three.js  

### 📚 Technical Glossary

| Term | Definition |
|------|------------|
| **Deck** | Danh sách các card (Door, Monster, Loot...) được shuffle và draw theo thứ tự |
| **Draw Deck** | Xấp bài chưa dùng, draw từ trên xuống |
| **Discard Deck** | Xấp bài đã dùng, reshuffle khi draw deck hết |
| **Event Fragment** | Fragment hiển thị 1 encounter (Combat, Merchant, Camp...) |
| **Curse** | Điểm nguyền rủa, tích lũy để trigger Boss fight |
| **Blessing** | Buff tăng damage, giảm khi dùng |
| **Morality** | Thước đo hành vi thiện/ác của player |
| **Environment** | Hiệu ứng môi trường áp dụng cho cả tầng hầm ngục |
| **Weight** | Trọng lượng item, giới hạn inventory capacity |
| **Juice** | Các hiệu ứng UI/Animation tăng cảm giác phản hồi |

---

**📅 Document Version:** 2.0 (Senior Technical Edition)  
**👨‍💻 Technical Lead:** Iron Helm Development Team  
**📱 Platform:** Android (Java + XML)  
**🎮 Genre:** Dungeon Crawler Card Game  
**📊 Complexity:** Senior Level Architecture  
**📍 Last Updated:** April 22, 2026  

---

**Senior Software Architect & Technical Lead**  
*Iron Helm Mobile Engineering Team*  

**Happy Coding! 🚀**

