import { useCallback, useEffect, useRef, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { readCollection } from './api.js';
import { Catalog, resourceKeys } from './Catalog.jsx';
import { Search } from './Search.jsx';
import { Notice } from './ui.jsx';
import './styles.css';

function getSection() {
  return location.hash === '#catalog' ? 'catalog' : 'search';
}

function App() {
  const [section, setSection] = useState(getSection);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [demoRequest, setDemoRequest] = useState(0);
  const revision = useRef(0);

  const refresh = useCallback(async () => {
    const current = ++revision.current;
    const entries = await Promise.all(resourceKeys.map(async key => [key, await readCollection(key)]));
    if (current === revision.current) {
      setData(Object.fromEntries(entries));
      setError('');
    }
  }, []);

  async function load() {
    try {
      await refresh();
    } catch (failure) {
      setError('Не удалось загрузить каталог. ' + failure.message);
    }
  }

  useEffect(() => {
    void load();
  }, []);

  useEffect(() => {
    const change = () => setSection(getSection());
    window.addEventListener('hashchange', change);
    return () => window.removeEventListener('hashchange', change);
  }, []);

  useEffect(() => {
    document.title = (section === 'search' ? 'Подбор соединения' : 'Каталог') + ' · Сопряжение';
  }, [section]);

  function openSection(next) {
    setSection(next);
    location.hash = next;
    requestAnimationFrame(() => document.getElementById(next + '-title')?.focus());
  }

  return <>
    <a className="skip-link" href="#main" onClick={event => {
      event.preventDefault();
      document.getElementById('main').focus();
    }}>К содержанию</a>
    <header className="topbar">
      <div className="topbar-inner">
        <a className="brand" href="#search" onClick={() => openSection('search')}>
          <span className="brand-mark" aria-hidden="true"><i /><i /><i /></span><span>Сопряжение</span>
        </a>
        <nav className="main-nav" aria-label="Основная навигация">
          <a id="nav-search" href="#search" aria-current={section === 'search' ? 'page' : undefined}
            onClick={() => openSection('search')}>Подбор</a>
          <a id="nav-catalog" href="#catalog" aria-current={section === 'catalog' ? 'page' : undefined}
            onClick={() => openSection('catalog')}>Каталог</a>
        </nav>
        <a className="api-link" href="/swagger-ui.html">Swagger API <span aria-hidden="true">↗</span></a>
      </div>
    </header>
    <main id="main" className="workspace" tabIndex={-1}>
      <Notice id="app-message" tone="error" role="status">{error && <>
        {error} <button type="button" className="inline-action" onClick={load}>Повторить</button>
      </>}</Notice>
      <Search active={section === 'search'} data={data} demoRequest={demoRequest}
        goCatalog={() => openSection('catalog')} />
      <Catalog active={section === 'catalog'} data={data} refresh={refresh} openDemo={() => {
        openSection('search');
        setDemoRequest(value => value + 1);
      }} />
    </main>
  </>;
}

createRoot(document.getElementById('root')).render(<App />);
