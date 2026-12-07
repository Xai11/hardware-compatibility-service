import { useEffect, useEffectEvent, useMemo, useRef, useState } from 'react';
import { api, price, sortByLabel } from './api.js';
import { ChoiceOptions, Notice } from './ui.jsx';

const SOURCE = '480e2e4a-9b91-5f07-a100-000000000008';
const DP_MONITOR = '480e2e4a-9b91-5f07-a100-000000000009';
const HDMI_MONITOR = '480e2e4a-9b91-5f07-a100-00000000000a';
const FHD = '480e2e4a-9b91-5f07-a100-000000000006';

export function hasDemo(data, mode = 'chains') {
  const receiver = mode === 'direct' ? DP_MONITOR : HDMI_MONITOR;
  return !!data?.components.some(item => item.id === SOURCE)
    && data.components.some(item => item.id === receiver)
    && data['signal-modes'].some(item => item.id === FHD);
}

function DeviceChoice({ prefix, label, options, value, onChange, inputRef }) {
  const [query, setQuery] = useState('');
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState(-1);
  const selected = options.find(([id]) => id === value);
  const filtered = selected ? options : options.filter(([, name]) =>
    name.toLocaleLowerCase('ru').includes(query.trim().toLocaleLowerCase('ru')));
  const showList = open && filtered.length > 0;
  const listId = prefix + '-options';
  const optionId = index => listId + '-' + index;

  function select(index) {
    onChange(filtered[index][0]);
    inputRef.current.setCustomValidity('');
    setQuery('');
    setOpen(false);
    setActive(-1);
  }

  function keyDown(event) {
    if (event.key === 'Escape') {
      setOpen(false);
      setActive(-1);
    } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      setOpen(true);
      if (!filtered.length) return;
      const next = event.key === 'ArrowDown'
        ? Math.min(active + 1, filtered.length - 1)
        : Math.max(active < 0 ? filtered.length - 1 : active - 1, 0);
      setActive(next);
      requestAnimationFrame(() => document.getElementById(optionId(next))?.scrollIntoView({ block: 'nearest' }));
    } else if (event.key === 'Enter' && showList && active >= 0) {
      event.preventDefault();
      select(active);
    }
  }

  return <div className="field combo" id={prefix + '-choice'}>
    <label htmlFor={prefix + '-input'}>{label} <span className="required" aria-hidden="true">*</span></label>
    <input id={prefix + '-input'} ref={inputRef} type="text" role="combobox" aria-required="true"
      aria-autocomplete="list" aria-expanded={showList} aria-controls={listId}
      aria-activedescendant={showList && active >= 0 ? optionId(active) : undefined}
      placeholder="Найти устройство" autoComplete="off" spellCheck={false} required
      value={selected?.[1] ?? query} onFocus={() => setOpen(true)} onClick={() => setOpen(true)}
      onBlur={() => { setOpen(false); setActive(-1); }} onKeyDown={keyDown}
      onChange={event => {
        event.currentTarget.setCustomValidity('');
        onChange('');
        setQuery(event.target.value);
        setActive(-1);
        setOpen(true);
      }} />
    <ul id={listId} role="listbox" aria-label={label} hidden={!showList}>
      {filtered.map(([id, name], index) => <li key={id} id={optionId(index)} role="option"
        aria-selected={index === active} onMouseDown={event => event.preventDefault()}
        onClick={() => select(index)}>{name}</li>)}
    </ul>
    <small className="combo-empty" hidden={!open || filtered.length > 0}>Устройства не найдены</small>
  </div>;
}

function Diagram({ names }) {
  return <div className="route-flow">
    {names.map((name, index) => <span className="route-piece" key={index}>
      {index > 0 && <span className="route-arrow" aria-hidden="true">→</span>}
      <span className="route-node">{name}</span>
    </span>)}
  </div>;
}

function CardHeading({ title, badge }) {
  return <div className="result-card-head"><h3>{title}</h3><span className="pill">{badge}</span></div>;
}

function endpoint(item) {
  return item.portLabel + ' · ' + item.signalModeCode;
}

function RouteCard({ route }) {
  const first = route.connections[0].source;
  const last = route.connections.at(-1).target;
  const title = route.transitions.length
    ? 'Через ' + route.components.slice(1, -1).map(item => item.name).join(' → ')
    : 'Прямое соединение';
  return <article className="result-card">
    <CardHeading title={title} badge={'Стоимость ' + price.format(route.totalCost)} />
    <Diagram names={route.components.map(item => item.name)} />
    <p className="port-line">{first.portLabel} → {endpoint(last)}</p>
    <details className="result-details">
      <summary>Порты и режимы по звеньям</summary>
      <ul>{route.connections.flatMap((connection, index) => {
        const transition = route.transitions[index];
        return [
          <li key={index + '-connection'}>{route.components[index].name}: {endpoint(connection.source)} → {route.components[index + 1].name}: {endpoint(connection.target)}</li>,
          transition && <li key={index + '-transition'}>Внутри «{route.components[index + 1].name}»: {endpoint(transition.input)} → {endpoint(transition.output)}</li>
        ];
      })}</ul>
    </details>
  </article>;
}

