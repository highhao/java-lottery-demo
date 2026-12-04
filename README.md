# Q2 電商轉盤抽獎

Spring Boot、Vue、PostgreSQL 與 Flyway 電商轉盤示範，多位訪客或會員可參加同一活動並共用獎品庫存。

## 機率規則

本範例的三項獎品中獎機率必須**彼此不同**。設定時以百分比輸入，最多兩位小數；例如獎品設定為 20%、30%、40%，銘謝惠顧會自動計算為 10%，合計 100%。銘謝惠顧可以與某個獎品的機率相同。中獎獎品已無庫存時，此次結果為銘謝惠顧。

## 本機啟動

### Docker

安裝並啟動 Docker Desktop，在 `Q2` 目錄執行 `docker compose up --build`，等待應用程式及資料庫啟動後開啟 http://localhost:8081 。停止請執行 `docker compose down`；資料庫資料保存在 Docker volume，後續啟動仍會保留。資料庫只在容器內連線，不佔用本機 5432。預設密碼僅供本機 Demo，可透過 `LOTTERY_DB_PASSWORD` 環境變數覆寫；變更已有 volume 的密碼不會自動修改資料庫內的帳密。

### Windows 本機或 IntelliJ

需要 JDK 17 或 21、Maven、Node.js、PostgreSQL。先建立 Q2 專用空資料庫，再在 PowerShell 設定連線後執行：

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/lottery"
$env:DB_USER = "你的資料庫帳號"
$env:DB_PASSWORD = "你的資料庫密碼"
.\scripts\start-local.bat
```

以上指令在 `Q2` 資料夾執行；變數只在目前視窗及子程序有效。不要將真實密碼提交 Git。等待前後端啟動後開啟 http://localhost:5174 ，關閉腳本開啟的視窗即可停止。

本機腳本會在依賴尚未安裝時執行 `npm ci`；已安裝時先檢查，不會每次清除 `node_modules`。若檢查失敗，請先關閉使用該前端的程序，再於 `frontend` 執行 `npm ci`。若預設連接埠已被使用，可在同一 PowerShell 視窗設定 `$env:Q2_BACKEND_PORT = "18093"` 及 `$env:Q2_FRONTEND_PORT = "15174"` 後執行腳本，並開啟 http://localhost:15174。Docker 如需改連接埠，可在啟動前設定 `$env:Q2_DOCKER_PORT = "18091"`。

IntelliJ 可開啟 `Q2/backend`、載入 Maven、設定 JDK 17 或 21，在 Run Configuration 設定 `demo` profile 和上述資料庫變數後執行 `Application`；前端另執行 `npm ci --include=dev`、`npm run dev -- --port 5174`。API 文件：http://localhost:8081/swagger-ui/index.html 。前端預設轉送至後端 8081；直接啟動 Vite 而後端埠不同時，可設定 `VITE_BACKEND_TARGET`，例如 `http://127.0.0.1:18093`。

Flyway 使用 `db/migration/V1`、`V3` 建表，`demo` 額外載入 `db/demo/V2` 示範資料。使用全新 Q2 資料庫；已套用不同內容舊版 migration 的資料庫請勿直接執行 repair。舊示範活動使用 `player`，此帳號保留不供註冊。

## 前端串接

API 完整路由、驗證與參數可見 Swagger。下列範例為統一回應的 `data` 內容：

- `POST /api/campaigns/{id}/draws` 請求帶 `requestId` 和 `count`；回傳 `requestId` 及依抽取順序排列的 `results`，每筆有 `prizeId`、`prizeName`、`won`。未中獎的 `prizeId` 為 `null`。重試同一操作須沿用原請求 ID 和次數。
- `GET /api/campaigns/{id}` 回傳活動 `id`、`name`、獎品、剩餘次數及設定權限；抽獎後可重新查詢目前庫存與次數。
- `GET /api/campaigns/{id}/history?page=0` 以每次抽獎請求分組，回傳時間、次數及獎項數量彙總；`items` 每頁最多 10 筆，`page` 從零開始，`hasNext` 表示是否有下一頁。
- `GET /api/campaigns/{id}/history/{requestId}?page=0` 查詢本人單次抽獎明細，每頁最多 10 筆；後端會檢查活動和身分。
- 錯誤使用 HTTP 狀態與固定字串 `code` 判斷（例如次數不足為 `LOT_010`），`error` 為顯示訊息；可用 `Accept-Language: zh-TW` 或 `en-US` 指定語言，未指定或不支援時預設繁體中文。
- 前端錯誤提示跟隨瀏覽器語言設定，畫面其他文字目前以中文為主。
- 獎品設定的 `expectedStock` 是讀取時庫存，送出時若已變更需重新整理。

