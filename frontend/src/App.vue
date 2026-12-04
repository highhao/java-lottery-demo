<script setup>
import { computed, ref } from 'vue';
import PrizeWheel from './components/PrizeWheel.vue';
import { toBasisPoints, toPercent } from './probability.js';
import { message } from './locale.js';

const username = ref('');
const identity = ref(null);
const guestToken = ref(sessionStorage.getItem('lottery:guest-token') || '');
const campaignId = ref(null);
const password = ref('');
const signedIn = ref(false);
const loginOpen = ref(false);
const prizes = ref([]);
const remaining = ref(0);
const count = ref(1);
const result = ref([]);
const error = ref('');
const busy = ref(false);
const requestId = ref(null);
const pendingCount = ref(null);
const wheel = ref(null);
const campaigns = ref([]);
const newCampaignName = ref('');
const page = ref('play');
const adminOpen = ref(false);
const historyItems = ref([]);
const weightEdits = ref({});
const nameEdits = ref({});
const remainingEdits = ref({});
const noPrizeProbability = ref(1000);
const canConfigure = ref(false);
const historyOpen = ref(false);
const historyPage = ref(0);
const historyHasMore = ref(false);
const historyDetailId = ref(null);
const historyDetails = ref([]);
const historyDetailPage = ref(0);
const historyDetailHasNext = ref(false);
const maxBatchCount = computed(() => remaining.value);
const resultSummary = computed(() => {
  const counts = new Map();
  for (const prize of result.value) counts.set(prize, (counts.get(prize) || 0) + 1);
  return Array.from(counts, ([name, total]) => ({ name, total }));
});
const noPrizeEdit = computed(() => {
  try { return toPercent(10000 - prizes.value.reduce((sum, prize) => sum + toBasisPoints(weightEdits.value[prize.id], 1), 0)); }
  catch { return null; }
});
const maxDrawsPerUser = ref(20);
const pendingStorageKey = computed(() => `lottery:pending:campaign:${campaignId.value}:user:${identity.value?.displayName}`);

function loadPending() {
  const stored = sessionStorage.getItem(pendingStorageKey.value);
  if (!stored) return;
  const pending = JSON.parse(stored);
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(pending.requestId)
      || !Number.isInteger(pending.count) || pending.count < 1) {
    throw new Error(message('未完成的抽獎資料無效，請勿重複抽獎並聯繫管理員', 'The pending draw is invalid. Do not draw again; contact the administrator.'));
  }
  requestId.value = pending.requestId;
  pendingCount.value = pending.count;
  count.value = pending.count;
}

function clearPending() {
  sessionStorage.removeItem(pendingStorageKey.value);
  requestId.value = null;
  pendingCount.value = null;
}
const palette = ['#f2bd68', '#89cfc1', '#e9918e', '#8698df', '#d9aad1'];

async function api(path, options = {}) {
  const publicRequest = path === '/api/accounts/access' || path === '/api/identity/guest';
  const headers = { ...options.headers };
  if (!publicRequest) {
    headers.Authorization = identity.value?.identity === 'GUEST' || (!username.value && guestToken.value)
      ? `Bearer ${guestToken.value}` : `Basic ${btoa(`${username.value}:${password.value}`)}`;
  }
  const response = await fetch(path, { ...options, headers })
    .catch(() => { throw new Error(message('無法連線至後端', 'Unable to connect to the server')); });
  if (!response.ok) {
    let errorMessage = `${response.status}: ${response.statusText}`;
    let code;
    try { const body = await response.json(); errorMessage = body.error || errorMessage; code = body.code; } catch { /* Authentication may return no JSON. */ }
    const error = new Error(errorMessage);
    error.status = response.status;
    error.code = code;
    throw error;
  }
  const result = await response.json();
  if (!result.success) throw new Error(result.error || message('請求失敗', 'Request failed'));
  return result.data;
}

async function refresh() {
  const data = await api(`/api/campaigns/${campaignId.value}`);
  prizes.value = data.prizes.map(prize => ({ ...prize, weight: toBasisPoints(prize.probability, 1) }));
  remaining.value = data.remaining;
  noPrizeProbability.value = toBasisPoints(data.noPrizeProbability);
  canConfigure.value = data.canConfigure;
  if (!requestId.value) count.value = Math.max(1, Math.min(Number(count.value) || 1, maxBatchCount.value));
  maxDrawsPerUser.value = data.maxDrawsPerUser;
  weightEdits.value = Object.fromEntries(data.prizes.map(prize => [prize.id, prize.probability]));
  nameEdits.value = Object.fromEntries(data.prizes.map(prize => [prize.id, prize.name]));
  remainingEdits.value = Object.fromEntries(data.prizes.map(prize => [prize.id, prize.stock]));
}

