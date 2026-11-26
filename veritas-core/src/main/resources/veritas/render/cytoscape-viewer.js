async (containerEl, viewData, helpers) => {
  containerEl.dataset.mode = 'interactive';
  const rawNodes = viewData.nodes || [];
  const rawEdges = viewData.edges || [];
  if (rawNodes.length === 0) {
    containerEl.innerHTML = '<div class="viewer-message">This view has no elements.</div>';
    return null;
  }
  if (typeof cytoscape === 'undefined') {
    containerEl.innerHTML = '<div class="viewer-message viewer-error">Cytoscape.js failed to load from CDN (' + helpers.escapeHtml('{{CYTOSCAPE_CDN_URL}}') + '). Check network connectivity.</div>';
    return null;
  }

  const esc = helpers.escapeHtml;
  const canvas = viewData.canvas || {};
  const bg = canvas.background || '#f8fafc';
  const extensions = viewData.extensions || {};
  const initialLayout = String(extensions.cytoscapeLayout || 'cose').toLowerCase();

  const layoutOptions = [
    { value: 'cose', label: 'Compound Physics (CoSE)' },
    { value: 'concentric', label: 'Concentric Degree Rings' },
    { value: 'breadthfirst', label: 'Breadth-First Hierarchy' },
    { value: 'circle', label: 'Circle' },
    { value: 'grid', label: 'Grid' }
  ];

  containerEl.innerHTML = `
    <div class="cy-wrap" style="background:${esc(bg)};">
      <div class="veritas-hud">
        <label>Layout
          <select id="cyLayoutSelect">
            ${layoutOptions.map(o => `<option value="${o.value}"${o.value === initialLayout ? ' selected' : ''}>${esc(o.label)}</option>`).join('')}
          </select>
        </label>
        <button type="button" class="veritas-hud-btn is-active" id="cySpotlightBtn">Spotlight: On</button>
        <button type="button" class="veritas-hud-btn" id="cyClearBtn">Reset Focus</button>
      </div>
      <div class="cy-canvas" id="cyCanvasHost"></div>
    </div>
  `;

  const hostEl = containerEl.querySelector('#cyCanvasHost');
  const layoutSelect = containerEl.querySelector('#cyLayoutSelect');
  const spotlightBtn = containerEl.querySelector('#cySpotlightBtn');
  const clearBtn = containerEl.querySelector('#cyClearBtn');

  const nodeById = {};
  const childCount = {};
  for (const n of rawNodes) { nodeById[n.id] = n; childCount[n.id] = 0; }
  for (const n of rawNodes) {
    if (n.parentNodeId && childCount[n.parentNodeId] != null) childCount[n.parentNodeId]++;
  }

  function mapShape(rawShape) {
    const s = String(rawShape || 'rounded').toLowerCase();
    if (s === 'box' || s === 'rect' || s === 'rectangle') return 'rectangle';
    if (s === 'diamond') return 'diamond';
    if (s === 'hexagon') return 'hexagon';
    if (s === 'cylinder' || s === 'database') return 'barrel';
    if (s === 'pill' || s === 'stadium' || s === 'person' || s === 'actor') return 'ellipse';
    return 'round-rectangle';
  }

  function mapArrow(edge) {
    const raw = edge.style && edge.style.arrowHead ? String(edge.style.arrowHead).toLowerCase() : '';
    if (raw === 'none') return { shape: 'none', fill: 'filled' };
    if (raw === 'hollow') return { shape: 'triangle', fill: 'hollow' };
    if (raw === 'open') return { shape: 'vee', fill: 'filled' };
    if (raw === 'solid') return { shape: 'triangle', fill: 'filled' };
    return edge.directed ? { shape: 'triangle', fill: 'filled' } : { shape: 'none', fill: 'filled' };
  }

  const elements = [];
  for (const n of rawNodes) {
    const st = n.style || {};
    const isCompound = Boolean(n.cluster && childCount[n.id] > 0);
    elements.push({
      group: 'nodes',
      data: {
        id: n.id,
        parent: (n.parentNodeId && nodeById[n.parentNodeId]) ? n.parentNodeId : undefined,
        label: n.sublabel ? `${n.label || n.name}\n[${n.sublabel}]` : (n.label || n.name || n.id),
        kind: n.kind,
        fill: st.fill || (isCompound ? '#f1f5f9' : '#ffffff'),
        stroke: st.stroke || (isCompound ? '#94a3b8' : '#334155'),
        color: st.color || '#0f172a',
        shape: isCompound ? 'round-rectangle' : mapShape(st.shape),
        isCompound,
        dashed: isCompound ? (st.dashed !== false) : Boolean(st.dashed),
        borderWidth: st.strokeWidth || (isCompound ? 1.5 : 2),
        searchHay: [n.id, n.name, n.kind, n.description, ...(n.tags || [])].join(' ').toLowerCase()
      }
    });
  }
  for (const e of rawEdges) {
    if (!nodeById[e.sourceId] || !nodeById[e.targetId]) continue;
    const st = e.style || {};
    const arrow = mapArrow(e);
    elements.push({
      group: 'edges',
      data: {
        id: e.id,
        source: e.sourceId,
        target: e.targetId,
        label: e.label || '',
        stroke: st.stroke || (e.implied ? '#94a3b8' : '#64748b'),
        color: st.color || '#334155',
        width: st.strokeWidth || 2,
        dashed: Boolean(st.dashed || e.implied),
        styledAnimated: Boolean(st.animated === true),
        arrowShape: arrow.shape,
        arrowFill: arrow.fill
      }
    });
  }

  const cy = cytoscape({
    container: hostEl,
    elements,
    wheelSensitivity: 0.2,
    style: [
      {
        selector: 'node',
        style: {
          'label': 'data(label)',
          'background-color': 'data(fill)',
          'border-color': 'data(stroke)',
          'color': 'data(color)',
          'shape': 'data(shape)',
          'border-width': 'data(borderWidth)',
          'text-valign': 'center',
          'text-halign': 'center',
          'text-wrap': 'wrap',
          'text-max-width': '135px',
          'font-size': '11px',
          'font-weight': 600,
          'width': 'label',
          'height': 'label',
          'padding': '14px'
        }
      },
      {
        selector: 'node[?dashed]',
        style: { 'border-style': 'dashed' }
      },
      {
        selector: 'node[?isCompound]',
        style: {
          'background-opacity': 0.55,
          'text-valign': 'top',
          'text-halign': 'left',
          'text-margin-x': 10,
          'text-margin-y': 14,
          'font-size': '12px',
          'font-weight': 700,
          'padding': '26px'
        }
      },
      {
        selector: 'edge',
        style: {
          'label': 'data(label)',
          'line-color': 'data(stroke)',
          'target-arrow-color': 'data(stroke)',
          'target-arrow-shape': 'data(arrowShape)',
          'target-arrow-fill': 'data(arrowFill)',
          'color': 'data(color)',
          'width': 'data(width)',
          'curve-style': 'bezier',
          'font-size': '10px',
          'text-background-color': '#ffffff',
          'text-background-opacity': 0.9,
          'text-background-padding': '3px',
          'text-background-shape': 'roundrectangle'
        }
      },
      {
        selector: 'edge[?dashed]',
        style: { 'line-style': 'dashed', 'line-dash-pattern': [6, 4] }
      },
      {
        selector: '.cy-faded',
        style: { 'opacity': 0.16 }
      },
      {
        selector: 'node.cy-selected',
        style: { 'border-color': '#0284c7', 'border-width': 3.5 }
      }
    ]
  });

  function runLayout(name) {
    const opts = { name, animate: true, animationDuration: 380, padding: 36 };
    if (name === 'cose') {
      opts.idealEdgeLength = 130;
      opts.nodeRepulsion = 7500;
      opts.nestingFactor = 1.2;
    } else if (name === 'concentric') {
      opts.concentric = n => n.degree() * 10;
      opts.levelWidth = () => 2;
    } else if (name === 'breadthfirst') {
      opts.directed = true;
      opts.spacingFactor = 1.25;
    }
    cy.layout(opts).run();
  }
  runLayout(initialLayout);

  let spotlightEnabled = true;
  function clearFocus() {
    cy.elements().removeClass('cy-faded cy-selected');
  }
  function applySpotlight(node) {
    if (!node || !node.length) return;
    cy.elements().removeClass('cy-selected');
    node.addClass('cy-selected');
    if (spotlightEnabled) {
      cy.elements().addClass('cy-faded');
      const hood = node.closedNeighborhood();
      hood.removeClass('cy-faded');
      node.ancestors().removeClass('cy-faded');
    } else {
      cy.elements().removeClass('cy-faded');
    }
  }

  cy.on('tap', 'node', evt => {
    applySpotlight(evt.target);
    helpers.selectElement(evt.target.id());
  });
  cy.on('tap', evt => {
    if (evt.target === cy) clearFocus();
  });

  layoutSelect.addEventListener('change', () => runLayout(layoutSelect.value));
  spotlightBtn.addEventListener('click', () => {
    spotlightEnabled = !spotlightEnabled;
    spotlightBtn.classList.toggle('is-active', spotlightEnabled);
    spotlightBtn.textContent = spotlightEnabled ? 'Spotlight: On' : 'Spotlight: Off';
    const sel = cy.$('node.cy-selected');
    if (sel.length && spotlightEnabled) applySpotlight(sel.first());
    else if (!spotlightEnabled) cy.elements().removeClass('cy-faded');
  });
  clearBtn.addEventListener('click', clearFocus);

  let flowMode = 'off';
  let dashOffset = 0;
  let rafId = null;
  function stepFlow() {
    dashOffset = (dashOffset - 0.6) % 20;
    cy.edges().forEach(edge => {
      const active = flowMode === 'all' || (flowMode === 'styled' && edge.data('styledAnimated'));
      if (active) {
        edge.style({ 'line-style': 'dashed', 'line-dash-pattern': [8, 6], 'line-dash-offset': dashOffset });
      }
    });
    if (flowMode !== 'off') {
      rafId = requestAnimationFrame(stepFlow);
    } else {
      rafId = null;
    }
  }

  function setFlowMode(mode) {
    flowMode = mode;
    if (rafId) { cancelAnimationFrame(rafId); rafId = null; }
    if (flowMode === 'off') {
      cy.edges().forEach(edge => {
        edge.style({ 'line-style': edge.data('dashed') ? 'dashed' : 'solid', 'line-dash-offset': 0 });
      });
    } else {
      cy.edges().forEach(edge => {
        const active = flowMode === 'all' || (flowMode === 'styled' && edge.data('styledAnimated'));
        if (!active) edge.style({ 'line-style': edge.data('dashed') ? 'dashed' : 'solid', 'line-dash-offset': 0 });
      });
      rafId = requestAnimationFrame(stepFlow);
    }
  }

  return {
    fit: () => cy.fit(undefined, 32),
    zoomIn: () => cy.zoom({ level: cy.zoom() * 1.25, renderedPosition: { x: cy.width() / 2, y: cy.height() / 2 } }),
    zoomOut: () => cy.zoom({ level: cy.zoom() * 0.8, renderedPosition: { x: cy.width() / 2, y: cy.height() / 2 } }),
    setFlowMode,
    selectElement: id => applySpotlight(cy.getElementById(id)),
    filter: q => {
      if (!q) { cy.elements().removeClass('cy-faded'); return; }
      cy.nodes().forEach(n => n.toggleClass('cy-faded', !n.data('searchHay').includes(q)));
    },
    destroy: () => {
      if (rafId) cancelAnimationFrame(rafId);
      cy.destroy();
    }
  };
}
