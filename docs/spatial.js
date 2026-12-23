/* Glasmio Music — Spatial 3D Liquid Glass scene.
   Three.js renders floating glass objects (GLB halo ring, lit spheres, glass
   music notes, dust) in a WebGL canvas behind the hero. The phone and UI are
   real DOM/CSS so the interface previews stay sharp and accessible.
   - Lazy: starts after the page is idle; pauses when off-screen or hidden.
   - Reduced motion: one static frame, no loop, no pointer parallax.
   - No WebGL / context lost: adds .no-webgl and keeps the CSS fallback. */
import * as THREE from 'three';
import { GLTFLoader } from './vendor/GLTFLoader.js';

const html = document.documentElement;
const canvas = document.getElementById('spatialCanvas');
const hero = document.querySelector('.hero');

const reduceQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
let reduced = reduceQuery.matches;

function markNoWebGL() {
  html.classList.remove('webgl-ready');
  html.classList.add('no-webgl');
}

function hasWebGL() {
  try {
    const probe = document.createElement('canvas');
    return Boolean(probe.getContext('webgl2') || probe.getContext('webgl') || probe.getContext('experimental-webgl'));
  } catch (error) {
    return false;
  }
}

if (canvas) {
  if (!hasWebGL()) {
    markNoWebGL();
    window.__glasmioSpatial = { ready: false, mode: 'fallback-no-webgl' };
  } else {
    start().catch((error) => {
      console.warn('[spatial] WebGL scene unavailable:', error);
      markNoWebGL();
      window.__glasmioSpatial = { ready: false, mode: 'fallback-error' };
    });
  }
}

