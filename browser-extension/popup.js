(function () {
  "use strict";

  const STORAGE_KEY_PWD = "hik_router_password";
  const STORAGE_KEY_ENABLED = "hik_auto_login_enabled";

  const toggleEl = document.getElementById("autoLoginToggle");
  const pwdEl = document.getElementById("routerPassword");
  const toggleVisBtn = document.getElementById("toggleVisibility");
  const saveBtn = document.getElementById("saveBtn");
  const retryBtn = document.getElementById("retryBtn");
  const openBtn = document.getElementById("openRouterBtn");
  const clearBtn = document.getElementById("clearBtn");
  const statusEl = document.getElementById("statusMsg");

  let clearConfirmPending = false;
  let clearResetTimer = null;

  function setStatus(text, isError) {
    statusEl.textContent = text;
    statusEl.className = isError ? "status error" : "status";
  }

  chrome.storage.local.get([STORAGE_KEY_PWD, STORAGE_KEY_ENABLED], (data) => {
    toggleEl.checked = data[STORAGE_KEY_ENABLED] !== false;
    if (typeof data[STORAGE_KEY_PWD] === "string" && data[STORAGE_KEY_PWD].length > 0) {
      pwdEl.value = data[STORAGE_KEY_PWD];
      setStatus("Password saved locally for 192.168.0.1", false);
    } else {
      setStatus("Enter your admin password once & tap Save.", false);
    }
  });

  toggleEl.addEventListener("change", async () => {
    await chrome.storage.local.set({ [STORAGE_KEY_ENABLED]: toggleEl.checked });
    setStatus(toggleEl.checked ? "Auto-login enabled" : "Auto-login paused by you", false);
  });

  toggleVisBtn.addEventListener("click", () => {
    const isHidden = pwdEl.type === "password";
    pwdEl.type = isHidden ? "text" : "password";
    toggleVisBtn.textContent = isHidden ? "Hide" : "Show";
  });

  saveBtn.addEventListener("click", async () => {
    const pwd = pwdEl.value;
    if (!pwd) {
      setStatus("Please type your router password first.", true);
      return;
    }
    await chrome.storage.local.set({
      [STORAGE_KEY_PWD]: pwd,
      [STORAGE_KEY_ENABLED]: toggleEl.checked,
    });
    setStatus("Saved! Auto-login stays active until you turn it off.", false);
  });

  retryBtn.addEventListener("click", async () => {
    const pwd = pwdEl.value;
    if (pwd) {
      await chrome.storage.local.set({ [STORAGE_KEY_PWD]: pwd });
    }
    try {
      const tabs = await chrome.tabs.query({
        url: [
          "http://192.168.0.1/*",
          "https://192.168.0.1/*",
          "http://hikvisionwifi.local/*",
          "https://hikvisionwifi.local/*",
        ],
      });
      const activeRouterTab = tabs.find((t) => t.active) || tabs[0];
      if (activeRouterTab && typeof activeRouterTab.id === "number") {
        chrome.tabs.sendMessage(activeRouterTab.id, { type: "HIK_FORCE_LOGIN" }, (resp) => {
          if (chrome.runtime.lastError || !resp?.ok) {
            chrome.tabs.reload(activeRouterTab.id);
          }
        });
        const host = (() => {
          try {
            return new URL(activeRouterTab.url || "http://192.168.0.1/").host;
          } catch (_) {
            return "router";
          }
        })();
        setStatus(`Triggering login on ${host} tab...`, false);
      } else {
        chrome.tabs.create({ url: "http://192.168.0.1/" });
        setStatus("Opening 192.168.0.1 & logging in...", false);
      }
    } catch (_) {
      chrome.tabs.create({ url: "http://192.168.0.1/" });
    }
  });

  openBtn.addEventListener("click", () => {
    chrome.tabs.create({ url: "http://192.168.0.1/" });
  });

  clearBtn.addEventListener("click", async () => {
    if (!clearConfirmPending) {
      clearConfirmPending = true;
      clearBtn.textContent = "Tap again to confirm clear";
      clearResetTimer = setTimeout(() => {
        clearConfirmPending = false;
        clearBtn.textContent = "Clear Saved Password";
      }, 4000);
      return;
    }
    if (clearResetTimer) clearTimeout(clearResetTimer);
    clearConfirmPending = false;
    clearBtn.textContent = "Clear Saved Password";
    await chrome.storage.local.remove(STORAGE_KEY_PWD);
    pwdEl.value = "";
    setStatus("Saved password cleared.", false);
  });
})();
