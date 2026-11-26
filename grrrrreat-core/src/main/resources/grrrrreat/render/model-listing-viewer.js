(containerEl, viewData, helpers) => {
  containerEl.dataset.mode = 'document';
  const esc = helpers.escapeHtml;
  const nodes = viewData.nodes || [];
  const edges = viewData.edges || [];

  const kindCounts = {};
  for (const n of nodes) {
    kindCounts[n.kind] = (kindCounts[n.kind] || 0) + 1;
  }
  const relCounts = {};
  for (const e of edges) {
    relCounts[e.kind] = (relCounts[e.kind] || 0) + 1;
  }

  const statsPills = [
    `<span class="stat-pill"><strong>${nodes.length}</strong> elements</span>`,
    `<span class="stat-pill"><strong>${edges.length}</strong> relationships</span>`,
    ...Object.entries(kindCounts).map(([k, c]) => `<span class="stat-pill">${esc(k)}: <strong>${c}</strong></span>`),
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
    const prefix = (n.depth || 0) > 0 ? '<span style="color:#94a3b8;margin-right:4px;">&#8627;</span>' : '';
    return `<tr class="clickable-row" data-element-id="${esc(n.id)}">
      <td class="mono">${esc(n.id)}</td>
      <td><div style="padding-left:${indent}px;">${prefix}<strong>${esc(n.name)}</strong></div></td>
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
      <td class="mono">${esc(e.sourceId)}</td>
      <td><span class="kind-pill">${esc(e.kind)}</span> ${dir}</td>
      <td class="mono">${esc(e.targetId)}</td>
      <td>${e.label ? esc(e.label) : '<span style="color:#94a3b8">—</span>'}</td>
      <td>${impliedBadge}</td>
      <td>${fmtTags(e.tags)}</td>
      <td>${fmtProps(e.props)}</td>
    </tr>`;
  }).join('') || '<tr><td colspan="8" style="color:#64748b;">No relationships in this view.</td></tr>';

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
          <button class="tab-btn active" data-tab="tables">Structured Tables</button>
          <button class="tab-btn" data-tab="json">Raw JSON</button>
        </div>
        <button class="tab-btn" id="copyModelJsonBtn" style="display:none;">Copy JSON</button>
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

  const tablesPane = containerEl.querySelector('#modelTablesPane');
  const jsonPane = containerEl.querySelector('#modelJsonPane');
  const copyBtn = containerEl.querySelector('#copyModelJsonBtn');
  containerEl.querySelectorAll('.tab-btn[data-tab]').forEach(btn => {
    btn.addEventListener('click', () => {
      const isJson = btn.dataset.tab === 'json';
      containerEl.querySelectorAll('.tab-btn[data-tab]').forEach(b => b.classList.toggle('active', b === btn));
      tablesPane.style.display = isJson ? 'none' : 'block';
      jsonPane.style.display = isJson ? 'block' : 'none';
      copyBtn.style.display = isJson ? 'inline-block' : 'none';
    });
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
