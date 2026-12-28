import React, { useState, useEffect } from "react";
import { createRoot } from "react-dom/client";
import {
  Layers,
  ArrowRight,
  ArrowUpRight,
  ArrowDownLeft,
  Sun,
  Moon,
  LogOut,
  Plus,
  Minus,
  Send,
  Activity,
  Wifi,
  RefreshCw,
  X,
} from "lucide-react";

const money = (n) =>
  Number(n).toLocaleString("en-IN", { style: "currency", currency: "INR" });
const names = {
  TRANSFER_IN: "Transfer received",
  TRANSFER_OUT: "Transfer sent",
  DEPOSIT: "Deposit",
  WITHDRAWAL: "Withdrawal",
};
const Brand = () => (
  <strong className="brand">
    <Layers /> FinVault
  </strong>
);
function Card({ name, account, balance }) {
  return (
    <section className="card">
      <svg
        className="waves"
        viewBox="0 0 480 270"
        preserveAspectRatio="none"
        aria-hidden="true"
      >
        {Array.from({ length: 42 }, (_, i) => (
          <path
            key={i}
            d={
              "M -20 " +
              (160 + i * 4) +
              " C 190 " +
              (320 + i * 4) +
              " 315 " +
              (-160 + i * 9) +
              " 505 " +
              (38 + i * 5)
            }
          />
        ))}
      </svg>
      <div className="row">
        <Brand />
        <Wifi style={{ transform: "rotate(90deg)" }} />
      </div>
      <div>
        <small>Available balance</small>
        <h2>{money(balance)}</h2>
      </div>
      <div className="row">
        <b>{name}</b>
        <span>Account #{account}</span>
      </div>
    </section>
  );
}

