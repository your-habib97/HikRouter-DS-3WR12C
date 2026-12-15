(function () {
  "use strict";

  const STORAGE_KEY_PWD = "hik_router_password";
  const STORAGE_KEY_ENABLED = "hik_auto_login_enabled";

  const toggleEl = document.getElementById("autoLoginToggle");
  const pwdEl = document.getElementById("routerPassword");
  const toggleVisBtn = document.getElementById("toggleVisibility");
  const saveBtn = document.getElementById("saveBtn");
  const openBtn = document.getElementById("openRouterBtn");
  const clearBtn = document.getElementById("clearBtn");
  const statusEl = document.getElementById("statusMsg");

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
    setStatus(toggleEl.checked ? "Auto-login enabled" : "Auto-login paused", false);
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
    setStatus("Saved! Visit 192.168.0.1 to auto-login.", false);
  });

  openBtn.addEventListener("click", () => {
    chrome.tabs.create({ url: "http://192.168.0.1/" });
  });

  clearBtn.addEventListener("click", async () => {
    await chrome.storage.local.remove(STORAGE_KEY_PWD);
    pwdEl.value = "";
    setStatus("Saved password cleared.", false);
  });
})();
