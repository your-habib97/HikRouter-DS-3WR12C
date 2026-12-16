(function () {
  "use strict";

  const STORAGE_KEY_PWD = "hik_router_password";
  const STORAGE_KEY_ENABLED = "hik_auto_login_enabled";

  let isAttempting = false;
  let retryTimer = null;
  let wrongPwdPaused = false;
  let lastWrongPwd = "";

  function isDashboardLoaded() {
    const path = window.location.pathname.toLowerCase();
    if (path.includes("login")) return false;
    return Boolean(
      document.querySelector("#main-nav, #nav, .nav-list, #iframe, #main_content, .head-nav")
    );
  }

  function isLikelyLoginPage() {
    if (isDashboardLoaded()) return false;
    const path = window.location.pathname.toLowerCase();
    if (path.includes("login")) return true;

    const hasLoginInput = Boolean(
      document.querySelector('#login-password, #loginPwd, input[name="password"], input[type="password"]')
    );
    return hasLoginInput && (path === "/" || path === "" || /login/i.test(document.title));
  }

  function showNoticeBanner(message, isError, showRetryButton, onRetry) {
    const existing = document.getElementById("hik-autologin-banner");
    if (existing) existing.remove();

    const banner = document.createElement("div");
    banner.id = "hik-autologin-banner";
    Object.assign(banner.style, {
      position: "fixed",
      top: "12px",
      left: "50%",
      transform: "translateX(-50%)",
      zIndex: "2147483647",
      maxWidth: "92vw",
      padding: "10px 14px",
      borderRadius: "10px",
      fontFamily: "system-ui, -apple-system, sans-serif",
      fontSize: "13px",
      fontWeight: "600",
      color: "#FFFFFF",
      backgroundColor: isError ? "#D92D20" : "#0B6E4F",
      boxShadow: "0 6px 20px rgba(0, 0, 0, 0.25)",
      display: "flex",
      alignItems: "center",
      gap: "10px",
      flexWrap: "wrap",
      justifyContent: "center",
      textAlign: "center",
    });

    const textSpan = document.createElement("span");
    textSpan.textContent = message;
    banner.appendChild(textSpan);

    if (showRetryButton && typeof onRetry === "function") {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.textContent = "আবার চেষ্টা করুন";
      Object.assign(btn.style, {
        padding: "5px 10px",
        borderRadius: "6px",
        border: "1px solid rgba(255,255,255,0.65)",
        backgroundColor: "rgba(255,255,255,0.18)",
        color: "#FFFFFF",
        fontSize: "12px",
        fontWeight: "700",
        cursor: "pointer",
      });
      btn.addEventListener("click", () => {
        onRetry();
      });
      banner.appendChild(btn);
    }

    (document.body || document.documentElement).appendChild(banner);
    if (!isError && !showRetryButton) {
      setTimeout(() => {
        if (banner.parentNode) banner.remove();
      }, 4000);
    }
  }

  function tryDomFallback(password) {
    const input = document.querySelector(
      '#login-password, #loginPwd, input[name="password"], input[type="password"]'
    );
    const submitBtn = document.querySelector(
      '#subBtn, #submit, button[type="submit"], input[type="submit"], .login-btn, #login-btn'
    );

    if (!input || !submitBtn) return false;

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
    }, 150);
    return true;
  }

  async function attemptDirectAuth(password, forceManual) {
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
        wrongPwdPaused = false;
        lastWrongPwd = "";
        window.location.replace(`${origin}/index.html`);
        return { done: true, code: 0 };
      }
      return { done: false, code: -1 };
    }

    let parsedAuth = null;
    try {
      parsedAuth = JSON.parse(trimmed);
    } catch (_) {
      parsedAuth = null;
    }

    const code = parsedAuth && typeof parsedAuth.errCode === "number" ? parsedAuth.errCode : 0;
    if (code === 0) {
      wrongPwdPaused = false;
      lastWrongPwd = "";
      window.location.replace(`${origin}/index.html`);
      return { done: true, code: 0 };
    }

    if (code === 1 || (code >= 10 && code <= 16)) {
      wrongPwdPaused = true;
      lastWrongPwd = password;
      const left = code >= 10 ? code - 10 : null;
      const msg =
        left !== null && left > 0
          ? `HikRouter: পাসওয়ার্ড ভুল (${left} বার বাকি)। এক্সটেনশন থেকে সঠিক পাসওয়ার্ড দিন।`
          : `HikRouter: পাসওয়ার্ড ভুল বা লকড (Code ${code})। সঠিক পাসওয়ার্ড দিয়ে আবার চেষ্টা করুন।`;
      showNoticeBanner(msg, true, true, () => runAutoLogin(true, 0));
      return { done: true, code };
    }

    if (code === 2) {
      showNoticeBanner(
        "HikRouter: অন্য ট্যাব বা ডিভাইসে অ্যাডমিন লগইন খোলা আছে (Code 2)।",
        true,
        true,
        () => runAutoLogin(true, 0)
      );
      return { done: true, code };
    }

    showNoticeBanner(
      `HikRouter: রাউটারে ঢুকতে দেরি হচ্ছে (Code ${code})।`,
      true,
      true,
      () => runAutoLogin(true, 0)
    );
    if (forceManual) {
      tryDomFallback(password);
    }
    return { done: true, code };
  }

  async function runAutoLogin(forceManual = false, attemptCount = 0) {
    if (isAttempting) return;
    if (!forceManual && !isLikelyLoginPage()) return;

    const stored = await chrome.storage.local.get([STORAGE_KEY_PWD, STORAGE_KEY_ENABLED]);
    const enabled = stored[STORAGE_KEY_ENABLED] !== false;
    const password = typeof stored[STORAGE_KEY_PWD] === "string" ? stored[STORAGE_KEY_PWD] : "";

    if (!forceManual && !enabled) return;

    if (!password) {
      showNoticeBanner(
        "HikRouter Auto-Login: পাসওয়ার্ড এখনো সেভ করা হয়নি। এক্সটেনশন খুলে পাসওয়ার্ড সেভ করুন।",
        false,
        false
      );
      return;
    }

    if (!forceManual && wrongPwdPaused && lastWrongPwd === password) {
      showNoticeBanner(
        "HikRouter: পাসওয়ার্ড ভুল ছিল। ঠিক করে 'আবার চেষ্টা করুন' চাপুন।",
        true,
        true,
        () => runAutoLogin(true, 0)
      );
      return;
    }

    isAttempting = true;
    showNoticeBanner("HikRouter Auto-Login: লগইন হচ্ছে...", false, false);

    try {
      const result = await attemptDirectAuth(password, forceManual);
      if (!result.done) {
        const fallbackOk = tryDomFallback(password);
        if (!fallbackOk && attemptCount < 2) {
          scheduleRetry(forceManual, attemptCount + 1, 1500);
        }
      }
    } catch (_) {
      const fallbackOk = tryDomFallback(password);
      if (!fallbackOk && attemptCount < 3) {
        showNoticeBanner("HikRouter: রাউটার সাড়া দিচ্ছে না, আবার চেষ্টা করা হচ্ছে...", true, true, () =>
          runAutoLogin(true, 0)
        );
        scheduleRetry(false, attemptCount + 1, 2000);
      } else if (!fallbackOk) {
        showNoticeBanner("HikRouter: লগইন করা যায়নি।", true, true, () => runAutoLogin(true, 0));
      }
    } finally {
      isAttempting = false;
    }
  }

  function scheduleRetry(forceManual, nextAttempt, delayMs) {
    if (retryTimer) clearTimeout(retryTimer);
    retryTimer = setTimeout(() => {
      runAutoLogin(forceManual, nextAttempt);
    }, delayMs);
  }

  // Listen for manual trigger from extension popup ("Login / Retry Now")
  if (typeof chrome !== "undefined" && chrome.runtime && chrome.runtime.onMessage) {
    chrome.runtime.onMessage.addListener((msg, _sender, sendResponse) => {
      if (msg && msg.type === "HIK_FORCE_LOGIN") {
        wrongPwdPaused = false;
        lastWrongPwd = "";
        runAutoLogin(true, 0).then(() => sendResponse({ ok: true }));
        return true;
      }
      return false;
    });
  }

  // Automatically retry immediately when user saves a new password or turns Auto-Login ON
  if (typeof chrome !== "undefined" && chrome.storage && chrome.storage.onChanged) {
    chrome.storage.onChanged.addListener((changes, area) => {
      if (area !== "local") return;
      if (changes[STORAGE_KEY_PWD] || changes[STORAGE_KEY_ENABLED]) {
        wrongPwdPaused = false;
        lastWrongPwd = "";
        if (isLikelyLoginPage()) {
          runAutoLogin(false, 0);
        }
      }
    });
  }

  // Catch slow-loading or dynamically injected login pages
  let pollChecks = 0;
  const domWatcher = setInterval(() => {
    pollChecks++;
    if (isDashboardLoaded() || pollChecks >= 10) {
      clearInterval(domWatcher);
      return;
    }
    if (!isAttempting && !wrongPwdPaused && isLikelyLoginPage()) {
      clearInterval(domWatcher);
      runAutoLogin(false, 0);
    }
  }, 800);

  runAutoLogin(false, 0);
})();
