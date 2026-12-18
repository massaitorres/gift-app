// Registers the service worker so the app can be installed to the Home Screen.
if ("serviceWorker" in navigator && window.location.protocol === "https:") {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/sw.js").catch(() => {
      /* installability is optional; the app works without it */
    });
  });
}
