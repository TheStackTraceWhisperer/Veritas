(containerEl, viewData, helpers) => {
  containerEl.dataset.mode = 'document';
  const esc = helpers.escapeHtml;
  const renderIcon = helpers.renderIconHtml || (() => '');
  const nodes = viewData.nodes || [];
  const edges = viewData.edges || [];

  const nodeById = {};
  const kindIconByKind = {};
  const kindCounts = {};
  for (const n of nodes) {
    nodeById[n.id] = n;
    kindCounts[n.kind] = (kindCounts[n.kind] || 0) + 1;
    if (!kindIconByKind[n.kind] && n.style && n.style.icon) {
      kindIconByKind[n.kind] = n.style.icon;
    }
  }
  const relCounts = {};
  for (const e of edges) {
    relCounts[e.kind] = (relCounts[e.kind] || 0) + 1;
  }

  const renderNodeIconBadge = (style) => {
    const iconHtml = style && style.icon ? renderIcon(style.icon) : '';
    if (!iconHtml) return '';
    const fill = style.fill || '#f8fafc';
    const stroke = style.stroke || '#cbd5e1';
    const color = style.color || '#0f172a';
    return `<span class="model-icon-badge" style="background:${esc(fill)};border-color:${esc(stroke)};color:${esc(color)};">${iconHtml}</span>`;
  };

  const renderEndpoint = (elementId) => {
    const node = nodeById[elementId];
    const iconHtml = node && node.style && node.style.icon ? renderIcon(node.style.icon) : '';
    if (!iconHtml) {
      return `<span class="mono">${esc(elementId)}</span>`;
    }
    const color = (node.style && (node.style.stroke || node.style.color)) || '#475569';
    return `<span class="model-endpoint"><span class="model-endpoint-icon" style="color:${esc(color)};">${iconHtml}</span><span class="mono">${esc(elementId)}</span></span>`;
  };

  const statsPills = [
    `<span class="stat-pill"><strong>${nodes.length}</strong> elements</span>`,
    `<span class="stat-pill"><strong>${edges.length}</strong> relationships</span>`,
    ...Object.entries(kindCounts).map(([k, c]) => {
      const iconHtml = kindIconByKind[k] ? renderIcon(kindIconByKind[k]) : '';
      return `<span class="stat-pill">${iconHtml}${esc(k)}: <strong>${c}</strong></span>`;
    }),
    ...Object.entries(relCounts).map(([k, c]) => `<span class="stat-pill">${esc(k)}: <strong>${c}</strong></span>`)
  ].join('');

  const fmtProps = (props) => {
    const entries = Object.entries(props || {});
    return entries.length
      ? entries.map(([k, v]) => `<div><span class="mono">${esc(k)}</span>=${esc(String(v))}</div>`).join('')
      : '<span style="color:#94a3b8">—</span>';
  };
  const fmtTags = (tags) => (tags && tags.length)
    ? tags.map(t => `<span class="tag-pill">${esc(t)}</span>`).join('')
    : '<span style="color:#94a3b8">—</span>';

  const nodeRows = nodes.map(n => {
    const indent = (n.depth || 0) * 18;
    const prefix = (n.depth || 0) > 0 ? '<span style="color:#94a3b8;margin-right:2px;">&#8627;</span>' : '';
    return `<tr class="clickable-row" data-element-id="${esc(n.id)}">
      <td class="mono">${esc(n.id)}</td>
      <td><div class="model-name-cell" style="padding-left:${indent}px;">${prefix}${renderNodeIconBadge(n.style)}<strong>${esc(n.name)}</strong></div></td>
      <td><span class="kind-pill">${esc(n.kind)}</span></td>
      <td class="mono">${n.parentNodeId ? esc(n.parentNodeId) : '<span style="color:#94a3b8">—</span>'}</td>
      <td>${fmtTags(n.tags)}</td>
      <td>${fmtProps(n.props)}</td>
      <td>${n.description ? esc(n.description) : '<span style="color:#94a3b8">—</span>'}</td>
    </tr>`;
  }).join('') || '<tr><td colspan="7" style="color:#64748b;">No elements in this view.</td></tr>';

  const edgeRows = edges.map(e => {
    const dir = e.directed ? '&rarr;' : '&mdash;';
    const impliedBadge = e.implied ? '<span class="tag-pill">implied</span>' : '<span style="color:#94a3b8">direct</span>';
    return `<tr>
      <td class="mono">${esc(e.id)}</td>
      <td>${renderEndpoint(e.sourceId)}</td>
      <td><span class="kind-pill">${esc(e.kind)}</span> ${dir}</td>
      <td>${renderEndpoint(e.targetId)}</td>
      <td>${e.label ? esc(e.label) : '<span style="color:#94a3b8">—</span>'}</td>
      <td>${impliedBadge}</td>
      <td>${fmtTags(e.tags)}</td>
      <td>${fmtProps(e.props)}</td>
    </tr>`;
  }).join('') || '<tr><td colspan="8" style="color:#64748b;">No relationships in this view.</td></tr>';

  const nodeCards = nodes.map(n => {
    const depth = n.depth || 0;
    const prefix = depth > 0 ? '<span style="color:#94a3b8;">&#8627;</span>' : '';
    const indent = Math.min(depth, 4) * 12;
    const parentMeta = n.parentNodeId ? `<span>parent: <span class="mono">${esc(n.parentNodeId)}</span></span>` : '';
    const tagsBlock = (n.tags && n.tags.length) ? `<div>${fmtTags(n.tags)}</div>` : '';
    const propEntries = Object.entries(n.props || {});
    const propsBlock = propEntries.length
      ? `<div class="model-card-props">${propEntries.map(([k, v]) => `<span><span class="mono">${esc(k)}</span>=${esc(String(v))}</span>`).join('')}</div>`
      : '';
    return `<div class="model-card clickable-card" data-element-id="${esc(n.id)}" style="margin-left:${indent}px;">
      <div class="model-card-head">${prefix}${renderNodeIconBadge(n.style)}<strong>${esc(n.name)}</strong><span class="kind-pill">${esc(n.kind)}</span></div>
      <div class="model-card-meta"><span class="mono">${esc(n.id)}</span>${parentMeta}</div>
      ${n.description ? `<div class="model-card-desc">${esc(n.description)}</div>` : ''}
      ${tagsBlock}
      ${propsBlock}
    </div>`;
  }).join('') || '<div style="padding:12px;color:#64748b;">No elements in this view.</div>';

  const edgeCards = edges.map(e => {
    const dir = e.directed ? '&rarr;' : '&mdash;';
    const impliedBadge = e.implied ? '<span class="tag-pill">implied</span>' : '<span style="color:#94a3b8">direct</span>';
    const tagsBlock = (e.tags && e.tags.length) ? `<div>${fmtTags(e.tags)}</div>` : '';
    const propEntries = Object.entries(e.props || {});
    const propsBlock = propEntries.length
      ? `<div class="model-card-props">${propEntries.map(([k, v]) => `<span><span class="mono">${esc(k)}</span>=${esc(String(v))}</span>`).join('')}</div>`
      : '';
    return `<div class="model-card model-edge-card">
      <div class="model-edge-flow">${renderEndpoint(e.sourceId)}<span class="kind-pill">${esc(e.kind)}</span><span>${dir}</span>${renderEndpoint(e.targetId)}</div>
      ${e.label ? `<div class="model-card-desc">${esc(e.label)}</div>` : ''}
      <div class="model-card-meta"><span class="mono">${esc(e.id)}</span>${impliedBadge}</div>
      ${tagsBlock}
      ${propsBlock}
    </div>`;
  }).join('') || '<div style="padding:12px;color:#64748b;">No relationships in this view.</div>';

  const rawJson = JSON.stringify(viewData, null, 2);

  containerEl.innerHTML = `
    <div class="model-doc">
      <div class="model-header">
        <h1>${esc(viewData.title || viewData.key)}</h1>
        ${viewData.description ? `<p class="model-desc">${esc(viewData.description)}</p>` : ''}
        <div class="model-stats">${statsPills}</div>
      </div>
      <div class="model-tabs">
        <div class="tab-group">
          <button class="tab-btn" data-tab="cards">Cards</button>
          <button class="tab-btn" data-tab="tables">Tables</button>
          <button class="tab-btn" data-tab="json">Raw JSON</button>
        </div>
        <button class="tab-btn" id="copyModelJsonBtn" style="display:none;">Copy JSON</button>
      </div>
      <div id="modelCardsPane">
        <div class="model-section">
          <h2>Elements (${nodes.length})</h2>
          <div class="model-card-list">${nodeCards}</div>
        </div>
        <div class="model-section">
          <h2>Relationships (${edges.length})</h2>
          <div class="model-card-list">${edgeCards}</div>
        </div>
      </div>
      <div id="modelTablesPane">
        <div class="model-section">
          <h2>Elements (${nodes.length})</h2>
          <div class="model-table-wrap">
            <table class="model-table">
              <thead><tr><th>ID</th><th>Name / Hierarchy</th><th>Kind</th><th>Parent</th><th>Tags</th><th>Properties</th><th>Description</th></tr></thead>
              <tbody>${nodeRows}</tbody>
            </table>
          </div>
        </div>
        <div class="model-section">
          <h2>Relationships (${edges.length})</h2>
          <div class="model-table-wrap">
            <table class="model-table">
              <thead><tr><th>ID</th><th>Source</th><th>Kind</th><th>Target</th><th>Label</th><th>Origin</th><th>Tags</th><th>Properties</th></tr></thead>
              <tbody>${edgeRows}</tbody>
            </table>
          </div>
        </div>
      </div>
      <div id="modelJsonPane" style="display:none;">
        <pre class="model-json-wrap"><code>${esc(rawJson)}</code></pre>
      </div>
    </div>
  `;

  const cardsPane = containerEl.querySelector('#modelCardsPane');
  const tablesPane = containerEl.querySelector('#modelTablesPane');
  const jsonPane = containerEl.querySelector('#modelJsonPane');
  const copyBtn = containerEl.querySelector('#copyModelJsonBtn');
  const setActiveTab = (tab) => {
    containerEl.querySelectorAll('.tab-btn[data-tab]').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
    cardsPane.style.display = tab === 'cards' ? 'block' : 'none';
    tablesPane.style.display = tab === 'tables' ? 'block' : 'none';
    jsonPane.style.display = tab === 'json' ? 'block' : 'none';
    copyBtn.style.display = tab === 'json' ? 'inline-block' : 'none';
  };
  setActiveTab(window.matchMedia('(max-width: 768px)').matches ? 'cards' : 'tables');
  containerEl.querySelectorAll('.tab-btn[data-tab]').forEach(btn => {
    btn.addEventListener('click', () => setActiveTab(btn.dataset.tab));
  });
  copyBtn.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(rawJson);
      copyBtn.textContent = 'Copied!';
      setTimeout(() => { copyBtn.textContent = 'Copy JSON'; }, 1500);
    } catch (_) {
      copyBtn.textContent = 'Select & Ctrl+C';
    }
  });
}