function Results({ loading, result, data, mode, startDemo, goCatalog }) {
  if (loading) return <p className="empty">Проверяем соединения…</p>;
  if (!result) return <div className="empty">
    <div className="flow-art" aria-hidden="true"><i /><b /><i /><b /><i /></div>
    <h3>Начните с двух устройств</h3>
    {!data ? <p>Загружаем каталог…</p> : hasDemo(data, mode) ? <>
      <p>Выберите источник и получателя или запустите готовый сценарий из демо-каталога.</p>
      <button type="button" className="secondary compact" onClick={() => startDemo(mode)}>
        {mode === 'chains' ? 'Пример DP → HDMI' : 'Пример DisplayPort'}
      </button>
    </> : data.components.length < 2 ? <>
      <p>Добавьте устройства в каталог или загрузите демо-набор.</p>
      <button type="button" className="secondary compact" onClick={goCatalog}>Перейти в каталог</button>
    </> : <p>После проверки здесь появятся подходящие соединения и их параметры.</p>}
  </div>;

  if (mode === 'direct') {
    if (!result.matches.length) {
      return <Notice tone={result.status === 'INSUFFICIENT_DATA' ? 'warning' : ''}>{result.reason.message}</Notice>;
    }
    return <>
      <Notice tone="success">Прямое соединение доступно.</Notice>
      <div className="result-list">{result.matches.map(match =>
        <article className="result-card" key={[match.sourcePortId, match.targetPortId, match.signalModeId].join('/')}>
          <CardHeading title="Подходящие порты" badge={match.signalModeCode} />
          <Diagram names={[match.sourcePortLabel, match.targetPortLabel]} />
        </article>)}</div>
    </>;
  }
  if (result.status === 'NO_ROUTE') return <Notice>Маршрут не найден при заданном режиме и числе промежуточных устройств.</Notice>;
  if (result.status === 'OVER_BUDGET') return <Notice tone="warning">
    Маршруты есть, но превышают бюджет. Минимальная стоимость — {price.format(result.minOverBudgetCost)}.
  </Notice>;
  return <>
    {result.minOverBudgetCost !== null && <Notice tone="warning">
      Минимальная стоимость исключённого маршрута — {price.format(result.minOverBudgetCost)}.
    </Notice>}
    <div className="result-list">{result.routes.map(route =>
      <RouteCard key={route.connections.map(link =>
        [link.source.portId, link.target.portId, link.source.signalModeId].join('/')).join(';')} route={route} />)}</div>
  </>;
}

