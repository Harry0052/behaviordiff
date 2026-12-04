import './style.css';
import { fetchJson, fmtInt, h, mountShell } from './ui';

type Row = Record<string, unknown> | null;
type RowChange = {
  table: string; key: string; actionId: string; leftOp: string; rightOp: string;
  changedFields: string[]; leftBefore: Row; leftAfter: Row; rightBefore: Row; rightAfter: Row;
};
type EffectChange = {
  sink: string; effectType: string; businessKey: string; cause: string;
  leftCount: number; rightCount: number;
};
type Report = {
  status: string; leftBuild: string; rightBuild: string; earliestChangedStep: string | null;
  responseChanged: boolean; rowChanges: RowChange[]; effectChanges: EffectChange[];
  coverage: { limitation: string; tables: string[]; sinks: string[]; steps: string[] };
};
type Suite = {
  seed: string; orders: string[];
  cases: { name: string; left: string; right: string; expectChanges: boolean; note: string; runs: number; withChanges: number }[];
  summary: Record<string, number>;
  runs: { order: string; case: string; status: string; report: Report }[];
  ranking: { orderId: string; destination: string; amountCents: number; lineCount: number; itemCount: number; rankInDestination: number; runningCents: number; destinationCents: number }[];
  plans: Record<string, string[]>;
  sql: Record<string, string>;
};

const money = (cents: number): string => `£${(cents / 100).toLocaleString('en-GB', { minimumFractionDigits: 2 })}`;
const show = (row: Row): string => (row === null ? '(no row)' : JSON.stringify(row));

const app = mountShell({
  title: 'BehaviorDiff',
  pitch:
    'Cancel the same real retail order in two builds of a demo shop, then see exactly which rows and outbound effects differ, starting at the earliest changed step.',
  repo: 'Harry0052/behaviordiff',
  datasets: [
    {
      name: 'UCI Online Retail (40 invoices)',
      license: 'CC BY 4.0',
      url: 'https://archive.ics.uci.edu/dataset/352/online+retail',
    },
  ],
  notice:
    'Research software, not advice. Orders are real invoices; the builds and their mutations are code in this repository. Reports are precomputed by the Java engine at build time. Coverage describes the observed journey and the configured tables and sinks only.',
});

function pill(status: string): HTMLElement {
  if (status === 'identical') return h('span', { class: 'pill good' }, '✓ identical');
  if (status === 'changes') return h('span', { class: 'pill warn' }, '! changes found');
  return h('span', { class: 'pill bad' }, `✕ ${status}`);
}

function listOrNone(items: string[] | undefined): HTMLElement {
  return h('ul', {}, ...(items ?? []).map((i) => h('li', { class: 'mono' }, i)));
}

