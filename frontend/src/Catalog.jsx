import { useMemo, useRef, useState } from 'react';
import { api, price, sortByLabel } from './api.js';
import { hasDemo } from './Search.jsx';
import { ChoiceOptions, Notice } from './ui.jsx';

const directions = { IN: 'Вход', OUT: 'Выход', BIDIRECTIONAL: 'Двунаправленный' };
const pageSize = 8;
const resources = {
  components: {
    title: 'Компоненты', singular: 'компонент',
    fields: [['name', 'Название'], ['category', 'Категория'], ['cost', 'Стоимость', 'money']]
  },
  ports: {
    title: 'Порты', singular: 'порт',
    fields: [['componentId', 'Компонент', 'components'], ['label', 'Обозначение порта'],
      ['interfaceProfileId', 'Профиль интерфейса', 'interface-profiles'], ['direction', 'Направление', 'direction']]
  },
  'port-modes': {
    title: 'Режимы портов', singular: 'режим порта',
    fields: [['portId', 'Порт', 'ports'], ['signalModeId', 'Режим сигнала', 'signal-modes']]
  },
  'interface-profiles': {
    title: 'Профили интерфейсов', singular: 'профиль интерфейса',
    fields: [['connector', 'Разъём'], ['standard', 'Стандарт'], ['version', 'Версия']]
  },
  'signal-modes': {
    title: 'Режимы сигнала', singular: 'режим сигнала',
    fields: [['code', 'Код'], ['description', 'Описание', 'multiline']]
  },
  'connection-rules': {
    title: 'Правила соединения', singular: 'правило соединения',
    fields: [['sourceProfileId', 'Выходной профиль', 'interface-profiles'],
      ['targetProfileId', 'Входной профиль', 'interface-profiles'], ['signalModeId', 'Режим сигнала', 'signal-modes']]
  },
  'internal-transitions': {
    title: 'Внутренние переходы', singular: 'внутренний переход',
    fields: [['inputPortModeId', 'Входной порт и режим', 'port-modes'],
      ['outputPortModeId', 'Выходной порт и режим', 'port-modes']]
  }
};

export const resourceKeys = Object.keys(resources);

function labeled(index, type, item) {
  if (!item) return 'Связанная запись недоступна';
  const link = (resource, id) => labeled(index, resource, index[resource].get(id));
  switch (type) {
    case 'components': return item.name;
    case 'ports': return link('components', item.componentId) + ' · ' + item.label;
    case 'port-modes': return link('ports', item.portId) + ' · ' + link('signal-modes', item.signalModeId);
    case 'interface-profiles': return item.connector + ' · ' + item.standard + ' ' + item.version;
    case 'signal-modes': return item.code;
    case 'connection-rules': return link('interface-profiles', item.sourceProfileId)
      + ' → ' + link('interface-profiles', item.targetProfileId) + ' · ' + link('signal-modes', item.signalModeId);
    case 'internal-transitions': return link('port-modes', item.inputPortModeId) + ' → ' + link('port-modes', item.outputPortModeId);
  }
}

function fieldValue(index, item, [key, , type]) {
  const value = item[key];
  if (type === 'money') return price.format(value);
  if (type === 'direction') return directions[value];
  if (resources[type]) return labeled(index, type, index[type].get(value));
  return value;
}

function ComponentDetail({ component, data, index, openEditor, close }) {
  const ports = data.ports.filter(port => port.componentId === component.id);
  return <section id="component-detail" className="panel component-detail" aria-labelledby="component-title">
    <div className="panel-header">
      <h2 id="component-title" tabIndex={-1}>{component.name}</h2>
      <div className="row-actions-inner">
        <button type="button" className="secondary compact"
          onClick={() => openEditor('ports', null, { componentId: component.id })}>Добавить порт</button>
        <button type="button" className="secondary compact" onClick={close}>Закрыть</button>
      </div>
    </div>
    <p>{component.category} · Стоимость {price.format(component.cost)}</p>
    <div className="component-ports">
      {ports.map(port => {
        const modes = data['port-modes'].filter(mode => mode.portId === port.id);
        return <article className="component-port" key={port.id}>
          <h3>{port.label}</h3>
          <p>{directions[port.direction]} · {labeled(index, 'interface-profiles', index['interface-profiles'].get(port.interfaceProfileId))}</p>
          {modes.length ? <ul>{modes.map(mode => <li key={mode.id}>
            {labeled(index, 'signal-modes', index['signal-modes'].get(mode.signalModeId))}
            <button type="button" className="inline-action" onClick={() => openEditor('port-modes', mode)}>Изменить режим</button>
          </li>)}</ul> : <p>Режимы сигнала пока не заданы.</p>}
          <button type="button" className="inline-action"
            onClick={() => openEditor('port-modes', null, { portId: port.id })}>Добавить режим</button>
        </article>;
      })}
      {!ports.length && <p>У компонента пока нет портов.</p>}
    </div>
  </section>;
}

