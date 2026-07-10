/* ============================================
   AURA CEYLON — HOME PAGE SCRIPTS
   File: src/main/resources/static/js/home.js
   ============================================ */

document.addEventListener('DOMContentLoaded', function () {

  // ── CUSTOM CURSOR ──────────────────────────
  const cursor = document.getElementById('cursor');
  const ring   = document.getElementById('cursorRing');
  let mx = 0, my = 0, rx = 0, ry = 0;

  document.addEventListener('mousemove', e => {
    mx = e.clientX; my = e.clientY;
    cursor.style.transform = `translate(${mx - 5}px, ${my - 5}px)`;
  });

  (function animateRing() {
    rx += (mx - rx) * 0.1;
    ry += (my - ry) * 0.1;
    ring.style.transform = `translate(${rx - 17}px, ${ry - 17}px)`;
    requestAnimationFrame(animateRing);
  })();


  // ── NAVBAR SCROLL ──────────────────────────
  window.addEventListener('scroll', () => {
    document.getElementById('navbar').classList.toggle('scrolled', window.scrollY > 60);
  });


  // ── SLIDESHOW ──────────────────────────────
  const slides = document.querySelectorAll('.slide');
  const dotsEl = document.getElementById('slideDots');
  let current  = 0;

  // Build dots
  slides.forEach((_, i) => {
    const d = document.createElement('div');
    d.className = 'dot' + (i === 0 ? ' active' : '');
    dotsEl.appendChild(d);
  });
  const dots = document.querySelectorAll('.dot');

  setInterval(() => {
    slides[current].classList.remove('active');
    dots[current].classList.remove('active');
    current = (current + 1) % slides.length;
    slides[current].classList.add('active');
    dots[current].classList.add('active');
  }, 5500);


  // ── PARTICLES (gold dust + glitter) ────────
  const pEl = document.getElementById('particles');

  // Floating dust
  for (let i = 0; i < 35; i++) {
    const p    = document.createElement('div');
    p.className = 'particle';
    const size  = Math.random() * 2.5 + 0.8;
    const isGold = Math.random() > 0.45;
    p.style.cssText = `
      left: ${Math.random() * 100}%;
      bottom: -10px;
      width: ${size}px;
      height: ${size}px;
      background: ${isGold ? '#c9a84c' : '#5dba80'};
      animation-duration: ${Math.random() * 18 + 10}s;
      animation-delay: ${Math.random() * 14}s;
      box-shadow: 0 0 ${size * 3}px ${isGold ? '#c9a84c' : '#5dba80'};
    `;
    pEl.appendChild(p);
  }

  // Glitter sparkles
  for (let i = 0; i < 22; i++) {
    const g    = document.createElement('div');
    g.className = 'glitter';
    const size  = Math.random() * 3 + 1.5;
    const isGold = Math.random() > 0.4;
    g.style.cssText = `
      left: ${Math.random() * 100}%;
      top: ${Math.random() * 100}%;
      width: ${size}px;
      height: ${size}px;
      background: ${isGold ? '#e8c97a' : '#5dba80'};
      box-shadow: 0 0 ${size * 3}px ${isGold ? '#e8c97a' : '#5dba80'};
      animation-duration: ${Math.random() * 5 + 3}s;
      animation-delay: ${Math.random() * 10}s;
    `;
    pEl.appendChild(g);
  }


  // ── QR CODE GRID ───────────────────────────
  const qrPattern = [
    1,1,1,0,1,0,0,
    1,0,1,0,0,1,0,
    1,1,1,0,1,1,1,
    0,0,0,0,0,1,0,
    1,1,0,1,1,0,1,
    0,1,0,0,1,0,1,
    1,0,1,1,0,1,1
  ];
  const qrEl = document.getElementById('qrGrid');
  if (qrEl) {
    qrPattern.forEach(v => {
      const c = document.createElement('div');
      c.className = 'qr-cell ' + (v ? 'on' : 'off');
      qrEl.appendChild(c);
    });
  }


  // ── SCROLL REVEAL ──────────────────────────
  const revealObs = new IntersectionObserver(entries => {
    entries.forEach(e => {
      if (e.isIntersecting) e.target.classList.add('visible');
    });
  }, { threshold: 0.12 });

  document.querySelectorAll('.reveal').forEach(r => revealObs.observe(r));


  // ── COUNTER ANIMATION ──────────────────────
  const counterObs = new IntersectionObserver(entries => {
    entries.forEach(e => {
      if (e.isIntersecting) {
        const el     = e.target;
        const target = parseInt(el.dataset.target);
        const suffix = target >= 100 ? '+' : '';

        const step = ts => {
          if (!step.start) step.start = ts;
          const progress = Math.min((ts - step.start) / 2000, 1);
          el.textContent = Math.floor(progress * target) + suffix;
          if (progress < 1) requestAnimationFrame(step);
        };
        requestAnimationFrame(step);
        counterObs.unobserve(el);
      }
    });
  }, { threshold: 0.5 });

  document.querySelectorAll('.stat-number').forEach(el => counterObs.observe(el));

});
