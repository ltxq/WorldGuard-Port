# Flag Audit + TH/ENG Builds Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** แก้ให้การเช็ค Flag ของม็อดตรงกับ WorldGuard 7.0.9 บน Bukkit (พร้อม unit test และโหมด log การตัดสิน flag), เพิ่ม flag ที่ยังไม่มีผล และ build ออกมา 2 ไฟล์ `WorldGuard-Port-TH.jar` / `WorldGuard-Port-ENG.jar`

**Architecture:** ย้าย "กฎการตัดสิน flag" ทั้งหมดไปไว้ในแพ็กเกจ `com.sk89q.worldguard.mod.flag` ที่ใช้แค่ type ของ worldguard-core (ไม่แตะคลาส Minecraft) จึงเทสด้วย JUnit ได้โดยไม่เปิดเกม mixin/event เหลือหน้าที่แค่แปลงของ Minecraft เป็น `ProtectedAction` แล้วเรียก `FlagGate` จุดเดียว ซึ่งเป็นที่เดียวที่ส่งข้อความห้ามและเขียน debug log ภาษาถูกเลือกตอน build: jar แต่ละตัวมีไฟล์ภาษาเดียวและไฟล์ `worldguard-build.properties` ที่บอก locale

**Tech Stack:** Java 17, Fabric Loom 1.7, Minecraft 1.20.1 (Mojang mappings + Parchment), worldguard-core 7.0.9, WorldEdit 7.2.15, JUnit 5, GitHub Actions

**Spec:** ไม่มีเอกสาร spec แยก ข้อกำหนดมาจากคำตอบของผู้ใช้ในแชทวันที่ 2026-12-21 และสรุปไว้ครบใน Global Constraints ด้านล่าง ฐานโค้ดคือ `https://github.com/ltxq/WorldGuard-Port` commit `de47b34`

## Global Constraints

- Minecraft `1.20.1`, Fabric Loader `>=0.15.11`, Fabric API `0.92.2+1.20.1`, worldguard-core `7.0.9`, WorldEdit `7.2.15`, Java `17` ห้ามเปลี่ยนเวอร์ชันเหล่านี้
- Build บน Windows: `$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"; .\gradlew.bat build` (รีโปไม่มี `gradlew` แบบ unix)
- ผลลัพธ์ build ต้องมี 2 ไฟล์ชื่อนี้เป๊ะ: `build/libs/WorldGuard-Port-TH.jar` และ `build/libs/WorldGuard-Port-ENG.jar`
- jar TH แสดงข้อความภาษาไทยกับผู้เล่นทุกคน ไม่ขึ้นกับภาษาที่ตั้งในเกม; jar ENG แสดงอังกฤษกับทุกคน
- ภาษาที่ดูแลมีแค่ `th_th` และ `en_us`; ลบ `es_es`, `es_mx`, `es_cl`, `es_ar`, `pt_br`
- รุ่น TH แปลข้อความที่ใช้บ่อยของ worldguard-core (ผลคำสั่ง `/rg`) ข้อความที่ไม่อยู่ในตารางแปลแสดงอังกฤษตามเดิม
- พฤติกรรม flag ยึด WorldGuard 7.0.9 บน Bukkit เป็นหลัก ที่ต่างไปต้องมีเหตุผลเขียนไว้ใน `docs/flags.md`
- ทุก mixin ใหม่ใช้ `defaultRequire: 1` ตามเดิม (ถ้า target ไม่ตรงกับ 1.20.1 เซิร์ฟต้องเปิดไม่ขึ้น ไม่ใช่เงียบ) และทดสอบด้วย `runServer` ซึ่งเปิด `-Dworldguard.mixinAudit=true` อยู่แล้ว
- ห้ามเพิ่ม dependency ที่ต้อง ship ใน jar; dependency ใหม่ได้เฉพาะ `testImplementation`
- คลาสใน `com.sk89q.worldguard.mod.flag` (ยกเว้น `FlagGate`), `LangBundle`, `CoreMessageTranslator`, `FlagSuggestions` ห้าม import อะไรจาก `net.minecraft.*`

## Review Focus