async function start() {
  const renderer = new THREE.WebGLRenderer({
    canvas,
    antialias: true,
    alpha: true,
    powerPreference: 'high-performance',
    preserveDrawingBuffer: false,
  });
  renderer.setClearColor(0x000000, 0);
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.12;
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.6));

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(40, 1, 0.1, 60);
  camera.position.set(0, 0, 9);

  // Studio environment built from a small painted equirect gradient so the
  // glass has soft window highlights without shipping an HDRI.
  const envTexture = makeEnvironment();
  const pmrem = new THREE.PMREMGenerator(renderer);
  const envTarget = pmrem.fromEquirectangular(envTexture);
  scene.environment = envTarget.texture;
  scene.environmentIntensity = 1.15;
  envTexture.dispose();
  pmrem.dispose();

  // Lights: warm key, emerald and cyan rims, violet back light.
  const key = new THREE.DirectionalLight(0xf2fff9, 2.2);
  key.position.set(5, 6, 7);
  scene.add(key);
  const rimGreen = new THREE.PointLight(0x34d399, 60, 30, 2);
  rimGreen.position.set(-6, 2.5, 4);
  scene.add(rimGreen);
  const rimCyan = new THREE.PointLight(0x38bdf8, 46, 30, 2);
  rimCyan.position.set(6, -2.5, 3.5);
  scene.add(rimCyan);
  const backViolet = new THREE.PointLight(0x8b5cf6, 30, 30, 2);
  backViolet.position.set(0, 4.5, -5);
  scene.add(backViolet);

  const world = new THREE.Group();
  scene.add(world);
  const items = [];

  const glassMaterial = (overrides = {}) => new THREE.MeshPhysicalMaterial({
    color: 0xe9fff7,
    metalness: 0,
    roughness: 0.045,
    transmission: 0.94,
    thickness: 1.3,
    ior: 1.5,
    envMapIntensity: 1.7,
    clearcoat: 1,
    clearcoatRoughness: 0.05,
    iridescence: 0.5,
    iridescenceIOR: 1.35,
    specularIntensity: 1,
    transparent: true,
    opacity: 0.96,
    ...overrides,
  });

  const ringMat = glassMaterial({ color: 0xd8fff0, attenuationColor: new THREE.Color(0x34d399), attenuationDistance: 2.4, roughness: 0.035 });
  const emeraldMat = glassMaterial({ color: 0xc8ffe8, attenuationColor: new THREE.Color(0x34d399), attenuationDistance: 1.8, thickness: 1.9 });
  const cyanMat = glassMaterial({ color: 0xd6f4ff, attenuationColor: new THREE.Color(0x38bdf8), attenuationDistance: 2.0, thickness: 1.6 });
  const noteMat = glassMaterial({ color: 0xf4fffb, roughness: 0.06, thickness: 1.0, iridescence: 0.7 });

  // 1) GLB halo ring: docs/assets/models/glass-ring.glb (procedural, 49 KB).
  const ringHolder = new THREE.Group();
  world.add(ringHolder);
  let glbLoaded = false;

  const placeRing = (mesh) => {
    mesh.material = ringMat;
    ringHolder.add(mesh);
    if (reduced) renderOnce();
  };

  const fallbackRing = () => {
    if (ringHolder.children.length) return;
    const mesh = new THREE.Mesh(new THREE.TorusGeometry(1, 0.26, 20, 64), ringMat);
    mesh.rotation.x = Math.PI / 2;
    placeRing(mesh);
  };

  try {
    const loader = new GLTFLoader();
    loader.load(
      './assets/models/glass-ring.glb',
      (gltf) => {
        const model = gltf.scene;
        model.traverse((child) => {
          if (child.isMesh) {
            child.material = ringMat;
            child.frustumCulled = true;
          }
        });
        glbLoaded = true;
        placeRing(model);
      },
      undefined,
      () => fallbackRing(),
    );
  } catch (error) {
    fallbackRing();
  }
  items.push({ object: ringHolder, base: new THREE.Vector3(-3.75, 0.7, 0.05), scale: 1.0, rot: new THREE.Euler(1.02, 0.25, 0.3), amp: 0.14, speed: 0.55, phase: 0.4, par: -0.5, spin: 0.05 });

  // 2) Glass spheres on the opposite side.
  const sphereGeo = new THREE.SphereGeometry(1, 48, 32);
  const addSphere = (mat, base, scale, phase) => {
    const mesh = new THREE.Mesh(sphereGeo, mat);
    world.add(mesh);
    items.push({ object: mesh, base: new THREE.Vector3(...base), scale, rot: new THREE.Euler(0, 0, 0), amp: 0.18, speed: 0.6, phase, par: -0.8, spin: 0 });
  };
  addSphere(emeraldMat, [3.3, 1.6, 0.7], 0.64, 1.3);
  addSphere(cyanMat, [2.95, -1.62, 1.2], 0.4, 2.6);
  addSphere(emeraldMat, [-2.45, -1.95, 1.5], 0.24, 3.9);

  // 3) Two glass music notes built from simple primitives (3 draw calls each).
  const makeNote = () => {
    const g = new THREE.Group();
    const headGeo = new THREE.SphereGeometry(1, 24, 16);
    const stemGeo = new THREE.BoxGeometry(0.055, 0.95, 0.075);
    const beamGeo = new THREE.BoxGeometry(0.64, 0.075, 0.075);
    const add = (geo, pos, scale) => {
      const m = new THREE.Mesh(geo, noteMat);
      m.position.set(...pos);
      if (scale) m.scale.set(...scale);
      g.add(m);
    };
    add(headGeo, [-0.16, -0.5, 0], [0.3, 0.23, 0.1]);
    add(headGeo, [0.38, -0.34, 0], [0.3, 0.23, 0.1]);
    add(stemGeo, [-0.39, 0.08, 0]);
    add(stemGeo, [0.15, 0.24, 0]);
    add(beamGeo, [-0.12, 0.55, 0]);
    return g;
  };
  const noteA = makeNote();
  const noteB = makeNote();
  world.add(noteA, noteB);
  items.push({ object: noteA, base: new THREE.Vector3(-3.85, -1.75, 1.35), scale: 0.84, rot: new THREE.Euler(0.12, -0.35, -0.22), amp: 0.15, speed: 0.75, phase: 0.9, par: -1.1, spin: 0.12 });
  items.push({ object: noteB, base: new THREE.Vector3(3.5, -0.42, 1.45), scale: 0.76, rot: new THREE.Euler(-0.1, 0.5, 0.2), amp: 0.15, speed: 0.68, phase: 2.1, par: -1.3, spin: -0.1 });

  // 4) Dust: one Points draw call.
  const DUST = 150;
  const dustGeo = new THREE.BufferGeometry();
  const dustPos = new Float32Array(DUST * 3);
  for (let i = 0; i < DUST; i += 1) {
    dustPos[i * 3] = (Math.random() - 0.5) * 13;
    dustPos[i * 3 + 1] = (Math.random() - 0.5) * 8;
    dustPos[i * 3 + 2] = (Math.random() - 0.5) * 5 - 1;
  }
  dustGeo.setAttribute('position', new THREE.BufferAttribute(dustPos, 3));
  const dustMat = new THREE.PointsMaterial({ color: 0xbfffe8, size: 0.028, transparent: true, opacity: 0.55, depthWrite: false, blending: THREE.AdditiveBlending, sizeAttenuation: true });
  const dust = new THREE.Points(dustGeo, dustMat);
  world.add(dust);

  // Layout by viewport shape: phones pull the objects towards the centre and
  // move the camera back; desktops spread them around the phone.
  let camZ = 9;
  let xScale = 1;
  let layoutWidth = 0;

  function layout() {
    const w = canvas.clientWidth || window.innerWidth || 1;
    const h = canvas.clientHeight || window.innerHeight || 1;
    layoutWidth = w;
    const aspect = w / h;
    if (aspect < 0.85) { camZ = 10.6; xScale = 0.58; }
    else if (aspect < 1.35) { camZ = 10.0; xScale = 0.8; }
    else { camZ = 9.0; xScale = 1; }
    items.forEach((item) => {
      item.object.position.set(item.base.x * xScale, item.base.y, item.base.z);
      item.object.scale.setScalar(item.scale * (aspect < 0.85 ? 0.86 : 1));
      item.object.rotation.copy(item.rot);
    });
    dust.scale.setScalar(1);
  }

  function resize() {
    const w = canvas.clientWidth || window.innerWidth || 1;
    const h = canvas.clientHeight || window.innerHeight || 1;
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    layout();
    if (reduced) renderOnce();
  }

  let pointerX = 0.5;
  let pointerY = 0.5;
  window.addEventListener('pointermove', (event) => {
    if (event.pointerType === 'touch') return;
    pointerX = event.clientX / Math.max(window.innerWidth, 1);
    pointerY = event.clientY / Math.max(window.innerHeight, 1);
  }, { passive: true });

  const clock = new THREE.Clock();
  let elapsed = 0;
  let rafId = 0;
  let active = true;
  let running = false;

  function renderFrame() {
    const scrollN = Math.max(0, Math.min(1.6, (window.scrollY || 0) / Math.max(window.innerHeight, 1)));
    const t = elapsed;

    // Subtle scroll + pointer orbit; everything eases, nothing snaps.
    camera.position.x += ((pointerX - 0.5) * 0.7 + Math.sin(t * 0.16) * 0.12 - camera.position.x) * 0.045;
    camera.position.y = (0.5 - pointerY) * 0.45 + scrollN * 0.35 + Math.sin(t * 0.21) * 0.06;
    camera.position.z = camZ - scrollN * 1.15;
    camera.lookAt(0, 0, 0);

    world.rotation.y = Math.sin(t * 0.12) * 0.06 + scrollN * 0.22 + (pointerX - 0.5) * 0.14;
    world.rotation.x = (pointerY - 0.5) * -0.06;

    items.forEach((item) => {
      item.object.position.y = item.base.y + Math.sin(t * item.speed + item.phase) * item.amp + scrollN * item.par * 0.25;
      if (item.spin) item.object.rotation.y = item.rot.y + t * item.spin;
    });
    ringHolder.rotation.z = 0.3 + Math.sin(t * 0.25) * 0.08;
    dust.rotation.y = t * 0.012;

    renderer.render(scene, camera);
  }

  function renderOnce() {
    elapsed = 0;
    camera.position.set(0, 0, camZ);
    world.rotation.set(0, 0.08, 0);
    items.forEach((item) => {
      item.object.position.set(item.base.x * xScale, item.base.y, item.base.z);
      item.object.rotation.copy(item.rot);
    });
    renderer.render(scene, camera);
  }

  function tick() {
    if (!running) return;
    rafId = window.requestAnimationFrame(tick);
    elapsed += Math.min(clock.getDelta(), 0.05);
    renderFrame();
  }

  function syncLoop() {
    const shouldRun = active && !reduced && !document.hidden;
    if (shouldRun && !running) {
      running = true;
      clock.getDelta();
      rafId = window.requestAnimationFrame(tick);
    } else if (!shouldRun && running) {
      running = false;
      window.cancelAnimationFrame(rafId);
    }
    if (!shouldRun && !running) {
      if (reduced) renderOnce();
      else renderer.render(scene, camera);
    }
  }

  // Pause when the hero is out of view or the tab is hidden.
  if (hero && 'IntersectionObserver' in window) {
    const io = new IntersectionObserver((entries) => {
      active = entries.some((entry) => entry.isIntersecting);
      // Fade the fixed WebGL layer out once the hero leaves; other sections
      // keep their own CSS 3D depth and avoid spending GPU behind content.
      html.classList.toggle('hero-out', !active);
      syncLoop();
    }, { threshold: 0.01 });
    io.observe(hero);
  }
  document.addEventListener('visibilitychange', syncLoop);

  reduceQuery.addEventListener?.('change', (event) => {
    reduced = event.matches;
    if (reduced) {
      window.cancelAnimationFrame(rafId);
      running = false;
      renderOnce();
    } else {
      syncLoop();
    }
  });

  let resizeTimer = 0;
  const queueResize = () => {
    window.clearTimeout(resizeTimer);
    resizeTimer = window.setTimeout(resize, 120);
  };
  window.addEventListener('resize', queueResize, { passive: true });
  window.addEventListener('orientationchange', queueResize, { passive: true });
  if ('ResizeObserver' in window) {
    let lastW = 0;
    new ResizeObserver(() => {
      const w = canvas.clientWidth;
      if (w && w !== lastW) { lastW = w; resize(); }
    }).observe(canvas);
  }

  resize();
  html.classList.add('webgl-ready');

  window.__glasmioSpatial = {
    ready: true,
    mode: reduced ? 'static' : 'animated',
    get glbLoaded() { return glbLoaded; },
    get objects() { return items.length + 1; },
    get drawCalls() { return renderer.info.render.calls; },
    get triangles() { return renderer.info.render.triangles; },
    get layoutWidth() { return layoutWidth; },
    pause() { active = false; syncLoop(); },
    resume() { active = true; syncLoop(); },
  };

  canvas.addEventListener('webglcontextlost', (event) => {
    event.preventDefault();
    window.cancelAnimationFrame(rafId);
    running = false;
    markNoWebGL();
  }, false);

  window.addEventListener('pagehide', () => {
    window.cancelAnimationFrame(rafId);
    running = false;
    renderer.dispose();
    scene.traverse((object) => {
      if (object.geometry) object.geometry.dispose();
      if (object.material) {
        if (Array.isArray(object.material)) object.material.forEach((m) => m.dispose());
        else object.material.dispose();
      }
    });
    envTarget.dispose();
  }, { once: true });

  // Start both modes.
  if (reduced) renderOnce();
  else syncLoop();
}