function optionsFor(index, fieldType, type, key, values) {
  if (fieldType === 'direction') return Object.entries(directions);
  let entries = [...index[fieldType].values()];
  if (type === 'internal-transitions') {
    const ownerPort = mode => index.ports.get(mode?.portId);
    const inputPort = ownerPort(index['port-modes'].get(values.inputPortModeId));
    entries = entries.filter(mode => {
      const port = ownerPort(mode);
      return key === 'inputPortModeId' ? port?.direction !== 'OUT'
        : port?.direction !== 'IN' && (!inputPort || port?.componentId === inputPort.componentId);
    });
  }
  return sortByLabel(entries.map(record => [record.id, labeled(index, fieldType, record)]));
}

function Editor({ dialogRef, editing, index, onCommit, onClose }) {
  return <dialog id="editor" ref={dialogRef} aria-labelledby="editor-title">
    {editing && <EditorForm key={editing.key} editing={editing} index={index}
      onCommit={onCommit} onClose={onClose} />}
  </dialog>;
}

function EditorForm({ editing, index, onCommit, onClose }) {
  const { type, item, defaults } = editing;
  const { fields, singular } = resources[type];
  const [values, setValues] = useState(Object.fromEntries(fields.map(([key]) =>
    [key, item?.[key] ?? defaults[key] ?? ''])));
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  function change(key, value) {
    setValues(current => {
      const next = { ...current, [key]: value };
      if (type === 'internal-transitions' && key === 'inputPortModeId'
          && !optionsFor(index, 'port-modes', type, 'outputPortModeId', next).some(([id]) => id === next.outputPortModeId)) {
        next.outputPortModeId = '';
      }
      return next;
    });
  }

  async function submit(event) {
    event.preventDefault();
    if (saving) return;
    const body = {};
    for (const [key, , fieldType] of fields) {
      const text = String(values[key]).trim();
      if (!text) {
        setError('Заполните все обязательные поля.');
        event.currentTarget.elements.namedItem(key).focus();
        return;
      }
      body[key] = fieldType === 'money' ? Number(text) : text;
    }
    setSaving(true);
    setError('');
    try {
      await api(type + (item ? '/' + item.id : ''), { method: item ? 'PUT' : 'POST', body });
    } catch (failure) {
      setError(failure.message);
      setSaving(false);
      return;
    }
    onClose();
    await onCommit(item ? 'Изменения сохранены.' : 'Запись добавлена.');
  }

  const close = () => { if (!saving) onClose(); };
  return <form id="editor-form" onSubmit={submit} onKeyDown={event => {
    if (saving && event.key === 'Escape') event.preventDefault();
  }}>
    <div className="dialog-heading">
      <h2 id="editor-title">{item ? 'Изменить ' : 'Добавить '}{singular}</h2>
      <button type="button" className="icon-button" aria-label="Закрыть форму" onClick={close}>×</button>
    </div>
    <div id="editor-fields" className="editor-fields">
      {fields.map(([key, title, fieldType]) => {
        const fieldProps = { id: 'editor-' + key, name: key, required: true, value: values[key],
          onChange: event => change(key, event.target.value) };
        let input;
        if (resources[fieldType] || fieldType === 'direction') {
          input = <select {...fieldProps}>
            <ChoiceOptions options={optionsFor(index, fieldType, type, key, values)} placeholder="Выберите значение" />
          </select>;
        } else if (fieldType === 'money') {
          input = <input {...fieldProps} type="number" min="0" max="9999999999.99" step="0.01" />;
        } else if (fieldType === 'multiline') {
          input = <textarea {...fieldProps} maxLength={255} />;
        } else {
          input = <input {...fieldProps} maxLength={255} />;
        }
        return <div className="field" key={key}>
          <label htmlFor={fieldProps.id}>{title}<span className="required" aria-hidden="true"> *</span></label>
          {input}
        </div>;
      })}
    </div>
    <div className="dialog-footer">
      <Notice id="editor-error" tone="error" role="alert">{error}</Notice>
      <div className="dialog-actions">
        <button type="button" className="secondary" disabled={saving} onClick={close}>Отмена</button>
        <button type="submit" id="save-record" className="primary" disabled={saving}>Сохранить</button>
      </div>
    </div>
  </form>;
}

