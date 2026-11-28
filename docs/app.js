const REPO = "Keshav-Chaudhary/UsableVault";
const API_BASE = `https://api.github.com/repos/${REPO}`;

const state = {
  issues: [],
  category: "all",
  severity: "all",
  issueState: "open",
  query: ""
};

function formatBytes(bytes) {
  if (!bytes) return "";
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} MB`;
}

async function loadLatestRelease() {
  try {
    const res = await fetch(`${API_BASE}/releases/latest`);
    if (!res.ok) return;
    const rel = await res.json();

    const specVer = document.getElementById("spec-version");
    if (specVer && rel.tag_name) specVer.textContent = rel.tag_name;

    if (Array.isArray(rel.assets)) {
      const sshBeta = rel.assets.find(a => a.name.includes("SSH-Beta")) || rel.assets[0];
      const signed = rel.assets.find(a => a.name.includes("Release-Signed")) || rel.assets[1];

      if (sshBeta) {
        const btn = document.getElementById("btn-primary-apk");
        const meta = document.getElementById("primary-apk-meta");
        if (btn) btn.href = sshBeta.browser_download_url;
        if (meta) meta.textContent = `Recommended (Beta) • ${formatBytes(sshBeta.size)}`;
      }
      if (signed) {
        const btn2 = document.getElementById("btn-secondary-apk");
        const meta2 = document.getElementById("secondary-apk-meta");
        if (btn2) btn2.href = signed.browser_download_url;
        if (meta2) meta2.textContent = `Alternative APK • ${formatBytes(signed.size)}`;
      }
    }
  } catch (_) {
    // Keep static fallback URLs
  }
}

function getLabelNames(issue) {
  return (issue.labels || []).map(l => l.name.toLowerCase());
}

function updateKpis(allIssues) {
  const onlyIssues = allIssues.filter(i => !i.pull_request);
  const open = onlyIssues.filter(i => i.state === "open");
  const closed = onlyIssues.filter(i => i.state === "closed");
  const security = open.filter(i => getLabelNames(i).includes("security"));
  const usability = open.filter(i => getLabelNames(i).includes("usability"));
  const critHigh = open.filter(i => {
    const names = getLabelNames(i);
    return names.includes("severity: critical") || names.includes("severity: high");
  });

  document.getElementById("kpi-open").textContent = open.length;
  document.getElementById("kpi-security").textContent = security.length;
  document.getElementById("kpi-usability").textContent = usability.length;
  document.getElementById("kpi-high").textContent = critHigh.length;
  document.getElementById("kpi-closed").textContent = closed.length;
}

function friendlyLabelText(name) {
  const n = name.toLowerCase();
  if (n === "security") return "Security";
  if (n === "usability") return "Ease of Use";
  if (n === "severity: critical") return "Critical Priority";
  if (n === "severity: high") return "High Priority";
  if (n === "severity: medium") return "Medium Priority";
  if (n === "severity: low") return "Low Priority";
  return name;
}

function labelClass(name) {
  const n = name.toLowerCase();
  if (n === "security") return "lbl-security";
  if (n === "usability") return "lbl-usability";
  if (n === "severity: critical") return "lbl-critical";
  if (n === "severity: high") return "lbl-high";
  if (n === "severity: medium") return "lbl-medium";
  if (n === "severity: low") return "lbl-low";
  return "";
}

function escapeHtml(str) {
  return str
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function renderIssues() {
  const list = document.getElementById("issues-list");
  const status = document.getElementById("issues-status");

  const filtered = state.issues
    .filter(i => !i.pull_request)
    .filter(i => state.issueState === "all" || i.state === state.issueState)
    .filter(i => {
      if (state.category === "all") return true;
      return getLabelNames(i).includes(state.category);
    })
    .filter(i => {
      if (state.severity === "all") return true;
      return getLabelNames(i).includes(state.severity);
    })
    .filter(i => {
      if (!state.query) return true;
      const q = state.query.toLowerCase();
      return (
        i.title.toLowerCase().includes(q) ||
        `#${i.number}`.includes(q) ||
        getLabelNames(i).some(l => l.includes(q))
      );
    });

  status.textContent = `Showing ${filtered.length} ${filtered.length === 1 ? "item" : "items"}`;

  if (filtered.length === 0) {
    list.innerHTML = `<div class="issue-card"><div class="issue-main">No matching issues found. Try clearing your search or changing filters.</div></div>`;
    return;
  }

  list.innerHTML = filtered
    .map(issue => {
      const labelsHtml = (issue.labels || [])
        .filter(l => l.name.toLowerCase() !== "bug")
        .map(l => `<span class="label-chip ${labelClass(l.name)}">${escapeHtml(friendlyLabelText(l.name))}</span>`)
        .join("");
      const stateText = issue.state === "open" ? "Still Open" : "Fixed";
      const stateBadge = `<span class="label-chip ${issue.state === "open" ? "lbl-state-open" : "lbl-state-closed"}">${stateText}</span>`;
      return `
        <article class="issue-card">
          <div class="issue-main">
            <div class="issue-title-row">
              <span class="issue-num">#${issue.number}</span>
              <a class="issue-title" href="${issue.html_url}" target="_blank" rel="noopener noreferrer">${escapeHtml(issue.title)}</a>
            </div>
            <div class="issue-labels">
              ${stateBadge}
              ${labelsHtml}
            </div>
          </div>
          <a class="issue-link" href="${issue.html_url}" target="_blank" rel="noopener noreferrer">Details ↗</a>
        </article>
      `;
    })
    .join("");
}