export function Search({ active, data, demoRequest, goCatalog }) {
  const [mode, setMode] = useState('chains');
  const [inputs, setInputs] = useState({ source: '', target: '', signal: '', budget: '2000', depth: '3', limit: '20' });
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const sourceInput = useRef(null);
  const targetInput = useRef(null);
  const pending = useRef(null);
  const deviceOptions = useMemo(() => sortByLabel((data?.components ?? []).map(item =>
    [item.id, item.name + ' · ' + item.category])), [data]);
  const signalOptions = useMemo(() => sortByLabel((data?.['signal-modes'] ?? []).map(item => [item.id, item.code])), [data]);

  function update(key, value) {
    setInputs(current => ({ ...current, [key]: value }));
  }
  function changeMode(next) {
    pending.current?.abort();
    pending.current = null;
    setLoading(false);
    setError('');
    setResult(null);
    setMode(next);
  }
  useEffect(() => {
    pending.current?.abort();
    pending.current = null;
    setLoading(false);
    setResult(null);
    setError('');
    return () => pending.current?.abort();
  }, [data]);

  async function run(kind, values) {
    if (values.source === values.target) {
      setError('Выберите разные устройства для источника и получателя.');
      return;
    }
    const query = new URLSearchParams({ sourceComponentId: values.source, targetComponentId: values.target });
    if (values.signal && signalOptions.some(([id]) => id === values.signal)) query.set('signalModeId', values.signal);
    if (kind === 'chains') {
      query.set('budget', values.budget);
      query.set('maxIntermediateComponents', values.depth);
      query.set('limit', values.limit);
    }
    pending.current?.abort();
    const current = new AbortController();
    pending.current = current;
    setLoading(true);
    setResult(null);
    setError('');
    try {
      const response = await api('compatibility/' + kind + '?' + query, { signal: current.signal });
      if (pending.current === current) setResult(response);
    } catch (failure) {
      if (pending.current === current && failure.name !== 'AbortError') setError(failure.message);
    } finally {
      if (pending.current === current) {
        setLoading(false);
        pending.current = null;
      }
    }
  }

  function submit(event) {
    event.preventDefault();
    for (const [value, ref] of [[inputs.source, sourceInput], [inputs.target, targetInput]]) {
      if (!deviceOptions.some(([id]) => id === value)) {
        ref.current.setCustomValidity('Выберите устройство из списка.');
        ref.current.reportValidity();
        return;
      }
    }
    void run(mode, inputs);
  }

  function startDemo(kind) {
    if (!hasDemo(data, kind)) return;
    const next = { source: SOURCE, target: kind === 'direct' ? DP_MONITOR : HDMI_MONITOR,
      signal: FHD, budget: '2000', depth: '1', limit: '20' };
    sourceInput.current.setCustomValidity('');
    targetInput.current.setCustomValidity('');
    setMode(kind);
    setInputs(next);
    void run(kind, next);
  }

  const runDemo = useEffectEvent(() => startDemo('chains'));
  useEffect(() => {
    if (demoRequest) runDemo();
  }, [demoRequest]);

  const count = mode === 'direct' ? result?.matches?.length : result?.routes?.length;
  return <section id="search-view" aria-labelledby="search-title" hidden={!active}>
    <div className="page-heading"><div>
      <h1 id="search-title" tabIndex={-1}>Подбор соединения</h1>
      <p>Проверьте совместимость устройств или найдите цепочку в рамках бюджета.</p>
    </div></div>
    <div className="search-layout">
      <section className="panel parameters" aria-labelledby="parameters-title">
        <div className="panel-header"><h2 id="parameters-title">Параметры</h2></div>
        <form id="search-form" onSubmit={submit}>
          <div className="segmented" role="group" aria-label="Тип проверки">
            <button type="button" id="mode-direct" aria-pressed={mode === 'direct'} onClick={() => changeMode('direct')}>Прямое</button>
            <button type="button" id="mode-chains" aria-pressed={mode === 'chains'} onClick={() => changeMode('chains')}>Цепочка</button>
          </div>
          <div className="device-fields">
            <DeviceChoice prefix="source" label="Источник" options={deviceOptions} inputRef={sourceInput}
              value={inputs.source} onChange={value => update('source', value)} />
            <DeviceChoice prefix="target" label="Получатель" options={deviceOptions} inputRef={targetInput}
              value={inputs.target} onChange={value => update('target', value)} />
          </div>
          <div className="field">
            <label htmlFor="signal-mode">Режим сигнала</label>
            <select id="signal-mode" value={inputs.signal} onChange={event => update('signal', event.target.value)}>
              <ChoiceOptions options={signalOptions} placeholder="Любой доступный" optional />
            </select>
          </div>
          <div id="chain-fields" hidden={mode === 'direct'}>
            <div className="field">
              <label htmlFor="budget">Бюджет <span className="required" aria-hidden="true">*</span></label>
              <input id="budget" type="number" min="0" step="0.01" value={inputs.budget}
                inputMode="decimal" aria-describedby="budget-hint" required disabled={mode === 'direct'}
                onChange={event => update('budget', event.target.value)} />
              <small id="budget-hint">Учитывается стоимость промежуточных устройств.</small>
            </div>
            <details className="advanced">
              <summary>Дополнительные параметры</summary>
              <div className="advanced-fields">
                <div className="field">
                  <label htmlFor="max-depth">Промежуточных устройств</label>
                  <input id="max-depth" type="number" min="0" max="5" step="1" value={inputs.depth}
                    required disabled={mode === 'direct'} onChange={event => update('depth', event.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="result-limit">Лимит результатов</label>
                  <input id="result-limit" type="number" min="1" max="100" step="1" value={inputs.limit}
                    required disabled={mode === 'direct'} onChange={event => update('limit', event.target.value)} />
                </div>
              </div>
            </details>
          </div>
          <Notice id="search-error" tone="error" role="alert">{error}</Notice>
          <button type="submit" className="primary search-submit" id="check-button" disabled={loading}>
            {mode === 'direct' ? 'Проверить соединение' : 'Найти цепочки'} <span aria-hidden="true">→</span>
          </button>
        </form>
      </section>
      <section className="panel results" aria-labelledby="results-title">
        <div className="panel-header results-header">
          <h2 id="results-title">Результаты</h2>
          {count > 0 && <span id="results-count" className="count-label">
            {mode === 'direct' ? 'Совпадения' : 'Маршруты'} · {count}{result.hasMore ? '+' : ''}
          </span>}
        </div>
        <div id="result-content" className="result-content" aria-live="polite">
          <Results loading={loading} result={result} data={data} mode={mode} startDemo={startDemo} goCatalog={goCatalog} />
        </div>
      </section>
    </div>
  </section>;
}