async function startIdentity(preferredCampaignId = null) {
  identity.value = await api('/api/identity');
  campaigns.value = await api('/api/campaigns');
  campaignId.value = campaigns.value.some(item => item.id === preferredCampaignId)
    ? preferredCampaignId : campaigns.value[0]?.id ?? null;
  if (campaignId.value) {
    await refresh();
    loadPending();
  } else {
    prizes.value = []; remaining.value = 0; canConfigure.value = false;
  }
  signedIn.value = true;
}

async function login() {
  busy.value = true; error.value = '';
  const previousIdentity = identity.value;
  const previousCampaignId = campaignId.value;
  try {
    identity.value = null;
    await api('/api/accounts/access', { method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: username.value, password: password.value }) });
    await startIdentity(previousCampaignId);
    loginOpen.value = false;
    historyOpen.value = false;
    result.value = [];
  } catch (e) {
    identity.value = previousIdentity;
    error.value = e.message;
  }
  finally { busy.value = false; }
}

async function enterGuest() {
  busy.value = true; error.value = '';
  try {
    username.value = ''; password.value = ''; identity.value = null;
    if (!guestToken.value) {
      const guest = await api('/api/identity/guest', { method: 'POST' });
      guestToken.value = guest.token;
      sessionStorage.setItem('lottery:guest-token', guest.token);
    }
    await startIdentity();
  } catch (e) {
    guestToken.value = ''; sessionStorage.removeItem('lottery:guest-token'); error.value = e.message;
  } finally { busy.value = false; }
}

function logout() {
  signedIn.value = false; identity.value = null; password.value = ''; requestId.value = null;
  result.value = []; historyOpen.value = false; loginOpen.value = false; page.value = 'play'; error.value = '';
}

async function draw(requestedCount) {
  if (busy.value) return;
  if (identity.value?.identity === 'GUEST') {
    error.value = '';
    loginOpen.value = true;
    return;
  }
  if (!requestId.value && (!Number.isInteger(requestedCount) || requestedCount < 1 || requestedCount > maxBatchCount.value)) {
    error.value = message(`抽獎次數須為 1 至 ${maxBatchCount.value} 的整數。`, `Draw count must be an integer from 1 to ${maxBatchCount.value}.`);
    return;
  }
  busy.value = true; error.value = '';
  try {
    if (!requestId.value) {
      const pending = { requestId: crypto.randomUUID(), count: requestedCount };
      sessionStorage.setItem(pendingStorageKey.value, JSON.stringify(pending));
      requestId.value = pending.requestId;
      pendingCount.value = pending.count;
    }
    const data = await api(`/api/campaigns/${campaignId.value}/draws`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ requestId: requestId.value, count: pendingCount.value })
    });
    result.value = [];
    await wheel.value.spin(data.results);
    result.value = data.results.map(item => item.prizeName);
    clearPending();
    try { await refresh(); } catch { error.value = message('抽獎已完成，但更新剩餘次數失敗，請重新登入查詢。', 'The draw completed, but the remaining count could not be refreshed. Sign in again to check.'); }
  } catch (e) {
    if (['SYS_002', 'LOT_006', 'LOT_010', 'LOT_009'].includes(e.code)) {
      clearPending();
      error.value = e.message;
    } else {
      error.value = requestId.value
        ? message(`${e.message}。再次按抽獎會使用相同請求編號重試。`, `${e.message}. Press draw again to retry the same request.`)
        : message(`無法保存請求識別碼，未送出抽獎：${e.message}`, `The request ID could not be saved; the draw was not submitted: ${e.message}`);
    }
  }
  finally { busy.value = false; }
}

async function switchCampaign(id) {
  if (busy.value || !id) return;
  busy.value = true; error.value = '';
  try {
    campaignId.value = Number(id); requestId.value = null; pendingCount.value = null;
    result.value = []; historyOpen.value = false;
    await refresh(); loadPending(); page.value = 'play';
  } catch (e) { error.value = e.message; }
  finally { busy.value = false; }
}

