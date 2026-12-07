export const price = new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 2 });

export async function api(path, { method = 'GET', body, signal } = {}) {
  const options = { method, signal, headers: { Accept: 'application/json, application/problem+json' } };
  if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(body);
  }
  let response;
  try {
    response = await fetch('/api/' + path, options);
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new Error('Не удалось связаться с сервером. Попробуйте ещё раз.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new Error(problem.detail ?? 'Сервер не смог выполнить запрос.', { cause: problem.code ?? response.status });
  }
  if (response.status !== 204) return response.json();
}

export async function readCollection(resource) {
  const items = [];
  let page = 0;
  let result;
  do {
    result = await api(resource + '?' + new URLSearchParams({ page, size: 100 }));
    items.push(...result.items);
    page += 1;
  } while (page < result.totalPages);
  return items;
}

export function sortByLabel(entries) {
  return entries.sort((a, b) => a[1].localeCompare(b[1], 'ru'));
}
