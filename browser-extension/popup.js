const status = document.getElementById("status");
const share = document.getElementById("share");
let payload;
let sourceTab;

async function captureActiveArticle() {
  try {
    [sourceTab] = await browser.tabs.query({ active: true, currentWindow: true });
    if (!sourceTab?.id) throw new Error("No active tab");
    const [capture] = await browser.scripting.executeScript({ target: { tabId: sourceTab.id }, files: ["capture.js"] });
    if (!capture?.result) {
      status.textContent = "This tab did not expose a readable article.";
      return;
    }
    const result = capture.result;
    payload = `ReadToMe article v1\n${JSON.stringify(result)}`;
    if (new TextEncoder().encode(payload).length > 120000) {
      status.textContent = "This article is too large for Android sharing.";
      return;
    }
    status.textContent = `${result.blocks.length} blocks · ${result.boundary ? "Complete" : "Partial"}`;
    share.disabled = false;
  } catch {
    status.textContent = "The browser did not grant access to this tab.";
  }
}

share.addEventListener("click", async () => {
  try {
    const currentTab = await browser.tabs.get(sourceTab.id);
    if (!currentTab.active || currentTab.url !== sourceTab.url) {
      status.textContent = "The tab changed. Reopen the extension to capture it again.";
      share.disabled = true;
      return;
    }
    if (navigator.share) {
      try {
        await navigator.share({ text: payload });
        return;
      } catch (error) {
        if (error.name === "AbortError") return;
      }
    }
    const [{ result }] = await browser.scripting.executeScript({
      target: { tabId: sourceTab.id }, args: [payload, sourceTab.url], func: showPageShareButton
    });
    if (result) window.close();
    else status.textContent = "Android sharing is unavailable in this tab.";
  } catch {
    status.textContent = "The tab changed before it could share the article.";
  }
});

function showPageShareButton(text, sourceUrl) {
  if (!navigator.share || !document.body || document.location.href !== sourceUrl) return false;
  const button = document.createElement("button");
  button.type = "button";
  button.textContent = "Share article to ReadToMe";
  button.style.cssText = "position:fixed;inset:12px 12px auto auto;z-index:2147483647;padding:12px;background:#fff;color:#111";
  button.addEventListener("click", async () => {
    try {
      if (document.location.href !== sourceUrl) {
        button.remove();
        return;
      }
      await navigator.share({ text });
      button.remove();
    } catch (error) {
      if (error.name !== "AbortError") button.textContent = "Android sharing is unavailable";
    }
  });
  document.body.append(button);
  return true;
}

captureActiveArticle();