## 測試

在 `Q2` 執行 `mvn -f backend/pom.xml test`；未設定下方測試資料庫時，資料庫測試會跳過。2026-12-05 使用 JDK 17 與獨立 PostgreSQL 16 測試資料庫執行，62 項測試通過，無失敗或跳過，其中包含下列資料庫整合與併發測試。測試名稱以中文標示情境：

- [x] **機率**：檢查各獎品與銘謝惠顧的區間邊界；多組分布逐一檢查 10,000 個落點，包含銘謝惠顧為零與極小機率的情況。這不代表列舉所有可能的機率組合。
- [x] **抽獎與設定**：次數不足、活動停用、獎品售罄、錯誤的機率總和、重複獎品名稱或機率、交換名稱；同一請求重試與請求內容不一致。
- [x] **身分與 API**：帳密格式、BCrypt 雜湊、密碼錯誤、未授權存取、輸入及分頁驗證。
- [x] **PostgreSQL 整合與併發**：不同使用者透過 Service 和 API 競爭最後庫存、同一使用者競爭最後次數、重複請求、失敗回滾、批次超過剩餘次數及會員並行註冊。
- [x] **本機切換演練**：雙後端分流、停止一個實例及手動提升資料庫備庫；步驟與限制見下方。
- [ ] **尚未驗證**：高流量壓力測試、正式環境自動故障切換及切換期間的交易結果。

### 執行資料庫併發測試

需要 PostgreSQL、JDK 17 或 21、Maven，並先透過 pgAdmin 或其他 PostgreSQL 工具建立**專用空資料庫 `lottery_test`**；資料庫帳號須能在其中建立資料表。測試預設跳過，請在 `Q2` 目錄的 PowerShell 視窗設定連線並執行：

```powershell
$env:LOTTERY_TEST_DB_URL = "jdbc:postgresql://localhost:5432/lottery_test"
$env:LOTTERY_TEST_DB_USER = "你的測試資料庫帳號"
$env:LOTTERY_TEST_DB_PASSWORD = "你的測試資料庫密碼"
mvn -f backend/pom.xml '-Dtest=LotteryPostgresConcurrencyTest' test
```

此指令執行 10 個情境：不同使用者搶庫存、個別次數、重複請求、交易回滾、批次邊界，以及多次抽獎紀錄分組與明細分頁。成功時 Maven 顯示 `Tests run: 10, Failures: 0, Errors: 0, Skipped: 0`；若 `Skipped` 大於 0，請確認環境變數及資料庫網址的資料庫名稱為 `lottery_test`。要連同帳號、訪客整合測試和其他測試一起執行，移除 `'-Dtest=LotteryPostgresConcurrencyTest'` 即可。

測試使用真實 PostgreSQL 和並行執行緒，檢查庫存、次數及紀錄；其中共用庫存案例也經過 API 授權。這不是大流量壓力測試或多節點故障演練。測試會新增、修改及刪除該資料庫的資料，請勿使用其他專案或正式資料庫；不要將真實密碼提交 Git。

## 設計與限制

