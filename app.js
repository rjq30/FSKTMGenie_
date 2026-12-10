const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => document.querySelectorAll(selector);
const formBody = (form) => new URLSearchParams(new FormData(form));
let currentUser = null;
let selectedLoginRole = 'STUDENT';
let loadedServices = [];

async function api(path, options = {}) {
  let response;
  try {
    response = await fetch(path, { credentials: 'same-origin', ...options });
  } catch (error) {
    if (error.name === 'AbortError' || error.name === 'TimeoutError') throw new Error('The photo upload timed out. Restart the Java web app and try again.');
    throw new Error('Cannot reach the Java server. Run Main with the --web argument, then open http://localhost:8080. Do not open index.html directly.');
  }
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(body.error || body.message || 'Request failed');
  return body;
}

function showMessage(form, message, isError = false) {
  const target = form.querySelector('.form-message');
  if (!target) return;
  target.textContent = message;
  target.classList.toggle('error-message', isError);
}

function switchAuth(mode) {
  $('#login-form').classList.toggle('hidden', mode !== 'login');
  $('#register-form').classList.toggle('hidden', mode !== 'register');
  $$('[data-auth-tab]').forEach((button) => {
    const active = button.dataset.authTab === mode;
    button.classList.toggle('active', active);
    button.setAttribute('aria-selected', String(active));
  });
}

$$('[data-auth-tab]').forEach((button) => button.addEventListener('click', () => switchAuth(button.dataset.authTab)));
$$('[data-login-role]').forEach((button) => button.addEventListener('click', () => {
  selectedLoginRole = button.dataset.loginRole;
  $$('[data-login-role]').forEach((choice) => {
    const selected = choice.dataset.loginRole === selectedLoginRole;
    choice.classList.toggle('active', selected);
    choice.setAttribute('aria-pressed', String(selected));
  });
  $('#login-role-note').textContent = selectedLoginRole === 'ADMIN'
    ? 'Use the administrator account created by your project team.'
    : 'Sign in with your student account.';
  $('#login-identifier-label').textContent = selectedLoginRole === 'ADMIN' ? 'Admin ID or email' : 'Student ID or email';
}));
$$('.password-toggle').forEach((button) => button.addEventListener('click', () => {
  const input = button.parentElement.querySelector('input');
  input.type = input.type === 'password' ? 'text' : 'password';
  button.textContent = input.type === 'password' ? 'Show' : 'Hide';
}));

$('#register-form').addEventListener('submit', async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  try {
    const result = await api('/api/register', { method: 'POST', body: formBody(form) });
    form.reset();
    switchAuth('login');
    showMessage($('#login-form'), result.message);
  } catch (error) {
    showMessage(form, error.message, true);
  }
});

$('#login-form').addEventListener('submit', async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  try {
    const result = await api('/api/login', { method: 'POST', body: formBody(form) });
    if (selectedLoginRole === 'ADMIN' && result.role !== 'ADMIN') {
      await api('/api/logout', { method: 'POST' });
      throw new Error('This account does not have administrator access. Use the project administrator account.');
    }
    form.reset();
    await loadDashboard(true);
  } catch (error) {
    showMessage(form, error.message, true);
  }
});