async function loadIssues() {
  const status = document.getElementById("issues-status");
  status.textContent = "Loading live issues from GitHub...";
  try {
    const res = await fetch(`${API_BASE}/issues?state=all&per_page=100`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    state.issues = await res.json();
    updateKpis(state.issues);
    renderIssues();
  } catch (err) {
    status.innerHTML = `Could not load live issues right now (${escapeHtml(err.message)}). <a href="https://github.com/${REPO}/issues" target="_blank" rel="noopener noreferrer">View on GitHub ↗</a>`;
  }
}

function initAccessibility() {
  const savedTheme = localStorage.getItem("uv-theme") || "dark";
  document.documentElement.setAttribute("data-theme", savedTheme);
  updateThemeUi(savedTheme);

  document.getElementById("theme-toggle").addEventListener("click", () => {
    const current = document.documentElement.getAttribute("data-theme");
    const next = current === "dark" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", next);
    localStorage.setItem("uv-theme", next);
    updateThemeUi(next);
  });

  const savedSize = localStorage.getItem("uv-textsize") || "normal";
  applyTextSize(savedSize);

  document.querySelectorAll(".size-btn").forEach(btn => {
    btn.addEventListener("click", () => {
      const size = btn.dataset.size;
      localStorage.setItem("uv-textsize", size);
      applyTextSize(size);
    });
  });
}

function applyTextSize(size) {
  document.documentElement.setAttribute("data-textsize", size);
  document.querySelectorAll(".size-btn").forEach(b => {
    b.classList.toggle("active", b.dataset.size === size);
  });
}

function updateThemeUi(theme) {
  document.getElementById("theme-icon-sun").classList.toggle("hidden", theme !== "dark");
  document.getElementById("theme-icon-moon").classList.toggle("hidden", theme === "dark");
  document.getElementById("theme-label").textContent = theme === "dark" ? "Light" : "Dark";
}

function initFilters() {
  document.querySelectorAll(".filter-pill").forEach(btn => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".filter-pill").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      state.category = btn.dataset.category;
      renderIssues();
    });
  });

  document.getElementById("severity-filter").addEventListener("change", e => {
    state.severity = e.target.value;
    renderIssues();
  });

  document.getElementById("state-filter").addEventListener("change", e => {
    state.issueState = e.target.value;
    renderIssues();
  });

  document.getElementById("issue-search").addEventListener("input", e => {
    state.query = e.target.value.trim();
    renderIssues();
  });

  document.getElementById("refresh-issues").addEventListener("click", () => {
    loadIssues();
  });
}

function initLightbox() {
  const cards = Array.from(document.querySelectorAll(".shot-card"));
  const lightbox = document.getElementById("lightbox");
  if (!cards.length || !lightbox) return;

  const img = document.getElementById("lightbox-img");
  const title = document.getElementById("lightbox-title");
  const desc = document.getElementById("lightbox-desc");
  let currentIndex = 0;

  function showAt(idx) {
    currentIndex = (idx + cards.length) % cards.length;
    const card = cards[currentIndex];
    img.src = card.dataset.src;
    img.alt = card.dataset.title;
    title.textContent = card.dataset.title;
    desc.textContent = card.dataset.caption;
    lightbox.classList.remove("hidden");
    document.body.style.overflow = "hidden";
  }

  function close() {
    lightbox.classList.add("hidden");
    document.body.style.overflow = "";
  }

  cards.forEach((card, i) => card.addEventListener("click", () => showAt(i)));
  document.getElementById("lightbox-close").addEventListener("click", close);
  document.getElementById("lightbox-backdrop").addEventListener("click", close);
  document.getElementById("lightbox-prev").addEventListener("click", () => showAt(currentIndex - 1));
  document.getElementById("lightbox-next").addEventListener("click", () => showAt(currentIndex + 1));

  document.addEventListener("keydown", e => {
    if (lightbox.classList.contains("hidden")) return;
    if (e.key === "Escape") close();
    if (e.key === "ArrowLeft") showAt(currentIndex - 1);
    if (e.key === "ArrowRight") showAt(currentIndex + 1);
  });
}

function initHeroDeck() {
  const centerImg = document.getElementById("deck-img");
  const leftImg = document.getElementById("peek-left-img");
  const rightImg = document.getElementById("peek-right-img");
  const stage = document.querySelector(".hero-stage");
  if (!centerImg || !leftImg || !rightImg) return;

  const slides = [
    "screenshots/5th.png",
    "screenshots/9th.png",
    "screenshots/7th.png",
    "screenshots/8th.png",
    "screenshots/6th.png",
    "screenshots/4th.png"
  ];
  let idx = 0;
  let timer = null;

  function advance() {
    idx = (idx + 1) % slides.length;
    const prev = (idx - 1 + slides.length) % slides.length;
    const next = (idx + 1) % slides.length;

    centerImg.classList.add("is-fading");
    leftImg.classList.add("is-fading");
    rightImg.classList.add("is-fading");

    setTimeout(() => {
      centerImg.src = slides[idx];
      leftImg.src = slides[prev];
      rightImg.src = slides[next];
      centerImg.classList.remove("is-fading");
      leftImg.classList.remove("is-fading");
      rightImg.classList.remove("is-fading");
    }, 240);
  }

  function start() {
    if (!timer) timer = setInterval(advance, 3500);
  }

  function stop() {
    if (timer) {
      clearInterval(timer);
      timer = null;
    }
  }

  if (stage) {
    stage.addEventListener("mouseenter", stop);
    stage.addEventListener("mouseleave", start);
  }

  start();
}

document.addEventListener("DOMContentLoaded", () => {
  initAccessibility();
  initHeroDeck();
  initFilters();
  initLightbox();
  loadLatestRelease();
  loadIssues();
});
