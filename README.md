# 💰 記帳與目標系統

你現在在哪 → 想去哪 → 要花多久 → 今天該做什麼。外加「你一分鐘值多少錢」。

一個在本機執行的個人理財網站：記帳、管理資產（現金、活存、定存、台股）、設定理財目標，並把每筆花費換算成「要工作多久才賺得到」。

![系統架構](docs/architecture.png)

- **技術**：Spring Boot 4.1 · Java 21 · Thymeleaf · MySQL · Flyway · Chart.js
- **安全**：沒有登入功能，伺服器只監聽 `127.0.0.1:8081`，只有你自己的電腦連得到。

---

## 👥 分工與報告資料

**第六組**：Liu, Hans-KH、Yong, Hong Leong、Xu, Rain-MX。每個人報告自己負責的功能：

| 功能 | 負責 | 報告資料 |
|---|---|---|
| 目標試算 | Hans | **[目標試算功能報告.pptx](docs/目標試算功能報告.pptx)**：8 頁（元件圖、類別圖、循序圖、表單與試算假設、核心程式、試算結果、實際畫面、驗證與防呆） |
| 記帳（支出／收入） | Rain | **[記帳功能報告.pptx](docs/記帳功能報告.pptx)**：8 頁（ER、元件圖、類別圖、開發流程、分類管理、循序圖、核心程式、實際畫面），附講稿備註 |
| 設定 | Hong Leong | **[設定功能報告.pptx](docs/設定功能報告.pptx)**：8 頁（ER、元件圖、類別圖、開發流程、誰在使用 Profile、循序圖、核心程式、實際畫面），附講稿備註 |
| **整合報告** | 全體 | **[整合報告.pptx](docs/整合報告.pptx)**：33 頁，整體介紹 → 三人分工 → 設定 → 記帳 → 目標試算 → Q&A，三人照自己的段落報告（各自段落裡就有實際畫面） |
| 整體介紹 | 全體 | **[匯報.md](docs/匯報.md)**、**[匯報簡報.pptx](docs/匯報簡報.pptx)**：系統功能、架構、計算規則 |

> ⚠️ 目標試算改版前的文件：[目標試算-新增目標.md](docs/目標試算-新增目標.md)（及 [.pptx](docs/目標試算-新增目標.pptx)）、[目標試算-第一個1000萬.md](docs/目標試算-第一個1000萬.md)。裡面的「每月要存多少」「六種建議」等功能已經拿掉，請 Hans 決定要更新還是刪除。

