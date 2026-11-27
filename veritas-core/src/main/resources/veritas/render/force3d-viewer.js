async (containerEl, viewData, helpers) => {
  containerEl.dataset.mode = 'interactive';
  const rawNodes = viewData.nodes || [];
  const rawEdges = viewData.edges || [];
  if (rawNodes.length === 0) {
    containerEl.innerHTML = '<div class="viewer-message">This view has no elements.</div>';
    return null;
  }
  if (typeof ForceGraph3D === 'undefined') {
    containerEl.innerHTML = '<div class="viewer-message viewer-error">3D Force Graph failed to load from CDN (' + helpers.escapeHtml('{{FORCE3D_CDN_URL}}') + '). Check network connectivity.</div>';
    return null;
  }

  const esc = helpers.escapeHtml;
  const renderIcon = helpers.renderIconHtml || (() => '');
  const extensions = viewData.extensions || {};
  const layoutHints = (viewData.layout && viewData.layout.hints) || {};
  const viewDefaultRouting = String(layoutHints.edgeRouting || extensions.edgeRouting || 'straight').trim().toLowerCase();
  const nodeById = {};
  const childCount = {};
  for (const n of rawNodes) { nodeById[n.id] = n; childCount[n.id] = 0; }
  for (const n of rawNodes) {
    if (n.parentNodeId && childCount[n.parentNodeId] != null) childCount[n.parentNodeId]++;
  }

  const graphNodes = rawNodes
    .filter(n => !(n.cluster && childCount[n.id] > 0))
    .map(n => ({
      ...n,
      st: n.style || {},
      searchHay: [n.id, n.name, n.kind, n.description, ...(n.tags || [])].join(' ').toLowerCase()
    }));
  const nodeIdSet = new Set(graphNodes.map(n => n.id));
  const graphLinks = rawEdges
    .filter(e => nodeIdSet.has(e.sourceId) && nodeIdSet.has(e.targetId))
    .map(e => ({
      ...e,
      source: e.sourceId,
      target: e.targetId,
      st: e.style || {}
    }));

  const propKeys = Array.from(new Set(graphNodes.flatMap(n => Object.keys(n.props || {})))).sort();
  const dimensions = [
    { value: 'kind', label: 'Layer: Element Kind' },
    { value: 'depth', label: 'Layer: Hierarchy Depth' },
    { value: 'tag', label: 'Layer: Primary Tag' },
    ...propKeys.map(k => ({ value: 'prop:' + k, label: 'Layer: ' + k })),
    { value: 'none', label: 'Free 3D Force' }
  ];
  const reqDim = String(extensions.stratifyBy || 'kind').toLowerCase();
  const initialDim = dimensions.some(d => d.value === reqDim) ? reqDim : 'kind';

  containerEl.innerHTML = `
    <div class="force3d-wrap">
      <div class="veritas-hud">
        <label>Dimension
          <select id="f3dDimSelect">
            ${dimensions.map(d => `<option value="${esc(d.value)}"${d.value === initialDim ? ' selected' : ''}>${esc(d.label)}</option>`).join('')}
          </select>
        </label>
        <label>Lines
          <select id="f3dRoutingSelect">
            <option value="rule" selected>By View Rules</option>
            <option value="orthogonal">All Orthogonal</option>
            <option value="spline">All Spline</option>
            <option value="straight">All Straight</option>
          </select>
        </label>
        <button type="button" class="veritas-hud-btn is-active" id="f3dPlanesBtn">Planes: On</button>
        <button type="button" class="veritas-hud-btn is-active" id="f3dPlaneLabelsBtn">Plane Labels: On</button>
        <button type="button" class="veritas-hud-btn is-active" id="f3dLabelsBtn">Node Labels: On</button>
        <button type="button" class="veritas-hud-btn is-active" id="f3dEdgeLabelsBtn">Edge Labels: On</button>
        <button type="button" class="veritas-hud-btn" id="f3dFitBtn">Re-center</button>
        <span class="veritas-hud-hint">Drag orbit · Right-drag pan Y · Scroll zoom</span>
      </div>
      <div class="force3d-edge-labels-layer" id="f3dEdgeLabelsLayer"></div>
      <div class="force3d-plane-labels-layer" id="f3dPlaneLabelsLayer"></div>
      <div class="force3d-labels-layer" id="f3dLabelsLayer"></div>
      <div class="force3d-canvas" id="f3dCanvasHost"></div>
      <div class="force3d-legend" id="f3dLegend"></div>
      <div class="force3d-gizmo" id="f3dGizmo" title="Click X, Y, or Z to snap camera; click center for isometric view">
        <svg viewBox="-44 -44 88 88" aria-label="XYZ Axis Gizmo">
          <g id="f3dGizmoAxes"></g>
          <circle class="force3d-gizmo-center" data-axis="iso" cx="0" cy="0" r="6" fill="#1e293b" stroke="#64748b" stroke-width="1.4"/>
        </svg>
      </div>
    </div>
  `;

  const wrapEl = containerEl.querySelector('.force3d-wrap');
  const hostEl = containerEl.querySelector('#f3dCanvasHost');
  const planeLabelsLayer = containerEl.querySelector('#f3dPlaneLabelsLayer');
  const edgeLabelsLayer = containerEl.querySelector('#f3dEdgeLabelsLayer');
  const labelsLayer = containerEl.querySelector('#f3dLabelsLayer');
  const dimSelect = containerEl.querySelector('#f3dDimSelect');
  const routingSelect = containerEl.querySelector('#f3dRoutingSelect');
  const planesBtn = containerEl.querySelector('#f3dPlanesBtn');
  const planeLabelsBtn = containerEl.querySelector('#f3dPlaneLabelsBtn');
  const labelsBtn = containerEl.querySelector('#f3dLabelsBtn');
  const edgeLabelsBtn = containerEl.querySelector('#f3dEdgeLabelsBtn');
  const fitBtn = containerEl.querySelector('#f3dFitBtn');
  const legendEl = containerEl.querySelector('#f3dLegend');
  const gizmoEl = containerEl.querySelector('#f3dGizmo');
  const gizmoAxesEl = containerEl.querySelector('#f3dGizmoAxes');

  const layerPalette = ['#38bdf8', '#a855f7', '#22c55e', '#f59e0b', '#fb7185', '#2dd4bf', '#818cf8'];
  const T = typeof THREE !== 'undefined' ? THREE : null;
  let activeDim = initialDim;
  let routingOverride = 'rule';
  let searchQuery = '';
  let flowMode = 'off';
  let planesVisible = true;
  let planeLabelsVisible = true;
  let labelsVisible = true;
  let edgeLabelsVisible = true;
  let selectedNodeId = null;
  let selectedEdgeId = null;
  let destroyed = false;

  function planeKey(n, dim) {
    if (dim === 'none') return null;
    if (dim === 'kind') return n.kind;
    if (dim === 'depth') return `Depth ${n.depth || 0}`;
    if (dim === 'tag') return (n.tags && n.tags.length) ? n.tags[0] : 'untagged';
    if (dim.startsWith('prop:')) {
      const p = dim.slice(5);
      const val = n.props && n.props[p];
      return val != null ? String(val) : 'unset';
    }
    return n.kind;
  }

  let planeInfoMap = {};
  let orderedPlanes = [];
  let planeBounds = { cx: 0, cz: 0, w: 320, d: 320, lowestY: -120, highestY: 120, groundY: -182 };
  const planeBadgeEls = new Map();

  function computeSceneBounds() {
    let minX = Infinity, maxX = -Infinity, minZ = Infinity, maxZ = -Infinity;
    let minY = Infinity, maxY = -Infinity;
    for (const n of graphNodes) {
      const x = Number.isFinite(n.x) ? n.x : 0;
      const y = Number.isFinite(n.fy) ? n.fy : (Number.isFinite(n.y) ? n.y : 0);
      const z = Number.isFinite(n.z) ? n.z : 0;
      if (x < minX) minX = x;
      if (x > maxX) maxX = x;
      if (y < minY) minY = y;
      if (y > maxY) maxY = y;
      if (z < minZ) minZ = z;
      if (z > maxZ) maxZ = z;
    }
    if (!Number.isFinite(minX)) {
      minX = -120; maxX = 120; minY = -90; maxY = 90; minZ = -120; maxZ = 120;
    }
    const cx = (minX + maxX) / 2;
    const cz = (minZ + maxZ) / 2;
    const pad = 68;
    const w = Math.max(300, Math.ceil((maxX - minX + pad * 2) / 20) * 20);
    const d = Math.max(300, Math.ceil((maxZ - minZ + pad * 2) / 20) * 20);
    const lowestY = orderedPlanes.length ? orderedPlanes[orderedPlanes.length - 1].y : minY;
    const highestY = orderedPlanes.length ? orderedPlanes[0].y : maxY;
    const groundY = lowestY - 68;
    planeBounds = { cx, cz, w, d, lowestY, highestY, groundY };
    return planeBounds;
  }

  function focusLayer(planeInfo) {
    if (!planeInfo) return;
    const b = planeBounds;
    const dist = Math.max(260, Math.max(b.w, b.d) * 0.92);
    graph.cameraPosition(
      { x: b.cx + dist * 0.62, y: planeInfo.y + dist * 0.28, z: b.cz + dist * 0.78 },
      { x: b.cx, y: planeInfo.y, z: b.cz },
      650
    );
  }

  function applyStratification(dim) {
    activeDim = dim;
    const keys = [];
    const counts = {};
    for (const n of graphNodes) {
      const k = planeKey(n, dim);
      n.planeKey = k;
      if (k) {
        if (!keys.includes(k)) keys.push(k);
        counts[k] = (counts[k] || 0) + 1;
      }
    }
    planeInfoMap = {};
    orderedPlanes = [];
    const layerStep = keys.length > 5 ? 132 : 95;
    keys.forEach((k, idx) => {
      const y = ((keys.length - 1) / 2 - idx) * layerStep;
      const info = {
        key: k,
        y,
        color: layerPalette[idx % layerPalette.length],
        count: counts[k] || 0
      };
      planeInfoMap[k] = info;
      orderedPlanes.push(info);
    });
    for (const n of graphNodes) {
      if (dim === 'none' || !n.planeKey) {
        n.fy = undefined;
        n.fz = undefined;
      } else {
        n.fy = planeInfoMap[n.planeKey].y;
        n.fz = undefined;
      }
    }

    legendEl.innerHTML = orderedPlanes.length
      ? orderedPlanes.map(info =>
          `<span class="force3d-legend-item"><span class="force3d-swatch" style="background:${info.color};"></span>${esc(info.key)} <span style="color:#94a3b8;">(${info.count})</span></span>`
        ).join('')
      : '<span class="force3d-legend-item">Free 3D force simulation</span>';

    planeLabelsLayer.innerHTML = '';
    planeBadgeEls.clear();
    for (const info of orderedPlanes) {
      const badge = document.createElement('div');
      badge.className = 'force3d-plane-badge';
      badge.style.borderLeftColor = info.color;
      badge.innerHTML = `<span class="force3d-swatch" style="background:${info.color};"></span><span>${esc(info.key)}</span><span class="force3d-plane-badge-count">${info.count}</span>`;
      badge.addEventListener('click', evt => {
        evt.stopPropagation();
        focusLayer(info);
      });
      planeLabelsLayer.appendChild(badge);
      planeBadgeEls.set(info.key, badge);
    }
  }

  applyStratification(initialDim);

  function nodeColorFor(n) {
    if (searchQuery && !n.searchHay.includes(searchQuery)) return 'rgba(100,116,139,0.22)';
    const s = n.st && n.st.stroke;
    if (s && s !== '#475569' && s !== '#334155') return s;
    return (n.planeKey && planeInfoMap[n.planeKey]) ? planeInfoMap[n.planeKey].color : '#38bdf8';
  }

  function focusNode(node) {
    if (!node) return;
    selectedNodeId = node.id;
    selectedEdgeId = null;
    helpers.selectElement(node.id);
    const nx = node.x || 0;
    const ny = node.y || 0;
    const nz = node.z || 0;
    graph.cameraPosition(
      { x: nx + 95, y: ny + 48, z: nz + 115 },
      { x: nx, y: ny, z: nz },
      650
    );
  }

  function normalizeRouting(raw) {
    const val = String(raw || '').trim().toLowerCase();
    if (val === 'orthogonal' || val === 'ortho') return 'orthogonal';
    if (val === 'spline' || val === 'splines' || val === 'curved' || val === 'bezier') return 'spline';
    return 'straight';
  }

  function resolveEdgeRouting(link) {
    if (routingOverride !== 'rule') return routingOverride;
    return normalizeRouting((link.st && link.st.routing) || viewDefaultRouting);
  }

  function linkHashSign(link) {
    const key = String((link && link.id) || '');
    let hash = 2166136261;
    for (let i = 0; i < key.length; i++) {
      hash ^= key.charCodeAt(i);
      hash = Math.imul(hash, 16777619);
    }
    return { hash: hash >>> 0, sign: (hash & 1) ? 1 : -1 };
  }

  function buildSplineCurve3(start, end, link) {
    if (!T) return null;
    const sx = start.x || 0, sy = start.y || 0, sz = start.z || 0;
    const ex = end.x || 0, ey = end.y || 0, ez = end.z || 0;
    const dx = ex - sx, dy = ey - sy, dz = ez - sz;
    if (Math.hypot(dx, dy, dz) < 1) return null;
    const p0 = new T.Vector3(sx, sy, sz);
    const p3 = new T.Vector3(ex, ey, ez);
    const horiz = Math.hypot(dx, dz);
    const { hash, sign } = linkHashSign(link);
    let cp1, cp2;
    if (Math.abs(dy) > 1) {
      let bx = 0, bz = 0;
      if (horiz < 18) {
        const angle = (hash % 360) * (Math.PI / 180);
        bx = Math.cos(angle) * 28;
        bz = Math.sin(angle) * 28;
      }
      cp1 = new T.Vector3(sx + dx * 0.55 + bx, sy, sz + dz * 0.55 + bz);
      cp2 = new T.Vector3(ex - dx * 0.55 + bx, ey, ez - dz * 0.55 + bz);
    } else {
      const nx = horiz > 0.01 ? -dz / horiz : 1;
      const nz = horiz > 0.01 ? dx / horiz : 0;
      const lateral = sign * Math.min(34, horiz * 0.22);
      const archY = Math.min(26, horiz * 0.16);
      cp1 = new T.Vector3(sx + dx * 0.33 + nx * lateral, sy + archY, sz + dz * 0.33 + nz * lateral);
      cp2 = new T.Vector3(sx + dx * 0.67 + nx * lateral, ey + archY, sz + dz * 0.67 + nz * lateral);
    }
    return new T.CubicBezierCurve3(p0, cp1, cp2, p3);
  }

  function buildOrthogonalCurve3(start, end) {
    if (!T) return null;
    const sx = start.x || 0, sy = start.y || 0, sz = start.z || 0;
    const ex = end.x || 0, ey = end.y || 0, ez = end.z || 0;
    const dx = ex - sx, dy = ey - sy, dz = ez - sz;
    if (Math.hypot(dx, dy, dz) < 1) return null;
    const rawPts = Math.abs(dy) > 1
      ? [[sx, sy, sz], [ex, sy, sz], [ex, sy, ez], [ex, ey, ez]]
      : [[sx, sy, sz], [(sx + ex) / 2, sy, sz], [(sx + ex) / 2, sy, ez], [ex, sy, ez]];
    const pts = [];
    for (const [px, py, pz] of rawPts) {
      const v = new T.Vector3(px, py, pz);
      if (!pts.length || pts[pts.length - 1].distanceTo(v) >= 0.75) {
        pts.push(v);
      }
    }
    if (pts.length <= 2) return null;
    const path = new T.CurvePath();
    let cursor = pts[0];
    for (let i = 1; i < pts.length - 1; i++) {
      const corner = pts[i];
      const next = pts[i + 1];
      const dIn = cursor.distanceTo(corner);
      const dOut = corner.distanceTo(next);
      const r = Math.min(10, dIn * 0.3, dOut * 0.3);
      if (r >= 0.5) {
        const dirIn = new T.Vector3().subVectors(corner, cursor).normalize();
        const dirOut = new T.Vector3().subVectors(next, corner).normalize();
        const filletStart = corner.clone().addScaledVector(dirIn, -r);
        const filletEnd = corner.clone().addScaledVector(dirOut, r);
        if (cursor.distanceTo(filletStart) >= 0.25) {
          path.add(new T.LineCurve3(cursor.clone(), filletStart));
        }
        path.add(new T.QuadraticBezierCurve3(filletStart, corner.clone(), filletEnd));
        cursor = filletEnd;
      } else {
        if (cursor.distanceTo(corner) >= 0.25) {
          path.add(new T.LineCurve3(cursor.clone(), corner.clone()));
        }
        cursor = corner;
      }
    }
    const last = pts[pts.length - 1];
    if (cursor.distanceTo(last) >= 0.25) {
      path.add(new T.LineCurve3(cursor.clone(), last.clone()));
    }
    if (path.curves.length === 0) return null;
    const rawGetPoint = path.getPoint.bind(path);
    path.getPoint = (t, optionalTarget) => rawGetPoint(Math.max(0, Math.min(1, t)), optionalTarget);
    return path;
  }

  function updateLinkGeometry(linkObj, coords, link) {
    if (!coords || !coords.start || !coords.end) return false;
    const mode = resolveEdgeRouting(link);
    if (mode === 'orthogonal') {
      link.__curve = buildOrthogonalCurve3(coords.start, coords.end);
    } else if (mode === 'spline') {
      link.__curve = buildSplineCurve3(coords.start, coords.end, link);
    } else {
      link.__curve = null;
    }
    return false;
  }

  const graph = ForceGraph3D({ controlType: 'orbit' })(hostEl)
    .width(wrapEl.clientWidth || 860)
    .height(wrapEl.clientHeight || 580)
    .backgroundColor('#0b1120')
    .graphData({ nodes: graphNodes, links: graphLinks })
    .nodeLabel(n => `<div style="background:rgba(15,23,42,0.92);border:1px solid #475569;padding:6px 9px;border-radius:6px;font-family:sans-serif;font-size:12px;"><strong>${esc(n.name)}</strong><br/><span style="color:#94a3b8;">${esc(n.kind)} · ${esc(n.id)}</span></div>`)
    .nodeColor(nodeColorFor)
    .nodeVal(n => n.st && n.st.badge ? 10 : 6)
    .nodeOpacity(0.92)
    .linkColor(l => (l.st && l.st.stroke) || (l.implied ? '#64748b' : '#94a3b8'))
    .linkOpacity(0.55)
    .linkWidth(l => (l.st && l.st.strokeWidth) || 1.4)
    .linkDirectionalArrowLength(l => (l.directed && (!l.st || l.st.arrowHead !== 'none')) ? 4.5 : 0)
    .linkDirectionalArrowRelPos(1)
    .linkDirectionalParticles(l => (flowMode === 'all' || (flowMode === 'styled' && l.st && l.st.animated)) ? 3 : 0)
    .linkDirectionalParticleSpeed(0.006)
    .linkDirectionalParticleWidth(2.4)
    .linkPositionUpdate(updateLinkGeometry)
    .onNodeClick(focusNode);

  graph.d3Force('charge').strength(-260);

  const controls = typeof graph.controls === 'function' ? graph.controls() : null;
  if (controls) {
    controls.enableDamping = true;
    controls.dampingFactor = 0.08;
    controls.screenSpacePanning = true;
    controls.minPolarAngle = 0.06;
    controls.maxPolarAngle = Math.PI - 0.06;
  }

  const scene = typeof graph.scene === 'function' ? graph.scene() : null;
  const groundGroup = T ? new T.Group() : null;
  const planesGroup = T ? new T.Group() : null;
  if (scene && groundGroup && planesGroup) {
    scene.add(groundGroup);
    scene.add(planesGroup);
  }

  function disposeGroup(group) {
    if (!group) return;
    while (group.children.length > 0) {
      const child = group.children[0];
      group.remove(child);
      if (child.geometry && typeof child.geometry.dispose === 'function') {
        child.geometry.dispose();
      }
      if (child.material) {
        if (Array.isArray(child.material)) {
          child.material.forEach(m => m && typeof m.dispose === 'function' && m.dispose());
        } else if (typeof child.material.dispose === 'function') {
          child.material.dispose();
        }
      }
    }
  }

  function createGridLinesMesh(cx, y, cz, w, d, color, opacity) {
    const hw = w / 2;
    const hd = d / 2;
    const divs = 4;
    const verts = [];
    for (let i = 1; i < divs; i++) {
      const gx = cx - hw + (w * i) / divs;
      verts.push(gx, y, cz - hd, gx, y, cz + hd);
      const gz = cz - hd + (d * i) / divs;
      verts.push(cx - hw, y, gz, cx + hw, y, gz);
    }
    const geo = new T.BufferGeometry();
    geo.setAttribute('position', new T.Float32BufferAttribute(verts, 3));
    const mat = new T.LineBasicMaterial({ color, transparent: true, opacity });
    return new T.LineSegments(geo, mat);
  }

  function createAxisSegment(x1, y1, z1, x2, y2, z2, color, opacity) {
    const geo = new T.BufferGeometry();
    geo.setAttribute('position', new T.Float32BufferAttribute([x1, y1, z1, x2, y2, z2], 3));
    const mat = new T.LineBasicMaterial({ color, transparent: true, opacity });
    return new T.LineSegments(geo, mat);
  }

  function rebuildScenePlanes() {
    if (destroyed) return;
    const b = computeSceneBounds();
    if (!T || !groundGroup || !planesGroup) return;

    disposeGroup(groundGroup);
    disposeGroup(planesGroup);

    // 1. Ground reference grid plane below the stack
    const gridSize = Math.max(460, Math.ceil((Math.max(b.w, b.d) * 1.45) / 40) * 40);
    const groundPlateGeo = new T.PlaneGeometry(gridSize, gridSize);
    const groundPlateMat = new T.MeshBasicMaterial({
      color: 0x0f172a,
      transparent: true,
      opacity: 0.45,
      side: T.DoubleSide,
      depthWrite: false
    });
    const groundPlate = new T.Mesh(groundPlateGeo, groundPlateMat);
    groundPlate.rotation.x = -Math.PI / 2;
    groundPlate.position.set(b.cx, b.groundY - 0.5, b.cz);
    groundGroup.add(groundPlate);

    const gridHelper = new T.GridHelper(gridSize, 16, 0x334155, 0x1e293b);
    gridHelper.position.set(b.cx, b.groundY, b.cz);
    if (gridHelper.material) {
      gridHelper.material.transparent = true;
      gridHelper.material.opacity = 0.55;
    }
    groundGroup.add(gridHelper);

    const spineHeight = Math.max(120, b.highestY - b.groundY + 46);
    groundGroup.add(createAxisSegment(b.cx, b.groundY, b.cz, b.cx, b.groundY + spineHeight, b.cz, 0x475569, 0.45));
    groundGroup.add(createAxisSegment(b.cx - gridSize * 0.25, b.groundY + 0.3, b.cz, b.cx + gridSize * 0.25, b.groundY + 0.3, b.cz, 0xf87171, 0.32));
    groundGroup.add(createAxisSegment(b.cx, b.groundY + 0.3, b.cz - gridSize * 0.25, b.cx, b.groundY + 0.3, b.cz + gridSize * 0.25, 0x38bdf8, 0.32));

    // 2. Parallel horizontal planes for each stratified layer
    if (planesVisible && activeDim !== 'none' && orderedPlanes.length > 0) {
      for (const info of orderedPlanes) {
        const sheetGeo = new T.PlaneGeometry(b.w, b.d);
        const sheetMat = new T.MeshBasicMaterial({
          color: info.color,
          transparent: true,
          opacity: 0.045,
          side: T.DoubleSide,
          depthWrite: false
        });
        const sheetMesh = new T.Mesh(sheetGeo, sheetMat);
        sheetMesh.rotation.x = -Math.PI / 2;
        sheetMesh.position.set(b.cx, info.y, b.cz);
        planesGroup.add(sheetMesh);

        const edgeGeo = new T.EdgesGeometry(sheetGeo);
        const edgeMat = new T.LineBasicMaterial({ color: info.color, transparent: true, opacity: 0.45 });
        const edgeLines = new T.LineSegments(edgeGeo, edgeMat);
        edgeLines.rotation.x = -Math.PI / 2;
        edgeLines.position.set(b.cx, info.y + 0.2, b.cz);
        planesGroup.add(edgeLines);

        planesGroup.add(createGridLinesMesh(b.cx, info.y + 0.1, b.cz, b.w, b.d, info.color, 0.09));
      }
    }
  }

  function flyToIsometric(durationMs = 550) {
    const b = computeSceneBounds();
    const midY = orderedPlanes.length ? (b.highestY + b.lowestY) / 2 : 0;
    const span = Math.max(b.w, b.d, b.highestY - b.groundY + 80);
    const dist = Math.max(360, span * 1.12);
    graph.cameraPosition(
      { x: b.cx + dist * 0.68, y: midY + dist * 0.44, z: b.cz + dist * 0.82 },
      { x: b.cx, y: midY, z: b.cz },
      durationMs
    );
  }

  function snapToAxis(axis) {
    if (axis === 'iso') {
      flyToIsometric(500);
      return;
    }
    const b = computeSceneBounds();
    const midY = orderedPlanes.length ? (b.highestY + b.lowestY) / 2 : 0;
    const span = Math.max(b.w, b.d, b.highestY - b.groundY + 80);
    const dist = Math.max(360, span * 1.25);
    const look = { x: b.cx, y: midY, z: b.cz };
    if (axis === 'x') {
      graph.cameraPosition({ x: b.cx + dist, y: midY, z: b.cz }, look, 500);
    } else if (axis === 'y') {
      graph.cameraPosition({ x: b.cx, y: midY + dist, z: b.cz + dist * 0.08 }, look, 500);
    } else if (axis === 'z') {
      graph.cameraPosition({ x: b.cx, y: midY, z: b.cz + dist }, look, 500);
    }
  }

  gizmoEl.addEventListener('click', evt => {
    const target = evt.target.closest('[data-axis]');
    if (!target) return;
    evt.stopPropagation();
    snapToAxis(target.getAttribute('data-axis'));
  });

  rebuildScenePlanes();
  if (typeof graph.onEngineStop === 'function') {
    graph.onEngineStop(() => rebuildScenePlanes());
  }
  const initTimers = [
    setTimeout(() => { rebuildScenePlanes(); flyToIsometric(500); }, 280),
    setTimeout(() => { rebuildScenePlanes(); }, 850)
  ];

  const billboardEls = new Map();
  for (const n of graphNodes) {
    const pill = document.createElement('div');
    pill.className = 'force3d-billboard';
    const iconHtml = n.st && n.st.icon ? renderIcon(n.st.icon) : '';
    const iconColor = nodeColorFor(n);
    const iconSpan = iconHtml ? `<span style="color:${esc(iconColor)};display:inline-flex;">${iconHtml}</span>` : '';
    pill.innerHTML = `${iconSpan}<span>${esc(n.name)}</span><span class="force3d-billboard-kind">${esc(n.kind)}</span>`;
    pill.addEventListener('click', evt => {
      evt.stopPropagation();
      focusNode(n);
    });
    labelsLayer.appendChild(pill);
    billboardEls.set(n.id, pill);
  }

  const edgeLabelEls = new Map();
  for (const l of graphLinks) {
    const text = (l.label && String(l.label).trim()) || l.kind || '';
    if (!text) continue;
    const el = document.createElement('div');
    el.className = 'force3d-edge-label';
    el.style.borderLeftColor = (l.st && l.st.stroke) || (l.implied ? '#64748b' : '#94a3b8');
    el.title = l.kind ? (l.label ? `${l.kind}: ${l.label}` : l.kind) : text;
    el.textContent = text;
    el.addEventListener('click', evt => {
      evt.stopPropagation();
      selectedEdgeId = l.id;
      selectedNodeId = null;
      helpers.selectElement(l.id);
    });
    edgeLabelsLayer.appendChild(el);
    edgeLabelEls.set(l.id, el);
  }

  function updateGizmo(invElems) {
    if (!invElems || !gizmoAxesEl) return;
    const radius = 27;
    const axes = [
      { id: 'x', label: 'X', color: '#f87171', vx: invElems[0], vy: invElems[1], vz: invElems[2], positive: true },
      { id: 'y', label: 'Y', color: '#4ade80', vx: invElems[4], vy: invElems[5], vz: invElems[6], positive: true },
      { id: 'z', label: 'Z', color: '#38bdf8', vx: invElems[8], vy: invElems[9], vz: invElems[10], positive: true },
      { id: 'nx', label: '', color: '#991b1b', vx: -invElems[0], vy: -invElems[1], vz: -invElems[2], positive: false },
      { id: 'ny', label: '', color: '#166534', vx: -invElems[4], vy: -invElems[5], vz: -invElems[6], positive: false },
      { id: 'nz', label: '', color: '#075985', vx: -invElems[8], vy: -invElems[9], vz: -invElems[10], positive: false }
    ].sort((a, b) => a.vz - b.vz);

    const svgParts = [];
    for (const ax of axes) {
      const len = ax.positive ? radius : radius * 0.62;
      const sx = ax.vx * len;
      const sy = -ax.vy * len;
      const opacity = ax.vz >= -0.15 ? 0.96 : 0.45;
      svgParts.push(`<line x1="0" y1="0" x2="${sx.toFixed(1)}" y2="${sy.toFixed(1)}" stroke="${ax.color}" stroke-width="${ax.positive ? 2 : 1.3}" stroke-opacity="${opacity}"/>`);
      if (ax.positive) {
        svgParts.push(`<g class="force3d-gizmo-cap" data-axis="${ax.id}" opacity="${opacity}">`
          + `<circle cx="${sx.toFixed(1)}" cy="${sy.toFixed(1)}" r="8.2" fill="${ax.color}"/>`
          + `<text x="${sx.toFixed(1)}" y="${(sy + 3.4).toFixed(1)}" text-anchor="middle" font-size="9.5" font-weight="800" fill="#0f172a">${ax.label}</text>`
          + `</g>`);
      } else {
        svgParts.push(`<circle cx="${sx.toFixed(1)}" cy="${sy.toFixed(1)}" r="3" fill="${ax.color}" fill-opacity="0.55"/>`);
      }
    }
    gizmoAxesEl.innerHTML = svgParts.join('');
  }

  function projectPoint(x, y, z, camPos, matElems) {
    let depth = 100;
    if (camPos && matElems) {
      depth = -((x - camPos.x) * matElems[8] + (y - camPos.y) * matElems[9] + (z - camPos.z) * matElems[10]);
    }
    if (depth <= 1) return null;
    const coords = graph.graph2ScreenCoords(x, y, z);
    if (!coords || !Number.isFinite(coords.x) || !Number.isFinite(coords.y)) return null;
    return { x: coords.x, y: coords.y, depth };
  }

  let billboardRaf = null;
  function syncBillboards() {
    const w = wrapEl.clientWidth || 860;
    const h = wrapEl.clientHeight || 580;
    const cam = typeof graph.camera === 'function' ? graph.camera() : null;
    const camPos = cam && cam.position ? cam.position : null;
    const matElems = cam && cam.matrixWorld ? cam.matrixWorld.elements : null;
    const invElems = cam && cam.matrixWorldInverse ? cam.matrixWorldInverse.elements : null;

    if (invElems) updateGizmo(invElems);

    if (planeLabelsVisible && activeDim !== 'none' && orderedPlanes.length > 0) {
      const b = planeBounds;
      const hw = b.w / 2;
      const hd = b.d / 2;
      const corners = [
        [b.cx - hw, b.cz + hd],
        [b.cx + hw, b.cz + hd],
        [b.cx - hw, b.cz - hd],
        [b.cx + hw, b.cz - hd]
      ];
      for (const info of orderedPlanes) {
        const badge = planeBadgeEls.get(info.key);
        if (!badge) continue;
        let best = null;
        for (const [cx, cz] of corners) {
          const p = projectPoint(cx, info.y, cz, camPos, matElems);
          if (p && (!best || p.x < best.x)) best = p;
        }
        if (!best || best.x < -140 || best.x > w + 140 || best.y < -80 || best.y > h + 80) {
          badge.style.display = 'none';
          continue;
        }
        const clampedX = Math.max(12, Math.min(w - 150, best.x));
        const clampedY = Math.max(54, Math.min(h - 32, best.y));
        badge.style.display = 'inline-flex';
        badge.style.transform = `translate3d(${clampedX.toFixed(1)}px, ${clampedY.toFixed(1)}px, 0) translate(0, -50%)`;
        badge.style.zIndex = String(Math.max(1, Math.min(4900, Math.round(4000 - best.depth))));
      }
    }

    if (labelsVisible) {
      for (const n of graphNodes) {
        const pill = billboardEls.get(n.id);
        if (!pill) continue;
        const nx = n.x || 0, ny = n.y || 0, nz = n.z || 0;
        const proj = projectPoint(nx, ny, nz, camPos, matElems);
        if (!proj || proj.x < -120 || proj.x > w + 120 || proj.y < -120 || proj.y > h + 120) {
          pill.style.display = 'none';
          continue;
        }
        pill.style.display = 'inline-flex';
        pill.style.transform = `translate3d(${proj.x.toFixed(1)}px, ${(proj.y - 12).toFixed(1)}px, 0) translate(-50%, -100%)`;
        pill.style.zIndex = String(Math.max(1, Math.min(9999, Math.round(5000 - proj.depth))));
        const dimmed = Boolean(searchQuery && !n.searchHay.includes(searchQuery));
        pill.classList.toggle('is-dimmed', dimmed);
        pill.classList.toggle('is-selected', selectedNodeId === n.id);
        pill.style.opacity = dimmed ? '' : String(Math.max(0.42, Math.min(0.98, 1.15 - proj.depth / 1600)));
      }
    }

    if (edgeLabelsVisible) {
      for (const l of graphLinks) {
        const el = edgeLabelEls.get(l.id);
        if (!el) continue;
        let mx, my, mz;
        const midPt = l.__curve && typeof l.__curve.getPoint === 'function' ? l.__curve.getPoint(0.5) : null;
        if (midPt && Number.isFinite(midPt.x) && Number.isFinite(midPt.y) && Number.isFinite(midPt.z)) {
          mx = midPt.x;
          my = midPt.y;
          mz = midPt.z;
        } else {
          const s = typeof l.source === 'object' ? l.source : null;
          const t = typeof l.target === 'object' ? l.target : null;
          if (!s || !t || !Number.isFinite(s.x) || !Number.isFinite(t.x)) {
            el.style.display = 'none';
            continue;
          }
          mx = (s.x + t.x) / 2;
          my = ((s.y || 0) + (t.y || 0)) / 2;
          mz = ((s.z || 0) + (t.z || 0)) / 2;
        }
        const proj = projectPoint(mx, my, mz, camPos, matElems);
        if (!proj || proj.x < -120 || proj.x > w + 120 || proj.y < -120 || proj.y > h + 120) {
          el.style.display = 'none';
          continue;
        }
        el.style.display = 'inline-flex';
        el.style.transform = `translate3d(${proj.x.toFixed(1)}px, ${proj.y.toFixed(1)}px, 0) translate(-50%, -50%)`;
        el.style.zIndex = String(Math.max(1, Math.min(3900, Math.round(3500 - proj.depth))));
        const sObj = typeof l.source === 'object' ? l.source : null;
        const tObj = typeof l.target === 'object' ? l.target : null;
        const edgeHay = `${l.label || ''} ${l.kind || ''}`.toLowerCase();
        const dimmed = Boolean(searchQuery
          && !edgeHay.includes(searchQuery)
          && !(sObj && sObj.searchHay && sObj.searchHay.includes(searchQuery))
          && !(tObj && tObj.searchHay && tObj.searchHay.includes(searchQuery)));
        el.classList.toggle('is-dimmed', dimmed);
        el.classList.toggle('is-selected', selectedEdgeId === l.id);
        el.style.opacity = dimmed ? '' : String(Math.max(0.28, Math.min(0.88, 1.05 - proj.depth / 1500)));
      }
    }
    billboardRaf = requestAnimationFrame(syncBillboards);
  }
  billboardRaf = requestAnimationFrame(syncBillboards);

  const resizeObserver = typeof ResizeObserver !== 'undefined'
    ? new ResizeObserver(() => {
        graph.width(wrapEl.clientWidth || 640).height(wrapEl.clientHeight || 480);
      })
    : null;
  if (resizeObserver) resizeObserver.observe(wrapEl);

  dimSelect.addEventListener('change', () => {
    applyStratification(dimSelect.value);
    graph.nodeColor(nodeColorFor);
    rebuildScenePlanes();
    graph.d3ReheatSimulation();
    setTimeout(() => { rebuildScenePlanes(); flyToIsometric(500); }, 360);
  });
  routingSelect.addEventListener('change', () => {
    routingOverride = routingSelect.value;
    if (typeof graph.refresh === 'function') {
      graph.refresh();
    }
  });
  planesBtn.addEventListener('click', () => {
    planesVisible = !planesVisible;
    planesBtn.classList.toggle('is-active', planesVisible);
    planesBtn.textContent = planesVisible ? 'Planes: On' : 'Planes: Off';
    rebuildScenePlanes();
  });
  planeLabelsBtn.addEventListener('click', () => {
    planeLabelsVisible = !planeLabelsVisible;
    wrapEl.classList.toggle('plane-labels-hidden', !planeLabelsVisible);
    planeLabelsBtn.classList.toggle('is-active', planeLabelsVisible);
    planeLabelsBtn.textContent = planeLabelsVisible ? 'Plane Labels: On' : 'Plane Labels: Off';
  });
  labelsBtn.addEventListener('click', () => {
    labelsVisible = !labelsVisible;
    wrapEl.classList.toggle('labels-hidden', !labelsVisible);
    labelsBtn.classList.toggle('is-active', labelsVisible);
    labelsBtn.textContent = labelsVisible ? 'Node Labels: On' : 'Node Labels: Off';
  });
  edgeLabelsBtn.addEventListener('click', () => {
    edgeLabelsVisible = !edgeLabelsVisible;
    wrapEl.classList.toggle('edge-labels-hidden', !edgeLabelsVisible);
    edgeLabelsBtn.classList.toggle('is-active', edgeLabelsVisible);
    edgeLabelsBtn.textContent = edgeLabelsVisible ? 'Edge Labels: On' : 'Edge Labels: Off';
  });
  fitBtn.addEventListener('click', () => flyToIsometric(500));

  function scaleZoom(factor) {
    const pos = graph.cameraPosition();
    const t = (controls && controls.target) ? controls.target : { x: 0, y: 0, z: 0 };
    graph.cameraPosition(
      {
        x: t.x + (pos.x - t.x) * factor,
        y: t.y + (pos.y - t.y) * factor,
        z: t.z + (pos.z - t.z) * factor
      },
      { x: t.x, y: t.y, z: t.z },
      250
    );
  }

  return {
    fit: () => flyToIsometric(450),
    zoomIn: () => scaleZoom(0.78),
    zoomOut: () => scaleZoom(1.28),
    setFlowMode: mode => {
      flowMode = mode;
      graph.linkDirectionalParticles(l => (flowMode === 'all' || (flowMode === 'styled' && l.st && l.st.animated)) ? 3 : 0);
    },
    selectElement: id => { selectedNodeId = id; selectedEdgeId = id; },
    filter: q => {
      searchQuery = q || '';
      graph.nodeColor(nodeColorFor);
    },
    destroy: () => {
      destroyed = true;
      initTimers.forEach(clearTimeout);
      if (billboardRaf) cancelAnimationFrame(billboardRaf);
      if (resizeObserver) resizeObserver.disconnect();
      if (scene && planesGroup) { disposeGroup(planesGroup); scene.remove(planesGroup); }
      if (scene && groundGroup) { disposeGroup(groundGroup); scene.remove(groundGroup); }
      if (typeof graph._destructor === 'function') graph._destructor();
      else graph.pauseAnimation();
    }
  };
}
