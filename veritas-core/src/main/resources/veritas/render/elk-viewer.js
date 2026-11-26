async (containerEl, viewData, helpers) => {
  containerEl.dataset.mode = 'canvas';
  const nodes = viewData.nodes || [];
  const edges = viewData.edges || [];
  if (nodes.length === 0) {
    containerEl.innerHTML = '<div class="viewer-message">This view has no elements.</div>';
    return;
  }
  if (typeof ELK === 'undefined') {
    containerEl.innerHTML = '<div class="viewer-message viewer-error">ELK.js failed to load from CDN (' + helpers.escapeHtml('{{ELK_CDN_URL}}') + '). Check network connectivity.</div>';
    return;
  }

  const dirMap = { TB: 'DOWN', LR: 'RIGHT', BT: 'UP', RL: 'LEFT' };
  const layout = viewData.layout || {};
  const hints = layout.hints || {};
  const extensions = viewData.extensions || {};
  const dir = dirMap[String(layout.direction || 'TB').toUpperCase()] || 'DOWN';
  const rankSpacing = layout.rankSpacing || 72;
  const nodeSpacing = layout.nodeSpacing || 44;
  const clusterPad = layout.clusterPadding != null ? layout.clusterPadding : 24;
  const algorithm = String(hints.algorithm || extensions.algorithm || 'layered').trim().toLowerCase();
  const rawRouting = String(hints.edgeRouting || extensions.edgeRouting || 'ORTHOGONAL').trim().toUpperCase();
  const edgeRouting = (rawRouting === 'SPLINES' || rawRouting === 'POLYLINE' || rawRouting === 'ORTHOGONAL')
    ? rawRouting : 'ORTHOGONAL';
  const isHierarchical = algorithm === 'layered';

  const nodeById = {};
  const childrenByParent = {};
  for (const n of nodes) {
    nodeById[n.id] = n;
    childrenByParent[n.id] = [];
  }
  const roots = [];
  for (const n of nodes) {
    if (n.parentNodeId && nodeById[n.parentNodeId]) {
      childrenByParent[n.parentNodeId].push(n);
    } else {
      roots.push(n);
    }
  }

  function measureLeaf(n) {
    const st = n.style || {};
    const fontSize = st.fontSize || 13;
    const lines = String(n.label || n.name || n.id).split(/\r?\n/);
    const maxChars = Math.max(...lines.map(l => l.length), (n.sublabel ? n.sublabel.length + 2 : 0));
    const badgeExtra = st.badge ? 26 : 0;
    const hasIcon = Boolean(st.icon);
    let w = Math.max(140, Math.ceil(maxChars * fontSize * 0.64 + 38 + badgeExtra));
    let h = Math.max(58, Math.ceil(28 + lines.length * (fontSize + 5) + (n.sublabel ? 15 : 0) + (hasIcon ? 24 : 0)));
    const shape = String(st.shape || 'rounded').toLowerCase();
    if (shape === 'diamond') { w = Math.ceil(w * 1.28); h = Math.ceil(h * 1.35); }
    if (shape === 'cylinder' || shape === 'database' || shape === 'person' || shape === 'actor') { h += 14; }
    return { width: w, height: h };
  }

  function toElkNode(n) {
    const kids = childrenByParent[n.id] || [];
    const isCluster = Boolean(n.cluster && kids.length > 0);
    if (isCluster) {
      return {
        id: n.id,
        labels: [{ text: String(n.label || n.name || n.id) }],
        layoutOptions: {
          'elk.padding': `[top=42,left=${clusterPad},bottom=${clusterPad},right=${clusterPad}]`,
          'elk.nodeLabels.placement': 'INSIDE V_TOP H_LEFT'
        },
        children: kids.map(toElkNode)
      };
    }
    const dims = measureLeaf(n);
    return { id: n.id, width: dims.width, height: dims.height };
  }

  function isReverseLayout(edge) {
    return Boolean(edge && edge.style && String(edge.style.layout || '').toLowerCase() === 'reverse');
  }

  function resolveArrowHead(edge) {
    const raw = edge && edge.style && edge.style.arrowHead
      ? String(edge.style.arrowHead).toLowerCase()
      : '';
    if (raw === 'none' || raw === 'hollow' || raw === 'open' || raw === 'solid') {
      return raw;
    }
    return edge && edge.directed ? 'solid' : 'none';
  }

  const visibleNodes = isHierarchical
    ? roots
    : nodes.filter(n => !(n.cluster && (childrenByParent[n.id] || []).length > 0));
  const visibleNodeSet = new Set(isHierarchical ? nodes.map(n => n.id) : visibleNodes.map(n => n.id));
  const activeEdges = edges.filter(e => visibleNodeSet.has(e.sourceId) && visibleNodeSet.has(e.targetId));
  const elkChildren = visibleNodes.map(n => isHierarchical ? toElkNode(n) : (() => {
    const dims = measureLeaf(n);
    return { id: n.id, width: dims.width, height: dims.height };
  })());
  const maxNodeW = Math.max(160, ...elkChildren.map(c => c.width || 160));
  const drawEdges = algorithm !== 'rectpacking' && algorithm !== 'box';

  function buildLayoutOptions() {
    const pad = '[top=36,left=36,bottom=36,right=36]';
    if (algorithm === 'stress') {
      return {
        'elk.algorithm': 'stress',
        'org.eclipse.elk.stress.desiredEdgeLength': String(Math.max(320, Math.round(maxNodeW + rankSpacing * 1.9))),
        'org.eclipse.elk.stress.dimension': 'XY',
        'elk.spacing.nodeNode': String(Math.max(75, nodeSpacing)),
        'elk.padding': pad
      };
    }
    if (algorithm === 'force') {
      return {
        'elk.algorithm': 'force',
        'org.eclipse.elk.force.model': 'FRUCHTERMAN_REINGOLD',
        'org.eclipse.elk.force.iterations': '500',
        'org.eclipse.elk.force.repulsion': '14.0',
        'org.eclipse.elk.force.temperature': '0.002',
        'elk.spacing.nodeNode': String(Math.max(100, Math.round(maxNodeW * 0.65))),
        'elk.padding': pad
      };
    }
    if (algorithm === 'radial') {
      return {
        'elk.algorithm': 'radial',
        'org.eclipse.elk.radial.radius': String(Math.max(250, Math.round(maxNodeW + rankSpacing * 1.25))),
        'org.eclipse.elk.radial.compaction.compactionStrategy': 'NONE',
        'org.eclipse.elk.radial.wedgeCriteria': 'LEAF_NUMBER',
        'elk.spacing.nodeNode': String(Math.max(70, nodeSpacing)),
        'elk.padding': pad
      };
    }
    if (algorithm === 'mrtree') {
      return {
        'elk.algorithm': 'mrtree',
        'elk.direction': dir,
        'org.eclipse.elk.mrtree.edgeRoutingMode': 'AVOID_OVERLAP',
        'elk.spacing.nodeNode': String(Math.max(64, nodeSpacing)),
        'elk.padding': pad
      };
    }
    if (algorithm === 'box' || algorithm === 'rectpacking') {
      const opts = {
        'elk.algorithm': algorithm,
        'elk.spacing.nodeNode': String(Math.max(24, nodeSpacing)),
        'elk.padding': pad
      };
      if (algorithm === 'rectpacking') {
        opts['org.eclipse.elk.rectpacking.targetAspectRatio'] = '1.6';
      }
      return opts;
    }
    return {
      'elk.algorithm': 'layered',
      'elk.direction': dir,
      'elk.hierarchyHandling': 'INCLUDE_CHILDREN',
      'elk.edgeRouting': edgeRouting,
      'elk.spacing.nodeNode': String(nodeSpacing),
      'elk.layered.spacing.nodeNodeBetweenLayers': String(rankSpacing),
      'elk.layered.spacing.edgeNodeBetweenLayers': String(Math.round(rankSpacing * 0.5)),
      'elk.padding': pad
    };
  }

  function toElkEdges(edgeList) {
    return edgeList.map(e => {
      const rev = isHierarchical && isReverseLayout(e);
      return {
        id: e.id,
        sources: [rev ? e.targetId : e.sourceId],
        targets: [rev ? e.sourceId : e.targetId],
        labels: e.label ? [{ text: e.label, width: Math.max(40, e.label.length * 6.8 + 14), height: 20 }] : []
      };
    });
  }

  function buildSpanningTreeEdges(edgeList, nodeList) {
    const out = new Map();
    const indeg = new Map();
    const deg = new Map();
    for (const n of nodeList) {
      out.set(n.id, []);
      indeg.set(n.id, 0);
      deg.set(n.id, 0);
    }
    for (const e of edgeList) {
      if (e.sourceId === e.targetId) continue;
      const rev = isReverseLayout(e);
      const from = rev ? e.targetId : e.sourceId;
      const to = rev ? e.sourceId : e.targetId;
      if (!out.has(from) || !out.has(to)) continue;
      out.get(from).push({ edge: e, from, to });
      indeg.set(to, (indeg.get(to) || 0) + 1);
      deg.set(from, (deg.get(from) || 0) + 1);
      deg.set(to, (deg.get(to) || 0) + 1);
    }

    const visited = new Set();
    const tree = [];
    const queue = [];
    for (const n of nodeList) {
      if ((indeg.get(n.id) || 0) === 0) {
        visited.add(n.id);
        queue.push(n.id);
      }
    }
    while (visited.size < nodeList.length) {
      while (queue.length > 0) {
        const cur = queue.shift();
        for (const step of (out.get(cur) || [])) {
          if (!visited.has(step.to)) {
            visited.add(step.to);
            tree.push(step.edge);
            queue.push(step.to);
          }
        }
      }
      if (visited.size < nodeList.length) {
        const remaining = nodeList
          .filter(n => !visited.has(n.id))
          .sort((a, b) => (deg.get(b.id) || 0) - (deg.get(a.id) || 0));
        if (remaining.length === 0) break;
        const seed = remaining[0].id;
        visited.add(seed);
        queue.push(seed);
      }
    }
    return tree;
  }

  const elk = new ELK();
  let elkEdgesInput = drawEdges ? activeEdges : [];
  if (drawEdges && (algorithm === 'radial' || algorithm === 'mrtree')) {
    elkEdgesInput = buildSpanningTreeEdges(activeEdges, visibleNodes);
  }
  const elkGraph = {
    id: 'root',
    layoutOptions: buildLayoutOptions(),
    children: elkChildren,
    edges: toElkEdges(elkEdgesInput)
  };
  let laidOut;
  try {
    laidOut = await elk.layout(elkGraph);
  } catch (err) {
    laidOut = await elk.layout({
      id: 'root',
      layoutOptions: buildLayoutOptions(),
      children: elkChildren,
      edges: drawEdges ? toElkEdges(buildSpanningTreeEdges(activeEdges, visibleNodes)) : []
    });
  }

  const absPos = { root: { x: 0, y: 0, width: laidOut.width || 800, height: laidOut.height || 600 } };
  function collectPositions(elkNode, ox, oy) {
    if (elkNode.id !== 'root') {
      absPos[elkNode.id] = {
        x: ox + (elkNode.x || 0),
        y: oy + (elkNode.y || 0),
        width: elkNode.width || 140,
        height: elkNode.height || 60
      };
    }
    const baseX = elkNode.id === 'root' ? 0 : absPos[elkNode.id].x;
    const baseY = elkNode.id === 'root' ? 0 : absPos[elkNode.id].y;
    for (const child of (elkNode.children || [])) {
      collectPositions(child, baseX, baseY);
    }
  }
  collectPositions(laidOut, 0, 0);

  let adjustedPositions = false;
  function resolveLeafOverlaps(leafIds, gap) {
    for (let iter = 0; iter < 36; iter++) {
      let moved = false;
      for (let i = 0; i < leafIds.length; i++) {
        for (let j = i + 1; j < leafIds.length; j++) {
          const a = absPos[leafIds[i]], b = absPos[leafIds[j]];
          if (!a || !b) continue;
          const acx = a.x + a.width / 2, acy = a.y + a.height / 2;
          const bcx = b.x + b.width / 2, bcy = b.y + b.height / 2;
          const ox = (a.width + b.width) / 2 + gap - Math.abs(acx - bcx);
          const oy = (a.height + b.height) / 2 + gap - Math.abs(acy - bcy);
          if (ox > 0 && oy > 0) {
            moved = true;
            adjustedPositions = true;
            if (ox < oy) {
              const push = ox * 0.55 * (acx <= bcx ? 1 : -1);
              a.x -= push; b.x += push;
            } else {
              const push = oy * 0.55 * (acy <= bcy ? 1 : -1);
              a.y -= push; b.y += push;
            }
          }
        }
      }
      if (!moved) break;
    }
    let minX = Infinity, minY = Infinity;
    for (const id of leafIds) {
      const p = absPos[id];
      if (!p) continue;
      if (p.x < minX) minX = p.x;
      if (p.y < minY) minY = p.y;
    }
    if (Number.isFinite(minX) && (minX < 36 || minY < 36)) {
      const sx = minX < 36 ? 36 - minX : 0;
      const sy = minY < 36 ? 36 - minY : 0;
      for (const id of leafIds) {
        const p = absPos[id];
        if (p) { p.x += sx; p.y += sy; }
      }
      adjustedPositions = true;
    }
  }

  if (algorithm === 'force' || algorithm === 'stress' || algorithm === 'radial') {
    resolveLeafOverlaps(visibleNodes.map(n => n.id), algorithm === 'force' ? 34 : 26);
  }

  let maxBoxRight = laidOut.width || 600;
  let maxBoxBottom = laidOut.height || 400;
  for (const id of Object.keys(absPos)) {
    if (id === 'root') continue;
    const p = absPos[id];
    maxBoxRight = Math.max(maxBoxRight, p.x + p.width + 36);
    maxBoxBottom = Math.max(maxBoxBottom, p.y + p.height + 36);
  }
  const svgW = Math.max(320, Math.ceil(maxBoxRight));
  const svgH = Math.max(220, Math.ceil(maxBoxBottom));
  const canvas = viewData.canvas || {};
  const bg = canvas.background || '#ffffff';
  const font = canvas.font || 'Inter, system-ui, sans-serif';

  const edgeMetaById = {};
  for (const e of edges) edgeMetaById[e.id] = e;

  const markerIds = new Map();
  for (const e of edges) {
    const c = (e.style && e.style.stroke) || (e.implied ? '#94a3b8' : '#64748b');
    const arrowKind = resolveArrowHead(e);
    if (arrowKind !== 'none') {
      const key = c + '|' + arrowKind;
      if (!markerIds.has(key)) markerIds.set(key, 'arrow-' + markerIds.size);
    }
  }

  const esc = helpers.escapeHtml;
  const renderIcon = helpers.renderIconHtml || (() => '');
  const parts = [];
  parts.push(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${svgW} ${svgH}" width="${svgW}" height="${svgH}" style="background:${esc(bg)};font-family:${esc(font)};">`);
  parts.push('<defs><filter id="node-shadow" x="-8%" y="-8%" width="116%" height="120%"><feDropShadow dx="0" dy="2" stdDeviation="3" flood-color="#0f172a" flood-opacity="0.08"/></filter>');
  for (const [key, mid] of markerIds.entries()) {
    const sep = key.lastIndexOf('|');
    const col = key.slice(0, sep);
    const arrowKind = key.slice(sep + 1);
    if (arrowKind === 'hollow') {
      parts.push(`<marker id="${mid}" viewBox="0 0 10 10" refX="9.5" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse"><path d="M 0.8 1.4 L 9.2 5 L 0.8 8.6 z" fill="${esc(bg)}" stroke="${esc(col)}" stroke-width="1.3" stroke-linejoin="round"/></marker>`);
    } else if (arrowKind === 'open') {
      parts.push(`<marker id="${mid}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse"><path d="M 1 1.5 L 9 5 L 1 8.5" fill="none" stroke="${esc(col)}" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></marker>`);
    } else {
      parts.push(`<marker id="${mid}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M 0 1.5 L 10 5 L 0 8.5 z" fill="${esc(col)}"/></marker>`);
    }
  }
  parts.push('</defs>');

  const depthOf = (n) => {
    let d = 0, cur = n;
    while (cur && cur.parentNodeId && nodeById[cur.parentNodeId]) { d++; cur = nodeById[cur.parentNodeId]; }
    return d;
  };

  const clusters = isHierarchical
    ? nodes.filter(n => n.cluster && (childrenByParent[n.id] || []).length > 0)
        .sort((a, b) => depthOf(a) - depthOf(b))
    : [];
  const leaves = nodes.filter(n => !(n.cluster && (childrenByParent[n.id] || []).length > 0));

  parts.push('<g class="clusters">');
  for (const n of clusters) {
    const p = absPos[n.id];
    if (!p) continue;
    const st = n.style || {};
    const fill = st.fill || '#f8fafc';
    const stroke = st.stroke || '#94a3b8';
    const color = st.color || '#1e293b';
    const sw = st.strokeWidth || 1.5;
    const dash = (st.dashed === false) ? '' : ' stroke-dasharray="6 4"';
    const iconHtml = st.icon ? renderIcon(st.icon) : '';
    const textX = iconHtml ? (p.x + 34) : (p.x + 14);
    parts.push(`<g class="cluster" data-element-id="${esc(n.id)}" style="cursor:pointer;">`);
    parts.push(`<rect x="${p.x}" y="${p.y}" width="${p.width}" height="${p.height}" rx="10" ry="10" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
    if (iconHtml) {
      parts.push(`<foreignObject x="${p.x + 12}" y="${p.y + 8}" width="20" height="20"><div xmlns="http://www.w3.org/1999/xhtml" class="veritas-cluster-icon" style="color:${esc(color)};">${iconHtml}</div></foreignObject>`);
    }
    parts.push(`<text x="${textX}" y="${p.y + 23}" font-size="13" font-weight="700" fill="${esc(color)}">${esc(n.label || n.name)}${n.sublabel ? ` <tspan font-size="11" font-weight="500" opacity="0.7">[${esc(n.sublabel)}]</tspan>` : ''}</text>`);
    parts.push('</g>');
  }
  parts.push('</g>');

  function borderPoint(box, targetX, targetY) {
    const cx = box.x + box.width / 2;
    const cy = box.y + box.height / 2;
    const dx = targetX - cx;
    const dy = targetY - cy;
    if (dx === 0 && dy === 0) return { x: cx, y: cy };
    const hw = Math.max(1, box.width / 2);
    const hh = Math.max(1, box.height / 2);
    const scale = Math.min(hw / Math.abs(dx || 1e-6), hh / Math.abs(dy || 1e-6));
    return { x: cx + dx * scale, y: cy + dy * scale };
  }

  function buildPathD(pts, off) {
    const mapped = pts.map(pt => ({ x: pt.x + off.x, y: pt.y + off.y }));
    if (edgeRouting === 'SPLINES' && mapped.length >= 4 && (mapped.length - 1) % 3 === 0) {
      let d = `M ${mapped[0].x.toFixed(2)} ${mapped[0].y.toFixed(2)}`;
      for (let i = 1; i + 2 < mapped.length; i += 3) {
        d += ` C ${mapped[i].x.toFixed(2)} ${mapped[i].y.toFixed(2)}, ${mapped[i + 1].x.toFixed(2)} ${mapped[i + 1].y.toFixed(2)}, ${mapped[i + 2].x.toFixed(2)} ${mapped[i + 2].y.toFixed(2)}`;
      }
      return d;
    }
    return mapped.map((pt, idx) => `${idx === 0 ? 'M' : 'L'} ${pt.x.toFixed(2)} ${pt.y.toFixed(2)}`).join(' ');
  }

  parts.push('<g class="edges">');
  const laidOutEdgeById = {};
  for (const ee of (laidOut.edges || [])) laidOutEdgeById[ee.id] = ee;

  for (const e of (drawEdges ? activeEdges : [])) {
    const ee = laidOutEdgeById[e.id];
    const st = e.style || {};
    const stroke = st.stroke || (e.implied ? '#94a3b8' : '#64748b');
    const color = st.color || '#334155';
    const sw = st.strokeWidth || 1.75;
    const dashed = st.dashed || e.implied;
    const styledAnimated = Boolean(st.animated === true);
    const reverseLayout = isHierarchical && isReverseLayout(e);
    const arrowKind = resolveArrowHead(e);
    const mid = arrowKind !== 'none' ? markerIds.get(stroke + '|' + arrowKind) : null;
    const off = (ee && absPos[ee.container || 'root']) || { x: 0, y: 0 };

    let sections = (!adjustedPositions && ee && ee.sections && ee.sections.length > 0) ? ee.sections : null;
    if (!sections) {
      const sb = absPos[e.sourceId];
      const tb = absPos[e.targetId];
      if (!sb || !tb) continue;
      const scx = sb.x + sb.width / 2, scy = sb.y + sb.height / 2;
      const tcx = tb.x + tb.width / 2, tcy = tb.y + tb.height / 2;
      sections = [{ startPoint: borderPoint(sb, tcx, tcy), bendPoints: [], endPoint: borderPoint(tb, scx, scy) }];
    }

    parts.push(`<g class="edge-group" data-edge-id="${esc(e.id)}" data-styled-animated="${styledAnimated}">`);
    for (const sec of sections) {
      const rawPts = [sec.startPoint, ...(sec.bendPoints || []), sec.endPoint];
      const pts = reverseLayout ? [...rawPts].reverse() : rawPts;
      const d = buildPathD(pts, adjustedPositions ? { x: 0, y: 0 } : off);
      parts.push(`<path class="edge-base-line" d="${d}" fill="none" stroke="${esc(stroke)}" stroke-width="${sw}"${dashed ? ' stroke-dasharray="6 4"' : ''}${mid ? ` marker-end="url(#${mid})"` : ''}/>`);
      parts.push(`<path class="edge-flow-line" d="${d}" fill="none" stroke="${esc(stroke)}" stroke-width="${(sw + 0.6).toFixed(2)}" stroke-linecap="round"/>`);
    }

    if (e.label) {
      let lx = 0, ly = 0;
      const lbl = (!adjustedPositions && ee && ee.labels && ee.labels[0]) || null;
      if (lbl && lbl.x != null && lbl.y != null) {
        lx = lbl.x + off.x + (lbl.width || 0) / 2;
        ly = lbl.y + off.y + (lbl.height || 0) / 2;
      } else {
        const s = sections[0];
        const useOff = adjustedPositions ? { x: 0, y: 0 } : off;
        lx = (s.startPoint.x + s.endPoint.x) / 2 + useOff.x;
        ly = (s.startPoint.y + s.endPoint.y) / 2 + useOff.y;
      }
      const lw = Math.max(40, e.label.length * 6.8 + 14);
      parts.push(`<rect x="${lx - lw / 2}" y="${ly - 10}" width="${lw}" height="20" rx="5" ry="5" fill="#ffffff" fill-opacity="0.93" stroke="#cbd5e1" stroke-width="0.8"/>`);
      parts.push(`<text x="${lx}" y="${ly + 4}" text-anchor="middle" font-size="11" font-weight="500" fill="${esc(color)}">${esc(e.label)}</text>`);
    }
    parts.push('</g>');
  }
  parts.push('</g>');

  parts.push('<g class="nodes">');
  for (const n of leaves) {
    const p = absPos[n.id];
    if (!p) continue;
    const st = n.style || {};
    const fill = st.fill || '#ffffff';
    const stroke = st.stroke || '#334155';
    const color = st.color || '#0f172a';
    const sw = st.strokeWidth || 1.75;
    const dash = st.dashed ? ' stroke-dasharray="5 4"' : '';
    const fontSize = st.fontSize || 13;
    const shape = String(st.shape || 'rounded').toLowerCase();
    const x = p.x, y = p.y, w = p.width, h = p.height;

    parts.push(`<g class="node" data-element-id="${esc(n.id)}" filter="url(#node-shadow)" style="cursor:pointer;">`);
    if (shape === 'box' || shape === 'rect' || shape === 'rectangle') {
      parts.push(`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="2" ry="2" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
    } else if (shape === 'pill' || shape === 'stadium') {
      parts.push(`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${h / 2}" ry="${h / 2}" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
    } else if (shape === 'diamond') {
      parts.push(`<polygon points="${x + w / 2},${y} ${x + w},${y + h / 2} ${x + w / 2},${y + h} ${x},${y + h / 2}" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
    } else if (shape === 'hexagon') {
      const dx = Math.min(20, w * 0.16);
      parts.push(`<polygon points="${x + dx},${y} ${x + w - dx},${y} ${x + w},${y + h / 2} ${x + w - dx},${y + h} ${x + dx},${y + h} ${x},${y + h / 2}" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
    } else if (shape === 'cylinder' || shape === 'database') {
      const ry = 9, rx = w / 2;
      parts.push(`<path d="M ${x} ${y + ry} L ${x} ${y + h - ry} A ${rx} ${ry} 0 0 0 ${x + w} ${y + h - ry} L ${x + w} ${y + ry} Z" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
      parts.push(`<ellipse cx="${x + rx}" cy="${y + ry}" rx="${rx}" ry="${ry}" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"/>`);
    } else if (shape === 'person' || shape === 'actor') {
      const hr = 11, by = y + hr * 2 + 4, bh = Math.max(24, h - hr * 2 - 4);
      parts.push(`<rect x="${x}" y="${by}" width="${w}" height="${bh}" rx="14" ry="14" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
      parts.push(`<circle cx="${x + w / 2}" cy="${y + hr + 2}" r="${hr}" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"/>`);
    } else {
      parts.push(`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="10" ry="10" fill="${esc(fill)}" stroke="${esc(stroke)}" stroke-width="${sw}"${dash}/>`);
    }

    const lines = String(n.label || n.name || n.id).split(/\r?\n/);
    const step = fontSize + 4;
    const iconHtml = st.icon ? renderIcon(st.icon) : '';
    const iconH = iconHtml ? 24 : 0;
    const textBlockH = lines.length * step + (n.sublabel ? 14 : 0);
    const totalH = iconH + textBlockH;
    let centerY = y + h / 2;
    if (shape === 'person' || shape === 'actor') {
      centerY = y + 26 + Math.max(24, h - 26) / 2;
    } else if (shape === 'cylinder' || shape === 'database') {
      centerY = y + h / 2 + 5;
    }
    const topY = centerY - totalH / 2;
    if (iconHtml) {
      parts.push(`<foreignObject x="${x + 8}" y="${topY}" width="${Math.max(24, w - 16)}" height="22"><div xmlns="http://www.w3.org/1999/xhtml" class="veritas-svg-icon" style="color:${esc(color)};">${iconHtml}</div></foreignObject>`);
    }
    const sy = topY + iconH + fontSize;
    lines.forEach((line, idx) => {
      parts.push(`<text x="${x + w / 2}" y="${sy + idx * step}" text-anchor="middle" font-size="${fontSize}" font-weight="600" fill="${esc(color)}">${esc(line)}</text>`);
    });
    if (n.sublabel) {
      parts.push(`<text x="${x + w / 2}" y="${sy + lines.length * step + 2}" text-anchor="middle" font-size="10" font-weight="500" opacity="0.72" fill="${esc(color)}">[${esc(n.sublabel)}]</text>`);
    }
    if (st.badge) {
      const bw = Math.max(24, String(st.badge).length * 6.5 + 12);
      parts.push(`<rect x="${x + w - bw - 6}" y="${y - 9}" width="${bw}" height="18" rx="9" ry="9" fill="${esc(stroke)}"/>`);
      parts.push(`<text x="${x + w - bw / 2 - 6}" y="${y + 3.5}" text-anchor="middle" font-size="10" font-weight="700" fill="#ffffff">${esc(st.badge)}</text>`);
    }
    parts.push('</g>');
  }
  parts.push('</g></svg>');

  containerEl.innerHTML = parts.join('');
}