1. **ตีมอนสเตอร์ในเขตคนอื่น**: คนที่ไม่ใช่สมาชิกต้องฆ่า zombie/creeper/ค้างคาวในเขตได้ แม้ interact จะเปลี่ยนไปเช็คสมาชิก → เทสใน Task 5 (`hostileTargetIsNotProtected`)
2. **พื้นที่ว่าง (ไม่มี region)**: ทุกคนทุบ/วาง/เปิดหีบได้เหมือนเดิม → เทสใน Task 1 (`wildernessAllowsStranger`)
3. **`block-break allow` ในเขต**: ตอนนี้คนนอกยังทุบไม่ได้เพราะม็อดใช้ `testState(BUILD, BLOCK_BREAK)` หลังแก้ต้องทุบได้ ขณะที่ `deny` ต้องกันสมาชิกด้วย → เทสใน Task 1
4. **ผู้เล่นที่ตั้งเกมเป็นภาษาอื่น (เช่น `ja_jp`) บน jar TH** ต้องเห็นไทย, คอนโซลบน jar TH ได้ข้อความของม็อดเป็นไทย → เทสใน Task 2 (`bundleIgnoresClientLocale` ระดับ `LangBundle`) และเช็คมือใน Task 10
5. **ชื่อ region ที่มีอักขระพิเศษ** (`a.b`, `$x`, `\`) ในข้อความที่แปล ต้องไม่ทำให้ตัวแปลพังหรือแทนผิด → เทสใน Task 9 (`regionNameWithRegexCharsIsKeptLiterally`)

---

## File Structure

| ไฟล์ | หน้าที่ |
|---|---|
| `src/main/java/com/sk89q/worldguard/mod/flag/ProtectedAction.java` (ใหม่) | enum การกระทำของผู้เล่น → ชนิดการเช็ค + flag + คีย์ข้อความ |
| `src/main/java/com/sk89q/worldguard/mod/flag/FlagDecision.java` (ใหม่) | record ผลการตัดสิน (อนุญาตไหม เพราะอะไร) |
| `src/main/java/com/sk89q/worldguard/mod/flag/FlagRules.java` (ใหม่) | กฎล้วน: ตัดสินจาก `ApplicableRegionSet` + `RegionAssociable` |
| `src/main/java/com/sk89q/worldguard/mod/flag/FlagDebug.java` (ใหม่) | เปิด/ปิด และจัดรูปแบบบรรทัด log ของการตัดสิน |
| `src/main/java/com/sk89q/worldguard/mod/flag/FlagGate.java` (ใหม่) | glue กับ Minecraft: bypass, query, ข้อความห้าม, log |
| `src/main/java/com/sk89q/worldguard/mod/LangBundle.java` (ใหม่) | โหลดไฟล์ภาษาเดียว, `get(key, args)` |
| `src/main/java/com/sk89q/worldguard/mod/CoreMessageTranslator.java` (ใหม่) | แปลข้อความของ worldguard-core ตามตาราง |
| `src/main/java/com/sk89q/worldguard/mod/FlagSuggestions.java` (ใหม่) | ค่าที่ใช้ tab-complete ของ flag แต่ละชนิด |
| `src/main/resources/lang/core_th_th.json` (ใหม่) | ตารางแปลข้อความ worldguard-core |
| `src/main/resources/worldguard-build.properties` (ใหม่, สร้างตอน build) | `language=th_th` หรือ `language=en_us` |
| `src/test/java/com/sk89q/worldguard/mod/...` (ใหม่) | unit test ทั้งหมด |
| `docs/flags.md` (ใหม่) | ตาราง flag → hook → กฎ → สถานะ |
| `.github/workflows/build.yml`, `.github/workflows/release.yml` (ใหม่) | CI และ release 2 ไฟล์ |
| `build.gradle` | JUnit, งานสร้าง jar 2 ภาษา |
| `WorldGuardLang.java`, `CommonWorldGuardEvents.java`, `WorldGuardModCommon.java`, `ModPlayer.java`, mixin ที่เกี่ยวข้อง | ต่อเข้ากับของใหม่ |
| ลบ: `LanguageHolder.java`, `lang/es_*.json`, `lang/pt_br.json` | |

---

### Task 1: กฎการตัดสิน flag แบบเทสได้ (`FlagRules`)

**Files:**
- Modify: `build.gradle`
- Create: `src/main/java/com/sk89q/worldguard/mod/flag/ProtectedAction.java`
- Create: `src/main/java/com/sk89q/worldguard/mod/flag/FlagDecision.java`
- Create: `src/main/java/com/sk89q/worldguard/mod/flag/FlagRules.java`
- Test: `src/test/java/com/sk89q/worldguard/mod/flag/FlagRulesTest.java`

**Interfaces:**
- Consumes: worldguard-core `ApplicableRegionSet#queryState(RegionAssociable, StateFlag...)`, `StateFlag.combine/denyToNone/test`
- Produces:
  - `enum ProtectedAction` กับ `public Check check()`, `public @Nullable String whatKey()`, `public StateFlag[] flags()`; `enum ProtectedAction.Check { BUILD, STATE }`
  - `record FlagDecision(ProtectedAction action, boolean allowed, String reason, @Nullable StateFlag.State buildState, @Nullable StateFlag.State flagState)`
  - `FlagRules.decide(ApplicableRegionSet set, @Nullable RegionAssociable subject, ProtectedAction action, boolean bypass) -> FlagDecision`
  - `FlagRules.testBuild(ApplicableRegionSet set, @Nullable RegionAssociable subject, StateFlag... flags) -> boolean`

ค่าของ enum (ตามลำดับนี้) อิง `RegionProtectionListener` ของ WorldGuard 7.0.9 บน Bukkit:

| ค่า | Check | flags | whatKey |
|---|---|---|---|
| `BLOCK_BREAK` | BUILD | `BLOCK_BREAK` | `break` |
| `BLOCK_PLACE` | BUILD | `BLOCK_PLACE` | `build` |
| `USE_CONTAINER` | BUILD | `INTERACT, CHEST_ACCESS` | `open` |
| `USE_BED` | BUILD | `INTERACT, SLEEP` | `sleep` |
| `USE_RESPAWN_ANCHOR` | BUILD | `INTERACT, RESPAWN_ANCHORS` | `anchor` |
| `USE_TNT` | BUILD | `INTERACT, TNT` | `tnt` |
| `USE_ANVIL` | BUILD | `INTERACT, USE_ANVIL` | `interact` |
| `USE_BLOCK` | BUILD | `INTERACT, USE` | `interact` |
| `INTERACT_BLOCK` | BUILD | `INTERACT` | `interact` |
| `USE_DRIPLEAF` | BUILD | `USE_DRIPLEAF` | `null` |
| `LIGHTER` | BUILD | `BLOCK_PLACE, LIGHTER` | `lighter` |
| `PLACE_VEHICLE` | BUILD | `PLACE_VEHICLE` | `vehicle_place` |
| `PLACE_ENTITY` | BUILD | (ไม่มี) | `entity_place` |
| `RIDE` | BUILD | `RIDE, INTERACT` | `ride` |
| `ROTATE_ITEM_FRAME` | BUILD | `INTERACT, ITEM_FRAME_ROTATE` | `interact` |
| `INTERACT_ENTITY` | BUILD | `INTERACT` | `interact` |
| `DESTROY_VEHICLE` | BUILD | `DESTROY_VEHICLE` | `vehicle_destroy` |
| `DESTROY_PAINTING` | BUILD | `ENTITY_PAINTING_DESTROY` | `painting_destroy` |
| `DESTROY_ITEM_FRAME` | BUILD | `ENTITY_ITEM_FRAME_DESTROY` | `itemframe_destroy` |
| `DAMAGE_ANIMAL` | BUILD | `DAMAGE_ANIMALS` | `damage_animals` |
| `DAMAGE_OTHER_ENTITY` | BUILD | `INTERACT` | `interact` |
| `PISTON_MOVE` | BUILD | `PISTONS` | `null` |
| `ITEM_DROP` | STATE | `ITEM_DROP` | `item_drop` |
| `ITEM_PICKUP` | STATE | `ITEM_PICKUP` | `null` |
| `POTION_SPLASH` | STATE | `POTION_SPLASH` | `potion_splash` |
| `ENDERPEARL` | STATE | `ENDERPEARL` | `enderpearl` |
| `CHORUS_TELEPORT` | STATE | `CHORUS_TELEPORT` | `chorus` |
| `SEND_CHAT` | STATE | `SEND_CHAT` | `chat` |

กฎของ `decide` (ค่า `reason` เป็นสตริงตามนี้เป๊ะ):
- `bypass == true` → allowed, `"bypass"`
- STATE: `flagState = set.queryState(subject, flags)`; `DENY` → denied `"flag-deny"`; อย่างอื่น → allowed `"default-allow"`
- BUILD ไม่มี flag: `buildState = queryState(BUILD)`; allowed เมื่อ `== ALLOW`, reason `"build-allow"` / `"build-deny"`
- BUILD มี flag: `buildState = queryState(BUILD)`, `flagState = queryState(flags)`; allowed = `StateFlag.test(StateFlag.combine(StateFlag.denyToNone(buildState), flagState))` (เท่ากับ `RegionQuery.testBuild` ของ 7.0.9 ซึ่งตรวจจาก bytecode แล้ว); reason: `flagState == DENY` → `"flag-deny"`, `flagState == ALLOW` → `"flag-allow"`, ไม่งั้น `"build-allow"` / `"build-deny"`
- `testBuild(set, subject, flags...)` ใช้สูตรเดียวกัน (ไม่มี flag → `queryState(BUILD) == ALLOW`) ไว้ให้ explosion/mixin ที่ flag เปลี่ยนตามสถานการณ์เรียกตรง

- [ ] **Step 1: เพิ่ม JUnit ใน `build.gradle`**

```groovy
dependencies {
    testImplementation "org.junit.jupiter:junit-jupiter:5.10.2"
    testRuntimeOnly "org.junit.platform:junit-platform-launcher"
}
test { useJUnitPlatform() }
```

- [ ] **Step 2: เขียนเทสที่ fail** ใน `FlagRulesTest` ใช้ fixture:

```java
ProtectedCuboidRegion home = new ProtectedCuboidRegion("home", BlockVector3.at(0,0,0), BlockVector3.at(10,10,10));
ApplicableRegionSet inHome = new RegionResultSet(List.of(home), null);
ApplicableRegionSet wilderness = new RegionResultSet(List.<ProtectedRegion>of(), null);
RegionAssociable member = Associables.constant(Association.MEMBER);
RegionAssociable stranger = Associables.constant(Association.NON_MEMBER);
```

เทส (ชื่อ → assertion):
- `strangerCannotOpenChestByDefault`: `decide(inHome, stranger, USE_CONTAINER, false)` → `allowed()==false`, `reason()=="build-deny"`
- `memberCanOpenChestByDefault`: member → `true`, `"build-allow"`
- `chestAccessAllowLetsStranger`: `home.setFlag(Flags.CHEST_ACCESS, State.ALLOW)` → stranger `true`, `"flag-allow"`
- `blockBreakAllowLetsStranger`: `BLOCK_BREAK` + `setFlag(BLOCK_BREAK, ALLOW)` → stranger `true`
- `blockBreakDenyStopsMember`: `setFlag(BLOCK_BREAK, DENY)` → member `false`, `"flag-deny"`
- `wildernessAllowsStranger`: `decide(wilderness, stranger, BLOCK_BREAK, false).allowed()==true` และเหมือนกันกับ `USE_CONTAINER`, `PLACE_ENTITY`
- `globalDenyAppliesInWilderness`: `GlobalProtectedRegion g = new GlobalProtectedRegion("__global__"); g.setFlag(Flags.ITEM_DROP, DENY);` set = `new RegionResultSet(List.of(), g)` → `ITEM_DROP` stranger `false`
- `itemDropAllowedByDefault`: `decide(inHome, stranger, ITEM_DROP, false)` → `true`, `"default-allow"`
- `itemDropDenyStopsMember`: `setFlag(ITEM_DROP, DENY)` → member `false`, `"flag-deny"`
- `bypassAlwaysAllows`: `setFlag(BLOCK_BREAK, DENY)`, bypass `true` → `true`, `"bypass"`
- `placeEntityNeedsMembership`: `PLACE_ENTITY` → member `true`, stranger `false`
- `everyActionHasFlagsOrIsPlaceEntity`: สำหรับทุกค่า `values()` ยกเว้น `PLACE_ENTITY` → `flags().length > 0`

- [ ] **Step 3: รันเทสให้เห็นว่า fail**

Run: `.\gradlew.bat test --tests "com.sk89q.worldguard.mod.flag.FlagRulesTest"`
Expected: FAIL ด้วย compile error `cannot find symbol ... FlagRules`

- [ ] **Step 4: เขียน `ProtectedAction`, `FlagDecision`, `FlagRules`** ตามตารางและกฎข้างบน (`FlagRules` เป็น `final` class, constructor `private`)

- [ ] **Step 5: รันเทสให้ผ่าน**

Run: `.\gradlew.bat test --tests "com.sk89q.worldguard.mod.flag.FlagRulesTest"`
Expected: PASS ทั้ง 12 เทส ถ้า `wildernessAllowsStranger` fail ให้หยุดและดูว่า `FlagValueCalculator` ของ 7.0.9 คืนอะไรเมื่อไม่มี region (อย่าแก้เทสให้ผ่าน)

- [ ] **Step 6: Commit**

```bash
git add build.gradle src/main/java/com/sk89q/worldguard/mod/flag src/test
git commit -m "Add testable flag rules matching WorldGuard 7.0.9 build semantics"
```

---

### Task 2: ภาษาเดียวต่อ jar (`LangBundle`)

**Files:**
- Create: `src/main/java/com/sk89q/worldguard/mod/LangBundle.java`
- Modify: `src/main/java/com/sk89q/worldguard/mod/WorldGuardLang.java`
- Modify: `src/main/java/com/sk89q/worldguard/mod/mixin/ServerPlayerMixin.java` (ลบ `implements LanguageHolder`, field `worldguard$language`, `worldguard$rememberLanguage`, `worldguard$getLanguage`)
- Delete: `src/main/java/com/sk89q/worldguard/mod/LanguageHolder.java`, `src/main/resources/lang/es_es.json`, `es_mx.json`, `es_cl.json`, `es_ar.json`, `pt_br.json`
- Modify: `src/main/resources/lang/en_us.json`, `th_th.json`
- Test: `src/test/java/com/sk89q/worldguard/mod/LangBundleTest.java`

**Interfaces:**
- Produces:
  - `LangBundle.load(String locale) -> LangBundle` (อ่าน `/lang/<locale>.json` จาก classpath; ไม่เจอ → bundle ว่าง)
  - `LangBundle.buildLocale() -> String` อ่าน `/worldguard-build.properties` คีย์ `language`; ไม่มีไฟล์ → ค่าจาก `System.getProperty("worldguard.lang", "en_us")`
  - `LangBundle#get(String key, Object... args) -> String` (ไม่มีคีย์ → คืน key; มี args → `String.format`)
  - `LangBundle#keys() -> Set<String>`
  - `WorldGuardLang.get(ServerPlayer player, String key, Object... args)` คงลายเซ็นเดิม แต่ไม่ดู `player` แล้ว (ใช้ bundle ของ `buildLocale()` ที่โหลดครั้งเดียว)

คีย์ใหม่ที่ต้องเพิ่มทั้ง `en_us.json` และ `th_th.json` (ใช้ใน Task 4–7):

| key | en_us | th_th |
|---|---|---|
| `what.open` | `open that here` | `เปิดสิ่งนี้ที่นี่` |
| `what.sleep` | `sleep here` | `นอนที่นี่` |
| `what.anchor` | `use respawn anchors here` | `ใช้ respawn anchor ที่นี่` |
| `what.tnt` | `use TNT here` | `ใช้ TNT ที่นี่` |
| `what.potion_splash` | `throw potions here` | `ปาน้ำยาที่นี่` |
| `what.enderpearl` | `use ender pearls here` | `ใช้ไข่มุกเอนเดอร์ที่นี่` |
| `what.chorus` | `teleport with chorus fruit here` | `วาร์ปด้วยผลคอรัสที่นี่` |
| `what.chat` | `chat here` | `แชทที่นี่` |
| `flagdebug.on` | `§aFlag debug logging is ON (see server log).` | `§aเปิดการ log การตัดสิน flag แล้ว (ดูใน log ของเซิร์ฟ)` |
| `flagdebug.off` | `§eFlag debug logging is OFF.` | `§eปิดการ log การตัดสิน flag แล้ว` |
| `flagdebug.usage` | `§cUsage: /wg flagdebug <on\|off>` | `§cวิธีใช้: /wg flagdebug <on\|off>` |

- [ ] **Step 1: เขียนเทสที่ fail** ใน `LangBundleTest`:
  - `thaiAndEnglishHaveSameKeys`: `load("th_th").keys()` equals `load("en_us").keys()`
  - `placeholderCountsMatch`: ทุก key จำนวน `%s` ใน th เท่ากับใน en
  - `formatsArgs`: `load("en_us").get("deny.default", "build here")` == `"§cYou don't have permission to build here."`
  - `missingKeyReturnsKey`: `get("no.such.key")` == `"no.such.key"`
  - `bundleIgnoresClientLocale`: `System.setProperty("worldguard.lang","th_th")` แล้ว `LangBundle.load(LangBundle.buildLocale()).get("what.break")` == `"ทุบบล็อกที่นี่"` (clear property ใน `@AfterEach`)
  - `onlyThaiAndEnglishShipped`: `LangBundle.class.getResource("/lang/es_es.json") == null` และ `pt_br.json` ก็ null

- [ ] **Step 2: รันเทสให้ fail** — Run: `.\gradlew.bat test --tests "*LangBundleTest"` Expected: FAIL (`LangBundle` ไม่มี)
- [ ] **Step 3: เขียน `LangBundle`, ย้าย `WorldGuardLang` ให้ delegate, ลบไฟล์/โค้ดภาษาอื่นและ `LanguageHolder`, เพิ่มคีย์ตามตาราง** (Gson ตามที่ใช้อยู่เดิม)
- [ ] **Step 4: รันเทสให้ผ่าน และ build ได้** — Run: `.\gradlew.bat test build` Expected: BUILD SUCCESSFUL
- [ ] **Step 5: Commit** — `git commit -am "Pick one language per build; keep only th_th and en_us"` (อย่าลืม `git add` ไฟล์ใหม่ และ `git rm` ไฟล์ที่ลบ)

---

### Task 3: `FlagGate` จุดเดียว + โหมด log การตัดสิน flag

**Files:**
- Create: `src/main/java/com/sk89q/worldguard/mod/flag/FlagDebug.java`
- Create: `src/main/java/com/sk89q/worldguard/mod/flag/FlagGate.java`
- Modify: `src/main/java/com/sk89q/worldguard/mod/WorldGuardModCommon.java` (`executeCommand`)
- Modify: `src/main/java/com/sk89q/worldguard/fabric/FabricWorldGuardMod.java` (อ่าน system property ตอนเริ่ม)
- Modify: `build.gradle` (`loom.runs.server` เพิ่ม `vmArg "-Dworldguard.flagDebug=false"` เพื่อให้รู้ว่ามีตัวเลือกนี้)
- Test: `src/test/java/com/sk89q/worldguard/mod/flag/FlagDebugTest.java`

**Interfaces:**
- Consumes: `FlagRules.decide`, `FlagDecision`, `ProtectedAction` (Task 1); `CommonWorldGuardEvents.tellDenyMessage(ServerPlayer, Location, LocalPlayer, String)` (มีอยู่แล้ว)
- Produces:
  - `FlagDebug.isEnabled() -> boolean`, `FlagDebug.setEnabled(boolean)`; ค่าเริ่มจาก `Boolean.getBoolean("worldguard.flagDebug")`
  - `FlagDebug.format(String actor, String world, int x, int y, int z, List<String> regionIds, FlagDecision d) -> String`
  - `FlagDebug.log(...)` เหมือน `format` แต่เขียนด้วย logger `"WorldGuard"` ระดับ INFO เมื่อ enabled
  - `FlagGate.check(ServerPlayer player, Level level, BlockPos pos, ProtectedAction action) -> boolean` : adapter null หรือ client side → `true`; ไม่งั้น adapt player, `hasBypass`, `query.getApplicableRegions(loc)`, `FlagRules.decide`, `FlagDebug.log`, ถ้า denied และ `whatKey != null` → `tellDenyMessage`
  - `FlagGate.check(ServerPlayer player, Level level, BlockPos pos, RegionAssociable subjectOverride, ProtectedAction action) -> boolean` สำหรับ piston (ไม่มีผู้เล่น: `player` เป็น null, ไม่ส่งข้อความ, bypass=false)

รูปแบบบรรทัด log (เป๊ะ):
`[FlagDebug] <actor> <ACTION> @ <world> <x>,<y>,<z> regions=[<id,id>] build=<state|none> flag=<state|none> -> <ALLOW|DENY> (<reason>)`

- [ ] **Step 1: เทสที่ fail** — `formatsDenyLine`: `FlagDebug.format("Steve","world",1,64,-2,List.of("home","__global__"), new FlagDecision(USE_CONTAINER,false,"build-deny",State.DENY,null))` == `"[FlagDebug] Steve USE_CONTAINER @ world 1,64,-2 regions=[home,__global__] build=DENY flag=none -> DENY (build-deny)"`; `disabledByDefault`: `FlagDebug.isEnabled()==false` เมื่อไม่ได้ตั้ง property
- [ ] **Step 2: รันให้ fail** — `.\gradlew.bat test --tests "*FlagDebugTest"` Expected: FAIL
- [ ] **Step 3: เขียน `FlagDebug`, `FlagGate`**
- [ ] **Step 4: เพิ่ม `/wg flagdebug on|off`** ใน `WorldGuardModCommon.executeCommand` ก่อนส่งให้ `CommandsManager`: ถ้า `commandName` เป็น `worldguard` และ `args[0]` เป็น `flagdebug` → ต้องมีสิทธิ์ `worldguard.flagdebug` (ใช้ `actor.hasPermission`; ไม่มี → `command.no_permission`), `on`/`off` → `FlagDebug.setEnabled` และตอบ `flagdebug.on`/`flagdebug.off`, อย่างอื่น → `flagdebug.usage`; return ไม่ส่งต่อ core เพิ่ม `"flagdebug"` ใน subcommands ของ tab-complete `worldguard`
- [ ] **Step 5: รันเทส + build** — `.\gradlew.bat test build` Expected: BUILD SUCCESSFUL
- [ ] **Step 6: Commit** — `git commit -m "Add FlagGate and /wg flagdebug decision logging"`

---

### Task 4: ต่อ block interaction เข้า `FlagGate`

**Files:**
- Modify: `src/main/java/com/sk89q/worldguard/mod/mixin/ServerPlayerGameModeMixin.java`
- Create: `docs/flags.md`

**Interfaces:**
- Consumes: `FlagGate.check(ServerPlayer, Level, BlockPos, ProtectedAction)` (Task 3), `ProtectedAction` (Task 1)

การ map (แทนที่ `testState(...)`/`interactFlags` ทั้งหมดใน mixin นี้):
- `destroyBlock` → `BLOCK_BREAK` (blacklist เช็คก่อนเหมือนเดิม)
- `useItemOn` เป้าหมายเป็นบล็อกที่มี container (`level.getBlockEntity(pos) instanceof Container` หรือ `MenuProvider` ของ block entity) → `USE_CONTAINER`; `BedBlock` → `USE_BED`; `RespawnAnchorBlock` → `USE_RESPAWN_ANCHOR`; `TntBlock` → `USE_TNT`; `AnvilBlock` → `USE_ANVIL`; `DoorBlock`/`TrapDoorBlock`/`FenceGateBlock`/`ButtonBlock`/`LeverBlock`/`PressurePlateBlock` → `USE_BLOCK`; อื่น ๆ ที่เปิดเมนูหรือเปลี่ยนสถานะ → `INTERACT_BLOCK` (เงื่อนไข "บล็อกไหนนับเป็น interact" คงตามโค้ดเดิม เปลี่ยนแค่ action ที่ส่ง)
- จุดไฟ (flint and steel/fire charge) → `LIGHTER` ที่ตำแหน่งวาง
- วาง boat/minecart → `PLACE_VEHICLE`; วาง armor stand/item frame/painting → `PLACE_ENTITY`; วางบล็อก → `BLOCK_PLACE`
- ลบ `CommonWorldGuardEvents.tellDenyMessage` ที่เรียกซ้ำใน mixin (FlagGate ส่งให้แล้ว)

- [ ] **Step 1: แก้ mixin ตามการ map ข้างบน**
- [ ] **Step 2: build** — `.\gradlew.bat build` Expected: BUILD SUCCESSFUL
- [ ] **Step 3: ทดสอบในเซิร์ฟ dev** — `.\gradlew.bat runServer` แล้วใช้ Carpet (`/player Bob spawn`) ตามแบบที่ README ทำ: สร้าง region `home`, `/wg flagdebug on`, ให้ Bob (ไม่ใช่สมาชิก, ไม่ใช่ OP) เปิดหีบ/กดประตู/นอนเตียง/ทุบ/วาง ใน `home` → ทุกอย่างโดนห้ามและ log ขึ้น `-> DENY (build-deny)`; `/rg addmember home Bob` แล้วทำซ้ำ → `-> ALLOW (build-allow)`; `/rg flag home chest-access allow` + `/rg removemember home Bob` → เปิดหีบได้ `(flag-allow)`; `/rg flag home block-break allow` → Bob ทุบได้
Expected: ผลตรงตามที่บรรยาย และไม่มี mixin error ตอนเปิดเซิร์ฟ
- [ ] **Step 4: เขียน `docs/flags.md`** ตารางคอลัมน์ `flag | hook (คลาส#เมธอด) | กฎ (BUILD/STATE + flags) | ตรงกับ Bukkit? | หมายเหตุ` ใส่ทุก flag ใน Task 1 และ flag ที่เช็คผ่าน `queryState` อยู่แล้ว; แถวที่ตั้งใจต่างจาก Bukkit (`HopperBlockEntityMixin` ใช้ `CHEST_ACCESS`, dismount ใน `EntityMixin`, `pvp` ใช้ STATE) ระบุเหตุผล
- [ ] **Step 5: Commit** — `git commit -am "Route block interactions through FlagGate (membership-aware like Bukkit)"` + `git add docs/flags.md`

---

### Task 5: ต่อ entity, explosion และ piston

**Files:**
- Modify: `src/main/java/com/sk89q/worldguard/mod/CommonWorldGuardEvents.java` (`canDamage`, `onInteractEntity`, `canDropItem`, `canPickupItem`)
- Modify: `src/main/java/com/sk89q/worldguard/mod/mixin/ExplosionMixin.java`
- Modify: `src/main/java/com/sk89q/worldguard/mod/mixin/PistonBaseBlockMixin.java`
- Create: `src/main/java/com/sk89q/worldguard/mod/flag/EntityKind.java`
- Test: `src/test/java/com/sk89q/worldguard/mod/flag/FlagRulesTest.java` (เพิ่ม), `src/test/java/com/sk89q/worldguard/mod/flag/EntityKindTest.java`

**Interfaces:**
- Consumes: `FlagGate`, `FlagRules.testBuild`, `ProtectedAction`
- Produces:
  - `enum EntityKind { HOSTILE, AMBIENT, ANIMAL, VEHICLE, PAINTING, ITEM_FRAME, OTHER }`
  - `EntityKind.damageAction(EntityKind kind) -> @Nullable ProtectedAction` : `HOSTILE`,`AMBIENT` → `null` (ไม่ป้องกัน), `ANIMAL` → `DAMAGE_ANIMAL`, `VEHICLE` → `DESTROY_VEHICLE`, `PAINTING` → `DESTROY_PAINTING`, `ITEM_FRAME` → `DESTROY_ITEM_FRAME`, `OTHER` → `DAMAGE_OTHER_ENTITY`
  - การจัดชนิดใน `CommonWorldGuardEvents` (ฝั่ง Minecraft): `Enemy` → HOSTILE, `AmbientCreature` → AMBIENT, `Animal`/`AbstractGolem`/`Npc`/`WaterAnimal` → ANIMAL, `Minecart`/`Boat` → VEHICLE, `Painting` → PAINTING, `ItemFrame` → ITEM_FRAME, อื่น ๆ → OTHER

- [ ] **Step 1: เทสที่ fail**
  - `EntityKindTest.hostileTargetIsNotProtected`: `damageAction(HOSTILE) == null` และ `damageAction(AMBIENT) == null`
  - `EntityKindTest.animalUsesDamageAnimals`: `damageAction(ANIMAL) == DAMAGE_ANIMAL`
  - `FlagRulesTest.pistonInsideSameRegionAllowed`: `decide(inHome, new RegionOverlapAssociation(Set.of(home)), PISTON_MOVE, false).allowed() == true`
  - `FlagRulesTest.pistonFromOutsideDenied`: subject `new RegionOverlapAssociation(Set.of())` → `false`
  - `FlagRulesTest.pistonsAllowFlagLetsOutsidePistonIn`: `home.setFlag(PISTONS, ALLOW)` → outside `true`
  - `FlagRulesTest.explosionByStrangerDenied`: `testBuild(inHome, stranger, Flags.TNT) == false`; member → `true`
- [ ] **Step 2: รันให้ fail** — `.\gradlew.bat test` Expected: FAIL (`EntityKind` ไม่มี)
- [ ] **Step 3: เขียน `EntityKind` และแก้โค้ด**
  - `canDamage` ส่วน "player attacker": `hasBypass` คงเดิม → ใช้ `damageAction(kind)`; `null` → allowed; ไม่งั้น `FlagGate.check(playerAttacker, level, target.blockPosition(), action)` ส่วน PVP/fall/mob-damage/config toggles คงเดิม
  - `onInteractEntity`: rideable → `RIDE`; item frame มีของ → `ROTATE_ITEM_FRAME`; อื่น ๆ → `INTERACT_ENTITY` คืน `FAIL` เมื่อ `check` เป็น false
  - `canDropItem` → `ITEM_DROP`; `canPickupItem` → `ITEM_PICKUP` (blacklist ยังเช็คก่อน bypass เหมือนเดิม)
  - `ExplosionMixin`: มีผู้เล่นเป็นต้นเหตุ → `FlagRules.testBuild(query.getApplicableRegions(loc), localPlayer, explosionFlag)` แทน `testState(BUILD, flag)`; ไม่มีผู้เล่น คงเดิม
  - `PistonBaseBlockMixin`: subject = `new RegionOverlapAssociation(query.getApplicableRegions(<ตำแหน่ง piston>).getRegions())`, เช็คทั้งตำแหน่งที่ดันไปและตำแหน่งที่ทำลาย ด้วย `PISTON_MOVE`
- [ ] **Step 4: รันเทส + build** — `.\gradlew.bat test build` Expected: BUILD SUCCESSFUL
- [ ] **Step 5: ทดสอบในเซิร์ฟ dev** — Bob (ไม่ใช่สมาชิก) ใน `home`: ตี zombie ได้, ตีวัวไม่ได้ (`damage_animals`), ขี่ม้า/เรือไม่ได้, ทุบ painting ไม่ได้; piston นอกเขตดันบล็อกเข้า `home` ไม่ได้ แต่ piston ในเขตดันในเขตได้
- [ ] **Step 6: Commit** — `git commit -am "Membership-aware entity, explosion and cross-border piston checks"` + เพิ่มไฟล์ใหม่ และอัปเดตแถวใน `docs/flags.md`

---

### Task 6: flag ที่ยังไม่มีผล ชุด A (โลก/สิ่งแวดล้อม)

**Files:**
- Modify: `src/main/java/com/sk89q/worldguard/mod/CommonWorldGuardEvents.java` (`canSpawnEntity`, `canDamage`)
- Create mixins ใน `src/main/java/com/sk89q/worldguard/mod/mixin/`: `EnderDragonMixin.java`, `LavaFluidMixin.java`, `CoralBlocksMixin.java`, `FrostedIceBlockMixin.java`, `BigDripleafBlockMixin.java`
- Modify: `src/main/resources/worldguard.mixins.json`, `docs/flags.md`

| flag | hook | กฎ |
|---|---|---|
| `exp-drops` | `canSpawnEntity` ตรง `ExperienceOrb` | `queryState(loc, null, EXP_DROPS) == DENY` → ไม่ spawn |
| `firework-damage` | `canDamage` เมื่อ `source.getDirectEntity() instanceof FireworkRocketEntity` | `queryState(targetLoc, null, FIREWORK_DAMAGE) == DENY` → ไม่โดนดาเมจ |
| `enderdragon-block-damage` | `EnderDragon#checkWalls(AABB)`: `@Redirect` การเรียก `Level#removeBlock(BlockPos, boolean)` | DENY ที่ pos นั้น → ไม่ลบ คืน `false` |
| `lava-fire` | `LavaFluid#randomTick`: `@Redirect` `Level#setBlockAndUpdate(BlockPos, BlockState)` | DENY ที่ pos → ไม่วางไฟ คืน `false` |
| `coral-fade` | `@Mixin({CoralBlock.class, CoralPlantBlock.class, CoralFanBlock.class, CoralWallFanBlock.class})` `@Inject(method="tick", at=@At("HEAD"), cancellable=true)` | DENY ที่ pos → cancel |
| `frosted-ice-melt` | `FrostedIceBlock#slightlyMelt(BlockState, Level, BlockPos)` HEAD cancellable | DENY → `setReturnValue(false)` |
| `use-dripleaf` | `BigDripleafBlock#entityInside` HEAD cancellable | ถ้า entity เป็น `ServerPlayer`: `FlagGate.check(player, level, pos, USE_DRIPLEAF)` false → cancel |

(ใช้ `CommonWorldGuardEvents` เพิ่มเมธอด `public static boolean isDenied(Level level, BlockPos pos, StateFlag flag)` = adapter null หรือ client side → false, ไม่งั้น `queryState(weLoc, null, flag) == DENY` เพื่อให้ mixin ทุกตัวเรียกจุดเดียว) `sculk-growth` ไม่ทำในรอบนี้: การลามของ sculk ใน 1.20.1 กระจายอยู่ใน `SculkSpreader` หลายจุด ให้ใส่ใน `docs/flags.md` ว่า "ยังไม่รองรับ"

- [ ] **Step 1: เพิ่ม `isDenied` และ hook ทั้ง 7 ตามตาราง, ลงทะเบียน mixin ใหม่ใน `worldguard.mixins.json`**
- [ ] **Step 2: build + เปิดเซิร์ฟ** — `.\gradlew.bat build runServer` Expected: เซิร์ฟเปิดได้ ไม่มี `InvalidInjectionException` (mixinAudit โหลดทุก mixin)
- [ ] **Step 3: ทดสอบในเซิร์ฟ dev** — ตั้ง flag แต่ละตัวเป็น deny ใน `home` แล้วดู: ฆ่าม็อบไม่มี xp, พลุไม่ทำดาเมจ, ปะการังนอกน้ำไม่ตาย, ใบดริปลีฟไม่พับเมื่อ Bob ยืน, ลาวาข้างไม้ไม่จุดไฟ (ใช้ `/gamerule randomTickSpeed 1000` ช่วย), frosted ice ไม่ละลาย; ส่วนมังกรให้ทดสอบใน End ถ้ามีเวลา ถ้าไม่ได้ทดสอบให้เขียนไว้ใน `docs/flags.md`
- [ ] **Step 4: Commit** — `git commit -m "Enforce exp-drops, firework-damage, dragon, lava-fire, coral, frosted-ice-melt, dripleaf flags"`

---

### Task 7: flag ที่ยังไม่มีผล ชุด B (ผู้เล่น)

**Files:**
- Create mixins: `ThrownEnderpearlMixin.java`, `ChorusFruitItemMixin.java`, `ThrownPotionMixin.java`, `PlayerListMixin.java`
- Modify: `src/main/java/com/sk89q/worldguard/fabric/FabricWorldGuardMod.java` (ลงทะเบียน Fabric event แชท)
- Modify: `src/main/resources/worldguard.mixins.json`, `docs/flags.md`

| flag | hook | กฎ |
|---|---|---|
| `enderpearl` | `ThrownEnderpearl#onHit(HitResult)` HEAD cancellable, owner เป็น `ServerPlayer` | `FlagGate.check(owner, level, owner.blockPosition(), ENDERPEARL)` และ `check(..., จุดที่ตก, ENDERPEARL)` ถ้าอันใดเป็น false → `discard()` + cancel |
| `chorus-fruit-teleport` | `ChorusFruitItem#finishUsingItem`: `@Redirect` `LivingEntity#randomTeleport(double,double,double,boolean)` | ถ้าเป็น `ServerPlayer` และ `check` ที่จุดเดิมหรือจุดปลายทางเป็น false → คืน `false` (ไม่ย้าย, vanilla จะลองตำแหน่งต่อไป) |
| `potion-splash` | `ThrownPotion#onHit(HitResult)` HEAD cancellable, owner เป็น `ServerPlayer` | `check(owner, level, จุดที่ตก, POTION_SPLASH)` false → `discard()` + cancel |
| `send-chat` | `ServerMessageEvents.ALLOW_CHAT_MESSAGE` (Fabric API) | `FlagGate.check(sender, ..., SEND_CHAT)` false → คืน `false` |
| `receive-chat` | `PlayerList#broadcastChatMessage(PlayerChatMessage, Predicate, ServerPlayer, ChatType.Bound)`: `@Redirect` `ServerPlayer#sendChatMessage(OutgoingChatMessage, boolean, ChatType.Bound)` | `CommonWorldGuardEvents.isDenied(level ของผู้รับ, pos ของผู้รับ, RECEIVE_CHAT)` และผู้รับไม่ใช่ผู้ส่ง → ไม่ส่ง |

- [ ] **Step 1: เขียน hook ทั้ง 5 ตามตาราง และลงทะเบียน**
- [ ] **Step 2: build + เปิดเซิร์ฟ** — `.\gradlew.bat build runServer` Expected: เปิดได้ ไม่มี mixin error
- [ ] **Step 3: ทดสอบในเซิร์ฟ dev** — ใน `home`: `enderpearl deny` → Bob ปาไข่มุกเข้าเขตแล้วไม่วาร์ป พร้อมข้อความ; `chorus-fruit-teleport deny` → กินแล้วไม่วาร์ปออกนอก/เข้าเขต; `potion-splash deny` → ขวดแตกแต่ไม่มีผล; `send-chat deny` → Bob พิมพ์แชทแล้วไม่มีใครเห็น; `receive-chat deny` → Bob ยืนในเขตไม่เห็นแชทคนอื่น ตรวจ log `[FlagDebug]` ด้วย
- [ ] **Step 4: Commit** — `git commit -m "Enforce enderpearl, chorus-fruit-teleport, potion-splash, send-chat, receive-chat flags"`

---

### Task 8: แก้ tab-complete ค่า flag

**Files:**
- Create: `src/main/java/com/sk89q/worldguard/mod/FlagSuggestions.java`
- Modify: `src/main/java/com/sk89q/worldguard/mod/WorldGuardModCommon.java` (`getSuggestions`, `addFlagValueSuggestions`)
- Test: `src/test/java/com/sk89q/worldguard/mod/FlagSuggestionsTest.java`

ปัญหาที่เจอ: `weather-lock` เสนอ `thunder` แต่ WorldEdit ใช้ id `thunder_storm`; `time-lock` เสนอ `day/night/...` แต่ handler ของ core รับตัวเลข tick; ตัวเลือก `-w <world>` / `-g <group>` / `-e` / `-h` ทำให้นับตำแหน่งคำผิดจนไม่เสนออะไรเลย (README ก็ใช้ `/rg flag -w world __global__ pvp deny`)

**Interfaces:**
- Produces:
  - `FlagSuggestions.values(Flag<?> flag, String prefix) -> List<String>`: StateFlag → `allow, deny, none`; BooleanFlag → `true, false`; `GAME_MODE` → `survival, creative, adventure, spectator`; `WEATHER_LOCK` → `clear, rain, thunder_storm`; `TIME_LOCK` → `0, 6000, 12000, 18000`; `TELE_LOC`/`SPAWN_LOC` → `#here`; อื่น ๆ → ว่าง (`DENY_SPAWN` ยังจัดการใน `WorldGuardModCommon` เพราะใช้ registry ของ Minecraft)
  - `FlagSuggestions.positionalArgs(String[] words) -> String[]`: ตัด `-w X`, `-g X` (กินคำถัดไปด้วย) และ `-e`, `-h` ออก; คำสุดท้ายที่กำลังพิมพ์ (อาจเป็น `""`) ต้องคงอยู่เสมอ

- [ ] **Step 1: เทสที่ fail**
  - `weatherUsesWorldEditIds`: `values(Flags.WEATHER_LOCK, "th")` == `List.of("thunder_storm")`
  - `timeLockSuggestsTicks`: `values(Flags.TIME_LOCK, "")` == `List.of("0","6000","12000","18000")`
  - `stateFlagPrefix`: `values(Flags.PVP, "d")` == `List.of("deny")`
  - `stripsWorldOption`: `positionalArgs(new String[]{"flag","-w","world","__global__","pvp",""})` == `{"flag","__global__","pvp",""}`
  - `keepsTrailingPartialWord`: `positionalArgs(new String[]{"flag","-e","home","p"})` == `{"flag","home","p"}`
- [ ] **Step 2: รันให้ fail** — `.\gradlew.bat test --tests "*FlagSuggestionsTest"` Expected: FAIL
- [ ] **Step 3: เขียน `FlagSuggestions` แล้วให้ `getSuggestions` (กรณี `region`) ใช้ `positionalArgs` ก่อนนับ `wordCount` และใช้ `values` แทนโค้ดเดิม** (ถ้ามี `-w <world>` ให้ใช้โลกนั้นหา region แทน `mcPlayer.level()`)
- [ ] **Step 4: รันเทส + build** — `.\gradlew.bat test build` Expected: BUILD SUCCESSFUL
- [ ] **Step 5: Commit** — `git commit -m "Fix flag value tab-completion (weather ids, time ticks, -w/-g/-e options)"`

---

### Task 9: แปลข้อความของ worldguard-core ในรุ่น TH

**Files:**
- Create: `src/main/java/com/sk89q/worldguard/mod/CoreMessageTranslator.java`
- Create: `src/main/resources/lang/core_th_th.json`
- Modify: `src/main/java/com/sk89q/worldguard/mod/ModPlayer.java` (ทุก overload ของ `print*`)
- Modify: `src/main/java/com/sk89q/worldguard/mod/WorldGuardModCommon.java` (ข้อความ `e.getMessage()` / `e.getUsage()` ที่ส่ง `sendFailure`)
- Test: `src/test/java/com/sk89q/worldguard/mod/CoreMessageTranslatorTest.java`

**Interfaces:**
- Consumes: `LangBundle.buildLocale()` (Task 2)
- Produces:
  - `CoreMessageTranslator.load(String locale) -> CoreMessageTranslator` อ่าน `/lang/core_<locale>.json`; ไม่มีไฟล์ (เช่น `en_us`) → ตัวแปลที่คืนข้อความเดิม
  - `CoreMessageTranslator#translate(String text) -> String`
  - `CoreMessageTranslator#translate(com.sk89q.worldedit.util.formatting.text.Component c) -> Component` เดินทุก `TextComponent` ในต้นไม้ แปล `content()` ของแต่ละโหนด คง style/event/children
  - `CoreMessageTranslator.forBuild() -> CoreMessageTranslator` (singleton ของ `buildLocale()`)

รูปแบบไฟล์ `core_th_th.json`: object `{ "<ข้อความอังกฤษ>": "<ไทย>" }` โดยฝั่งอังกฤษใช้ `%s` แทนค่าที่เปลี่ยนได้ ตัวแปลแปลงคีย์เป็น regex (`Pattern.quote` ส่วนตัวอักษร, `%s` → `(.*?)`, match ทั้งสตริง) แล้วใส่ค่าที่จับได้แทน `%s` ในฝั่งไทยตามลำดับ (ต่อสตริงเอง ไม่ใช้ `Matcher.replaceAll` เพื่อให้ `$` และ `\` ในชื่อ region ปลอดภัย) คีย์ที่ไม่มี `%s` ใช้ `HashMap` เทียบตรง

ตารางเริ่มต้น (ข้อความอังกฤษคัดจาก `worldguard-core-7.0.9.jar` แล้ว):

| English | ไทย |
|---|---|
| `A new region has been made named '%s'.` | `สร้างพื้นที่ใหม่ชื่อ '%s' แล้ว` |
| `A new region has been claimed named '%s'.` | `จับจองพื้นที่ใหม่ชื่อ '%s' แล้ว` |
| `Region '%s' has been updated with a new area.` | `อัปเดตขอบเขตของพื้นที่ '%s' แล้ว` |
| `Region '%s' updated with new members.` | `เพิ่มสมาชิกในพื้นที่ '%s' แล้ว` |
| `Region '%s' updated with members removed.` | `ลบสมาชิกออกจากพื้นที่ '%s' แล้ว` |
| `Region '%s' updated with new owners.` | `เพิ่มเจ้าของในพื้นที่ '%s' แล้ว` |
| `Region '%s' updated with owners removed.` | `ลบเจ้าของออกจากพื้นที่ '%s' แล้ว` |
| `Please select an area first. Use WorldEdit to make a selection! (see: https://worldedit.enginehub.org/en/latest/usage/regions/selections/).` | `เลือกพื้นที่ก่อน ใช้ WorldEdit เลือกพื้นที่ (ดู: https://worldedit.enginehub.org/en/latest/usage/regions/selections/)` |
| `Please specify a region name.` | `ระบุชื่อพื้นที่ด้วย` |
| `Sorry, you can't use __global__ here.` | `ใช้ __global__ ตรงนี้ไม่ได้` |
| `This region already exists and you don't own it.` | `พื้นที่นี้มีอยู่แล้วและคุณไม่ใช่เจ้าของ` |
| `This region overlaps with someone else's region.` | `พื้นที่นี้ทับกับพื้นที่ของคนอื่น` |
| `This region is too large to claim.` | `พื้นที่ใหญ่เกินกว่าจะจับจองได้` |
| `You already own the maximum allowed amount of regions.` | `คุณมีพื้นที่ครบจำนวนสูงสุดแล้ว` |
| `You're not standing in a region. Specify an ID if you want to select a specific region.` | `คุณไม่ได้ยืนอยู่ในพื้นที่ใด ระบุชื่อถ้าต้องการเลือกพื้นที่` |
| `You're standing in several regions (please pick one).` | `คุณยืนอยู่ในหลายพื้นที่ (เลือกมาหนึ่งพื้นที่)` |
| `You're not standing in any regions. Using the global region for this world instead.` | `คุณไม่ได้ยืนอยู่ในพื้นที่ใด จะใช้พื้นที่ global ของโลกนี้แทน` |
| `Region Info` | `ข้อมูลพื้นที่` |
| `Flags:` | `Flag:` |
| `Members:` | `สมาชิก:` |
| `Owners:` | `เจ้าของ:` |
| `Bounds:` | `ขอบเขต:` |
| `(none)` | `(ไม่มี)` |
| `Current regions:` | `พื้นที่ตอนนี้:` |
| `Available flags:` | `flag ที่ใช้ได้:` |
| `You are now bypassing region protection (as long as you have permission).` | `คุณข้ามการป้องกันพื้นที่อยู่ตอนนี้ (ตราบที่มีสิทธิ์)` |
| `You are no longer bypassing region protection.` | `เลิกข้ามการป้องกันพื้นที่แล้ว` |
| `WorldGuard configuration reloaded.` | `โหลดค่าตั้ง WorldGuard ใหม่แล้ว` |
| `Successfully saved the region data for all worlds.` | `บันทึกข้อมูลพื้นที่ของทุกโลกแล้ว` |
| `Successfully load the region data for all worlds.` | `โหลดข้อมูลพื้นที่ของทุกโลกแล้ว` |
| `Loaded region data for '%s'` | `โหลดข้อมูลพื้นที่ของ '%s' แล้ว` |
| `The region has no teleport point associated.` | `พื้นที่นี้ไม่มีจุดวาร์ป` |
| `God mode enabled! Use /ungod to disable.` | `เปิดโหมดอมตะแล้ว ใช้ /ungod เพื่อปิด` |
| `God mode disabled!` | `ปิดโหมดอมตะแล้ว` |
| `Healed!` | `ฟื้นพลังแล้ว` |

ข้อความที่ core สร้างด้วยการต่อสตริง (เช่นผลของ `/rg flag ... set`, ชื่อ region ไม่เจอ) ไม่อยู่ในค่าคงที่ของ jar ให้เก็บจากของจริง: ระหว่าง dev ถ้าตั้ง `-Dworldguard.logUntranslated=true` ตัวแปลจะ log `[Untranslated] <text>` ครั้งเดียวต่อข้อความ แล้วนำข้อความที่ผู้เล่นเห็นบ่อยมาเพิ่มในตาราง อย่างน้อยต้องมีข้อความตอนตั้ง flag, ลบ flag และหา region ไม่เจอ

- [ ] **Step 1: เทสที่ fail**
  - `translatesExact`: `load("th_th").translate("Region Info")` == `"ข้อมูลพื้นที่"`
  - `translatesWithArg`: `translate("Region 'spawn' updated with new members.")` == `"เพิ่มสมาชิกในพื้นที่ 'spawn' แล้ว"`
  - `regionNameWithRegexCharsIsKeptLiterally`: `translate("A new region has been made named 'a.b$1\\x'.")` == `"สร้างพื้นที่ใหม่ชื่อ 'a.b$1\\x' แล้ว"`
  - `unknownTextUnchanged`: `translate("Something else")` == `"Something else"`
  - `englishBuildIsIdentity`: `load("en_us").translate("Region Info")` == `"Region Info"`
  - `translatesComponentTreeKeepingChildren`: `TextComponent.of("Members:").append(TextComponent.of(" Bob"))` แปลแล้ว `content()` ของ root เป็น `"สมาชิก:"` และ child ยังเป็น `" Bob"`
  - `everyTableEntryHasSamePlaceholderCount`: ทุกคู่ใน `core_th_th.json` นับ `%s` เท่ากัน
- [ ] **Step 2: รันให้ fail** — `.\gradlew.bat test --tests "*CoreMessageTranslatorTest"` Expected: FAIL
- [ ] **Step 3: เขียน `CoreMessageTranslator` + ตาราง, ต่อเข้ากับ `ModPlayer.print*` และ `sendFailure` ของ `CommandException`/`CommandUsageException` ใน `WorldGuardModCommon`** (คอนโซลยังได้ข้อความ core เป็นอังกฤษ: ระบุใน README)
- [ ] **Step 4: รันเทส + build** — `.\gradlew.bat test build` Expected: BUILD SUCCESSFUL
- [ ] **Step 5: เก็บข้อความต่อสตริงจากเซิร์ฟ dev** — `runServer` ด้วย `-Dworldguard.lang=th_th -Dworldguard.logUntranslated=true`, ใช้ `/rg define`, `/rg flag home pvp deny`, `/rg flag home pvp`, `/rg info nosuch`, `/rg addmember`, `/rg list` แล้วเพิ่มข้อความที่ขึ้น `[Untranslated]` ลงตาราง รันเทสอีกรอบ
- [ ] **Step 6: Commit** — `git commit -m "Translate common worldguard-core messages in the Thai build"`

---

### Task 10: Build ออก 2 ไฟล์

**Files:**
- Modify: `build.gradle`
- Test: `src/test/...` ไม่มี; ตรวจด้วยคำสั่งใน Step 3

**Interfaces:**
- Consumes: `LangBundle.buildLocale()` อ่าน `/worldguard-build.properties` (Task 2), `CoreMessageTranslator.forBuild()` (Task 9)
- Produces: งาน Gradle `jarTh` และ `jarEng` (ชนิด `Zip`, `archiveExtension = 'jar'`) ที่ `build` พึ่งพา

วิธี: ทั้งสองงานรับ `zipTree(remapJar.archiveFile)` (jar ที่ remap แล้ว มี nested jar ของ worldguard-core/Flyway/snakeyaml ครบ) แล้ว
- `jarTh`: exclude `lang/en_us.json`; เพิ่ม `worldguard-build.properties` เนื้อหา `language=th_th`; `archiveFileName = 'WorldGuard-Port-TH.jar'`
- `jarEng`: exclude `lang/th_th.json`, `lang/core_th_th.json`; เพิ่ม `language=en_us`; `archiveFileName = 'WorldGuard-Port-ENG.jar'`
- ทั้งคู่ `destinationDirectory = layout.buildDirectory.dir('libs')`, `dependsOn remapJar`, `preserveFileTimestamps = false`, `reproducibleFileOrder = true`
- ไฟล์ properties สร้างจากงาน `generateBuildLangTh` / `generateBuildLangEng` (เขียนลง `build/generated/buildlang/<locale>/worldguard-build.properties`) ไม่วางไว้ใน `src/main/resources`
- `build.dependsOn jarTh, jarEng`

- [ ] **Step 1: เพิ่มงานใน `build.gradle`**
- [ ] **Step 2: build** — `.\gradlew.bat clean build` Expected: BUILD SUCCESSFUL
- [ ] **Step 3: ตรวจเนื้อใน jar**

```powershell
& "C:\Program Files\Java\jdk-17\bin\jar.exe" tf build\libs\WorldGuard-Port-TH.jar | Select-String "lang/|worldguard-build|META-INF/jars"
& "C:\Program Files\Java\jdk-17\bin\jar.exe" tf build\libs\WorldGuard-Port-ENG.jar | Select-String "lang/|worldguard-build|META-INF/jars"
```

Expected: TH มี `lang/th_th.json`, `lang/core_th_th.json`, `worldguard-build.properties` และไม่มี `en_us.json`; ENG มี `lang/en_us.json` ไม่มีไฟล์ไทย; ทั้งสองมี `META-INF/jars/worldguard-core-7.0.9.jar` และ `flyway-core-3.0.jar`
- [ ] **Step 4: ทดสอบกับเซิร์ฟจริง** — ใส่ `WorldGuard-Port-TH.jar` + `worldedit-mod-7.2.15.jar` + Fabric API ในเซิร์ฟ Fabric 1.20.1 (ไม่ใช่ dev run): เปิด, ให้ client ภาษาอังกฤษเข้าไปโดนห้ามเปิดหีบ → เห็นข้อความไทย, `/rg info` เห็นหัวข้อไทย, `/stop` แล้ว process จบเอง; ทำซ้ำกับ `WorldGuard-Port-ENG.jar` → อังกฤษทั้งหมด
- [ ] **Step 5: Commit** — `git commit -am "Build WorldGuard-Port-TH.jar and WorldGuard-Port-ENG.jar"`

---

### Task 11: CI, release และ README

**Files:**
- Create: `.github/workflows/build.yml`
- Create: `.github/workflows/release.yml`
- Modify: `README.md`

- `build.yml`: `on: [push, pull_request]`, `runs-on: windows-latest`, `actions/checkout@v4`, `actions/setup-java@v4` (`distribution: temurin`, `java-version: 17`), `gradle/actions/setup-gradle@v4`, รัน `.\gradlew.bat build` (รวม test), `actions/upload-artifact@v4` อัปโหลด `build/libs/WorldGuard-Port-*.jar`
- `release.yml`: `on: push: tags: ['v*']`, `permissions: contents: write`, ขั้นตอน build เหมือนกัน แล้ว `softprops/action-gh-release@v2` แนบ `build/libs/WorldGuard-Port-TH.jar` และ `build/libs/WorldGuard-Port-ENG.jar`
- README: ส่วน Install เปลี่ยนเป็น "เลือก 1 ไฟล์: `WorldGuard-Port-TH.jar` (ไทย) หรือ `WorldGuard-Port-ENG.jar` (อังกฤษ)"; ส่วนภาษาไทยอัปเดต (ไม่ดูภาษาในเกมแล้ว, แปล /rg บางส่วน, คอนโซลยังอังกฤษสำหรับข้อความ core); เพิ่มหัวข้อ "Debug flag" (`/wg flagdebug on|off`, สิทธิ์ `worldguard.flagdebug`, `-Dworldguard.flagDebug=true`); ลิงก์ `docs/flags.md`; Build ระบุ 2 ไฟล์; วิธีออก release: `git tag v1.20.1-1.6.0` แล้ว `git push origin v1.20.1-1.6.0`
- `gradle.properties`: `mod_version=1.20.1-1.6.0`

- [ ] **Step 1: เขียน workflow ทั้งสองและแก้ README/เวอร์ชัน**
- [ ] **Step 2: ตรวจ YAML** — เปิดดูว่ามี key `on`, `jobs` ครบ และ path ไฟล์ตรงกับ Task 10; รัน `.\gradlew.bat clean build` อีกครั้ง Expected: BUILD SUCCESSFUL และมี 2 ไฟล์
- [ ] **Step 3: Commit** — `git add .github README.md gradle.properties; git commit -m "CI builds and tagged releases attach TH and ENG jars"`
- [ ] **Step 4: ไม่ push/tag เอง** — การ push และสร้าง tag เพื่อออก release ให้เจ้าของรีโปทำ (เป็นการเผยแพร่สาธารณะ)