async function createCampaign() {
  if (!newCampaignName.value.trim()) { error.value = message('請輸入活動名稱。', 'Enter a campaign name.'); return; }
  busy.value = true; error.value = '';
  try {
    const created = await api('/api/campaigns', { method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name: newCampaignName.value.trim() }) });
    campaigns.value = await api('/api/campaigns');
    newCampaignName.value = ''; campaignId.value = created.id; requestId.value = null; pendingCount.value = null;
    result.value = []; historyOpen.value = false;
    await refresh(); loadPending(); page.value = 'play';
  } catch (e) { error.value = e.message; }
  finally { busy.value = false; }
}

async function loadHistory(page = 0) {
  busy.value = true; error.value = '';
  try {
    const data = await api(`/api/campaigns/${campaignId.value}/history?page=${page}`);
    historyItems.value = data.items;
    historyHasMore.value = data.hasNext;
    historyPage.value = data.page;
    historyDetailId.value = null;
    historyOpen.value = true;
  } catch (exception) { error.value = exception.message; }
  finally { busy.value = false; }
}

async function loadHistoryDetails(requestId, page = 0) {
  busy.value = true; error.value = '';
  try {
    const data = await api(`/api/campaigns/${campaignId.value}/history/${requestId}?page=${page}`);
    historyDetailId.value = requestId;
    historyDetails.value = data.items;
    historyDetailPage.value = data.page;
    historyDetailHasNext.value = data.hasNext;
  } catch (exception) { error.value = exception.message; }
  finally { busy.value = false; }
}

async function saveConfiguration() {
  busy.value = true; error.value = '';
  try {
    const configuredPrizes = prizes.value.map(p => ({
      prizeId: p.id, name: nameEdits.value[p.id], stock: remainingEdits.value[p.id], expectedStock: p.stock,
      probability: toPercent(toBasisPoints(weightEdits.value[p.id], 1))
    }));
    if (configuredPrizes.reduce((sum, prize) => sum + toBasisPoints(prize.probability, 1), 0) > 10000) {
      throw new Error(message('獎品機率合計不可超過 100%。', 'Total prize probability cannot exceed 100%.'));
    }
    await api(`/api/campaigns/${campaignId.value}/configuration`, {
      method: 'PUT', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ maxDrawsPerUser: maxDrawsPerUser.value,
        prizes: configuredPrizes })
    });
    await refresh();
  } catch (exception) { error.value = exception.message; }
  finally { busy.value = false; }
}
</script>