async function main(): Promise<void> {
  let suite: Suite;
  try {
    suite = await fetchJson<Suite>('./data/suite.json');
  } catch (error) {
    app.append(h('p', { class: 'callout', role: 'alert' }, `Could not load the precomputed reports: ${String(error)}`));
    return;
  }
  const s = suite.summary;
  const byOrder = new Map(suite.ranking.map((r) => [r.orderId, r]));

  app.append(
    h(
      'section',
      { class: 'card', 'aria-labelledby': 'h-summary' },
      h('h2', { id: 'h-summary' }, 'Seeded suite result'),
      h('p', { class: 'sub' }, `Every documented mutation was replayed on every real order. Observed surfaces: tables orders and reservations, sinks shipping and email, action cancel_order.`),
      h(
        'div',
        { class: 'stats' },
        h('div', { class: 'stat' }, h('div', { class: 'label' }, 'Real orders'), h('div', { class: 'value', id: 'stat-orders' }, fmtInt(s.orders ?? 0)), h('div', { class: 'note' }, 'invoices from the dataset')),
        h('div', { class: 'stat' }, h('div', { class: 'label' }, 'Mutations detected'), h('div', { class: 'value', id: 'stat-detected' }, `${s.mutationsDetected} / ${s.mutationRuns}`), h('div', { class: 'note' }, `${s.mutationCases} mutation cases × ${s.orders} orders`)),
        h('div', { class: 'stat' }, h('div', { class: 'label' }, 'Control changes'), h('div', { class: 'value', id: 'stat-control' }, `${s.controlChanges} / ${s.controlRuns}`), h('div', { class: 'note' }, 'identical build vs itself')),
      ),
    ),
  );

  // Explorer
  const orderSel = h('select', { id: 'order', 'aria-label': 'Order' });
  for (const id of suite.orders) {
    const r = byOrder.get(id);
    orderSel.append(h('option', { value: id }, `${id} · ${r?.destination ?? ''} · ${r ? money(r.amountCents) : ''}`));
  }
  const caseSel = h('select', { id: 'case', 'aria-label': 'Mutation case' });
  for (const c of suite.cases) caseSel.append(h('option', { value: c.name }, c.name));
  const out = h('div', { id: 'result', 'aria-live': 'polite' });

  const render = (): void => {
    const run = suite.runs.find((r) => r.order === orderSel.value && r.case === caseSel.value);
    const meta = suite.cases.find((c) => c.name === caseSel.value);
    if (!run || !meta) {
      out.replaceChildren(h('p', { class: 'callout' }, 'No report for this selection.'));
      return;
    }
    const rep = run.report;
    const rowTable = rep.rowChanges.length
      ? h(
          'div',
          { class: 'table-scroll' },
          h(
            'table',
            { class: 'data', id: 'rows' },
            h('thead', {}, h('tr', {}, ...['Table', 'Key', 'Changed', 'Left build', 'Right build'].map((t) => h('th', {}, t)))),
            h(
              'tbody',
              {},
              ...rep.rowChanges.map((c) =>
                h(
                  'tr',
                  {},
                  h('td', { class: 'nowrap' }, c.table),
                  h('td', { class: 'mono nowrap' }, c.key),
                  h('td', {}, c.changedFields.join(', ')),
                  h('td', { class: 'mono' }, `${c.leftOp}: ${show(c.leftBefore)} → ${show(c.leftAfter)}`),
                  h('td', { class: 'mono' }, `${c.rightOp}: ${show(c.rightBefore)} → ${show(c.rightAfter)}`),
                ),
              ),
            ),
          ),
        )
      : h('p', { class: 'muted' }, 'No row differences.');
    const effTable = rep.effectChanges.length
      ? h(
          'div',
          { class: 'table-scroll' },
          h(
            'table',
            { class: 'data', id: 'effects' },
            h('thead', {}, h('tr', {}, ...['Sink', 'Business key', 'Cause'].map((t) => h('th', {}, t)), h('th', { class: 'num' }, 'Left'), h('th', { class: 'num' }, 'Right'))),
            h(
              'tbody',
              {},
              ...rep.effectChanges.map((e) =>
                h('tr', {}, h('td', {}, `${e.sink} / ${e.effectType}`), h('td', { class: 'mono' }, e.businessKey), h('td', {}, e.cause), h('td', { class: 'num' }, e.leftCount), h('td', { class: 'num' }, e.rightCount)),
              ),
            ),
          ),
        )
      : h('p', { class: 'muted' }, 'No outbound-effect differences.');
    out.replaceChildren(
      h('p', {}, pill(rep.status), ' ', h('span', { class: 'mono' }, `${rep.leftBuild} vs ${rep.rightBuild}`)),
      h('p', { class: 'sub' }, meta.note),
      h(
        'p',
        {},
        h('strong', {}, 'Earliest changed step: '),
        h('span', { class: 'mono', id: 'earliest' }, rep.earliestChangedStep ?? 'none'),
        ' · ',
        h('strong', {}, 'Response changed: '),
        h('span', { id: 'resp' }, rep.responseChanged ? 'yes' : 'no'),
      ),
      h('h3', {}, 'Database rows'),
      rowTable,
      h('h3', {}, 'Outbound effects'),
      effTable,
      h('details', {}, h('summary', {}, 'Raw report JSON'), h('pre', { class: 'mono' }, JSON.stringify(rep, null, 2))),
      h('p', { class: 'muted' }, rep.coverage.limitation),
    );
  };
  orderSel.addEventListener('change', render);
  caseSel.addEventListener('change', render);
  caseSel.value = 'duplicate-cancel';
  app.append(
    h(
      'section',
      { class: 'card', 'aria-labelledby': 'h-explore' },
      h('h2', { id: 'h-explore' }, 'Compare two builds on one order'),
      h('p', { class: 'sub' }, 'Pick a real invoice and a mutation. Amounts are in pence (GBP) as recorded in the dataset; the destination is the invoice country.'),
      h('div', { class: 'controls' }, h('label', {}, 'Order', orderSel), h('label', {}, 'Case', caseSel)),
      out,
    ),
  );
  render();

  // Matrix
  app.append(
    h(
      'section',
      { class: 'card', 'aria-labelledby': 'h-matrix' },
      h('h2', { id: 'h-matrix' }, 'Detection by case'),
      h(
        'div',
        { class: 'table-scroll' },
        h(
          'table',
          { class: 'data', id: 'matrix' },
          h('thead', {}, h('tr', {}, h('th', {}, 'Case'), h('th', {}, 'Left → right'), h('th', {}, 'Expected'), h('th', { class: 'num' }, 'Runs with changes'), h('th', {}, 'Result'))),
          h(
            'tbody',
            {},
            ...suite.cases.map((c) => {
              const ok = c.expectChanges ? c.withChanges === c.runs : c.withChanges === 0;
              return h(
                'tr',
                {},
                h('td', {}, c.name),
                h('td', { class: 'mono' }, `${c.left} → ${c.right}`),
                h('td', {}, c.expectChanges ? 'changes' : 'identical'),
                h('td', { class: 'num' }, `${c.withChanges} / ${c.runs}`),
                h('td', {}, ok ? h('span', { class: 'pill good' }, '✓ as expected') : h('span', { class: 'pill bad' }, '✕ mismatch')),
              );
            }),
          ),
        ),
      ),
    ),
  );

  // SQL
  const dest = [...new Set(suite.ranking.map((r) => r.destination))];
  const destSel = h('select', { id: 'dest', 'aria-label': 'Destination' }, ...dest.map((d) => h('option', { value: d }, d)));
  destSel.value = 'United Kingdom';
  const rankBody = h('tbody', {});
  const paintRank = (): void => {
    rankBody.replaceChildren(
      ...suite.ranking
        .filter((r) => r.destination === destSel.value)
        .map((r) =>
          h('tr', {}, h('td', { class: 'num' }, r.rankInDestination), h('td', { class: 'mono' }, r.orderId), h('td', { class: 'num' }, r.lineCount), h('td', { class: 'num' }, r.itemCount), h('td', { class: 'num' }, money(r.amountCents)), h('td', { class: 'num' }, money(r.runningCents)), h('td', { class: 'num' }, money(r.destinationCents))),
        ),
    );
  };
  destSel.addEventListener('change', paintRank);
  paintRank();
  app.append(
    h(
      'section',
      { class: 'card', 'aria-labelledby': 'h-sql' },
      h('h2', { id: 'h-sql' }, 'Analytical SQL and query plans'),
      h('p', { class: 'sub' }, 'A CTE with window functions ranks each destination’s orders and keeps a running total; EXPLAIN QUERY PLAN shows how SQLite runs it.'),
      h('div', { class: 'controls' }, h('label', {}, 'Destination', destSel)),
      h(
        'div',
        { class: 'table-scroll' },
        h('table', { class: 'data', id: 'ranking' }, h('thead', {}, h('tr', {}, ...['Rank', 'Order', 'Lines', 'Items', 'Amount', 'Running total', 'Destination total'].map((t, i) => h('th', { class: i === 0 || i > 1 ? 'num' : '' }, t)))), rankBody),
      ),
      h('details', {}, h('summary', {}, 'Query'), h('pre', { class: 'mono' }, suite.sql.destinationRanking)),
      h('details', {}, h('summary', {}, 'Plan: ranking query'), listOrNone(suite.plans.destinationRanking)),
      h('h3', {}, 'One optimized query: items per order'),
      h('pre', { class: 'mono' }, suite.sql.itemsPerOrder),
      h('div', { class: 'grid cols-2' }, h('div', {}, h('strong', {}, 'Without index (V1 only)'), listOrNone(suite.plans.itemsPerOrderWithoutIndex)), h('div', {}, h('strong', {}, 'With idx_reservations_order_id (V2)'), listOrNone(suite.plans.itemsPerOrderWithIndex))),
    ),
  );
}

void main();