function showPage(page, updateAddress = true) {
  if (!currentUser || currentUser.role === 'ADMIN') return;
  if (page.startsWith('service/')) {
    const serviceId = decodeURIComponent(page.slice('service/'.length));
    const service = loadedServices.find((item) => item.id === serviceId);
    if (service) {
      renderServiceDetails(service);
      $$('.app-page').forEach((section) => section.classList.toggle('hidden', section.id !== 'page-service-detail'));
      $$('[data-route]').forEach((link) => link.classList.toggle('active', link.dataset.route === 'services'));
      $('.page-nav').classList.remove('open');
      $('.menu-toggle').setAttribute('aria-expanded', 'false');
      const detailHash = `#service/${encodeURIComponent(service.id)}`;
      if (updateAddress && location.hash !== detailHash) history.replaceState(null, '', detailHash);
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }
    page = 'services';
  }
  const allowed = ['dashboard', 'services', 'timetable', 'announcements', 'feedback', 'resources', 'assistant'];
  if (!allowed.includes(page)) page = 'dashboard';
  $$('.app-page').forEach((section) => section.classList.toggle('hidden', section.id !== `page-${page}`));
  $$('[data-route]').forEach((link) => link.classList.toggle('active', link.dataset.route === page));
  $('.page-nav').classList.remove('open');
  $('.menu-toggle').setAttribute('aria-expanded', 'false');
  if (updateAddress && location.hash !== `#${page}`) history.replaceState(null, '', `#${page}`);
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function showAdminPage(page, updateAddress = true) {
  if (!currentUser || currentUser.role !== 'ADMIN') return;
  const allowed = ['overview', 'services', 'announcements', 'feedback'];
  if (!allowed.includes(page)) page = 'overview';
  $$('.admin-page').forEach((section) => section.classList.toggle('hidden', section.id !== `admin-page-${page}`));
  $$('[data-admin-route]').forEach((link) => link.classList.toggle('active', link.dataset.adminRoute === page));
  $('#admin-nav').classList.remove('open');
  $('#admin-menu-toggle').setAttribute('aria-expanded', 'false');
  if (updateAddress && location.hash !== `#admin-${page}`) history.replaceState(null, '', `#admin-${page}`);
  if (page === 'services') loadServices();
  if (page === 'announcements') loadAnnouncements();
  if (page === 'feedback') loadAdminFeedback();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

$$('[data-route]').forEach((link) => link.addEventListener('click', (event) => {
  event.preventDefault();
  showPage(link.dataset.route);
}));
$$('[data-admin-route]').forEach((link) => link.addEventListener('click', (event) => {
  event.preventDefault();
  showAdminPage(link.dataset.adminRoute);
}));

async function loadDashboard(afterLogin = false) {
  try {
    currentUser = await api('/api/me');
    $('#auth-screen').classList.add('hidden');
    if (currentUser.role === 'ADMIN') {
      $('#app-shell').classList.add('hidden');
      $('#admin-shell').classList.remove('hidden');
      $('#admin-welcome-title').textContent = `Welcome, ${currentUser.fullName}`;
      const requested = afterLogin ? 'overview' : location.hash.replace(/^#admin-/, '');
      showAdminPage(requested || 'overview', true);
      return;
    }
    $('#admin-shell').classList.add('hidden');
    $('#app-shell').classList.remove('hidden');
    $('#welcome-title').textContent = `Welcome back, ${currentUser.fullName}!`;
    $('#profile-info').textContent = `${currentUser.fullName} | ${currentUser.studentId} | ${currentUser.email}`;
    await Promise.all([loadTimetable(), loadAnnouncements(), loadServices()]);
    const requested = afterLogin ? 'dashboard' : location.hash.slice(1);
    showPage(requested || 'dashboard', true);
  } catch {
    currentUser = null;
    $('#app-shell').classList.add('hidden');
    $('#admin-shell').classList.add('hidden');
    $('#auth-screen').classList.remove('hidden');
    if (location.hash !== '#login') history.replaceState(null, '', '#login');
  }
}

async function logout() {
  try {
    await api('/api/logout', { method: 'POST' });
    currentUser = null;
    $('#app-shell').classList.add('hidden');
    $('#admin-shell').classList.add('hidden');
    $('#auth-screen').classList.remove('hidden');
    history.replaceState(null, '', '#login');
    switchAuth('login');
    selectedLoginRole = 'STUDENT';
    $$('[data-login-role]').forEach((button) => {
      const selected = button.dataset.loginRole === selectedLoginRole;
      button.classList.toggle('active', selected);
      button.setAttribute('aria-pressed', String(selected));
    });
    $('#login-role-note').textContent = 'Sign in with your student account.';
    $('#login-identifier-label').textContent = 'Student ID or email';
  } catch (error) {
    alert(error.message);
  }
}
$('#logout-button').addEventListener('click', logout);
$('#admin-logout-button').addEventListener('click', logout);
function renderServices(items) {
  const targets = [
    { list: $('#service-list'), count: $('#service-result-count'), management: false },
    { list: $('#admin-service-list'), count: $('#admin-service-count'), management: true }
  ].filter((target) => target.list && target.count);
  for (const target of targets) {
    target.list.replaceChildren();
    target.count.textContent = `${items.length} ${items.length === 1 ? 'service' : 'services'}`;
    if (!items.length) {
      const message = document.createElement('p');
      message.className = 'empty-state';
      message.textContent = target.management
        ? 'No campus service records have been added yet.'
        : ($('#service-search').value.trim()
          ? 'No verified service records match this search. Try another term or ask the project administrator to add verified service records.'
          : 'No verified campus service records have been added yet. The project administrator must add verified records before search can return results.');
      target.list.append(message);
      continue;
    }
    for (const item of items) {
      if (!target.management) {
        const tile = document.createElement('button'); tile.type = 'button'; tile.className = 'service-tile';
        tile.setAttribute('aria-label', `View details for ${item.name}`);
        if (item.imagePath && item.imagePath.startsWith('assets/images/')) {
          const image = document.createElement('img'); image.className = 'service-tile-image'; image.src = item.imagePath; image.alt = ''; image.loading = 'lazy';
          tile.append(image);
        } else {
          const placeholder = document.createElement('span'); placeholder.className = 'service-tile-placeholder'; placeholder.setAttribute('aria-hidden', 'true');
          tile.append(placeholder);
        }
        const overlay = document.createElement('span'); overlay.className = 'service-tile-overlay';
        const name = document.createElement('strong'); name.className = 'service-tile-name'; name.textContent = item.name;
        const category = document.createElement('span'); category.className = 'service-tile-category'; category.textContent = item.category;
        overlay.append(category, name); tile.append(overlay);
        tile.addEventListener('click', () => showPage(`service/${encodeURIComponent(item.id)}`));
        target.list.append(tile);
        continue;
      }
      const card = document.createElement('article');
      card.className = 'service-card';
      const tag = document.createElement('span'); tag.className = 'tag'; tag.textContent = item.category;
      const title = document.createElement('h2'); title.textContent = item.name;
      const description = document.createElement('p'); description.textContent = item.description;
      const location = document.createElement('small');
      location.textContent = [item.block, item.floor && `Floor ${item.floor}`].filter(Boolean).join(' | ') || 'Location details not provided';
      const details = document.createElement('details');
      const summary = document.createElement('summary'); summary.textContent = 'View details'; details.append(summary);
      for (const [label, value] of [['Hours', item.hours], ['Operating day', item.contact], ['Notes', item.notes]]) {
        if (!value) continue;
        const line = document.createElement('p'); line.textContent = `${label}: ${value}`; details.append(line);
      }
      if (item.imagePath && item.imagePath.startsWith('assets/images/')) {
        const image = document.createElement('img'); image.src = item.imagePath; image.alt = item.name; image.loading = 'lazy'; details.append(image);
      }
      card.append(tag, title, description, location, details);
      if (target.management) {
        const edit = document.createElement('button'); edit.className = 'small-button'; edit.textContent = 'Edit';
        edit.addEventListener('click', () => {
          const form = $('#service-form');
          form.reset();
          $('#service-image-file').value = '';
          $('#service-image-preview').replaceChildren();
          for (const key of ['name', 'category', 'description', 'block', 'floor', 'hours', 'contact', 'imagePath', 'notes']) form.elements[key].value = item[key] || '';
          form.elements.id.value = item.id;
          showAdminPage('services');
          form.scrollIntoView({ behavior: 'smooth' });
        });
        const remove = document.createElement('button'); remove.className = 'delete-entry'; remove.textContent = 'Delete';
        remove.addEventListener('click', async () => {
          if (!window.confirm(`Delete the service “${item.name}”? This cannot be undone.`)) return;
          try { await api('/api/admin/services/delete', { method: 'POST', body: new URLSearchParams({ id: item.id }) }); await loadServices(); }
          catch (error) { showMessage($('#service-form'), error.message, true); }
        });
        card.append(edit, remove);
      }
      target.list.append(card);
    }
  }
}
async function loadServices() {
  try {
    const isAdmin = currentUser && currentUser.role === 'ADMIN';
    const params = new URLSearchParams({ q: isAdmin ? '' : $('#service-search').value, category: isAdmin ? '' : $('#service-category').value });
    const data = await api(`/api/services?${params}`);
    loadedServices = data.services;
    renderServices(data.services);
    const select = $('#service-category');
    const selected = select.value;
    const categories = [...new Set(data.services.map((service) => service.category))];
    select.replaceChildren(new Option('All categories', ''));
    categories.forEach((category) => select.add(new Option(category, category)));
    select.value = selected;
  } catch (error) {
    $('#service-result-count').textContent = 'Unavailable';
    $('#service-list').textContent = error.message;
    $('#admin-service-count').textContent = 'Unavailable';
    $('#admin-service-list').textContent = error.message;
  }
}

$('#service-search').addEventListener('input', loadServices);
$('#service-category').addEventListener('change', loadServices);
$('#service-search-form').addEventListener('submit', (event) => { event.preventDefault(); loadServices(); });
$('#service-detail-back').addEventListener('click', () => showPage('services'));

function renderServiceDetails(item) {
  const box = $('#service-detail-content'); box.replaceChildren();
  if (item.imagePath && item.imagePath.startsWith('assets/images/')) {
    const image = document.createElement('img'); image.className = 'service-detail-image'; image.src = item.imagePath; image.alt = item.name;
    box.append(image);
  }
  const category = document.createElement('p'); category.className = 'eyebrow'; category.textContent = item.category || 'CAMPUS SERVICE';
  const title = document.createElement('h1'); title.textContent = item.name;
  const description = document.createElement('p'); description.className = 'service-detail-description'; description.textContent = item.description;
  box.append(category, title, description);
  const details = document.createElement('dl'); details.className = 'service-detail-fields';
  for (const [label, value] of [
    ['Category', item.category], ['Location', [item.block, item.floor && `Floor ${item.floor}`].filter(Boolean).join(' | ')],
    ['Opening hours', item.hours], ['Operating day', item.contact], ['Additional information', item.notes]
  ]) {
    if (!value) continue;
    const row = document.createElement('div'); row.className = 'service-detail-field';
    const name = document.createElement('dt'); name.textContent = label;
    const detail = document.createElement('dd'); detail.textContent = value;
    row.append(name, detail); details.append(row);
  }
  if (!details.childElementCount) {
    const note = document.createElement('p'); note.className = 'empty-state'; note.textContent = 'No additional details have been provided for this service yet.';
    box.append(note);
  }
  box.append(details);
}

function renderAnnouncementList(items, box, management) {
  if (!box) return;
  box.replaceChildren();
  const count = management ? $('#admin-announcement-count') : null;
  if (count) count.textContent = `${items.length} ${items.length === 1 ? 'announcement' : 'announcements'}`;
  if (!items.length) {
    const message = document.createElement('p');
    message.className = 'empty-state';
    message.textContent = 'No announcements have been published.';
    box.append(message);
    return;
  }
  for (const announcement of items) {
    const row = document.createElement('article'); row.className = 'list-item';
    const title = document.createElement('h2'); title.textContent = announcement.title;
    const meta = document.createElement('small'); meta.textContent = `${announcement.date} | ${announcement.category}`;
    const content = document.createElement('p'); content.textContent = announcement.content;
    row.append(title, meta, content);
    if (management && currentUser.role === 'ADMIN') {
      const edit = document.createElement('button'); edit.className = 'small-button'; edit.textContent = 'Edit';
      edit.addEventListener('click', () => {
        const form = $('#announcement-form');
        for (const key of ['title', 'content', 'category', 'courseCode']) form.elements[key].value = announcement[key] || '';
        form.elements.id.value = announcement.id;
        showAdminPage('announcements');
        form.scrollIntoView({ behavior: 'smooth' });
      });
      const remove = document.createElement('button'); remove.className = 'delete-entry'; remove.textContent = 'Delete';
      remove.addEventListener('click', async () => {
        if (!window.confirm(`Delete the announcement “${announcement.title}”? This cannot be undone.`)) return;
        try { await api('/api/admin/announcements/delete', { method: 'POST', body: new URLSearchParams({ id: announcement.id }) }); await loadAnnouncements(); }
        catch (error) { alert(error.message); }
      });
      row.prepend(edit, remove);
    }
    box.append(row);
  }
}

async function loadAnnouncements() {
  try {
    const isAdmin = currentUser && currentUser.role === 'ADMIN';
    const params = new URLSearchParams({ title: isAdmin ? '' : $('#announcement-search').value, category: isAdmin ? '' : $('#announcement-category').value, course: isAdmin ? '' : $('#announcement-course').value });
    const data = await api(`/api/announcements?${params}`);
    renderDashboardAnnouncements(data.announcements);
    renderAnnouncementList(data.announcements, $('#announcement-list'), false);
    renderAnnouncementList(data.announcements, $('#admin-announcement-list'), true);
  } catch (error) {
    $('#dashboard-announcements').textContent = error.message;
    $('#announcement-list').textContent = error.message;
    $('#admin-announcement-list').textContent = error.message;
    $('#admin-announcement-count').textContent = 'Unavailable';
  }
}

function renderDashboardAnnouncements(items) {
  const box = $('#dashboard-announcements');
  if (!box) return;
  box.replaceChildren();
  if (!items.length) {
    const empty = document.createElement('p');
    empty.className = 'empty-state';
    empty.textContent = 'No announcements have been published yet.';
    box.append(empty);
    return;
  }
  for (const item of items.slice(0, 4)) {
    const entry = document.createElement('article');
    entry.className = 'dashboard-announcement-item';
    const title = document.createElement('strong'); title.textContent = item.title;
    const meta = document.createElement('small'); meta.textContent = `${item.date} · ${item.category}`;
    const content = document.createElement('p'); content.textContent = item.content;
    entry.append(title, meta, content);
    box.append(entry);
  }
}
for (const id of ['announcement-search', 'announcement-category', 'announcement-course']) {
  $(`#${id}`).addEventListener(id === 'announcement-search' ? 'input' : 'change', loadAnnouncements);
}

function renderDashboardTimetable() {
  const source = $('#timetable-list');
  const target = $('#dashboard-timetable-preview');
  if (!source || !target) return;
  target.replaceChildren(...Array.from(source.childNodes, (node) => node.cloneNode(true)));
  target.querySelectorAll('.calendar-event-actions').forEach((actions) => actions.remove());
  $('#dashboard-timetable-range').textContent = $('#timetable-range').textContent;
}

async function loadTimetable() {
  const box = $('#timetable-list');
  try {
    const data = await api('/api/timetable');
    box.replaceChildren();
    const entries = data.entries;
    if (!entries.length) {
      box.innerHTML = '<p class="empty-state">No classes saved yet. Add a class to see it in your weekly timetable.</p>';
      $('#timetable-range').textContent = '08:00 – 20:00';
      renderDashboardTimetable();
      return;
    }
    const days = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
    const parseTime = (value) => { const [hour, minute] = value.split(':').map(Number); return hour * 60 + minute; };
    let rangeStart = 8 * 60;
    let rangeEnd = 20 * 60;
    for (const item of entries) {
      rangeStart = Math.min(rangeStart, Math.floor(parseTime(item.startTime) / 60) * 60);
      rangeEnd = Math.max(rangeEnd, Math.ceil(parseTime(item.endTime) / 60) * 60);
    }
    $('#timetable-range').textContent = `${formatTime(rangeStart)} – ${formatTime(rangeEnd)}`;
    const slotMinutes = 30;
    const slotCount = Math.ceil((rangeEnd - rangeStart) / slotMinutes);
    const today = new Date().toLocaleDateString('en-US', { weekday: 'long' }).toUpperCase();
    const grid = document.createElement('div');
    grid.className = 'weekly-calendar';
    grid.style.gridTemplateColumns = '76px repeat(7, minmax(118px, 1fr))';
    grid.style.gridTemplateRows = `46px repeat(${slotCount}, 40px)`;
    const corner = document.createElement('div');
    corner.className = 'calendar-corner'; corner.textContent = 'TIME';
    corner.style.gridColumn = '1'; corner.style.gridRow = '1'; grid.append(corner);
    days.forEach((day, index) => {
      const header = document.createElement('div');
      header.className = `calendar-day${day === today ? ' today' : ''}`;
      header.textContent = day.charAt(0) + day.slice(1).toLowerCase();
      header.style.gridColumn = String(index + 2); header.style.gridRow = '1'; grid.append(header);
    });
    for (let slot = 0; slot < slotCount; slot++) {
      const minute = rangeStart + slot * slotMinutes;
      if (minute % 60 === 0) {
        const label = document.createElement('div');
        label.className = 'calendar-time'; label.textContent = formatTime(minute);
        label.style.gridColumn = '1'; label.style.gridRow = String(slot + 2); grid.append(label);
      }
      for (let day = 0; day < days.length; day++) {
        const cell = document.createElement('div');
        cell.className = `calendar-cell${day % 2 ? ' alternate-day' : ''}`;
        cell.style.gridColumn = String(day + 2); cell.style.gridRow = String(slot + 2); grid.append(cell);
      }
    }
    for (const item of entries) {
      const dayIndex = days.indexOf((item.day || '').toUpperCase());
      if (dayIndex < 0) continue;
      const startSlot = Math.max(0, Math.floor((parseTime(item.startTime) - rangeStart) / slotMinutes));
      const endSlot = Math.min(slotCount, Math.max(startSlot + 1, Math.ceil((parseTime(item.endTime) - rangeStart) / slotMinutes)));
      const event = document.createElement('article');
      event.className = `calendar-event${endSlot - startSlot < 2 ? ' compact' : ''}`;
      event.style.gridColumn = String(dayIndex + 2);
      event.style.gridRow = `${startSlot + 2} / ${endSlot + 2}`;
      const title = document.createElement('strong'); title.className = 'calendar-event-title'; title.textContent = item.courseName;
      const code = document.createElement('span'); code.className = 'calendar-event-code'; code.textContent = item.courseCode;
      const time = document.createElement('span'); time.className = 'calendar-event-time'; time.textContent = `${item.startTime}–${item.endTime}`;
      const venue = document.createElement('span'); venue.className = 'calendar-event-venue'; venue.textContent = item.venue;
      event.title = `${item.courseName} (${item.courseCode}) · ${item.startTime}–${item.endTime} · ${item.venue}${item.lecturer ? ` · ${item.lecturer}` : ''}`;
      const actions = document.createElement('div'); actions.className = 'calendar-event-actions';
      const edit = document.createElement('button'); edit.type = 'button'; edit.textContent = 'Edit'; edit.setAttribute('aria-label', `Edit ${item.courseName}`);
      edit.addEventListener('click', () => {
        openClassForm(item);
      });
      const remove = document.createElement('button'); remove.type = 'button'; remove.textContent = 'Delete'; remove.setAttribute('aria-label', `Delete ${item.courseName}`);
      remove.addEventListener('click', async () => {
        if (!window.confirm(`Delete ${item.courseName} from your timetable? This cannot be undone.`)) return;
        try {
          await api('/api/timetable/delete', { method: 'POST', body: new URLSearchParams({ id: item.id }) });
          if ($('#class-form').elements.entryId.value === item.id) closeClassForm();
          await loadTimetable();
        }
        catch (error) { alert(error.message); }
      });
      actions.append(edit, remove); event.append(title, code, time, venue, actions); grid.append(event);
    }
    box.append(grid);
    renderDashboardTimetable();
  } catch (error) { box.textContent = error.message; renderDashboardTimetable(); }
}

function formatTime(minutes) {
  return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;
}
function openClassForm(entry = null) {
  const form = $('#class-form');
  form.reset();
  form.elements.entryId.value = '';
  showMessage(form, '');
  const submit = form.querySelector('button[type="submit"]');
  if (entry) {
    form.elements.entryId.value = entry.id;
    for (const key of ['courseName', 'courseCode', 'day', 'startTime', 'endTime', 'venue', 'lecturer']) form.elements[key].value = entry[key] || '';
    $('#class-form-title').textContent = 'Edit class';
    submit.textContent = 'Update class';
    $('#toggle-class-form').textContent = 'Cancel editing';
  } else {
    $('#class-form-title').textContent = 'Add a class';
    submit.textContent = 'Save class';
    $('#toggle-class-form').textContent = 'Close form';
  }
  $('#cancel-class-edit').classList.remove('hidden');
  form.classList.remove('hidden');
  form.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function closeClassForm() {
  const form = $('#class-form');
  form.reset();
  form.elements.entryId.value = '';
  $('#class-form-title').textContent = 'Add a class';
  form.querySelector('button[type="submit"]').textContent = 'Save class';
  $('#toggle-class-form').textContent = '+ Add class';
  $('#cancel-class-edit').classList.add('hidden');
  form.classList.add('hidden');
  showMessage(form, '');
}

$('#toggle-class-form').addEventListener('click', () => {
  if ($('#class-form').classList.contains('hidden')) openClassForm();
  else closeClassForm();
});
$('#cancel-class-edit').addEventListener('click', closeClassForm);
$('#class-form').addEventListener('submit', async (event) => {
  event.preventDefault(); const form = event.currentTarget;
  if (!form.reportValidity()) return;
  const submit = form.querySelector('button[type="submit"]');
  submit.disabled = true;
  try {
    const result = await api('/api/timetable', { method: 'POST', body: formBody(form) });
    closeClassForm();
    await loadTimetable();
  } catch (error) { showMessage(form, error.message, true); }
  finally { submit.disabled = false; }
});

$('#feedback-form').addEventListener('submit', async (event) => {
  event.preventDefault(); const form = event.currentTarget;
  try { const result = await api('/api/feedback', { method: 'POST', body: formBody(form) }); showMessage(form, result.message); form.reset(); }
  catch (error) { showMessage(form, error.message, true); }
});

$('#announcement-form').addEventListener('submit', async (event) => {
  event.preventDefault(); const form = event.currentTarget;
  try { const result = await api('/api/admin/announcements', { method: 'POST', body: formBody(form) }); showMessage(form, result.message); form.reset(); await loadAnnouncements(); }
  catch (error) { showMessage(form, error.message, true); }
});

$('#service-form').addEventListener('submit', async (event) => {
  event.preventDefault(); const form = event.currentTarget;
  try { const result = await api('/api/admin/services', { method: 'POST', body: formBody(form) }); showMessage(form, result.message); form.reset(); $('#service-image-file').value = ''; $('#service-image-preview').replaceChildren(); await loadServices(); }
  catch (error) { showMessage(form, error.message, true); }
});

$('#new-service-button').addEventListener('click', () => {
  const form = $('#service-form');
  form.reset();
  $('#service-image-file').value = '';
  $('#service-image-preview').replaceChildren();
  showMessage(form, 'Ready to add a new service.');
  form.elements.name.focus();
});

$('#service-image-file').addEventListener('change', async (event) => {
  const form = $('#service-form'); const file = event.currentTarget.files[0];
  const preview = $('#service-image-preview'); preview.replaceChildren();
  if (!file) return;
  if (!form.reportValidity()) { event.currentTarget.value = ''; showMessage(form, 'Fill in the service name, category and description first. Save the form to link this photo.'); return; }
  if (file.size > 5 * 1024 * 1024) { event.currentTarget.value = ''; showMessage(form, 'Choose an image that is 5 MB or smaller.', true); return; }
  showMessage(form, 'Uploading photo…');
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 60000);
  try {
    const dataUrl = await new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result));
      reader.onerror = () => reject(new Error('The selected photo could not be read.'));
      reader.readAsDataURL(file);
    });
    const imageData = dataUrl.slice(dataUrl.indexOf(',') + 1);
    const result = await api('/api/admin/service-image', {
      method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({ imageType: file.type, imageData }), signal: controller.signal
    });
    form.elements.imagePath.value = result.imagePath;
    const image = document.createElement('img'); image.src = result.imagePath; image.alt = 'Selected campus service photo preview';
    preview.append(image);
    showMessage(form, `Photo uploaded. Click Save service to link it to ${form.elements.name.value}.`);
  } catch (error) { event.currentTarget.value = ''; showMessage(form, error.message, true); }
  finally { window.clearTimeout(timeout); }
});

