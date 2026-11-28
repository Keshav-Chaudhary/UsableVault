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

function animateCount(el, target) {
  if (!el) return;
  const start = 0;
  const duration = 650;
  const startTime = performance.now();

  function tick(now) {
    const progress = Math.min((now - startTime) / duration, 1);
    const eased = 1 - Math.pow(1 - progress, 3);
    el.textContent = Math.round(start + (target - start) * eased);
    if (progress < 1) requestAnimationFrame(tick);
  }
  requestAnimationFrame(tick);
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

  animateCount(document.getElementById("kpi-open"), open.length);
  animateCount(document.getElementById("kpi-security"), security.length);
  animateCount(document.getElementById("kpi-usability"), usability.length);
  animateCount(document.getElementById("kpi-high"), critHigh.length);
  animateCount(document.getElementById("kpi-closed"), closed.length);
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
    .map((issue, i) => {
      const labelsHtml = (issue.labels || [])
        .filter(l => l.name.toLowerCase() !== "bug")
        .map(l => `<span class="label-chip ${labelClass(l.name)}">${escapeHtml(friendlyLabelText(l.name))}</span>`)
        .join("");
      const stateText = issue.state === "open" ? "Still Open" : "Fixed";
      const stateBadge = `<span class="label-chip ${issue.state === "open" ? "lbl-state-open" : "lbl-state-closed"}">${stateText}</span>`;
      const delay = Math.min(i * 30, 420);
      return `
        <article class="issue-card" style="--issue-delay: ${delay}ms">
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
  const refreshBtn = document.getElementById("refresh-issues");
  if (refreshBtn) refreshBtn.classList.add("is-spinning");
  status.textContent = "Loading live issues from GitHub...";

  try {
    const res = await fetch(`${API_BASE}/issues?state=all&per_page=100`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    state.issues = data;
    try {
      localStorage.setItem("uv-issues-cache", JSON.stringify(data));
    } catch (_) {}
    updateKpis(state.issues);
    renderIssues();
  } catch (err) {
    // Fallback 1: localStorage cache, Fallback 2: bundled docs/issues.json snapshot
    let loaded = false;
    try {
      const cached = localStorage.getItem("uv-issues-cache");
      if (cached) {
        state.issues = JSON.parse(cached);
        loaded = true;
      }
    } catch (_) {}

    if (!loaded) {
      try {
        const snapRes = await fetch("issues.json?v=202611282124");
        if (snapRes.ok) {
          state.issues = await snapRes.json();
          loaded = true;
        }
      } catch (_) {}
    }

    if (loaded) {
      updateKpis(state.issues);
      renderIssues();
      status.textContent = `${status.textContent} (Synced from repository snapshot — GitHub API rate limit ${err.message})`;
    } else {
      status.innerHTML = `Could not load live issues right now (${escapeHtml(err.message)}). <a href="https://github.com/${REPO}/issues" target="_blank" rel="noopener noreferrer">View on GitHub ↗</a>`;
    }
  } finally {
    if (refreshBtn) refreshBtn.classList.remove("is-spinning");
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

  // Touch swipe support for mobile lightbox
  let touchStartX = 0;
  lightbox.addEventListener("touchstart", e => {
    touchStartX = e.changedTouches[0].screenX;
  }, { passive: true });
  lightbox.addEventListener("touchend", e => {
    const dx = e.changedTouches[0].screenX - touchStartX;
    if (Math.abs(dx) > 45) {
      if (dx < 0) showAt(currentIndex + 1);
      else showAt(currentIndex - 1);
    }
  }, { passive: true });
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

function initAccordions() {
  document.querySelectorAll(".accordion-item").forEach(item => {
    const trigger = item.querySelector(".accordion-trigger");
    if (!trigger) return;
    trigger.addEventListener("click", () => {
      const isOpen = item.classList.toggle("is-open");
      trigger.setAttribute("aria-expanded", String(isOpen));
    });
  });
}

function initScrollEffects() {
  const progress = document.getElementById("scroll-progress");
  const topbar = document.querySelector(".topbar");

  function onScroll() {
    const scrollTop = window.scrollY;
    const docHeight = document.documentElement.scrollHeight - window.innerHeight;
    if (progress && docHeight > 0) {
      progress.style.width = `${Math.min((scrollTop / docHeight) * 100, 100)}%`;
    }
    if (topbar) {
      topbar.classList.toggle("is-scrolled", scrollTop > 16);
    }
  }

  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  const groups = [
    ".section-head",
    ".shot-card",
    ".step-card",
    ".feature-card",
    ".kpi-card",
    ".faq-card",
    ".team-card",
    ".tracker-header",
    ".filter-bar"
  ];

  const targets = [];
  groups.forEach(selector => {
    document.querySelectorAll(selector).forEach((el, idx) => {
      el.setAttribute("data-reveal", "");
      el.style.setProperty("--reveal-delay", `${Math.min(idx * 55, 330)}ms`);
      targets.push(el);
    });
  });

  if (!("IntersectionObserver" in window)) {
    targets.forEach(el => el.classList.add("is-visible"));
    return;
  }

  const observer = new IntersectionObserver(
    entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add("is-visible");
          observer.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.12, rootMargin: "0px 0px -30px 0px" }
  );

  targets.forEach(el => observer.observe(el));
}

function initMobileMenu() {
  const btn = document.getElementById("mobile-menu-btn");
  const drawer = document.getElementById("mobile-drawer");
  if (!btn || !drawer) return;

  const openIcon = btn.querySelector(".menu-icon-open");
  const closeIcon = btn.querySelector(".menu-icon-close");

  function setOpen(open) {
    drawer.classList.toggle("is-open", open);
    btn.setAttribute("aria-expanded", String(open));
    if (openIcon) openIcon.classList.toggle("hidden", open);
    if (closeIcon) closeIcon.classList.toggle("hidden", !open);
  }

  btn.addEventListener("click", () => {
    setOpen(!drawer.classList.contains("is-open"));
  });

  drawer.querySelectorAll(".mobile-nav-link").forEach(link => {
    link.addEventListener("click", () => setOpen(false));
  });
}

document.addEventListener("DOMContentLoaded", () => {
  initAccessibility();
  initMobileMenu();
  initAccordions();
  initScrollEffects();
  initHeroDeck();
  initFilters();
  initLightbox();
  loadLatestRelease();
  loadIssues();
});