/* Small painted equirect environment: dark room, soft emerald / cyan light
   panels and a bright window strip for crisp rim highlights on glass. */
function makeEnvironment() {
  const c = document.createElement('canvas');
  c.width = 1024;
  c.height = 512;
  const ctx = c.getContext('2d');
  const base = ctx.createLinearGradient(0, 0, 0, 512);
  base.addColorStop(0, '#06130f');
  base.addColorStop(0.45, '#0b1f1a');
  base.addColorStop(0.62, '#040b09');
  base.addColorStop(1, '#020504');
  ctx.fillStyle = base;
  ctx.fillRect(0, 0, 1024, 512);

  const blob = (x, y, r, color, alpha) => {
    const g = ctx.createRadialGradient(x, y, 0, x, y, r);
    g.addColorStop(0, color.replace('ALPHA', String(alpha)));
    g.addColorStop(1, color.replace('ALPHA', '0'));
    ctx.fillStyle = g;
    ctx.fillRect(x - r, y - r, r * 2, r * 2);
  };
  const rgb = (r, g, b, a) => `rgba(${r},${g},${b},${a})`;
  blob(250, 110, 210, rgb(230, 255, 246, 'ALPHA'), 0.95);
  blob(770, 130, 210, rgb(52, 211, 153, 'ALPHA'), 0.85);
  blob(560, 360, 240, rgb(56, 189, 248, 'ALPHA'), 0.6);
  blob(80, 380, 180, rgb(139, 92, 246, 'ALPHA'), 0.45);
  blob(960, 420, 160, rgb(255, 255, 255, 'ALPHA'), 0.4);
  ctx.fillStyle = 'rgba(255,255,255,0.85)';
  ctx.fillRect(360, 40, 230, 30);
  ctx.fillStyle = 'rgba(127,240,200,0.5)';
  ctx.fillRect(180, 430, 280, 14);

  const texture = new THREE.CanvasTexture(c);
  texture.mapping = THREE.EquirectangularReflectionMapping;
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.needsUpdate = true;
  return texture;
}
