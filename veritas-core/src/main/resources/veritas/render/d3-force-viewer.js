async (containerEl, viewData, helpers) => {
  containerEl.dataset.mode = 'interactive';
  const rawNodes = viewData.nodes || [];
  const rawEdges = viewData.edges || [];
  if (rawNodes.length === 0) {
    containerEl.innerHTML = '<div class="viewer-message">This view has no elements.</div>';
    return null;
  }
  if (typeof d3 === 'undefined') {
    containerEl.innerHTML = '<div class="viewer-message viewer-error">D3.js failed to load from CDN (' + helpers.escapeHtml('{{D3_CDN_URL}}') + '). Check network connectivity.</div>';
    return null;
  }

  const esc = helpers.escapeHtml;
  const renderIcon = helpers.renderIconHtml || (() => '');
  const canvas = viewData.canvas || {};
  const bg = canvas.background || '#f8fafc';
  const font = canvas.font || 'Inter, system-ui, sans-serif';
  const extensions = viewData.extensions || {};

  // Exclude pure parent cluster shells from force vertices so leaf relationships stay crisp,
  // while keeping their hierarchy metadata for grouping dimensions.
  const childCount = {};
  const nodeById = {};
  for (const n of rawNodes) {
    nodeById[n.id] = n;
    childCount[n.id] = 0;
  }
  for (const n of rawNodes) {
    if (n.parentNodeId && childCount[n.parentNodeId] != null) childCount[n.parentNodeId]++;
  }
  const simNodes = rawNodes
    .filter(n => !(n.cluster && childCount[n.id] > 0))
    .map(n => ({
      ...n,
      st: n.style || {},
      topGroup: (() => {
        let cur = n;
        while (cur && cur.parentNodeId && nodeById[cur.parentNodeId]) cur = nodeById[cur.parentNodeId];
        return cur ? cur.name : n.name;
      })(),
      w: Math.max(134, Math.min(200, (n.label || n.name || n.id).length * 7.8 + 40)),
      h: ((n.style && n.style.icon) ? 68 : 48) + (n.sublabel ? 12 : 0)
    }));
  const simNodeIds = new Set(simNodes.map(n => n.id));
  const simEdges = rawEdges
    .filter(e => simNodeIds.has(e.sourceId) && simNodeIds.has(e.targetId))
    .map((e, idx) => ({
      ...e,
      source: e.sourceId,
      target: e.targetId,
      linkIndex: idx
    }));

  const propKeys = Array.from(new Set(simNodes.flatMap(n => Object.keys(n.props || {})))).sort();
  const hasHierarchy = simNodes.some(n => Boolean(n.parentNodeId));
  const defaultDim = String(extensions.groupBy || (hasHierarchy ? 'hierarchy' : 'kind')).toLowerCase();
  const dimensions = [
    { value: 'hierarchy', label: 'Hierarchy' },
    { value: 'kind', label: 'Element Kind' },
    { value: 'tag', label: 'Primary Tag' },
    ...propKeys.map(k => ({ value: 'prop:' + k, label: 'Property: ' + k })),
    { value: 'none', label: 'None (Free Force)' }
  ];
  const initialDimension = dimensions.some(d => d.value === defaultDim) ? defaultDim : 'kind';

  containerEl.innerHTML = `
    <div class="veritas-interactive-wrap" style="background:${esc(bg)};font-family:${esc(font)};">
      <div class="veritas-hud">
        <label>Group by
          <select id="d3GroupSelect">
            ${dimensions.map(d => `<option value="${esc(d.value)}"${d.value === initialDimension ? ' selected' : ''}>${esc(d.label)}</option>`).join('')}
          </select>
        </label>
        <button type="button" class="veritas-hud-btn" id="d3ResetPinsBtn">Reset Pins</button>
        <span class="veritas-hud-hint">Drag to pin · Double-click to release</span>
      </div>
      <svg class="force-svg" xmlns="http://www.w3.org/2000/svg"></svg>
    </div>
  `;

  const wrap = containerEl.querySelector('.veritas-interactive-wrap');
  const svgEl = containerEl.querySelector('svg.force-svg');
  const groupSelect = containerEl.querySelector('#d3GroupSelect');
  const resetPinsBtn = containerEl.querySelector('#d3ResetPinsBtn');
  const width = Math.max(360, containerEl.clientWidth || 900);
  const height = Math.max(300, containerEl.clientHeight || 620);

  const svg = d3.select(svgEl).attr('viewBox', `0 0 ${width} ${height}`);
  const defs = svg.append('defs');
  defs.append('filter').attr('id', 'force-shadow').attr('x', '-10%').attr('y', '-10%').attr('width', '120%').attr('height', '125%')
    .append('feDropShadow').attr('dx', 0).attr('dy', 2).attr('stdDeviation', 3).attr('flood-color', '#0f172a').attr('flood-opacity', 0.12);

  function resolveArrowHead(e) {
    const raw = e.style && e.style.arrowHead ? String(e.style.arrowHead).toLowerCase() : '';
    if (raw === 'none' || raw === 'hollow' || raw === 'open' || raw === 'solid') return raw;
    return e.directed ? 'solid' : 'none';
  }
  const markerMap = new Map();
  for (const e of simEdges) {
    const col = (e.style && e.style.stroke) || (e.implied ? '#94a3b8' : '#64748b');
    const ak = resolveArrowHead(e);
    if (ak === 'none') continue;
    const key = col + '|' + ak;
    if (!markerMap.has(key)) {
      const mid = 'force-arrow-' + markerMap.size;
      markerMap.set(key, mid);
      const m = defs.append('marker').attr('id', mid).attr('viewBox', '0 0 10 10')
        .attr('refX', 9.2).attr('refY', 5).attr('markerWidth', 7.5).attr('markerHeight', 7.5).attr('orient', 'auto-start-reverse');
      if (ak === 'hollow') {
        m.append('path').attr('d', 'M 0.8 1.4 L 9.2 5 L 0.8 8.6 z').attr('fill', bg).attr('stroke', col).attr('stroke-width', 1.3);
      } else if (ak === 'open') {
        m.append('path').attr('d', 'M 1 1.5 L 9 5 L 1 8.5').attr('fill', 'none').attr('stroke', col).attr('stroke-width', 1.5);
      } else {
        m.append('path').attr('d', 'M 0 1.5 L 10 5 L 0 8.5 z').attr('fill', col);
      }
    }
  }

  const viewport = svg.append('g').attr('class', 'force-viewport');
  const hullsLayer = viewport.append('g').attr('class', 'force-hulls');
  const edgesLayer = viewport.append('g').attr('class', 'force-edges');
  const nodesLayer = viewport.append('g').attr('class', 'force-nodes');

  const zoom = d3.zoom().scaleExtent([0.2, 4.0]).on('zoom', (event) => {
    viewport.attr('transform', event.transform);
  });
  svg.call(zoom).on('dblclick.zoom', null);

  const pairCounts = {};
  const pairSeen = {};
  for (const e of simEdges) {
    const key = [e.sourceId, e.targetId].sort().join('::');
    pairCounts[key] = (pairCounts[key] || 0) + 1;
  }
  for (const e of simEdges) {
    const key = [e.sourceId, e.targetId].sort().join('::');
    const idx = pairSeen[key] || 0;
    pairSeen[key] = idx + 1;
    const total = pairCounts[key];
    e.curveOffset = total === 1 ? 0 : (idx - (total - 1) / 2) * 34;
  }

  const edgeGroups = edgesLayer.selectAll('g.edge-group')
    .data(simEdges)
    .join('g')
    .attr('class', 'edge-group')
    .attr('data-edge-id', d => d.id)
    .attr('data-styled-animated', d => String(Boolean(d.style && d.style.animated === true)));

  edgeGroups.each(function(d) {
    const g = d3.select(this);
    const st = d.style || {};
    const stroke = st.stroke || (d.implied ? '#94a3b8' : '#64748b');
    const sw = st.strokeWidth || 1.75;
    const dashed = st.dashed || d.implied;
    const ak = resolveArrowHead(d);
    const mid = ak !== 'none' ? markerMap.get(stroke + '|' + ak) : null;
    g.append('path')
      .attr('class', 'edge-base-line')
      .attr('fill', 'none')
      .attr('stroke', stroke)
      .attr('stroke-width', sw)
      .attr('stroke-dasharray', dashed ? '6 4' : null)
      .attr('marker-end', mid ? `url(#${mid})` : null);
    g.append('path')
      .attr('class', 'edge-flow-line')
      .attr('fill', 'none')
      .attr('stroke', stroke)
      .attr('stroke-width', (sw + 0.7).toFixed(2))
      .attr('stroke-linecap', 'round');
    if (d.label) {
      const lw = Math.max(38, d.label.length * 6.2 + 12);
      g.append('rect').attr('class', 'force-edge-lbl-bg').attr('width', lw).attr('height', 18).attr('rx', 4)
        .attr('fill', '#ffffff').attr('fill-opacity', 0.92).attr('stroke', '#cbd5e1').attr('stroke-width', 0.8);
      g.append('text').attr('class', 'force-edge-lbl').attr('text-anchor', 'middle')
        .attr('font-size', 10.5).attr('font-weight', 500).attr('fill', st.color || '#334155').text(d.label);
    }
  });

  const nodeGroups = nodesLayer.selectAll('g.force-node')
    .data(simNodes, d => d.id)
    .join('g')
    .attr('class', 'force-node')
    .attr('data-element-id', d => d.id)
    .attr('filter', 'url(#force-shadow)')
    .style('cursor', 'grab');

  nodeGroups.each(function(d) {
    const g = d3.select(this);
    const st = d.st;
    const fill = st.fill || '#ffffff';
    const stroke = st.stroke || '#334155';
    const color = st.color || '#0f172a';
    const sw = st.strokeWidth || 1.75;
    const x = -d.w / 2, y = -d.h / 2;
    g.append('rect')
      .attr('x', x).attr('y', y).attr('width', d.w).attr('height', d.h)
      .attr('rx', 12).attr('ry', 12)
      .attr('fill', fill).attr('stroke', stroke).attr('stroke-width', sw)
      .attr('stroke-dasharray', st.dashed ? '5 4' : null);

    const iconHtml = st.icon ? renderIcon(st.icon) : '';
    if (iconHtml) {
      const fo = g.append('foreignObject').attr('x', x + 8).attr('y', y + 8).attr('width', d.w - 16).attr('height', 22);
      fo.append('xhtml:div').attr('class', 'veritas-svg-icon').style('color', color).html(iconHtml);
    }
    const labelY = iconHtml ? (y + 42) : (d.sublabel ? -2 : 4);
    g.append('text')
      .attr('x', 0).attr('y', labelY)
      .attr('text-anchor', 'middle').attr('font-size', 12.5).attr('font-weight', 600).attr('fill', color)
      .text(d.label || d.name);
    if (d.sublabel) {
      g.append('text')
        .attr('x', 0).attr('y', labelY + 14)
        .attr('text-anchor', 'middle').attr('font-size', 10).attr('font-weight', 500).attr('opacity', 0.72).attr('fill', color)
        .text(`[${d.sublabel}]`);
    }
    if (st.badge) {
      const bw = Math.max(24, String(st.badge).length * 6.4 + 10);
      g.append('rect').attr('x', d.w / 2 - bw - 6).attr('y', y - 8).attr('width', bw).attr('height', 16).attr('rx', 8).attr('fill', stroke);
      g.append('text').attr('x', d.w / 2 - bw / 2 - 6).attr('y', y + 3).attr('text-anchor', 'middle')
        .attr('font-size', 9.5).attr('font-weight', 700).attr('fill', '#ffffff').text(st.badge);
    }
    g.append('circle').attr('class', 'force-node-pin').attr('cx', x + 10).attr('cy', y + 10).attr('r', 4).attr('fill', '#0284c7');
  });

  let currentDimension = initialDimension;
  let groupCenters = {};
  const palette = ['#0284c7', '#9333ea', '#059669', '#d97706', '#e11d48', '#0891b2', '#4f46e5', '#65a30d'];
  const groupColors = {};

  function groupKeyFor(n, dim) {
    if (dim === 'none') return null;
    if (dim === 'hierarchy') return n.topGroup || n.kind;
    if (dim === 'kind') return n.kind;
    if (dim === 'tag') return (n.tags && n.tags.length) ? n.tags[0] : 'untagged';
    if (dim.startsWith('prop:')) {
      const prop = dim.slice(5);
      const val = n.props && n.props[prop];
      return val != null ? String(val) : 'unset';
    }
    return n.kind;
  }

  function recomputeGroupCenters(dim) {
    const keys = [];
    for (const n of simNodes) {
      const k = groupKeyFor(n, dim);
      n.groupKey = k;
      if (k && !keys.includes(k)) keys.push(k);
    }
    groupCenters = {};
    if (keys.length === 0) return;
    const radius = Math.min(width, height) * (keys.length > 4 ? 0.31 : 0.24);
    keys.forEach((k, i) => {
      const angle = (2 * Math.PI * i) / keys.length - Math.PI / 2;
      groupCenters[k] = {
        x: keys.length === 1 ? width / 2 : width / 2 + radius * Math.cos(angle),
        y: keys.length === 1 ? height / 2 : height / 2 + radius * Math.sin(angle),
        color: palette[i % palette.length]
      };
      groupColors[k] = groupCenters[k].color;
    });
  }

  recomputeGroupCenters(currentDimension);

  function borderIntersect(node, tx, ty) {
    const dx = tx - node.x, dy = ty - node.y;
    if (dx === 0 && dy === 0) return { x: node.x, y: node.y };
    const hw = node.w / 2 + 2, hh = node.h / 2 + 2;
    const s = Math.min(hw / Math.abs(dx || 1e-6), hh / Math.abs(dy || 1e-6));
    return { x: node.x + dx * s, y: node.y + dy * s };
  }

  function updateHulls() {
    if (currentDimension === 'none') {
      hullsLayer.selectAll('*').remove();
      return;
    }
    const grouped = new Map();
    for (const n of simNodes) {
      if (!n.groupKey) continue;
      if (!grouped.has(n.groupKey)) grouped.set(n.groupKey, []);
      grouped.get(n.groupKey).push(n);
    }
    const hullData = [];
    for (const [key, members] of grouped.entries()) {
      const pts = [];
      const pad = 28;
      for (const m of members) {
        const rx = m.w / 2 + pad, ry = m.h / 2 + pad;
        for (let a = 0; a < 8; a++) {
          const theta = (a * Math.PI) / 4;
          pts.push([m.x + rx * Math.cos(theta), m.y + ry * Math.sin(theta)]);
        }
      }
      const hull = d3.polygonHull(pts);
      if (hull && hull.length >= 3) {
        let minY = Infinity, labelX = 0;
        for (const p of hull) {
          if (p[1] < minY) { minY = p[1]; labelX = p[0]; }
        }
        hullData.push({ key, hull, color: groupColors[key] || '#64748b', labelX, labelY: minY - 6 });
      }
    }
    const groups = hullsLayer.selectAll('g.force-hull-group').data(hullData, d => d.key);
    const entered = groups.enter().append('g').attr('class', 'force-hull-group');
    entered.append('path').attr('class', 'force-hull');
    entered.append('text').attr('class', 'force-hull-label').attr('text-anchor', 'middle');
    groups.exit().remove();

    const merged = entered.merge(groups);
    const lineGen = d3.line().curve(d3.curveCatmullRomClosed.alpha(0.65));
    merged.select('path.force-hull')
      .attr('d', d => lineGen(d.hull))
      .attr('fill', d => d.color)
      .attr('stroke', d => d.color);
    merged.select('text.force-hull-label')
      .attr('x', d => d.labelX)
      .attr('y', d => d.labelY)
      .attr('fill', d => d.color)
      .text(d => d.key);
  }

  function ticked() {
    edgeGroups.each(function(d) {
      const s = d.source, t = d.target;
      const dx = t.x - s.x, dy = t.y - s.y;
      const dist = Math.hypot(dx, dy) || 1;
      const nx = -dy / dist, ny = dx / dist;
      const cx = (s.x + t.x) / 2 + nx * d.curveOffset;
      const cy = (s.y + t.y) / 2 + ny * d.curveOffset;
      const p0 = borderIntersect(s, cx, cy);
      const p1 = borderIntersect(t, cx, cy);
      const pathD = d.curveOffset === 0
        ? `M ${p0.x.toFixed(1)} ${p0.y.toFixed(1)} L ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}`
        : `M ${p0.x.toFixed(1)} ${p0.y.toFixed(1)} Q ${cx.toFixed(1)} ${cy.toFixed(1)} ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}`;
      const g = d3.select(this);
      g.select('.edge-base-line').attr('d', pathD);
      g.select('.edge-flow-line').attr('d', pathD);
      if (d.label) {
        const lx = 0.25 * p0.x + 0.5 * cx + 0.25 * p1.x;
        const ly = 0.25 * p0.y + 0.5 * cy + 0.25 * p1.y;
        const rect = g.select('.force-edge-lbl-bg');
        const lw = Number(rect.attr('width'));
        rect.attr('x', lx - lw / 2).attr('y', ly - 9);
        g.select('.force-edge-lbl').attr('x', lx).attr('y', ly + 3.5);
      }
    });
    nodeGroups.attr('transform', d => `translate(${d.x.toFixed(1)}, ${d.y.toFixed(1)})`);
    updateHulls();
  }

  const simulation = d3.forceSimulation(simNodes)
    .force('link', d3.forceLink(simEdges).id(d => d.id).distance(185).strength(0.5))
    .force('charge', d3.forceManyBody().strength(-720))
    .force('collide', d3.forceCollide().radius(d => Math.hypot(d.w, d.h) / 2 + 18).iterations(2))
    .force('x', d3.forceX(d => (d.groupKey && groupCenters[d.groupKey]) ? groupCenters[d.groupKey].x : width / 2)
      .strength(() => currentDimension === 'none' ? 0.05 : 0.24))
    .force('y', d3.forceY(d => (d.groupKey && groupCenters[d.groupKey]) ? groupCenters[d.groupKey].y : height / 2)
      .strength(() => currentDimension === 'none' ? 0.05 : 0.24))
    .on('tick', ticked);

  for (let i = 0; i < 120; i++) simulation.tick();
  ticked();

  const drag = d3.drag()
    .on('start', (event, d) => {
      if (!event.active) simulation.alphaTarget(0.25).restart();
      d.fx = d.x; d.fy = d.y;
      nodeGroups.filter(n => n === d).classed('is-pinned', true);
    })
    .on('drag', (event, d) => { d.fx = event.x; d.fy = event.y; })
    .on('end', (event) => {
      if (!event.active) simulation.alphaTarget(0);
    });
  nodeGroups.call(drag)
    .on('click', (event, d) => {
      event.stopPropagation();
      helpers.selectElement(d.id);
    })
    .on('dblclick', (event, d) => {
      event.stopPropagation();
      d.fx = null; d.fy = null;
      d3.select(event.currentTarget).classed('is-pinned', false);
      simulation.alpha(0.35).restart();
    });

  groupSelect.addEventListener('change', () => {
    currentDimension = groupSelect.value;
    recomputeGroupCenters(currentDimension);
    simulation.force('x', d3.forceX(d => (d.groupKey && groupCenters[d.groupKey]) ? groupCenters[d.groupKey].x : width / 2)
      .strength(() => currentDimension === 'none' ? 0.05 : 0.26));
    simulation.force('y', d3.forceY(d => (d.groupKey && groupCenters[d.groupKey]) ? groupCenters[d.groupKey].y : height / 2)
      .strength(() => currentDimension === 'none' ? 0.05 : 0.26));
    simulation.alpha(0.85).restart();
  });

  resetPinsBtn.addEventListener('click', () => {
    for (const n of simNodes) { n.fx = null; n.fy = null; }
    nodeGroups.classed('is-pinned', false);
    simulation.alpha(0.75).restart();
  });

  function fitGraph() {
    const box = viewport.node().getBBox();
    if (!box || box.width <= 0 || box.height <= 0) return;
    const sw = wrap.clientWidth || width, sh = wrap.clientHeight || height;
    const pad = 48;
    const nextScale = Math.max(0.2, Math.min(1.25, Math.min((sw - pad) / box.width, (sh - pad) / box.height)));
    const nextTx = sw / 2 - (box.x + box.width / 2) * nextScale;
    const nextTy = sh / 2 - (box.y + box.height / 2) * nextScale;
    svg.transition().duration(250).call(zoom.transform, d3.zoomIdentity.translate(nextTx, nextTy).scale(nextScale));
  }

  return {
    fit: fitGraph,
    zoomIn: () => svg.transition().duration(180).call(zoom.scaleBy, 1.25),
    zoomOut: () => svg.transition().duration(180).call(zoom.scaleBy, 0.8),
    destroy: () => { simulation.stop(); }
  };
}
