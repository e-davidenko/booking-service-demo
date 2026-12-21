const api = '/api/admin/incidents';
const search = document.querySelector('#incident-search');
const input = document.querySelector('#booking-id');
const refresh = document.querySelector('#refresh-incidents');
const list = document.querySelector('#incident-list');
const status = document.querySelector('#incident-status');
const error = document.querySelector('#incident-error');
const pages = document.querySelector('#incident-pages');
const previous = document.querySelector('#previous-page');
const next = document.querySelector('#next-page');
const template = document.querySelector('#incident-card');
const handleDialog = document.querySelector('#handle-dialog');
const handleRoom = document.querySelector('#handle-room');
const dateFormat = new Intl.DateTimeFormat('ru', {dateStyle: 'medium', timeStyle: 'medium'});
const openTab = document.querySelector('#open-incidents');
const handledTab = document.querySelector('#handled-incidents');
let handled = false;
let page = 0;
let bookingId = '';
let selectedIncident = null;

function setBusy(busy) {
  search.querySelectorAll('button').forEach(button => button.disabled = busy);
  list.querySelectorAll('button').forEach(button => button.disabled = busy);
  list.setAttribute('aria-busy', String(busy));
  openTab.disabled = busy;
  handledTab.disabled = busy;
  previous.disabled = busy || page === 0;
  next.disabled = busy;
}

function render(incident) {
  const card = template.content.cloneNode(true);
  const fields = {
    ...incident,
    bookingStatus: incident.bookingStatus === 'CANCELLED' ? 'Бронирование отменено' : 'Бронирование подтверждено',
    incidentAt: dateFormat.format(new Date(incident.incidentAt)),
    handledAt: incident.handledAt ? dateFormat.format(new Date(incident.handledAt)) : '',
    lastError: incident.lastError || 'Текст ошибки отсутствует'
  };
  card.querySelectorAll('[data-field]').forEach(element => {
    element.textContent = fields[element.dataset.field];
  });
  card.querySelector('[data-handled]').hidden = !incident.handledAt;
  card.querySelector('.incident-actions').hidden = Boolean(incident.handledAt);
  card.querySelector('[data-action="retry"]').addEventListener('click', () => act(incident, 'retry'));
  card.querySelector('[data-action="handle"]').addEventListener('click', () => {
    selectedIncident = incident;
    handleRoom.textContent = incident.roomName;
    handleDialog.returnValue = '';
    handleDialog.showModal();
  });
  return card;
}

async function load(message = '') {
  setBusy(true);
  pages.hidden = true;
  list.replaceChildren();
  status.textContent = message || 'Загружаем инциденты…';
  error.textContent = '';
  try {
    let result;
    do {
      const params = new URLSearchParams({page, handled});
      if (bookingId) params.set('bookingId', bookingId);
      const response = await fetch(api + '?' + params, {cache: 'no-store'});
      if (!response.ok) throw new Error();
      result = await response.json();
      if (result.items.length || page === 0) break;
      page = 0;
    } while (true);

    list.replaceChildren(...result.items.map(render));
    const empty = handled ? 'Инцидентов, обработанных вручную, не найдено.' : 'Открытых инцидентов не найдено.';
    status.textContent = message || (result.items.length ? '' : empty);
    document.querySelector('#page-number').textContent = 'Страница ' + (page + 1);
    pages.hidden = page === 0 && !result.hasNext;
    setBusy(false);
    next.disabled = !result.hasNext;
  } catch {
    status.textContent = message;
    error.textContent = 'Не удалось загрузить инциденты. Нажмите «Обновить», чтобы попробовать снова.';
    setBusy(false);
  }
}

async function act(incident, action) {
  setBusy(true);
  error.textContent = '';
  try {
    const response = await fetch(api + '/' + incident.id + '/' + action, {
      method: 'POST',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({incidentAt: incident.incidentAt})
    });
    if (response.status === 409) {
      await load('Инцидент уже изменился. Список обновлён.');
      return;
    }
    if (!response.ok) throw new Error();
    await load(action === 'handle'
      ? 'Инцидент отмечен как обработанный вручную.'
      : 'Уведомление поставлено в очередь на повторную доставку.');
  } catch {
    await load();
    error.textContent = 'Не удалось подтвердить изменение статуса. Проверьте обновлённый список.';
  }
}

function showIncidents(showHandled) {
  handled = showHandled;
  openTab.setAttribute('aria-pressed', String(!handled));
  handledTab.setAttribute('aria-pressed', String(handled));
  page = 0;
  load();
}

handleDialog.addEventListener('close', () => {
  const incident = selectedIncident;
  selectedIncident = null;
  if (handleDialog.returnValue === 'handle' && incident) act(incident, 'handle');
});

openTab.addEventListener('click', () => showIncidents(false));
handledTab.addEventListener('click', () => showIncidents(true));
search.addEventListener('submit', event => {
  event.preventDefault();
  bookingId = input.value;
  page = 0;
  load();
});
refresh.addEventListener('click', () => load());
previous.addEventListener('click', () => { page--; load(); });
next.addEventListener('click', () => { page++; load(); });
load();