function DeleteDialog({ dialogRef, deleting, onClose, onCommit }) {
  return <dialog id="delete-dialog" ref={dialogRef} aria-labelledby="delete-title">
    {deleting && <DeleteContent key={deleting.key} deleting={deleting} onClose={onClose} onCommit={onCommit} />}
  </dialog>;
}

function DeleteContent({ deleting, onClose, onCommit }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function remove() {
    setBusy(true);
    setError('');
    try {
      await api(deleting.type + '/' + deleting.item.id, { method: 'DELETE' });
    } catch (failure) {
      setError(failure.cause === 'foreign_key_conflict'
        ? 'Эта запись используется другими записями. Сначала удалите или измените связанные данные.'
        : failure.message);
      setBusy(false);
      return;
    }
    onClose();
    await onCommit('Запись удалена.');
  }

  return <div onKeyDown={event => { if (busy && event.key === 'Escape') event.preventDefault(); }}>
    <div className="dialog-heading"><h2 id="delete-title">Удалить запись?</h2></div>
    <div className="confirm-body">
      <p id="delete-description">Запись «{deleting.name}» будет удалена из каталога.</p>
      <Notice id="delete-error" tone="error" role="alert">{error}</Notice>
    </div>
    <div className="dialog-footer dialog-actions">
      <button id="cancel-delete" type="button" className="secondary" disabled={busy} onClick={onClose}>Отмена</button>
      <button id="confirm-delete" type="button" className="danger" disabled={busy} onClick={remove}>Удалить</button>
    </div>
  </div>;
}