想在自己電腦上跑起來：照下面「🚀 如何啟動」的方法 B，再匯入[示範資料](#想直接看到示範資料選用)。

---

## 🚀 如何啟動

### 需要先安裝

| 軟體 | 版本 | 檢查指令 |
| --- | --- | --- |
| Java JDK | **21** 以上 | `java -version` |
| Git | 任意 | `git --version` |
| MySQL | 8 以上（只有「正式模式」需要） | `mysql --version` |

Maven 不用另外安裝，專案內附的 `./mvnw` 會自動下載。

### 下載專案

```bash
git clone https://github.com/HongLeongYong/finance-goal.git
cd finance-goal
```

### 方法 A：免裝 MySQL，馬上試玩（最快）

用 H2 記憶體資料庫啟動，**關掉伺服器資料就會清空**，適合先看看長什麼樣子：

```bash
./mvnw spring-boot:test-run
```

看到 `Started FinanceGoalApplication` 後，用瀏覽器打開 👉 http://127.0.0.1:8081

> Windows 請把 `./mvnw` 換成 `mvnw.cmd`。第一次執行會下載相依套件，大約需要 1～3 分鐘。

### 方法 B：接 MySQL，資料會保存（正式使用）

**1. 建立資料庫和帳號**（用 MySQL 的 root 執行一次就好）：

```bash
mysql -u root -p
```

進入 MySQL 後貼上（`你的密碼` 換成自己想設的密碼）：

```sql
CREATE DATABASE finance_goal CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'app_user'@'localhost' IDENTIFIED BY '你的密碼';
GRANT ALL PRIVILEGES ON finance_goal.* TO 'app_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

**2. 設定資料庫帳密**：複製範例設定檔，再把裡面的密碼改成上一步設定的密碼。

```bash
cp src/main/resources/application-local.properties.example src/main/resources/application-local.properties
```

`application-local.properties` 已經列在 `.gitignore`，密碼不會被 commit。也可以不建這個檔，改用環境變數 `DB_USERNAME`、`DB_PASSWORD`。

**3. 啟動**：

```bash
./mvnw spring-boot:run
```

第一次啟動時，Flyway 會自動建立所有資料表（V1～V7），不用手動跑 SQL。看到 `Started FinanceGoalApplication` 後打開 👉 http://127.0.0.1:8081

**4. 停止**：在終端機按 `Ctrl + C`。

### 想直接看到示範資料？（選用）

專案附了一份假資料 [`docs/demo-data.sql`](docs/demo-data.sql)：模擬一位 28 歲、在台北租屋的上班族，2025/11～2026/11 約 1,390 筆記帳、5 個帳戶、2 筆定存、2 個目標、3 檔台股。

先用方法 B **啟動過一次**（讓 Flyway 建好資料表），再執行：

```bash
mysql -u app_user -p finance_goal < docs/demo-data.sql
```

重新整理網頁就會看到資料。⚠️ 匯入會**先清空**現有的記帳、帳戶、目標、股票等資料，再換成示範資料，請不要匯入到你已經在用的資料庫。匯入後可以到「台股持股」按一次「🔄 立即更新股價」，抓最新收盤價。

方法 A（H2 試玩模式）不會載入示範資料，一開始是空的。

### 第一次使用建議

1. 到 **⚙️ 設定** 填月薪、上下班與午休時間，「今天已經賺了」計數器和「= 工作 xx 分鐘」才會出現。
2. 到 **🏦 資產與定存** 新增帳戶（錢包、銀行活存、信用卡）和定存，餘額在這裡手動維護。
3. 開始 **🧾 記帳**。記帳只記收支，不會動帳戶餘額；收支分類也在記帳頁下方管理。
4. 有台股的話，到 **📈 台股持股** 記買進紀錄。股價在交易日 14:45、17:30 自動更新；伺服器關著時不會更新，啟動後按一次「🔄 立即更新股價」即可。

### 常見問題

| 狀況 | 解法 |
| --- | --- |
| `Port 8081 was already in use` | 已經有一個伺服器在跑，先把它關掉；或在 `application.properties` 改 `server.port` |
| `Access denied for user 'app_user'`（1045） | `application-local.properties` 的密碼和 MySQL 設的不一樣 |
| `Access denied ... to database 'finance_goal'`（1044） | 帳號沒有授權，重新執行上面的 `GRANT` 那一行 |
| `release version 21 not supported` | Java 版本太舊，安裝 JDK 21 |
| 股價一直沒更新 | 需要連網；上櫃股票第一次查詢約 30 秒 |

---

## 🧪 測試

```bash
./mvnw test
```

50 個自動化測試，使用 H2 記憶體資料庫（MySQL 相容模式），**不需要 MySQL，也不會連網**，不會動到你的真實資料。

---

## 功能與設計

7 個頁面：儀表板、記帳、月報表、資產與定存、目標試算、台股持股、設定。

每個頁面的功能、計算公式、資料模型、股價來源與已知限制，都整理在 👉 **[docs/匯報.md](docs/匯報.md)**，這裡不重複。

## 專案結構

```
src/main/java/com/example/finance/
├── model/        資料表對應的實體（Entity）
├── repository/   Spring Data JPA
├── service/      商業邏輯與所有公式
├── stock/        台股：股價抓取、持股損益、買賣
├── form/         表單與驗證
└── web/          Controller（頁面與路由）
src/main/resources/
├── db/migration/ Flyway SQL（V1～V7）
├── templates/    Thymeleaf 頁面
└── static/       CSS、JavaScript
```

## 📝 更新紀錄

### 2026-12-07：記帳功能改版

- 記帳頁改成只有「新增、列表、刪除」，拿掉編輯和篩選。
- **記帳和帳戶分開**：記帳、股利都不會再動帳戶餘額，帳戶餘額到「資產與定存」手動維護。股票買賣的「交割帳戶」照舊會扣款。
- 收支分類改到記帳頁下方管理（`/categories`），設定頁只剩薪資工時。
- 月報表保留（`/ledger/report`）。
- 這次沒有新的 migration，pull 之後直接啟動即可。50 個測試全部通過。

### 2026-12-06：設定功能合併（V6、V7）

這次更新包含兩個新的 Flyway migration，**pull 之後啟動一次就會自動執行**，不用手動跑 SQL：

| 版本 | 改了什麼 | 影響 |
|---|---|---|
| **V6** | `profile` 表：午休改存「幾分鐘」（`break_minutes`），月薪不留小數，id 改流水號 | 設定頁的午休改成填分鐘數；原本的午休時間會自動換算，資料不會不見 |
| **V7** | 舊的目標資料轉成新版「全部手動輸入」格式 | Hans 改版前建立的目標，會自動補上本金、每月可存，不會再全部顯示 0 |

- 程式裡有用到 `PayRate` 的地方，建構子參數從「午休開始、午休結束」改成「午休分鐘數」（`PayRate(月薪, 天數, 上班, 下班, 午休分鐘數)`）。
- [示範資料](#想直接看到示範資料選用) 也一起更新了，要**先啟動一次讓 V6、V7 跑完**，再匯入。
- 51 個測試全部通過（`./mvnw test`）。