<template>
  <main>
    <header><span class="mark">✦</span><div><small>LUCKY WHEEL</small><h1>幸運轉盤</h1></div></header>
    <section v-if="!signedIn" class="login card">
      <h2>開始體驗</h2><p>輸入帳號密碼登入；帳號不存在時會自動建立會員。</p>
      <label>帳號<input v-model="username" autocomplete="username" maxlength="32" aria-describedby="username-hint"></label>
      <p id="username-hint" class="input-hint">3～32 位英文字母、數字或底線。</p>
      <label>密碼<input v-model="password" type="password" autocomplete="current-password" maxlength="64" aria-describedby="password-hint" @keyup.enter="login"></label>
      <p id="password-hint" class="input-hint">8～64 位非空白英文字母、數字或符號。</p>
      <button :disabled="busy || !username || !password" @click="login">登入或註冊</button>
      <button class="secondary" :disabled="busy" @click="enterGuest">免登入，以訪客身分使用</button>
      <p class="error" role="alert">{{ error }}</p>
    </section>
    <section v-if="signedIn && page === 'campaigns' && identity?.identity === 'MEMBER'" class="card campaign-card">
      <div class="campaign-title"><div><p class="eyebrow">CAMPAIGNS</p><h2>活動轉盤</h2></div><button class="small secondary" :disabled="busy" @click="page = 'play'">返回轉盤</button></div>
      <label>目前活動<select :value="campaignId" :disabled="busy" @change="switchCampaign($event.target.value)"><option v-for="campaign in campaigns" :key="campaign.id" :value="campaign.id">{{ campaign.name }}</option></select></label>
      <div class="campaign-create"><label>新增活動名稱<input v-model="newCampaignName" maxlength="100" placeholder="例如：週年慶抽獎"></label><button class="small" :disabled="busy" @click="createCampaign">新增活動</button></div>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
    </section>
    <section v-if="signedIn && page === 'play'" class="card campaign-select">
      <label>選擇活動<select :value="campaignId" :disabled="busy || !campaigns.length" @change="switchCampaign($event.target.value)"><option v-if="!campaigns.length" value="">目前沒有可參加的活動</option><option v-for="campaign in campaigns" :key="campaign.id" :value="campaign.id">{{ campaign.name }}</option></select></label>
      <button v-if="identity?.identity === 'MEMBER'" class="secondary" :disabled="busy" @click="page = 'campaigns'">建立及管理活動</button>
      <button class="secondary" :disabled="busy" @click="logout">切換身分</button>
    </section>
    <section v-if="signedIn && page === 'play' && campaignId" class="layout">
      <div class="wheel-card card"><PrizeWheel ref="wheel" :prizes="prizes" :no-prize-probability="noPrizeProbability"/><p class="wheel-note">依照活動機率抽選，結果由後端決定</p></div>
      <div class="details card"><p class="eyebrow">DEMO CAMPAIGN</p><h2>試試你的手氣</h2><p v-if="identity?.identity === 'GUEST'">訪客瀏覽中，登入會員後可抽獎</p><p v-else>會員：{{ identity?.displayName }} · 剩餘 <strong>{{ remaining }}</strong> 次</p>
        <ul><li v-for="(prize, index) in prizes" :key="prize.id"><span><i :style="{background: palette[index % palette.length]}"/>{{ prize.name }}</span><span>庫存 {{ prize.stock }} · 機率 {{ toPercent(prize.weight) }}%</span></li><li><span><i style="background: #dce2e8"/>銘謝惠顧</span><span>機率 {{ toPercent(noPrizeProbability) }}%</span></li></ul>
        <div class="draw-actions">
          <label v-if="identity?.identity === 'MEMBER'">抽獎次數
            <select v-model.number="count" v-if="maxBatchCount <= 1000 || requestId" :disabled="busy || !!requestId || maxBatchCount === 0">
              <option v-if="maxBatchCount === 0 && !requestId" :value="1">沒有剩餘次數</option>
              <option v-if="requestId" :value="pendingCount">{{ pendingCount }} 次</option>
              <option v-for="option in (requestId ? 0 : maxBatchCount)" :key="option" :value="option">{{ option }} 次</option>
            </select>
            <input v-else v-model.number="count" type="number" min="1" :max="maxBatchCount" step="1" :disabled="busy">
          </label>
          <button :disabled="busy || (identity?.identity === 'MEMBER' && !requestId && maxBatchCount === 0)" @click="draw(requestId ? pendingCount : count)">
            {{ busy ? '處理中…' : identity?.identity === 'GUEST' ? '登入後抽獎' : requestId ? '重試原請求' : '立即抽獎' }}
          </button>
        </div>
        <button v-if="identity?.identity === 'MEMBER'" class="secondary" :disabled="busy" @click="loadHistory(0)">查看我的紀錄</button>
        <div v-if="result.length" class="result" aria-live="polite"><strong>抽獎結果（共 {{ result.length }} 次）</strong><ul><li v-for="item in resultSummary" :key="item.name"><span>{{ item.name }}</span><strong>{{ item.total }} 次</strong></li></ul></div>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
      </div>
    </section>
    <section v-if="signedIn && page === 'play' && canConfigure" class="admin card">
      <div class="admin-heading"><div><p class="eyebrow">CONFIGURATION</p><h2>活動設定</h2></div><button class="small secondary" @click="adminOpen = !adminOpen">{{ adminOpen ? '收合' : '開啟設定' }}</button></div>
      <div v-if="adminOpen">
        <p>機率以百分比輸入，最多兩位小數，三項獎品機率須各不相同。銘謝惠顧會自動帶入剩餘機率。</p>
        <div v-for="prize in prizes" :key="prize.id" class="admin-row"><label>名稱<input v-model="nameEdits[prize.id]" maxlength="100"></label><label>剩餘數量<input v-model.number="remainingEdits[prize.id]" type="number" min="0"></label><label>機率（%）<input v-model="weightEdits[prize.id]" type="number" min="0.01" max="100" step="0.01"></label></div>
        <div class="admin-row"><div class="calculated">銘謝惠顧機率 <strong>{{ noPrizeEdit === null ? '請先填寫有效機率' : noPrizeEdit + '%' }}</strong></div><label>每人上限<input v-model.number="maxDrawsPerUser" type="number" min="1"></label></div>
        <button :disabled="busy" @click="saveConfiguration">儲存完整設定</button>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
      </div>
    </section>
    <div v-if="signedIn && loginOpen" class="login-overlay" @click.self="loginOpen = false">
      <section class="login-dialog card" role="dialog" aria-modal="true" aria-labelledby="member-login-title">
        <h2 id="member-login-title">登入會員</h2><p>登入後回到目前活動，查看剩餘次數。</p>
        <label>帳號<input v-model="username" autocomplete="username" maxlength="32"></label>
        <label>密碼<input v-model="password" type="password" autocomplete="current-password" maxlength="64" @keyup.enter="login"></label>
        <p class="input-hint">帳號 3～32 位英數字或底線；密碼 8～64 位非空白英文、數字或符號。未註冊時將建立帳號。</p>
        <button :disabled="busy || !username || !password" @click="login">登入或註冊</button>
        <button class="secondary" :disabled="busy" @click="loginOpen = false; password = ''; error = ''">取消</button>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
      </section>
    </div>
    <section v-if="signedIn && page === 'play' && historyOpen" class="card history-list">
      <div class="history-heading"><div><p class="eyebrow">MY HISTORY</p><h2>我的抽獎紀錄</h2></div><button class="small secondary" @click="historyOpen = false">關閉</button></div>
      <p v-if="!historyItems.length">目前沒有抽獎紀錄。</p>
      <ul v-else class="history-items">
        <li v-for="item in historyItems" :key="item.requestId" class="history-entry">
          <div class="history-entry-heading"><time>{{ new Date(item.createdAt).toLocaleString() }}</time><strong>抽獎 {{ item.drawCount }} 次</strong></div>
          <div class="history-summary"><span v-for="part in item.summary" :key="`${part.prizeId}-${part.prizeName}`">{{ part.prizeName }} × {{ part.count }}</span></div>
          <button class="small secondary" :disabled="busy" @click="historyDetailId === item.requestId ? historyDetailId = null : loadHistoryDetails(item.requestId)">{{ historyDetailId === item.requestId ? '收合明細' : '查看明細' }}</button>
          <div v-if="historyDetailId === item.requestId" class="history-details">
            <div v-for="detail in historyDetails" :key="detail.sequence">第 {{ detail.sequence }} 次：{{ detail.prizeName }}</div>
            <div class="pagination"><button class="secondary" :disabled="busy || historyDetailPage === 0" @click="loadHistoryDetails(item.requestId, historyDetailPage - 1)">上一頁</button><span>第 {{ historyDetailPage + 1 }} 頁</span><button class="secondary" :disabled="busy || !historyDetailHasNext" @click="loadHistoryDetails(item.requestId, historyDetailPage + 1)">下一頁</button></div>
          </div>
        </li>
      </ul>
      <div class="pagination"><button class="secondary" :disabled="busy || historyPage === 0" @click="loadHistory(historyPage - 1)">上一頁</button><span>第 {{ historyPage + 1 }} 頁</span><button class="secondary" :disabled="busy || !historyHasMore" @click="loadHistory(historyPage + 1)">下一頁</button></div>
    </section>
  </main>
