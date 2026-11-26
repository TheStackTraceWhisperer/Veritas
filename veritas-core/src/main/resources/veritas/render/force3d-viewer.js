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
    { value: 'kind', label: 'Z-Axis: Element Kind' },
    { value: 'depth', label: 'Z-Axis: Hierarchy Depth' },
    { value: 'tag', label: 'Z-Axis: Primary Tag' },
    ...propKeys.map(k => ({ value: 'prop:' + k, label: 'Z-Axis: ' + k })),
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
        <button type="button" class="veritas-hud-btn is-active" id="f3dLabelsBtn">Labels: On</button>
        <button type="button" class="veritas-hud-btn" id="f3dFitBtn">Re-center</button>
        <span class="veritas-hud-hint">Drag orbit · Scroll zoom · Click node to fly</span>
      </div>
      <div class="force3d-labels-layer" id="f3dLabelsLayer"></div>
      <div class="force3d-canvas" id="f3dCanvasHost"></div>
      <div class="force3d-legend" id="f3dLegend"></div>
    </div>
  `;

  const wrapEl = containerEl.querySelector('.force3d-wrap');
  const hostEl = containerEl.querySelector('#f3dCanvasHost');
  const labelsLayer = containerEl.querySelector('#f3dLabelsLayer');
  const dimSelect = containerEl.querySelector('#f3dDimSelect');
  const labelsBtn = containerEl.querySelector('#f3dLabelsBtn');
  const fitBtn = containerEl.querySelector('#f3dFitBtn');
  const legendEl = containerEl.querySelector('#f3dLegend');

  const layerPalette = ['#38bdf8', '#a855f7', '#22c55e', '#f59e0b', '#fb7185', '#2dd4bf', '#818cf8'];
  let activeDim = initialDim;
  let searchQuery = '';
  let flowMode = 'off';
  let labelsVisible = true;
  let selectedNodeId = null;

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

  let planeColorMap = {};
  function applyStratification(dim) {
    activeDim = dim;
    const keys = [];
    for (const n of graphNodes) {
      const k = planeKey(n, dim);
      n.planeKey = k;
      if (k && !keys.includes(k)) keys.push(k);
    }
    planeColorMap = {};
    const step = 115;
    keys.forEach((k, idx) => {
      const z = (idx - (keys.length - 1) / 2) * step;
      planeColorMap[k] = { z, color: layerPalette[idx % layerPalette.length] };
    });
    for (const n of graphNodes) {
      if (dim === 'none' || !n.planeKey) {
        n.fz = undefined;
      } else {
        n.fz = planeColorMap[n.planeKey].z;
      }
    }
    legendEl.innerHTML = keys.length
      ? keys.map((k, idx) => `<span class="force3d-legend-item"><span class="force3d-swatch" style="background:${planeColorMap[k].color};"></span>${esc(k)} (Z${idx + 1})</span>`).join('')
      : '<span class="force3d-legend-item">Free 3D force simulation</span>';
  }

  applyStratification(initialDim);

  function nodeColorFor(n) {
    if (searchQuery && !n.searchHay.includes(searchQuery)) return 'rgba(100,116,139,0.22)';
    const s = n.st && n.st.stroke;
    if (s && s !== '#475569' && s !== '#334155') return s;
    return (n.planeKey && planeColorMap[n.planeKey]) ? planeColorMap[n.planeKey].color : '#38bdf8';
  }

  function focusNode(node) {
    if (!node) return;
    selectedNodeId = node.id;
    helpers.selectElement(node.id);
    const dist = 120;
    const distRatio = 1 + dist / (Math.hypot(node.x || 1, node.y || 1, node.z || 1) || 1);
    graph.cameraPosition(
      { x: (node.x || 0) * distRatio, y: (node.y || 0) * distRatio, z: (node.z || 0) * distRatio },
      node,
      700
    );
  }

  const graph = ForceGraph3D()(hostEl)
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
    .linkDirectionalArrowLength(l => l.directed ? 4.5 : 0)
    .linkDirectionalArrowRelPos(1)
    .linkDirectionalParticles(l => (flowMode === 'all' || (flowMode === 'styled' && l.st && l.st.animated)) ? 3 : 0)
    .linkDirectionalParticleSpeed(0.006)
    .linkDirectionalParticleWidth(2.4)
    .onNodeClick(focusNode);

  graph.d3Force('charge').strength(-260);
  setTimeout(() => graph.zoomToFit(450, 48), 250);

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

  let billboardRaf = null;
  function syncBillboards() {
    if (labelsVisible) {
      const w = wrapEl.clientWidth || 860;
      const h = wrapEl.clientHeight || 580;
      const cam = typeof graph.camera === 'function' ? graph.camera() : null;
      const camPos = cam && cam.position ? cam.position : null;
      const matElems = cam && cam.matrixWorld ? cam.matrixWorld.elements : null;
      for (const n of graphNodes) {
        const pill = billboardEls.get(n.id);
        if (!pill) continue;
        const nx = n.x || 0, ny = n.y || 0, nz = n.z || 0;
        let depth = 100;
        if (camPos && matElems) {
          depth = -((nx - camPos.x) * matElems[8] + (ny - camPos.y) * matElems[9] + (nz - camPos.z) * matElems[10]);
        }
        if (depth <= 1) {
          pill.style.display = 'none';
          continue;
        }
        const coords = graph.graph2ScreenCoords(nx, ny, nz);
        if (!coords || !Number.isFinite(coords.x) || !Number.isFinite(coords.y)
          || coords.x < -120 || coords.x > w + 120 || coords.y < -120 || coords.y > h + 120) {
          pill.style.display = 'none';
          continue;
        }
        pill.style.display = 'inline-flex';
        pill.style.transform = `translate3d(${coords.x.toFixed(1)}px, ${(coords.y - 12).toFixed(1)}px, 0) translate(-50%, -100%)`;
        pill.style.zIndex = String(Math.max(1, Math.min(9999, Math.round(5000 - depth))));
        const dimmed = Boolean(searchQuery && !n.searchHay.includes(searchQuery));
        pill.classList.toggle('is-dimmed', dimmed);
        pill.classList.toggle('is-selected', selectedNodeId === n.id);
        pill.style.opacity = dimmed ? '' : String(Math.max(0.42, Math.min(0.98, 1.15 - depth / 1600)));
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
    graph.d3ReheatSimulation();
    setTimeout(() => graph.zoomToFit(450, 48), 300);
  });
  labelsBtn.addEventListener('click', () => {
    labelsVisible = !labelsVisible;
    wrapEl.classList.toggle('labels-hidden', !labelsVisible);
    labelsBtn.classList.toggle('is-active', labelsVisible);
    labelsBtn.textContent = labelsVisible ? 'Labels: On' : 'Labels: Off';
  });
  fitBtn.addEventListener('click', () => graph.zoomToFit(450, 48));

  return {
    fit: () => graph.zoomToFit(400, 48),
    zoomIn: () => {
      const pos = graph.cameraPosition();
      graph.cameraPosition({ x: pos.x * 0.78, y: pos.y * 0.78, z: pos.z * 0.78 }, undefined, 250);
    },
    zoomOut: () => {
      const pos = graph.cameraPosition();
      graph.cameraPosition({ x: pos.x * 1.28, y: pos.y * 1.28, z: pos.z * 1.28 }, undefined, 250);
    },
    setFlowMode: mode => {
      flowMode = mode;
      graph.linkDirectionalParticles(l => (flowMode === 'all' || (flowMode === 'styled' && l.st && l.st.animated)) ? 3 : 0);
    },
    selectElement: id => { selectedNodeId = id; },
    filter: q => {
      searchQuery = q || '';
      graph.nodeColor(nodeColorFor);
    },
    destroy: () => {
      if (billboardRaf) cancelAnimationFrame(billboardRaf);
      if (resizeObserver) resizeObserver.disconnect();
      if (typeof graph._destructor === 'function') graph._destructor();
      else graph.pauseAnimation();
    }
  };
}