export function Catalog({ active, data, refresh, openDemo }) {
  const [resource, setResource] = useState('components');
  const [filter, setFilter] = useState('');
  const [page, setPage] = useState(0);
  const [componentId, setComponentId] = useState(null);
  const [message, setMessage] = useState(null);
  const [loadingDemo, setLoadingDemo] = useState(false);
  const [editing, setEditing] = useState(null);
  const [deleting, setDeleting] = useState(null);
  const editor = useRef(null);
  const confirm = useRef(null);
  const dialogSequence = useRef(0);

  const index = useMemo(() => data && Object.fromEntries(resourceKeys.map(type =>
    [type, new Map(data[type].map(item => [item.id, item]))])), [data]);
  const { fields, singular } = resources[resource];
  const query = filter.trim().toLocaleLowerCase('ru');
  const items = (data?.[resource] ?? []).filter(item =>
    fields.some(field => String(fieldValue(index, item, field)).toLocaleLowerCase('ru').includes(query)));
  items.sort((a, b) => labeled(index, resource, a).localeCompare(labeled(index, resource, b), 'ru'));
  const pages = Math.ceil(items.length / pageSize);
  const currentPage = Math.min(page, Math.max(0, pages - 1));
  const component = resource === 'components' ? index?.components.get(componentId) : null;

  function selectResource(next) {
    setResource(next);
    setPage(0);
    setFilter('');
    setMessage(null);
  }

  function showEditor(type, item = null, defaults = {}) {
    setEditing({ key: ++dialogSequence.current, type, item, defaults });
    requestAnimationFrame(() => {
      const node = editor.current;
      node.showModal();
      node.querySelector('input, select, textarea')?.focus();
    });
  }

  function showDelete(type, item) {
    setDeleting({ key: ++dialogSequence.current, type, item, name: labeled(index, type, item) });
    requestAnimationFrame(() => {
      confirm.current.showModal();
      confirm.current.querySelector('#cancel-delete')?.focus();
    });
  }

  async function committed(text) {
    try {
      await refresh();
      setMessage({ text, tone: 'success' });
    } catch (failure) {
      setMessage({ text: text + ' Не удалось обновить список. ' + failure.message, tone: 'error' });
    }
  }

  async function loadDemo() {
    setLoadingDemo(true);
    setMessage(null);
    try {
      await api('demo-catalog', { method: 'POST' });
      await refresh();
      setMessage({ text: 'Демо-каталог готов к использованию.', tone: 'success', demo: true });
    } catch (failure) {
      setMessage({ text: 'Не удалось загрузить демо-каталог. ' + failure.message, tone: 'error' });
    } finally {
      setLoadingDemo(false);
    }
  }

  function openComponent(id) {
    setComponentId(id);
    requestAnimationFrame(() => document.getElementById('component-title')?.focus());
  }

  return <section id="catalog-view" aria-labelledby="catalog-title" hidden={!active}>
    <div className="page-heading">
      <div><h1 id="catalog-title" tabIndex={-1}>Каталог</h1>
        <p>Устройства, порты и правила, по которым система проверяет соединения.</p></div>
      <button id="load-demo" type="button" className="secondary" disabled={loadingDemo} onClick={loadDemo}>
        {loadingDemo ? 'Загрузка…' : 'Загрузить демо-набор'}
      </button>
    </div>
    <Notice id="catalog-message" tone={message?.tone} role="status">{message && <>
      {message.text}{message.demo && hasDemo(data) && <button type="button" className="inline-action" onClick={openDemo}>Открыть пример DP → HDMI</button>}
    </>}</Notice>
    <section className="panel catalog-panel" aria-label="Данные каталога">
      <nav className="catalog-nav" id="catalog-nav" aria-label="Типы данных">
        {Object.entries(resources).map(([key, descriptor]) =>
          <button key={key} type="button" data-resource={key} aria-pressed={resource === key}
            onClick={() => selectResource(key)}>{descriptor.title}</button>)}
      </nav>
      <div className="catalog-toolbar">
        <div className="field">
          <label className="sr-only" htmlFor="catalog-filter">Поиск в текущем разделе</label>
          <input id="catalog-filter" type="search" value={filter}
            placeholder={resource === 'components' ? 'Поиск по названию или категории' : 'Поиск в текущем разделе'}
            onChange={event => { setPage(0); setFilter(event.target.value); }} />
        </div>
        <button id="catalog-create" className="primary" type="button" disabled={!data}
          onClick={() => showEditor(resource)}>Добавить {singular}</button>
      </div>
      <div id="catalog-content" className="catalog-content">
        {!data ? <p className="empty">Загружаем каталог…</p> : items.length ? <table>
          <thead><tr>{fields.map(([key, name]) => <th key={key}>{name}</th>)}<th>Действия</th></tr></thead>
          <tbody>{items.slice(currentPage * pageSize, (currentPage + 1) * pageSize).map(item => {
            const name = labeled(index, resource, item);
            return <tr key={item.id} data-record-id={item.id}>
              {fields.map(field => <td key={field[0]}>{fieldValue(index, item, field)}</td>)}
              <td className="row-actions"><div className="row-actions-inner">
                {resource === 'components' && <button type="button" className="inline-action" aria-label={'Открыть: ' + item.name}
                  onClick={() => openComponent(item.id)}>Открыть</button>}
                <button type="button" className="inline-action" aria-label={'Изменить: ' + name}
                  onClick={() => showEditor(resource, item)}>Изменить</button>
                <button type="button" className="inline-action delete-link" aria-label={'Удалить: ' + name}
                  onClick={() => showDelete(resource, item)}>Удалить</button>
              </div></td>
            </tr>;
          })}</tbody>
        </table> : <p className="empty">{query ? 'Записи не найдены.' : 'В этом разделе пока нет записей.'}</p>}
      </div>
      <div id="catalog-pagination" className="pagination" hidden={!items.length}>
        <span id="page-status" aria-live="polite">{currentPage * pageSize + 1}–{Math.min((currentPage + 1) * pageSize, items.length)} из {items.length}</span>
        <div>
          <button id="previous-page" className="secondary compact" type="button" aria-label="Предыдущая страница"
            disabled={currentPage === 0} onClick={() => setPage(currentPage - 1)}>←</button>
          <button id="next-page" className="secondary compact" type="button" aria-label="Следующая страница"
            disabled={currentPage + 1 >= pages} onClick={() => setPage(currentPage + 1)}>→</button>
        </div>
      </div>
    </section>
    {component && <ComponentDetail component={component} data={data} index={index} openEditor={showEditor} close={() => {
      setComponentId(null);
      document.querySelector('[data-record-id="' + component.id + '"] button')?.focus();
    }} />}
    <Editor dialogRef={editor} editing={editing} index={index} onCommit={committed} onClose={() => editor.current.close()} />
    <DeleteDialog dialogRef={confirm} deleting={deleting} onCommit={committed} onClose={() => confirm.current.close()} />
  </section>;
}
