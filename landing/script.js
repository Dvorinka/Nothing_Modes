// Nothing Modes - Pure Nothing 3.0 landing interactivity. Vanilla JS, zero deps.

(function () {
  "use strict";

  const prefersReduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const root = document.documentElement;
  const metaTheme = document.querySelector('meta[name="theme-color"]');

  // ---- Screen switcher metadata ----
  const SCREEN_MAP = {
    home: { dark: "shots/home.png?v=3", light: "shots/home-light.png?v=3", alt: "Nothing Modes home screen showing active Sleep mode" },
    flow: { dark: "shots/flow.png?v=3", light: "shots/flow.png?v=3", alt: "Visual Flow dry-run circuit simulator" },
    "quick-deck": { dark: "shots/quick-deck.png?v=3", light: "shots/quick-deck.png?v=3", alt: "Studio Ultra Dim and Quick Settings controls" },
    builder: { dark: "shots/builder.png?v=3", light: "shots/builder.png?v=3", alt: "WHEN, ONLY IF, THEN automation builder" },
    glyph: { dark: "shots/glyph.png?v=3", light: "shots/glyph.png?v=3", alt: "Studio Glyph Matrix animator and light-stripe zone editor" },
  };
  let activeScreen = "home";

  function updateHeroShot() {
    const img = document.getElementById("hero-shot");
    if (!img) return;
    const isLight = root.getAttribute("data-theme") === "light";
    const meta = SCREEN_MAP[activeScreen] || SCREEN_MAP.home;
    const nextSrc = isLight ? meta.light : meta.dark;
    if (img.getAttribute("src") !== nextSrc) {
      img.style.opacity = "0.4";
      img.src = nextSrc;
      img.alt = meta.alt + (isLight && meta.light !== meta.dark ? " in Warm Paper Light" : "");
      requestAnimationFrame(() => { img.style.opacity = "1"; });
    }
  }

  // ---- Theme (OLED Dark / Warm Paper Light) ----
  function applyTheme(t) {
    const theme = t === "light" ? "light" : "dark";
    root.setAttribute("data-theme", theme);
    if (metaTheme) metaTheme.setAttribute("content", theme === "light" ? "#F3F3EF" : "#000000");
    document.querySelectorAll("[data-set-theme]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.setTheme === theme));
    });
    document.querySelectorAll("[data-theme-card]").forEach((card) => {
      const isActive = card.dataset.themeCard === theme;
      card.classList.toggle("active", isActive);
      card.setAttribute("aria-pressed", String(isActive));
    });
    updateHeroShot();
  }

  applyTheme(
    localStorage.getItem("nm-theme") ||
      (window.matchMedia("(prefers-color-scheme: light)").matches ? "light" : "dark"),
  );

  document.querySelectorAll("[data-set-theme]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const next = btn.dataset.setTheme;
      localStorage.setItem("nm-theme", next);
      applyTheme(next);
    });
  });

  document.querySelectorAll("[data-theme-card]").forEach((card) => {
    card.addEventListener("click", () => {
      const next = card.dataset.themeCard;
      localStorage.setItem("nm-theme", next);
      applyTheme(next);
    });
  });

  document.querySelectorAll("[data-screen]").forEach((btn) => {
    btn.addEventListener("click", () => {
      activeScreen = btn.dataset.screen;
      document.querySelectorAll("[data-screen]").forEach((b) => {
        b.setAttribute("aria-pressed", String(b === btn));
      });
      updateHeroShot();
    });
  });

  // ---- Interactive Flow Simulator ----
  const simWifi = document.getElementById("sim-wifi");
  const simBat = document.getElementById("sim-bat");
  if (simWifi && simBat) {
    let wifiHome = true;
    let batLow = false;

    const renderSim = () => {
      simWifi.setAttribute("aria-pressed", String(wifiHome));
      simBat.setAttribute("aria-pressed", String(batLow));

      const nodeCond = document.getElementById("node-cond");
      const condState = document.getElementById("cond-state");
      const pipe2 = document.getElementById("pipe-2");
      const pipe3 = document.getElementById("pipe-3");
      const nodeApply = document.getElementById("node-apply");
      const applyState = document.getElementById("apply-state");
      const nodeBranch = document.getElementById("node-branch");
      const branchTag = document.getElementById("branch-tag");
      const nodeRestore = document.getElementById("node-restore");
      const restoreState = document.getElementById("restore-state");
      const restoreDesc = document.getElementById("restore-desc");

      nodeCond.className = "flow-node " + (wifiHome ? "on-green" : "on-red");
      condState.textContent = wifiHome ? "TRUE" : "FALSE";
      pipe2.className = "flow-pipe" + (wifiHome ? "" : " blocked");
      pipe3.className = "flow-pipe" + (wifiHome ? "" : " blocked");

      if (!wifiHome) {
        nodeApply.className = "flow-node is-blocked";
        applyState.textContent = "GATED";
        nodeBranch.className = "flow-node is-blocked";
        branchTag.textContent = "BLOCKED";
        nodeRestore.className = "flow-node is-blocked";
        restoreState.textContent = "IDLE";
        restoreDesc.textContent = "Mode stays armed without modifying device settings.";
        return;
      }

      nodeApply.className = "flow-node on-green";
      applyState.textContent = batLow ? "4 STEPS" : "3 STEPS";
      nodeBranch.className = "flow-node " + (batLow ? "on-green" : "is-skip");
      branchTag.textContent = batLow ? "APPLY YES" : "SKIP NO";
      nodeRestore.className = "flow-node on-green";
      const total = batLow ? 4 : 3;
      restoreState.textContent = `READ-BACK ${total}`;
      restoreDesc.textContent = `Snapshots and verifies ${total} settings when the mode ends.`;
    };

    simWifi.addEventListener("click", () => { wifiHome = !wifiHome; renderSim(); });
    simBat.addEventListener("click", () => { batLow = !batLow; renderSim(); });
    renderSim();
  }

  // ---- Interactive Light-Stripe Zones A-E ----
  document.querySelectorAll("#zones-strip .zone-bar").forEach((bar) => {
    bar.addEventListener("click", () => {
      bar.classList.toggle("on");
      bar.setAttribute("aria-pressed", String(bar.classList.contains("on")));
    });
  });

  // ---- Interactive Glyph Matrix (25x25 Phone 3 / 13x13 Phone 4a Pro) ----
  const matrix = document.getElementById("matrix");
  const matrixMeta = document.getElementById("matrix-meta");
  const ROWS_25 = [7,11,15,17,19,21,21,23,23,25,25,25,25,25,25,25,23,23,21,21,19,17,15,11,7];
  const ROWS_13 = [5,9,11,11,13,13,13,13,13,11,11,9,5];

  if (matrix) {
    let N = 25;
    let preset = "ring";
    let cells = [];
    let sigEls = [];
    let blinkTimer = null;

    const isVisible = (x, y, size) => {
      const rows = size === 13 ? ROWS_13 : ROWS_25;
      const w = rows[y] || 0;
      const start = (size - w) >> 1;
      return x >= start && x < start + w;
    };

    const buildPattern = (name, size) => {
      const grid = Array.from({ length: size }, () => new Array(size).fill(0));
      const c = (size - 1) / 2;
      for (let y = 0; y < size; y++) {
        for (let x = 0; x < size; x++) {
          if (!isVisible(x, y, size)) continue;
          const dx = x - c, dy = y - c;
          const d = Math.hypot(dx, dy);
          if (name === "ring") {
            const rOuter = size * 0.42, rInner = size * 0.31;
            const rMid = size * 0.14;
            if (d >= rInner && d <= rOuter) {
              const a = (Math.atan2(dy, dx) * 180 / Math.PI + 360) % 360;
              if (!(a > 286 && a < 344)) grid[y][x] = 1;
            }
            if (d >= rMid * 0.65 && d <= rMid * 1.15) grid[y][x] = 1;
            const sx = Math.round(size * 0.75), sy = Math.round(size * 0.18);
            if (Math.abs(x - sx) + Math.abs(y - sy) <= (size === 13 ? 1 : 2)) grid[y][x] = 3;
          } else if (name === "sleep") {
            const r1 = d <= size * 0.34;
            const r2 = Math.hypot(dx - size * 0.14, dy + size * 0.08) <= size * 0.28;
            if (r1 && !r2) grid[y][x] = 1;
            if (x === Math.round(size * 0.72) && y === Math.round(size * 0.28)) grid[y][x] = 3;
          } else if (name === "battery") {
            const bx = Math.abs(dx) <= size * 0.24 && Math.abs(dy) <= size * 0.34;
            const border = Math.abs(Math.abs(dx) - size * 0.24) < 1.1 || Math.abs(Math.abs(dy) - size * 0.34) < 1.1;
            const cap = Math.abs(dx) <= size * 0.1 && dy < -size * 0.34 && dy >= -size * 0.42;
            if ((bx && border) || cap) grid[y][x] = 1;
            if (Math.abs(dx) <= size * 0.15 && dy > size * 0.02 && dy < size * 0.28) grid[y][x] = 3;
          } else if (name === "check") {
            const nx = dx / (size / 2), ny = dy / (size / 2);
            const leg1 = Math.abs((ny - (nx * 1.2 + 0.38))) < (size === 13 ? 0.24 : 0.16) && nx >= -0.45 && nx <= -0.05;
            const leg2 = Math.abs((ny - (-nx * 1.1 + 0.26))) < (size === 13 ? 0.24 : 0.16) && nx >= -0.08 && nx <= 0.52;
            if (leg1 || leg2) grid[y][x] = 1;
          } else if (name === "pulse") {
            if (Math.abs(d - size * 0.38) < 1.0) grid[y][x] = 1;
            if (Math.abs(d - size * 0.20) < 1.0) grid[y][x] = 1;
            if (d <= (size === 13 ? 1.2 : 1.8)) grid[y][x] = 3;
          } else if (name === "bolt") {
            const nx = dx / (size / 2), ny = dy / (size / 2);
            const top = ny >= -0.58 && ny <= 0.05 && nx >= -0.25 && nx <= 0.22 - (ny + 0.58) * 0.45 && nx >= -0.05 - (ny + 0.58) * 0.55;
            const bot = ny >= -0.05 && ny <= 0.58 && nx >= -0.22 + (ny - 0.05) * 0.3 && nx <= 0.26 - (ny - 0.05) * 0.6;
            if (top || bot) grid[y][x] = 1;
          }
        }
      }
      return grid;
    };

    const renderMatrix = () => {
      if (blinkTimer) { clearInterval(blinkTimer); blinkTimer = null; }
      matrix.innerHTML = "";
      matrix.style.gridTemplateColumns = `repeat(${N}, 1fr)`;
      matrix.style.gap = N === 13 ? "5px" : "3px";
      const grid = buildPattern(preset, N);
      const frag = document.createDocumentFragment();
      cells = [];
      sigEls = [];
      for (let y = 0; y < N; y++) {
        for (let x = 0; x < N; x++) {
          const el = document.createElement("div");
          el.className = "cell";
          if (!isVisible(x, y, N)) {
            el.classList.add("masked");
          } else {
            if (grid[y][x] === 1) el.classList.add("on");
            if (grid[y][x] === 3) { el.classList.add("sig"); sigEls.push(el); }
            el.addEventListener("click", () => {
              el.classList.remove("sig", "sig-white");
              el.classList.toggle("on");
            });
          }
          frag.appendChild(el);
          cells.push(el);
        }
      }
      matrix.appendChild(frag);
      if (matrixMeta) {
        matrixMeta.textContent = `${N} X ${N} · ${N === 25 ? "PHONE (3)" : "PHONE (4A) PRO"} · TAP DOTS TO PAINT`;
      }
      if (!prefersReduced && sigEls.length) {
        let white = false;
        blinkTimer = setInterval(() => {
          white = !white;
          sigEls.forEach((el) => el.classList.toggle("sig-white", white));
        }, 700);
      }
    };

    matrix.addEventListener("mousemove", (e) => {
      if (prefersReduced) return;
      const rect = matrix.getBoundingClientRect();
      const step = rect.width / N;
      const cxp = Math.floor((e.clientX - rect.left) / step);
      const cyp = Math.floor((e.clientY - rect.top) / step);
      for (let y = 0; y < N; y++) {
        for (let x = 0; x < N; x++) {
          const el = cells[y * N + x];
          if (!el || el.classList.contains("masked") || el.classList.contains("on") || el.classList.contains("sig")) continue;
          el.classList.toggle("hover", Math.hypot(x - cxp, y - cyp) < 1.8);
        }
      }
    });
    matrix.addEventListener("mouseleave", () => cells.forEach((el) => el.classList.remove("hover")));

    document.querySelectorAll("[data-matrix-size]").forEach((btn) => {
      btn.addEventListener("click", () => {
        N = Number(btn.dataset.matrixSize) === 13 ? 13 : 25;
        document.querySelectorAll("[data-matrix-size]").forEach((b) => b.setAttribute("aria-pressed", String(b === btn)));
        renderMatrix();
      });
    });

    document.querySelectorAll("[data-preset]").forEach((btn) => {
      btn.addEventListener("click", () => {
        preset = btn.dataset.preset;
        document.querySelectorAll("[data-preset]").forEach((b) => b.setAttribute("aria-pressed", String(b === btn)));
        renderMatrix();
      });
    });

    renderMatrix();
  }

  // ---- Copy F-Droid repo URL ----
  const copyBtn = document.getElementById("copy-fdroid");
  const fdroidUrl = document.getElementById("fdroid-url");
  if (copyBtn && fdroidUrl) {
    copyBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(fdroidUrl.textContent.trim());
        copyBtn.textContent = "Copied";
        setTimeout(() => { copyBtn.textContent = "Copy"; }, 1800);
      } catch {
        copyBtn.textContent = "Select URL";
        setTimeout(() => { copyBtn.textContent = "Copy"; }, 1800);
      }
    });
  }

  // ---- Community Library preview ----
  const libraryPreview = document.getElementById("library-preview");
  if (libraryPreview) {
    fetch("/api/library?type=template&limit=3&preview=1")
      .then((r) => (r.ok ? r.json() : Promise.reject(new Error(r.statusText))))
      .then((data) => renderLibraryPreview(data.items || []))
      .catch(() =>
        fetch("/seed.json")
          .then((r) => r.json())
          .then((data) => renderLibraryPreview((data.items || []).filter((it) => it.type === "template")))
          .catch(() => {
            libraryPreview.innerHTML = '<article class="library-placeholder"><p class="mono-label">Library preview unavailable</p></article>';
          }),
      );
  }

  function renderLibraryPreview(items) {
    const picked = items.slice(0, 3);
    if (!picked.length) {
      libraryPreview.innerHTML = '<article class="library-placeholder"><p class="mono-label">No items yet</p></article>';
      return;
    }
    libraryPreview.innerHTML = picked
      .map(
        (it) => `
          <article class="library-card">
            <p class="library-type mono-label">${esc(it.type || "template")}</p>
            <h3 class="library-title">${esc(it.title || "Untitled")}</h3>
            <p class="library-desc">${esc((it.description || it.summary || "").slice(0, 120))}</p>
            <p class="library-meta mono-label">by ${esc(it.handle || "nothing-modes")}</p>
          </article>
        `,
      )
      .join("");
  }

  function esc(s) {
    return String(s ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }
})();
