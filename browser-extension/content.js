(function () {
  "use strict";

  const STORAGE_KEY_PWD = "hik_router_password";
  const STORAGE_KEY_ENABLED = "hik_auto_login_enabled";
  const SESSION_FAILED_KEY = "hik_autologin_failed_pwd";
  const SESSION_DOM_TRIED_KEY = "hik_autologin_dom_tried";

  function showNoticeBanner(message, isError) {
    const existing = document.getElementById("hik-autologin-banner");
    if (existing) existing.remove();

    const banner = document.createElement("div");
    banner.id = "hik-autologin-banner";
    banner.textContent = message;
    Object.assign(banner.style, {
      position: "fixed",
      top: "12px",
      left: "50%",
      transform: "translateX(-50%)",
      zIndex: "2147483647",
      maxWidth: "92vw",
      padding: "10px 16px",
      borderRadius: "10px",
      fontFamily: "system-ui, -apple-system, sans-serif",
      fontSize: "13px",
      fontWeight: "600",
      color: "#FFFFFF",
      backgroundColor: isError ? "#D92D20" : "#0B6E4F",
      boxShadow: "0 6px 20px rgba(0, 0, 0, 0.25)",
      textAlign: "center",
    });

    (document.body || document.documentElement).appendChild(banner);
    if (!isError) {
      setTimeout(() => banner.remove(), 4000);
    }
  }

  function isLikelyLoginPage() {
    const path = window.location.pathname.toLowerCase();
    if (path.includes("login")) return true;

    const hasDashboardShell = Boolean(
      document.querySelector("#main-nav, #nav, .nav-list, #iframe, #main_content")
    );
    if (hasDashboardShell) return false;

    const hasLoginInput = Boolean(
      document.querySelector('#login-password, #loginPwd, input[name="password"], input[type="password"]')
    );
    return hasLoginInput && (path === "/" || path === "" || /login/i.test(document.title));
  }

  function tryDomFallback(password) {
    if (sessionStorage.getItem(SESSION_DOM_TRIED_KEY) === password) {
      return false;
    }

    const input = document.querySelector(
      '#login-password, #loginPwd, input[name="password"], input[type="password"]'
    );
    const submitBtn = document.querySelector(
      '#subBtn, #submit, button[type="submit"], input[type="submit"], .login-btn, #login-btn'
    );

    if (!input || !submitBtn) return false;

    sessionStorage.setItem(SESSION_DOM_TRIED_KEY, password);
    const nativeSetter = Object.getOwnPropertyDescriptor(
      window.HTMLInputElement.prototype,
      "value"
    )?.set;
    if (nativeSetter) {
      nativeSetter.call(input, password);
    } else {
      input.value = password;
    }
    input.dispatchEvent(new Event("input", { bubbles: true }));
    input.dispatchEvent(new Event("change", { bubbles: true }));

    setTimeout(() => {
      submitBtn.click();
    }, 120);
    return true;
  }

  async function attemptDirectAuth(password) {
    const origin = window.location.origin;

    const stokRes = await fetch(`${origin}/goform/getstok?${Date.now()}`, {
      method: "GET",
      credentials: "include",
      cache: "no-store",
    });
    const stokText = await stokRes.text();
    let randomToken = "";
    try {
      const parsedStok = JSON.parse(stokText);
      randomToken = parsedStok?.random || "";
    } catch (_) {
      randomToken = "";
    }

    const encodedPwd = globalThis.HikAuthCrypto.encodeLoginPassword(password, randomToken);
    const authRes = await fetch(`${origin}/login/Auth`, {
      method: "POST",
      credentials: "include",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: `password=${encodeURIComponent(encodedPwd)}`,
    });

    const authText = await authRes.text();
    const trimmed = authText.trim();

    if (trimmed.startsWith("<")) {
      const stillLogin =
        /login\.html/i.test(authRes.url || "") ||
        /<input[^>]+type=["']password["']/i.test(trimmed);
      if (!stillLogin) {
        sessionStorage.removeItem(SESSION_FAILED_KEY);
        window.location.replace(`${origin}/index.html`);
        return true;
      }
      return false;
    }

    let parsedAuth = null;
    try {
      parsedAuth = JSON.parse(trimmed);
    } catch (_) {
      parsedAuth = null;
    }

    const code = parsedAuth && typeof parsedAuth.errCode === "number" ? parsedAuth.errCode : 0;
    if (code === 0) {
      sessionStorage.removeItem(SESSION_FAILED_KEY);
      window.location.replace(`${origin}/index.html`);
      return true;
    }

    sessionStorage.setItem(SESSION_FAILED_KEY, password);
    if (code === 1 || (code >= 10 && code <= 16)) {
      const left = code >= 10 ? code - 10 : null;
      const msg =
        left !== null && left > 0
          ? `HikRouter Auto-Login: পাসওয়ার্ড ভুল (${left} বার চেষ্টা বাকি)। এক্সটেনশন থেকে সঠিক পাসওয়ার্ড দিন।`
          : `HikRouter Auto-Login: পাসওয়ার্ড ভুল বা লকড (Code ${code})। এক্সটেনশন থেকে পাসওয়ার্ড আপডেট করুন।`;
      showNoticeBanner(msg, true);
    } else if (code === 2) {
      showNoticeBanner("HikRouter Auto-Login: একসাথে সর্বোচ্চ অ্যাডমিন সেশন (৪টি) চালু আছে (Code 2)।", true);
    } else {
      showNoticeBanner(`HikRouter Auto-Login: রাউটার লগইন ব্যর্থ (Code ${code})।`, true);
    }
    return true;
  }

  async function runAutoLogin() {
    if (!isLikelyLoginPage()) return;

    const stored = await chrome.storage.local.get([STORAGE_KEY_PWD, STORAGE_KEY_ENABLED]);
    const enabled = stored[STORAGE_KEY_ENABLED] !== false;
    const password = typeof stored[STORAGE_KEY_PWD] === "string" ? stored[STORAGE_KEY_PWD] : "";

    if (!enabled) return;

    if (!password) {
      showNoticeBanner("HikRouter Auto-Login: পাসওয়ার্ড এখনো সেট করা হয়নি। এক্সটেনশন আইকনে ট্যাপ করে সেভ করুন।", false);
      return;
    }

    if (sessionStorage.getItem(SESSION_FAILED_KEY) === password) {
      showNoticeBanner("HikRouter Auto-Login বন্ধ রাখা হয়েছে (আগের পাসওয়ার্ড ভুল ছিল)।", true);
      return;
    }

    showNoticeBanner("HikRouter Auto-Login: লগইন হচ্ছে...", false);

    try {
      const handled = await attemptDirectAuth(password);
      if (!handled) {
        tryDomFallback(password);
      }
    } catch (_) {
      tryDomFallback(password);
    }
  }

  runAutoLogin();
})();