async function loadAdminFeedback() {
  const box = $('#admin-feedback');
  try {
    const data = await api('/api/admin/feedback'); box.replaceChildren();
    if (!data.feedback.length) { box.textContent = 'No submitted feedback yet.'; return; }
    data.feedback.forEach((item) => {
      const row = document.createElement('article'); row.className = 'list-item';
      const title = document.createElement('strong'); title.textContent = item.subject;
      const meta = document.createElement('small'); meta.textContent = `${item.studentId} · ${item.category} · ${item.date}`;
      const message = document.createElement('p'); message.textContent = item.message;
      const remove = document.createElement('button'); remove.className = 'delete-entry'; remove.textContent = 'Delete';
      remove.addEventListener('click', async () => {
        if (!window.confirm(`Delete the feedback item “${item.subject}”? This cannot be undone.`)) return;
        try { await api('/api/admin/feedback/delete', { method: 'POST', body: new URLSearchParams({ id: item.id }) }); row.remove(); }
        catch (error) { alert(error.message); }
      });
      row.append(remove, title, meta, message); box.append(row);
    });
  } catch (error) { box.textContent = error.message; }
}

$('#load-feedback').addEventListener('click', loadAdminFeedback);

$('#open-chat').addEventListener('click', () => $('#chat-panel').classList.remove('hidden'));
$('#dashboard-ai-launcher').addEventListener('click', () => {
  showPage('assistant');
  $('#chat-panel').classList.remove('hidden');
  $('#chat-form input[name="prompt"]').focus();
});
$('#close-chat').addEventListener('click', () => $('#chat-panel').classList.add('hidden'));
$('#chat-form').addEventListener('submit', async (event) => {
  event.preventDefault(); const form = event.currentTarget; const prompt = form.elements.prompt.value.trim(); if (!prompt) return;
  const messages = $('#chat-messages');
  const user = document.createElement('p'); user.className = 'user-message'; user.textContent = prompt; messages.append(user);
  form.reset(); const wait = document.createElement('p'); wait.className = 'bot-message'; wait.textContent = 'Thinking…'; messages.append(wait);
  try { const result = await api('/api/ai', { method: 'POST', body: new URLSearchParams({ prompt }) }); wait.textContent = result.reply; }
  catch (error) { wait.textContent = error.message; }
  messages.scrollTop = messages.scrollHeight;
});

$('.menu-toggle').addEventListener('click', (event) => {
  const nav = $('.page-nav'); nav.classList.toggle('open'); event.currentTarget.setAttribute('aria-expanded', String(nav.classList.contains('open')));
});
$('#admin-menu-toggle').addEventListener('click', (event) => {
  const nav = $('#admin-nav'); nav.classList.toggle('open'); event.currentTarget.setAttribute('aria-expanded', String(nav.classList.contains('open')));
});

loadDashboard();
