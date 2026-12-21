'use strict';

const $ = selector => document.querySelector(selector);
const date = $('#date'), start = $('#start'), end = $('#end');
const results = $('#results'), historyList = $('#history'), dialog = $('dialog');
const confirmButton = $('#confirm');
const rooms = {
  'A-101': [0, 6], 'A-102': [1, 4], 'B-201': [2, 10],
  'B-202': [3, 4], 'C-301': [4, 8], 'C-302': [5, 6]
};
const messages = {
  'a11f1154-001': 'Не указана бронь. Обновите список бронирований.',
  'a11f1154-002': 'Не указан участник. Проверьте тестовый профиль.',
  'a11f1154-003': 'Выберите комнату.',
  'a11f1154-004': 'Не указано название комнаты.',
  'a11f1154-005': 'Не указан код комнаты. Выберите комнату снова.',
  'a11f1154-006': 'Выберите интервал встречи.',
  'a11f1154-007': 'Укажите начало и конец встречи.',
  'a11f1154-008': 'Время окончания должно быть позже начала.',
  'a11f1154-009': 'Начало и конец встречи должны быть в один день.',
  'a11f1154-010': 'Не указан владелец брони.',
  'a11f1154-011': 'Не указано имя участника.',
  'a11f1154-012': 'Не указан статус комнаты.',
  'a11f1154-013': 'Комната больше не найдена. Выберите другую.',
  'a11f1154-014': 'Комната в архиве. Выберите другую.',
  'a11f1154-015': 'Участник не найден. Проверьте тестовый профиль.',
  'a11f1154-016': 'Это время уже занято. Выберите другую комнату или время.',
  'a11f1154-017': 'Расписание изменилось. Проверьте доступность и повторите бронирование.',
  'a11f1154-018': 'Не указана комната. Выберите её снова.',
  'a11f1154-019': 'Бронь не найдена. Проверьте обновлённый список.'
};

async function api(url, options) {
  let response;
  try {
    response = await fetch('/api/' + url, {cache: 'no-store', ...options});
  } catch {
    throw new Error('Нет связи с сервером. Проверьте подключение и повторите попытку.');
  }
  if (response.status === 204) return;
  const body = await response.json().catch(() => null);
  if (response.status === 422) {
    const error = new Error(messages[body?.code] || 'Не удалось выполнить действие. Проверьте данные.');
    error.code = body?.code;
    throw error;
  }
  if (!response.ok || !body) throw new Error(response.status === 400
    ? 'Проверьте дату и время встречи.' : 'Сервис временно недоступен. Попробуйте ещё раз.');
  return body;
}

const pad = n => String(n).padStart(2, '0');
const localDate = d => [d.getFullYear(), pad(d.getMonth()+1), pad(d.getDate())].join('-');
const readableDate = day => new Date(day + 'T12:00').toLocaleDateString('ru-RU',
  {day:'numeric', month:'long', year:'numeric'});
const intervalText = ({from, to}) => readableDate(from.slice(0,10)) + ' · ' + from.slice(11,16) + ' – ' + to.slice(11,16);
const chosen = () => ({from: date.value+'T'+start.value, to: date.value+'T'+end.value});
let requestId = 0, cancelled = false, toastTimer;