</template>

<style>
:root{font-family:system-ui,sans-serif;color:#283348;background:#f5f3ed}*{box-sizing:border-box}body{margin:0}main{max-width:1050px;margin:auto;padding:36px 24px}header{display:flex;align-items:center;gap:13px;margin-bottom:38px}.mark{display:grid;place-items:center;background:#e4a456;color:white;width:44px;height:44px;border-radius:14px;font-size:24px}small,.eyebrow{font-size:11px;font-weight:700;letter-spacing:.16em;color:#9b794d}h1{font-size:20px;margin:2px 0}h2{font-size:28px;margin:4px 0 12px}.card{background:#fff;border:1px solid #ece7df;border-radius:24px;box-shadow:0 18px 50px #352c1a0c;padding:30px}.login{max-width:430px;margin:8vh auto}.layout{display:grid;grid-template-columns:1fr 1fr;gap:24px}.wheel-card{display:flex;align-items:center;flex-direction:column;justify-content:center;min-height:490px}.wheel{width:min(100%,330px);aspect-ratio:1;border-radius:50%;border:12px solid #f6f0e7;box-shadow:0 0 0 2px #decaa7,0 16px 30px #6f4e291a;display:grid;place-items:center}.hub{display:grid;place-items:center;background:#fff;border:6px solid #f4ebde;width:65px;height:65px;border-radius:50%;color:#d99b4f;font-size:28px}.pointer{font-size:30px;color:#654d37;margin-bottom:-5px;z-index:1}.wheel-note{color:#8c8a85;font-size:13px;margin-top:30px}.details>p,.login>p{color:#7c8490;line-height:1.6}.details strong{color:#d48a39}ul{list-style:none;padding:8px 0;margin:18px 0;border-top:1px solid #eee}li{display:flex;justify-content:space-between;gap:8px;padding:12px 0;border-bottom:1px solid #f2eee9;font-size:14px}li span:last-child{color:#89909a;font-size:12px}i{display:inline-block;width:10px;height:10px;border-radius:50%;margin-right:9px}label{display:block;font-size:13px;font-weight:600;margin:16px 0}input,select{display:block;width:100%;padding:12px;margin-top:8px;border:1px solid #d9dce1;border-radius:10px;font:inherit;background:white}button{width:100%;padding:14px;border:0;border-radius:12px;background:#d79246;color:white;font-size:15px;font-weight:700;cursor:pointer}button:disabled{opacity:.5;cursor:default}.result{background:#f9f4eb;border-radius:12px;padding:14px;margin-top:16px}.result p{margin:8px 0 0}.error{color:#b33232!important;font-size:13px;line-height:1.5}@media(max-width:720px){main{padding:24px 16px}.layout{grid-template-columns:1fr}.wheel-card{min-height:360px}.card{padding:22px}.wheel{max-width:260px}header{margin-bottom:24px}}
.wheel{transition:transform 2s cubic-bezier(.18,.7,.22,1)}@media(prefers-reduced-motion:reduce){.wheel{transition:none}}
.secondary{background:#edf0f4;color:#42536a;margin-top:8px}.admin,.history-list{margin-top:24px}.admin-heading{display:flex;align-items:center;justify-content:space-between;gap:20px}.small{width:auto;padding:10px 16px}.admin-actions{display:flex;gap:8px;margin-bottom:20px}.admin-actions button{background:#647991}.admin-row{display:flex;align-items:end;gap:10px;border-top:1px solid #eee;padding:10px 0}.admin-row strong{min-width:100px}.admin-row label{flex:1;min-width:0;margin:0}.admin-row button{width:auto;padding:12px;white-space:nowrap}.admin-row input{min-width:0}@media(max-width:720px){.admin-row,.admin-actions{flex-wrap:wrap}.admin-row strong{width:100%}.admin-row label{flex:1 1 38%}}
.history-heading{display:flex;justify-content:space-between;align-items:center;gap:16px}.history-items li{align-items:center;gap:12px}.history-items strong{overflow-wrap:anywhere}.history-items time{color:#89909a;font-size:13px;white-space:nowrap}.pagination{display:flex;justify-content:center;align-items:center;gap:12px}.pagination button{width:auto;min-width:90px}.pagination span{white-space:nowrap}@media(max-width:480px){.history-items li{align-items:flex-start;flex-direction:column}.history-heading h2{font-size:22px}.pagination{gap:6px}.pagination button{min-width:0;padding:10px}.pagination span{font-size:13px}}
.campaign-card{margin-bottom:24px}.campaign-title,.campaign-create{display:flex;justify-content:space-between;align-items:center;gap:16px}.campaign-create label{flex:1}.calculated{flex:1;color:#637080;font-size:14px}.calculated strong{display:block;color:#283348;margin-top:8px}@media(max-width:480px){.campaign-title,.campaign-create{align-items:stretch;flex-direction:column}.campaign-create .small{width:100%}}
.campaign-select{margin-bottom:24px}.campaign-select label{margin-top:0}
.input-hint{color:#68788a;font-size:12px;line-height:1.5;margin:-10px 0 12px}
.login-overlay{position:fixed;inset:0;background:#0008;display:grid;place-items:center;padding:16px;z-index:100}.login-dialog{width:min(100%,430px);max-height:90vh;overflow:auto}.login-dialog .input-hint{margin:0 0 12px}
.history-items .history-entry{display:block;padding:16px 0}.history-entry-heading{display:flex;justify-content:space-between;gap:12px;flex-wrap:wrap}.history-summary{display:flex;gap:8px;flex-wrap:wrap;margin:10px 0}.history-summary span{background:#f9f4eb;color:#654d37!important;border-radius:8px;padding:6px 10px;font-size:13px!important}.history-details{padding:12px;background:#f8f9fb;border-radius:10px;margin-top:10px;line-height:1.9}
</style>
