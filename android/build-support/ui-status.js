// Local-only fallback outside the React root; show only if the UI failed to render.
(() => {
  let reason = "Интерфейс не завершил загрузку";
  function showIfEmpty() {
    const root = document.getElementById("root");
    if (!root || root.childElementCount || document.getElementById("g0-ui-error")) return;
    const note = document.createElement("p");
    note.id = "g0-ui-error";
    note.style.cssText = "padding:20px;color:white;background:#292c34;font:16px system-ui";
    note.textContent = "Matterbridge · " + reason;
    document.body.append(note);
    const observer = new MutationObserver(() => {
      if (root.childElementCount) { note.remove(); observer.disconnect(); }
    });
    observer.observe(root, {childList:true});
  }
  window.addEventListener("error", event => {
    if (event instanceof ErrorEvent) {
      const name = event.error?.name || "Error";
      const file = (event.filename || "").split("?")[0].split("/").pop();
      reason = name + " · " + file + ":" + event.lineno + ":" + event.colno;
    } else if (event.target?.tagName === "SCRIPT") {
      reason = "Ошибка загрузки JavaScript";
    } else return;
    setTimeout(showIfEmpty, 100);
  }, true);
  window.addEventListener("DOMContentLoaded", () => setTimeout(showIfEmpty, 6000));
})();
