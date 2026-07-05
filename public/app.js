const API = "/api/accounts";

const accSelect = document.getElementById("acc-select");
const passbookEmpty = document.getElementById("passbook-empty");
const passbookContent = document.getElementById("passbook-content");
const pbHolder = document.getElementById("pb-holder");
const pbAccnum = document.getElementById("pb-accnum");
const pbBalance = document.getElementById("pb-balance");
const pbRows = document.getElementById("pb-rows");
const stampRingFill = document.getElementById("stamp-ring-fill");
const stampValue = document.getElementById("stamp-value");
const slipMessage = document.getElementById("slip-message");
const clock = document.getElementById("clock");

const RING_CIRCUMFERENCE = 2 * Math.PI * 52; // matches r=52 in the SVG

let currentAccount = null;

// ---------------------------------------------------------------
// Clock (masthead, purely atmospheric — ledger stationery detail)
// ---------------------------------------------------------------
function tickClock() {
  const now = new Date();
  clock.textContent = now.toLocaleDateString(undefined, {
    weekday: "short", year: "numeric", month: "short", day: "numeric",
  }) + "  " + now.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });
}
tickClock();
setInterval(tickClock, 30000);

// ---------------------------------------------------------------
// Panel toggling (deposit / withdraw / new account forms)
// ---------------------------------------------------------------
document.querySelectorAll(".btn-line").forEach((btn) => {
  btn.addEventListener("click", () => {
    const target = btn.dataset.panel;
    const targetPanel = document.getElementById(`form-${target}`);
    const wasOpen = !targetPanel.hidden;

    ["deposit", "withdraw", "new"].forEach((name) => {
      document.getElementById(`form-${name}`).hidden = true;
    });

    targetPanel.hidden = wasOpen; // if it was already open, this closes it; else opens it
    setMessage("", true);
  });
});

function setMessage(msg, ok = false) {
  slipMessage.textContent = msg;
  slipMessage.className = "slip-message" + (ok ? " ok" : "");
}

// ---------------------------------------------------------------
// API helpers
// ---------------------------------------------------------------
async function apiGet(path) {
  const res = await fetch(API + path);
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Request failed");
  return data;
}

async function apiPost(path, body) {
  const res = await fetch(API + path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Request failed");
  return data;
}

// ---------------------------------------------------------------
// Account list + selection
// ---------------------------------------------------------------
async function refreshAccountList(selectAccNum) {
  const accounts = await apiGet("");
  accSelect.innerHTML = '<option value="">— select account —</option>';
  accounts.forEach((acc) => {
    const opt = document.createElement("option");
    opt.value = acc.accountNumber;
    opt.textContent = `${acc.accountNumber} — ${acc.holderName}`;
    accSelect.appendChild(opt);
  });
  if (selectAccNum) {
    accSelect.value = selectAccNum;
    loadAccount(selectAccNum);
  }
}

accSelect.addEventListener("change", () => {
  if (accSelect.value) loadAccount(accSelect.value);
  else showEmptyPassbook();
});

function showEmptyPassbook() {
  currentAccount = null;
  passbookEmpty.hidden = false;
  passbookContent.hidden = true;
}

async function loadAccount(accNum) {
  try {
    const acc = await apiGet(`/${accNum}`);
    const history = await apiGet(`/${accNum}/history`);
    currentAccount = acc;
    renderPassbook(acc, history);
  } catch (e) {
    setMessage(e.message);
  }
}

function renderPassbook(acc, history) {
  passbookEmpty.hidden = true;
  passbookContent.hidden = false;

  pbHolder.textContent = acc.holderName;
  pbAccnum.textContent = acc.accountNumber;
  pbBalance.textContent = formatMoney(acc.balance);

  const limit = acc.creditLimit || 0;
  const available = acc.availableCredit ?? limit;
  const availableFraction = limit > 0 ? Math.max(0, Math.min(1, available / limit)) : 0;
  stampRingFill.style.strokeDasharray = RING_CIRCUMFERENCE;
  stampRingFill.style.strokeDashoffset = RING_CIRCUMFERENCE * (1 - availableFraction);
  stampValue.textContent = formatMoney(available);

  pbRows.innerHTML = "";
  if (history.length === 0) {
    pbRows.innerHTML = '<div class="pb-empty-row">No transactions posted yet.</div>';
    return;
  }
  history.slice().reverse().forEach((t) => {
    const row = document.createElement("div");
    row.className = "pb-row";
    const typeClass = t.type === "DEPOSIT" ? "type-deposit"
      : t.type === "WITHDRAW" ? "type-withdraw" : "type-open";
    const sign = t.type === "WITHDRAW" ? "−" : t.type === "DEPOSIT" ? "+" : "";
    row.innerHTML = `
      <span>${t.timestamp}</span>
      <span class="${typeClass}">${t.type}</span>
      <span class="amount ${typeClass}">${sign}${formatMoney(t.amount)}</span>
      <span class="balance">${formatMoney(t.balanceAfter)}</span>
    `;
    pbRows.appendChild(row);
  });
}

function formatMoney(value) {
  const n = Number(value);
  return "₹" + n.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

// ---------------------------------------------------------------
// Forms
// ---------------------------------------------------------------
document.getElementById("form-new").addEventListener("submit", async (e) => {
  e.preventDefault();
  const holderName = document.getElementById("new-name").value.trim();
  const openingBalance = parseFloat(document.getElementById("new-opening").value);
  const creditLimit = parseFloat(document.getElementById("new-limit").value);

  try {
    const acc = await apiPost("", { holderName, openingBalance, creditLimit });
    setMessage(`Account ${acc.accountNumber} opened for ${acc.holderName}.`, true);
    e.target.reset();
    e.target.hidden = true;
    await refreshAccountList(acc.accountNumber);
  } catch (err) {
    setMessage(err.message);
  }
});

document.getElementById("form-deposit").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!currentAccount) { setMessage("Select an account first."); return; }
  const amount = parseFloat(document.getElementById("deposit-amount").value);
  try {
    await apiPost(`/${currentAccount.accountNumber}/deposit`, { amount });
    setMessage("Deposit posted.", true);
    e.target.reset();
    await loadAccount(currentAccount.accountNumber);
  } catch (err) {
    setMessage(err.message);
  }
});

document.getElementById("form-withdraw").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!currentAccount) { setMessage("Select an account first."); return; }
  const amount = parseFloat(document.getElementById("withdraw-amount").value);
  try {
    await apiPost(`/${currentAccount.accountNumber}/withdraw`, { amount });
    setMessage("Withdrawal posted.", true);
    e.target.reset();
    await loadAccount(currentAccount.accountNumber);
  } catch (err) {
    setMessage(err.message);
  }
});

// ---------------------------------------------------------------
// Init
// ---------------------------------------------------------------
refreshAccountList();