function App() {
  const [dark, theme] = useState(localStorage.theme === "dark"),
    [session, login] = useState(null);
  const [signup, mode] = useState(false),
    [busy, wait] = useState(false),
    [error, fail] = useState(""),
    [notice, notify] = useState("");
  const [accounts, setAccounts] = useState([]),
    [id, select] = useState(0),
    [rows, history] = useState([]),
    [action, show] = useState("");
  const account = accounts.find((a) => a.id === id);
  useEffect(() => {
    document.body.classList.toggle("dark", dark);
    localStorage.theme = dark ? "dark" : "light";
  }, [dark]);
  function logout() {
    login(null);
    setAccounts([]);
    select(0);
    history([]);
    show("");
    fail("");
    notify("");
    mode(false);
  }
  async function api(path, data, token = session?.token) {
    const res = await fetch("/api/" + path, {
      method: data ? "POST" : "GET",
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: "Bearer " + token } : {}),
      },
      body: data ? JSON.stringify(data) : undefined,
    });
    if (res.status === 401) {
      if (token) logout();
      throw Error(
        token
          ? "Session ended. Please sign in again."
          : "Check your email and password.",
      );
    }
    const value = await res.json().catch(() => ({}));
    if (!res.ok)
      throw Error(
        res.status === 404
          ? "Account unavailable. Check the account number."
          : res.status === 429
            ? "Too many requests. Try again later."
            : value.error || "Request failed",
      );
    return value;
  }
  async function run(fn) {
    if (busy) return;
    wait(true);
    fail("");
    notify("");
    try {
      await fn();
    } catch (e) {
      fail(e.message);
    } finally {
      wait(false);
    }
  }
  async function refresh(next = id, token = session?.token) {
    const list = await api("accounts", null, token);
    const active = next || list[0].id;
    const entries = await api(
      "accounts/" + active + "/transactions",
      null,
      token,
    );
    setAccounts(list);
    select(active);
    history(entries);
  }
  function sign(event) {
    event.preventDefault();
    const input = Object.fromEntries(new FormData(event.target));
    run(async () => {
      const user = await api(signup ? "customers" : "auth/login", input);
      await refresh(0, user.token);
      login(user);
    });
  }
  function move(event) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.target));
    run(async () => {
      const data =
        action === "transfer"
          ? {
              fromAccountId: id,
              toAccountId: Number(form.recipient),
              amount: form.amount,
            }
          : { accountId: id, amount: form.amount };
      await api("accounts/" + action, data);
      show("");
      notify("Completed · " + money(form.amount));
      await refresh();
    });
  }
  const alert = error ? <p role="alert">{error}</p> : null;
  const totals = rows.reduce(
    (a, r) => {
      a[r.delta > 0 ? 0 : 1] += Math.abs(r.delta);
      return a;
    },
    [0, 0],
  );
  return (
    <>
      <header>
        <Brand />
        <div className="row">
          <span className="tag">Simulation</span>
          <button
            className="icon"
            aria-label="Change theme"
            onClick={() => theme(!dark)}
          >
            {dark ? <Sun /> : <Moon />}
          </button>
          {session && (
            <button
              className="icon"
              disabled={busy}
              aria-label="Sign out"
              onClick={logout}
            >
              <LogOut />
            </button>
          )}
        </div>
      </header>
      {!session ? (
        <main className="welcome">
          <div className="poster">
            <div className="example">
              <Card name="Sample account" balance={24850} account="001" />
              <div className="receipt">
                <i>
                  <ArrowDownLeft />
                </i>
                <div>
                  <b>Transfer received</b>
                  <small>Example transaction</small>
                </div>
                <b>+₹2,500</b>
              </div>
            </div>
            <h2>Try banking with virtual rupees.</h2>
            <p>
              Open accounts, move funds and follow each transfer in your
              transaction history.
            </p>
          </div>
          <form key={String(signup)} onSubmit={sign} className="login">
            <small className="kicker">FINVAULT SANDBOX</small>
            <h1>{signup ? "Create your profile" : "Welcome back"}</h1>
            <p>
              {signup
                ? "Your first account opens automatically."
                : "Sign in to your simulated accounts."}
            </p>
            {signup && (
              <label>
                Name
                <input name="name" placeholder="Alex" required maxLength="80" />
              </label>
            )}
            <label>
              Email
              <input
                name="email"
                type="email"
                placeholder="alex@example.com"
                autoComplete="username"
                required
              />
            </label>
            <label>
              Password
              <input
                name="password"
                type="password"
                placeholder="At least 10 characters"
                autoComplete={signup ? "new-password" : "current-password"}
                required
                minLength="10"
                maxLength="72"
              />
            </label>
            {alert}
            <button className="primary" disabled={busy}>
              {signup ? "Create account" : "Sign in"}
              <ArrowRight />
            </button>
            <button
              type="button"
              disabled={busy}
              className="link"
              onClick={() => {
                mode(!signup);
                fail("");
              }}
            >
              {signup
                ? "Already registered? Sign in"
                : "New here? Create account"}
            </button>
            <small>
              Use a fictional email and a unique test password. Demo data may
              reset. Refreshing the page signs you out.
            </small>
          </form>
        </main>
      ) : (
        <main>
          <div className="row wrap">
            <h1>Hi, {session.name.split(" ")[0]}</h1>
            <div className="row">
              <select
                aria-label="Active account"
                disabled={busy}
                value={id}
                onChange={(e) => run(() => refresh(Number(e.target.value)))}
              >
                {accounts.map((a) => (
                  <option key={a.id} value={a.id}>
                    Account #{a.id}
                  </option>
                ))}
              </select>
              <button
                disabled={busy}
                onClick={() =>
                  run(async () => {
                    let a = await api("accounts", {});
                    await refresh(a.id);
                  })
                }
              >
                <Plus />
                New account
              </button>
            </div>
          </div>
          <div className="overview">
            <Card name={session.name} account={id} balance={account.balance} />
            <section className="box">
              <h3>
                <Activity /> Cash flow
              </h3>
              <small>All activity on account #{id}</small>
              {["Money in", "Money out"].map((term, i) => (
                <div key={term}>
                  <div className="row">
                    <span>{term}</span>
                    <b>{money(totals[i])}</b>
                  </div>
                  <div className="track">
                    <div
                      style={{
                        width:
                          (100 * totals[i]) / (Math.max(...totals) || 1) + "%",
                        background: i ? "#f9ae62" : "#1fb891",
                      }}
                    />
                  </div>
                </div>
              ))}
            </section>
          </div>
          <div className="actions">
            {[
              ["deposit", Plus],
              ["withdraw", Minus],
              ["transfer", Send],
            ].map(([label, Icon]) => (
              <button
                key={label}
                disabled={busy}
                onClick={() => {
                  fail("");
                  notify("");
                  show(label);
                }}
              >
                <Icon />
                {label}
              </button>
            ))}
          </div>
          {!action && alert}
          {notice && <p role="status">{notice}</p>}
          <section className="box">
            <div className="row">
              <h3>Transaction history</h3>
              <button
                className="icon"
                disabled={busy}
                aria-label="Refresh"
                onClick={() => run(() => refresh())}
              >
                <RefreshCw />
              </button>
            </div>
            {!rows.length && (
              <p>No transactions yet. Deposit virtual funds to get started.</p>
            )}
            {rows.map((r) => (
              <details key={r.id}>
                <summary>
                  <i className={r.delta < 0 ? "out" : ""}>
                    {r.delta < 0 ? <ArrowUpRight /> : <ArrowDownLeft />}
                  </i>
                  <div>
                    <b>{names[r.kind]}</b>
                    <small>
                      {new Date(r.createdAt).toLocaleString("en-IN")}
                    </small>
                  </div>
                  <b>
                    {r.delta > 0 ? "+" : ""}
                    {money(r.delta)}
                  </b>
                </summary>
                <small>Reference · {r.referenceId}</small>
              </details>
            ))}
          </section>
          {action && (
            <dialog
              ref={(d) => {
                if (d && !d.open) d.showModal();
              }}
              onCancel={(e) => {
                e.preventDefault();
                if (!busy) {
                  show("");
                  fail("");
                }
              }}
            >
              <form onSubmit={move}>
                <div className="row">
                  <h3>{action}</h3>
                  <button
                    type="button"
                    className="icon"
                    disabled={busy}
                    aria-label="Close"
                    onClick={() => {
                      show("");
                      fail("");
                    }}
                  >
                    <X />
                  </button>
                </div>
                <p>
                  Account #{id} · {money(account.balance)} available
                </p>
                {action === "transfer" && (
                  <label>
                    Recipient account number
                    <input type="number" name="recipient" min="1" required />
                  </label>
                )}
                <label>
                  Amount (₹)
                  <input
                    name="amount"
                    type="number"
                    min="0.01"
                    step="0.01"
                    max="999999999999.99"
                    required
                  />
                </label>
                {alert}
                <button disabled={busy} className="primary">
                  Confirm {action}
                  <ArrowRight />
                </button>
              </form>
            </dialog>
          )}
        </main>
      )}
    </>
  );
}
createRoot(document.getElementById("root")).render(<App />);
