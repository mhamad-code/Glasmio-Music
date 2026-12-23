(() => {
  'use strict';

  const root = document.documentElement;
  const reduceQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
  const transparencyQuery = window.matchMedia('(prefers-reduced-transparency: reduce)');
  let reduce = reduceQuery.matches;

  function applyReducedMotion() {
    root.classList.toggle('reduce-motion', reduce);
    if (reduce) {
      document.querySelectorAll('.reveal').forEach((el) => el.classList.add('in'));
      root.style.setProperty('--sy', '0');
    }
  }
  function applyReducedTransparency() {
    root.classList.toggle('reduce-transparency', transparencyQuery.matches);
    if (transparencyQuery.matches) root.setAttribute('data-rt', '');
    else root.removeAttribute('data-rt');
  }
  transparencyQuery.addEventListener?.('change', applyReducedTransparency);
  applyReducedTransparency();

  // Language: English LTR / Arabic RTL.
  const langToggle = document.getElementById('langToggle');
  let latestStableRelease = null;
  function setLang(lang) {
    const next = lang === 'ar' ? 'ar' : 'en';
    root.lang = next;
    root.dir = next === 'ar' ? 'rtl' : 'ltr';
    try { localStorage.setItem('glasmio-lang', next); } catch (e) { /* private mode */ }
    if (latestStableRelease) {
      const dateEl = document.getElementById('stableDate');
      if (dateEl) dateEl.textContent = formatDate(latestStableRelease.published_at);
    }
    if (langToggle) {
      langToggle.querySelectorAll('[data-lang]').forEach((btn) => {
        const on = btn.dataset.lang === next;
        btn.classList.toggle('on', on);
        btn.setAttribute('aria-pressed', on ? 'true' : 'false');
      });
    }
  }
  let initialLang = 'en';
  try {
    const saved = localStorage.getItem('glasmio-lang');
    if (saved === 'ar' || saved === 'en') {
      initialLang = saved;
    } else if ((navigator.language || '').toLowerCase().startsWith('ar')) {
      initialLang = 'ar';
    }
  } catch (e) { /* ignore */ }
  setLang(initialLang);
  langToggle?.addEventListener('click', (event) => {
    const button = event.target.closest('[data-lang]');
    if (button) setLang(button.dataset.lang);
  });

  // Scroll reveal.
  const revealEls = Array.from(document.querySelectorAll('.reveal'));
  if ('IntersectionObserver' in window && !reduce) {
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('in');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.1, rootMargin: '0px 0px -5% 0px' });
    revealEls.forEach((el) => observer.observe(el));
  } else {
    revealEls.forEach((el) => el.classList.add('in'));
  }

  // Pointer parallax for the hero 3D stage (fine pointers only).
  const hero = document.querySelector('.hero');
  const heroStage = document.querySelector('.hero-stage');
  const finePointer = window.matchMedia('(hover: hover) and (pointer: fine)');
  const target = { x: 0.5, y: 0.5 };
  const current = { x: 0.5, y: 0.5 };
  let pointerRaf = 0;

  function easePointer() {
    pointerRaf = 0;
    current.x += (target.x - current.x) * 0.08;
    current.y += (target.y - current.y) * 0.08;
    root.style.setProperty('--mx', current.x.toFixed(4));
    root.style.setProperty('--my', current.y.toFixed(4));
    if (Math.abs(target.x - current.x) > 0.001 || Math.abs(target.y - current.y) > 0.001) {
      pointerRaf = window.requestAnimationFrame(easePointer);
    }
  }
  function queuePointer() {
    if (!pointerRaf && !reduce) pointerRaf = window.requestAnimationFrame(easePointer);
  }
  if (hero && finePointer.matches) {
    hero.addEventListener('pointermove', (event) => {
      if (event.pointerType === 'touch') return;
      const rect = hero.getBoundingClientRect();
      target.x = Math.max(0, Math.min(1, (event.clientX - rect.left) / Math.max(rect.width, 1)));
      target.y = Math.max(0, Math.min(1, (event.clientY - rect.top) / Math.max(rect.height, 1)));
      queuePointer();
    }, { passive: true });
    hero.addEventListener('pointerleave', () => {
      target.x = 0.5;
      target.y = 0.5;
      queuePointer();
    }, { passive: true });
  }

  // Scroll-linked motion: CSS variables for parallax, floating chips and the hero phone.
  let ticking = false;
  function onFrame() {
    ticking = false;
    const y = window.scrollY || window.pageYOffset || 0;
    const vh = Math.max(window.innerHeight, 1);
    root.style.setProperty('--sy', String(y));
    root.style.setProperty('--scroll-progress', Math.max(0, Math.min(1, y / Math.max(document.documentElement.scrollHeight - vh, 1))).toFixed(4));
    if (heroStage && !reduce) {
      const tilt = Math.max(0, Math.min(1, y / vh));
      heroStage.style.setProperty('--scroll-tilt', tilt.toFixed(3));
    }
  }
  function requestFrame() {
    if (ticking || reduce) return;
    ticking = true;
    window.requestAnimationFrame(onFrame);
  }
  if (!reduce) {
    window.addEventListener('scroll', requestFrame, { passive: true });
    window.addEventListener('resize', requestFrame, { passive: true });
    onFrame();
  }
  reduceQuery.addEventListener?.('change', (event) => {
    reduce = event.matches;
    applyReducedMotion();
    if (!reduce) requestFrame();
    else root.style.setProperty('--mx', '0.5'), root.style.setProperty('--my', '0.5');
  });
  applyReducedMotion();

  // Latest releases from GitHub (single source of truth for download links).
  const REPO = 'mhamad-code/Glasmio-Music';
  const RELEASES_PAGE = `https://github.com/${REPO}/releases`;
  const isBeta = (release) => Boolean(release.prerelease) || /beta/i.test(release.tag_name || '');

  function formatBytes(bytes) {
    if (!bytes || bytes <= 0) return '—';
    if (bytes >= 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024 * 1024)).toFixed(2)} GB`;
    if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
    return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  }

  function formatDate(iso) {
    if (!iso) return '—';
    const date = new Date(iso);
    if (Number.isNaN(date.getTime())) return '—';
    const lang = root.lang === 'ar' ? 'ar' : 'en';
    return date.toLocaleDateString(lang, { year: 'numeric', month: 'short', day: 'numeric' });
  }

  function applyRelease(kind, release) {
    const link = document.getElementById(kind === 'stable' ? 'downloadStable' : 'downloadBeta');
    const versionEl = document.getElementById(`${kind}Version`);
    const sizeEl = document.getElementById(`${kind}Size`);
    const dateEl = document.getElementById(`${kind}Date`);
    const notesEl = document.getElementById(`${kind}Notes`);
    if (!release) {
      if (kind === 'stable') {
        if (versionEl) versionEl.textContent = '—';
        if (sizeEl) sizeEl.textContent = '—';
        if (dateEl) dateEl.textContent = '—';
      }
      return;
    }
    const apk = (release.assets || []).find((asset) => asset.name.toLowerCase().endsWith('.apk'));
    const version = (release.tag_name || '').replace(/^v/i, '');
    if (versionEl) versionEl.textContent = version ? `v${version}` : '—';
    if (sizeEl && kind === 'stable') sizeEl.textContent = formatBytes(apk?.size);
    if (kind === 'stable') {
      latestStableRelease = release;
      if (dateEl) dateEl.textContent = formatDate(release.published_at);
    }
    if (notesEl && kind === 'stable') notesEl.textContent = (release.body || '').trim();
    if (link && apk) {
      link.href = apk.browser_download_url;
      link.setAttribute('download', apk.name);
      link.dataset.resolved = 'true';
    }
  }

  async function loadReleases() {
    try {
      const response = await fetch(`https://api.github.com/repos/${REPO}/releases?per_page=30`, {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!response.ok) return;
      const releases = await response.json();
      if (!Array.isArray(releases)) return;
      const usable = releases.filter((release) =>
        !release.draft &&
        Array.isArray(release.assets) &&
        release.assets.some((asset) => asset.name.toLowerCase().endsWith('.apk'))
      );
      const stable = usable.find((release) => !isBeta(release));
      const beta = usable.find((release) => isBeta(release));
      applyRelease('stable', stable);
      applyRelease('beta', beta);
      const betaLine = document.getElementById('betaLine');
      if (betaLine && beta) betaLine.hidden = false;
      const stableLink = document.getElementById('downloadStable');
      if (stableLink && !stableLink.dataset.resolved) stableLink.href = `${RELEASES_PAGE}/latest`;
    } catch (error) {
      // Offline or rate-limited: static links to the releases page stay usable.
    }
  }
  loadReleases();
})();
