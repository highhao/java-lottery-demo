# Q2 電商轉盤抽獎

Spring Boot、Vue、PostgreSQL 與 Flyway 實作的電商轉盤。訪客可瀏覽活動；會員登入後可抽獎，多位會員共用獎品庫存。

---

## 使用情境

以下為本範例的情境設定：

- 訪客可查看活動、獎品、機率與庫存。按「登入後抽獎」可登入或註冊；登入後留在目前活動，不會自動抽獎。
- 會員可抽獎、查看自己的紀錄及建立活動；只有建立者可修改該活動的獎品設定。
- 三種獎品的機率須彼此不同，以百分比輸入，最多兩位小數；剩餘機率自動計為銘謝惠顧。抽到售罄獎品視為未中獎。
- 每個活動可設定會員抽獎次數上限；會員共用庫存，次數與紀錄依帳號計算。

會員帳號不保證對應唯一真人。訪客、會員與活動建立者的權限是本範例的假設。

---

## 啟動

### Docker

需安裝並啟動 Docker Desktop。在專案目錄執行：

```powershell
docker compose up --build
```

啟動後開啟 [http://localhost:8081](http://localhost:8081)。停止時執行 `docker compose down`；資料庫資料會保留在 Docker volume。

預設資料庫密碼僅供本機示範，可透過 `LOTTERY_DB_PASSWORD` 設定。若 volume 已建立，修改環境變數不會自動變更資料庫密碼。

### Windows 本機

需要 JDK 17 或 21、Maven、Node.js 與 PostgreSQL。先建立獨立空資料庫，在專案目錄的 PowerShell 執行：

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/lottery"
$env:DB_USER = "你的資料庫帳號"
$env:DB_PASSWORD = "你的資料庫密碼"
.\scripts\start-local.bat
```

前後端啟動後開啟 [http://localhost:5174](http://localhost:5174)；關閉腳本開啟的視窗即可停止。變數只影響目前視窗及子程序，請勿提交真實密碼。

首次啟動會安裝前端依賴；若提示依賴不完整，請先關閉使用該前端的程序，再於 `frontend` 執行 `npm ci`。

預設埠衝突時，可設定 `Q2_BACKEND_PORT`、`Q2_FRONTEND_PORT` 後執行腳本；Docker 可設定 `Q2_DOCKER_PORT`。

### IntelliJ

開啟 `backend`，載入 Maven 並設定 JDK 17 或 21。在 Run Configuration 設定 `demo` profile 和資料庫連線變數後，執行 `Application`。前端另於 `frontend` 執行 `npm ci --include=dev` 及 `npm run dev -- --port 5174`。

Flyway 以 `db/migration` 建立資料表，`demo` profile 額外載入 `db/demo` 示範資料。請使用獨立資料庫；舊 migration 內容不同時，不要直接執行 Flyway repair。

---

## API 與錯誤訊息

啟動後可開啟 [Swagger 文件](http://localhost:8081/swagger-ui/index.html) 查看路由、參數與授權方式。

- 抽獎請求由前端產生 `requestId`；結果不確定時，應以相同 ID 及次數重試。
- 錯誤回應使用固定 `code` 與顯示訊息 `error`；例如抽獎次數不足為 `LOT_010`。
- `Accept-Language` 支援 `zh-TW`、`en-US`；未指定或不支援時預設繁體中文。畫面其他文字以中文為主。
- 設定獎品時使用 `expectedStock` 檢查庫存是否已變更，避免舊畫面覆寫抽獎後庫存。

---

## 測試

### Postman

匯入 [Q2 Postman Collection](postman/Q2.postman_collection.json)，確認 Collection 變數 `baseUrl` 為後端網址，再依編號順序執行；也可使用 Collection Runner 一次執行。

預設網址為 `http://localhost:18082`；使用標準啟動埠時改為 `http://localhost:8081`。

測試情境包含訪客權限、會員登入、活動設定、單次與多次抽獎、重複請求、次數上限及無效輸入。

集合每次執行會建立新的示範會員與活動，資料留在目前資料庫，請使用測試環境。Postman 測試不取代高併發或壓力測試。

### 單元與整合測試

在專案目錄執行：

```powershell
mvn -f backend/pom.xml test
```

2026-12-05 使用 JDK 21 與獨立 PostgreSQL 16 執行完整測試：**63 項通過，0 失敗、0 跳過**。另以 PostgreSQL 驗證含 SQL 語法的活動名稱會當作文字儲存。測試涵蓋：

- 獎品機率分布與區間邊界、庫存耗盡及輸入錯誤。
- 訪客與會員權限、帳密驗證及個人紀錄分頁。
- 多人競爭庫存、同一會員競爭次數、重複請求與交易回滾。

資料庫測試預設會跳過。要執行併發測試，先建立**專用空資料庫 `lottery_test`**，再設定連線：

```powershell
$env:LOTTERY_TEST_DB_URL = "jdbc:postgresql://localhost:5432/lottery_test"
$env:LOTTERY_TEST_DB_USER = "你的測試資料庫帳號"
$env:LOTTERY_TEST_DB_PASSWORD = "你的測試資料庫密碼"
mvn -f backend/pom.xml '-Dtest=LotteryPostgresConcurrencyTest' test
```

此測試會修改測試資料庫。若顯示 `Skipped`，請檢查環境變數；移除 `-Dtest` 參數可連同其他測試一起執行。

---

## 併發與部署考量

抽獎的請求去重、會員次數、庫存與結果在同一 PostgreSQL 交易中處理。庫存以資料庫鎖及條件更新防止超抽；服務實例共用同一主庫時可使用相同控制方式。

服務保持無狀態，可搭配負載平衡器增加實例。資料來源與連線池參數可透過環境變數切換。活動設定檢查庫存變更，但不同視窗同時修改名稱或機率時，後一次設定仍可能覆蓋前一次。

目前採單庫，尚未量測高流量；只有在容量、寫入或維運負擔確實超過需求時，才評估依活動分庫分表。分庫也無法直接解決單一熱門活動的鎖競爭。

### 本機切換演練

需要 Docker Desktop，在專案目錄執行：

```powershell
docker compose -p lottery-ha-demo -f ha-demo/compose.yml up -d --build
```

開啟 [http://localhost:18081](http://localhost:18081)。此環境使用獨立資料卷，回應標頭 `X-Demo-Backend` 可觀察請求分配。停止一個後端、停止主庫並手動提升備庫：

```powershell
docker compose -p lottery-ha-demo -f ha-demo/compose.yml stop application-a
docker compose -p lottery-ha-demo -f ha-demo/compose.yml stop primary
docker compose -p lottery-ha-demo -f ha-demo/compose.yml exec --user postgres standby pg_ctl -D /var/lib/postgresql/data promote
```

本機演練涵蓋雙實例分流與手動提升備庫；高流量壓測、正式環境自動故障切換及切換期間交易尚未驗證。

演練使用非同步複寫，故障時尚未複寫的已提交資料可能遺失；提升備庫後不可直接重啟舊主庫，避免雙主。正式部署需另處理自動選主、舊主隔離、備份與監控。

停止演練並保留資料：

```powershell
docker compose -p lottery-ha-demo -f ha-demo/compose.yml down
```