function el(tag, cls, text) {
  const node = document.createElement(tag);
  if (cls) node.className = cls;
  if (text !== undefined) node.textContent = text;
  return node;
}
function icon(name) {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  const use = document.createElementNS(svg.namespaceURI, 'use');
  use.setAttribute('href', '#'+name);
  svg.setAttribute('aria-hidden', 'true');
  svg.append(use);
  return svg;
}
function decorate(photo, code) {
  const [tile] = rooms[code] || [0];
  photo.style.setProperty('--x', tile % 2 ? '99%' : '1%');
  photo.style.setProperty('--y', ['.5%', '50%', '99.5%'][Math.floor(tile / 2)]);
}
function press(group, index) {
  document.querySelectorAll(group+' button').forEach((b,i) => b.setAttribute('aria-pressed', i === index));
}
function empty(container, title, detail, action, callback) {
  const box = el('div', 'empty');
  box.append(el('strong', '', title), el('p', '', detail));
  if (action) {
    const button = el('button', '', action);
    button.onclick = callback;
    box.append(button);
  }
  container.replaceChildren(box);
}
function report(container, error, retry) {
  empty(container, error.message, error.code ? 'Код ошибки: '+error.code : '', 'Повторить', retry);
  container.firstChild.setAttribute('role','alert');
}
function card(room, interval) {
  const button = el('button', 'card');
  button.setAttribute('aria-label','Забронировать: '+room.name+' · '+room.code);
  const photo = el('span','photo');
  decorate(photo, room.code);
  const info = el('span', 'info'), title = el('span'), meta = el('span','meta');
  if (rooms[room.code]) {
    const [, seats] = rooms[room.code];
    const capacity = el('span'), floor = el('span');
    capacity.append(icon('people'), seats+(seats === 4 ? ' места' : ' мест'));
    floor.append(icon('floor'), room.code.split('-')[1][0]+' этаж');
    meta.append(capacity, floor);
  } else meta.textContent = room.code;
  title.append(el('strong','',room.name), meta);
  const arrow = el('span','arrow');
  arrow.append(icon('arrow'));
  info.append(title, arrow);
  button.append(photo, el('span','code',room.code), info);
  button.onclick = () => review(room, interval);
  return button;
}
function displayDate() {
  const today = localDate(new Date());
  $('#day').textContent = date.value ? (today === date.value ? 'Сегодня, ' : '') +
    new Date(date.value+'T12:00').toLocaleDateString('ru-RU',
      {day:'numeric', month:'long', year:today.slice(0,4) === date.value.slice(0,4) ? undefined : 'numeric'}) : 'Выберите дату';
}
async function searchRooms() {
  const current = ++requestId;
  const interval = chosen();
  const count = $('#count');
  count.textContent = 'Ищем комнаты…';
  results.replaceChildren();
  if (!$('#filters').checkValidity()) {
    count.textContent = 'Укажите дату и время';
    return;
  }
  try {
    const data = await api('rooms?' + new URLSearchParams(interval));
    if (current !== requestId) return;
    count.replaceChildren('Свободные комнаты', el('span','',data.rooms.length));
    results.replaceChildren(...data.rooms.map(room => card(room, interval)));
    if (!data.rooms.length) empty(results,'Свободных комнат нет','Попробуйте другую дату или время.');
  } catch (error) {
    if (current !== requestId) return;
    count.textContent = 'Поиск комнат';
    report(results, error, searchRooms);
  }
}
function bookingRow(booking) {
  const row = el('article','row');
  const photo = el('div','photo'), summary = el('div');
  decorate(photo, booking.roomCode);
  summary.append(el('strong','',booking.roomName+' · '+booking.roomCode), el('p','meta',intervalText(booking)));
  row.append(photo, summary);
  if (booking.status === 'CONFIRMED') {
    const button = el('button','cancel','Отменить бронь');
    button.onclick = () => review({code:booking.roomCode,name:booking.roomName},booking,booking.bookingId);
    row.append(button);
  }
  return row;
}
async function showBookings() {
  const current = ++requestId;
  press('.tabs', +cancelled);
  historyList.textContent = 'Загружаем бронирования…';
  try {
    const data = await api('bookings');
    if (current !== requestId) return;
    const visible = data.bookings.filter(b => b.status === (cancelled ? 'CANCELLED' : 'CONFIRMED'));
    historyList.replaceChildren(...visible.map(bookingRow));
    if (!visible.length) empty(historyList, cancelled ? 'Нет отменённых бронирований' : 'Пока нет бронирований',
      cancelled ? 'Здесь появятся отменённые встречи.' : 'Найдите свободную комнату для встречи.',
      'Выбрать комнату', () => location.hash = 'rooms');
  } catch (error) {
    if (current === requestId) report(historyList, error, showBookings);
  }
}
function toast(message) {
  clearTimeout(toastTimer);
  $('#toast span').textContent = message;
  $('#toast').hidden = false;
  toastTimer = setTimeout(() => $('#toast').hidden = true, 3800);
}
function review(room, interval, id) {
  const warning = $('#warning');
  warning.textContent = '';
  decorate($('dialog .photo'),room.code);
  $('#dialog-title').textContent = id ? 'Отменить бронирование?' : 'Подтвердите бронирование';
  $('#summary').textContent = room.name+' · '+room.code;
  $('#details').textContent = intervalText(interval);
  confirmButton.classList.toggle('danger', !!id);
  confirmButton.textContent = id ? 'Отменить бронь' : 'Забронировать';
  confirmButton.hidden = false;
  confirmButton.onclick = async () => {
    const controls = dialog.querySelectorAll('button');
    controls.forEach(el => el.disabled = true);
    warning.textContent = '';
    try {
      if (id) {
        await api('bookings/'+id, {method:'DELETE'});
      } else {
        await api('bookings', {method:'POST', headers:{'Content-Type':'application/json'},
          body:JSON.stringify({roomCode:room.code,...interval})});
      }
      dialog.close();
      cancelled = false;
      if (id) showBookings();
      else location.hash = 'mine';
      toast(id ? 'Бронь отменена. Время снова свободно.' : 'Комната забронирована');
    } catch (error) {
      warning.textContent = error.message;
      if (error.code) {
        confirmButton.hidden = true;
        if (id) showBookings(); else searchRooms();
      }
    } finally {
      controls.forEach(el => el.disabled = false);
    }
  };
  dialog.showModal();
}
function navigate() {
  const mine = location.hash === '#mine';
  $('#rooms').hidden = mine;
  $('#mine').hidden = !mine;
  document.title = (mine ? 'Мои бронирования' : 'Переговорные')+' · Среда';
  document.querySelectorAll('nav a').forEach(a => {
    if (a.hash === (mine ? '#mine' : '#rooms')) a.setAttribute('aria-current','page');
    else a.removeAttribute('aria-current');
  });
  if (mine) showBookings(); else searchRooms();
  window.scrollTo(0,0);
}

const now = new Date();
const hour = now.getHours() >= 22 ? 9 : Math.max(9, now.getHours()+1);
if (now.getHours() >= 22) now.setDate(now.getDate()+1);
date.value = localDate(now);
start.value = pad(hour)+':00';
end.value = pad(hour+1)+':00';
displayDate();
$('#filters').onsubmit = event => {event.preventDefault(); searchRooms();};
$('#filters').oninput = () => {
  displayDate();
  ++requestId;
  results.replaceChildren();
  $('#count').textContent = 'Нажмите «Найти комнаты»';
};
$('.date-field').onclick = () => date.showPicker?.();
$('#back').onclick = () => dialog.close();
dialog.oncancel = e => { if (confirmButton.disabled) e.preventDefault(); };
document.querySelectorAll('.modes button').forEach((b,i) => b.onclick = () => {
  press('.modes',i);
  results.className = i ? 'rows' : 'grid';
});
document.querySelectorAll('.tabs button').forEach((b,i) => b.onclick = () => {
  cancelled = !!i;
  showBookings();
});
window.addEventListener('hashchange', navigate);
navigate();