- **Demo 場景假設**：會員可建立活動並擔任該活動的設定者；所有訪客及會員可參加同一活動，共用獎品庫存，但抽獎次數和紀錄各自計算。只有建立者可修改活動；示範活動僅供參加。這是簡化的活動方模型，沒有獨立商家審核。
- **設計目的**：共享庫存用來呈現多人競爭獎品；獨立次數用來限制每位參加者。以同一資料庫交易完成扣次數、扣庫存及記錄結果，避免部分成功；請求 ID 用於處理重試。訪客、會員和活動建立權限是 Demo 假設。
- 訪客免登入；會員以同一按鈕登入或首次註冊，帳號拼錯可能建立另一個帳號。密碼使用 BCrypt 單向雜湊；本機使用 HTTP Basic，正式部署需要 TLS 和適當的身分、密鑰與限流管理。
- 三項獎品機率各不相同，剩餘比例由後端計算為銘謝惠顧；抽到售罄獎品視為銘謝惠顧。批次不得超過活動剩餘次數，批次較大會增加交易與鎖的負擔。
- 目前每項獎品機率的輸入下限為 0.01%；若業務需要設定為 0%，需調整輸入驗證與資料庫限制。
- 資料庫交易、條件更新與唯一請求 ID 保護庫存、抽獎次數及結果。結果不確定時應用原請求 ID 重試；交易失敗由資料庫回滾，並非自行補庫存。
- 一般活動及獎品存取使用 Spring Data JPA；抽獎次數與重複請求使用 PostgreSQL 原子 SQL，避免在高併發時先查詢再更新。正式選型可依查詢複雜度與團隊習慣評估 MyBatis。
- 設定庫存時會檢查畫面讀取的庫存是否仍為最新；期間若有人中獎，請重新整理後再修改，避免舊值覆蓋已扣減的庫存。單一活動的獎品鎖可能造成等待，容量需依實際負載量測。
- 目前庫存檢查不包含其他設定的版本；同一建立者從不同視窗並行修改名稱或機率時，後一次儲存可能覆蓋前一次。若要避免，需增加活動設定版本並在儲存時檢查。
- 鎖由共用 PostgreSQL 管理，能協調連到同一主庫的多個應用實例。若未來依活動分庫，同一活動的庫存、次數、請求與結果應路由至同一分片；跨庫交易需另行設計可靠訊息、冪等、重試與對帳。現階段未實作分庫及跨庫交易。
- 訪客識別有效期為 24 小時，清除瀏覽器資料或重新取得識別可形成新訪客，無法防止同一人重複參加；需要可靠的每人限制時應要求會員登入並搭配風控。
- 一般本機模式為單一服務及資料庫；另提供隔離的雙實例、負載平衡及資料庫手動切換演練（見下）。高流量前須量測同活動鎖等待、交易時長、連線池及認證成本；目前未完成壓力測試與正式環境高可用驗證。

### 本機多實例與資料庫切換演練

需要啟動 Docker Desktop；以下指令在 `Q2` 目錄執行。此環境使用獨立資料卷及本機示範密碼，不連接原有資料庫，亦不可用於正式環境。

```powershell
docker compose -p lottery-ha-demo -f ha-demo/compose.yml up -d --build
```

等兩個後端啟動後開啟 `http://localhost:18081`。負載平衡器回應標頭 `X-Demo-Backend` 可觀察請求分配。以下依序停止一個後端、停止主庫並手動提升備庫；每一步後可在畫面測試查詢與抽獎：

```powershell
docker compose -p lottery-ha-demo -f ha-demo/compose.yml stop application-a
docker compose -p lottery-ha-demo -f ha-demo/compose.yml stop primary
docker compose -p lottery-ha-demo -f ha-demo/compose.yml exec --user postgres standby pg_ctl -D /var/lib/postgresql/data promote
```

2026-12-04 本機演練觀察到兩個後端交替接收請求；停止一個後仍可查詢。提升備庫後，可建立訪客、查詢活動、抽獎及使用同一請求 ID 重試，資料庫僅有一筆該請求。這不是負載測試，也未驗證切換途中所有請求。

演練使用非同步複寫，故障時尚未複寫的已提交資料可能遺失，包括庫存與去重紀錄；不能保證零資料損失。提升備庫後**不可直接重啟舊主庫**，否則可能產生雙主；演練用資料要先備份或確認可丟棄，再依資料庫復原流程重建。正式環境需要叢集管理、自動故障偵測與隔離舊主庫、適當複寫策略、備份及監控；負載平衡器自身也需高可用。切換期間請求可能失敗，結果不確定時須以同一請求 ID 重試。

停止演練但保留其獨立資料：`docker compose -p lottery-ha-demo -f ha-demo/compose.yml down`。若要重新從乾淨資料演練，先確認演練資料可刪除，再使用 `docker compose -p lottery-ha-demo -f ha-demo/compose.yml down -v`；此操作會刪除演練專案的資料卷。

### 分庫分表的評估

目前資料量與流量尚未量測，不預設需要分庫分表。若單一資料庫的容量、寫入吞吐或維運負擔，在索引、查詢、交易與資源調整後仍無法滿足目標，再評估；應先訂出預期活動數、參加人數、峰值請求及資料保存量，並透過壓測確認瓶頸。分庫不一定能解決單一熱門活動的鎖競爭，也不等於高可用。

若不同活動的資料量或流量已超過單庫能力，可評估以活動 ID 分片，讓同一活動的庫存、次數、請求及結果留在同一分片，以保留本地交易；活動 ID 的產生、請求去重範圍、資料路由、跨活動查詢及分片遷移都要重新設計。若是單一熱門活動本身過載，仍需針對該活動量測並評估限流、交易及庫存方案。

分庫分表會增加資料庫資源、部署監控、備份、故障處理及資料遷移成本，也讓跨庫查詢與一致性更複雜。現階段先維持單庫，避免未達需求時增加不必要的資源與維護成本。
