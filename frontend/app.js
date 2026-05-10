window.bootstrap = window.bootstrap || {};
if (!window.bootstrap.Modal || !window.bootstrap.Toast) {
    const modalState = new WeakMap();

    class ModalFallback {
        constructor(el) {
            this.el = el;
        }
        static getOrCreateInstance(el) {
            return modalState.get(el) || (() => {
                const instance = new ModalFallback(el);
                modalState.set(el, instance);
                return instance;
            })();
        }
        static getInstance(el) {
            return modalState.get(el) || null;
        }
        show() {
            const el = this.el;
            el.style.display = 'flex';
            el.style.position = 'fixed';
            el.style.inset = '0';
            el.style.zIndex = '2050';
            el.classList.add('show');
            el.setAttribute('aria-modal', 'true');
            el.setAttribute('role', 'dialog');
            if (!document.querySelector('.modal-backdrop')) {
                const backdrop = document.createElement('div');
                backdrop.className = 'modal-backdrop fade show';
                backdrop.dataset.fallbackBackdrop = '1';
                document.body.appendChild(backdrop);
            }
            document.body.classList.add('modal-open');
        }
        hide() {
            const el = this.el;
            el.classList.remove('show');
            el.style.display = 'none';
            el.style.position = '';
            el.style.inset = '';
            el.style.zIndex = '';
            el.removeAttribute('aria-modal');
            el.removeAttribute('role');
            const backdrop = document.querySelector('[data-fallback-backdrop="1"]');
            backdrop?.remove();
            if (!document.querySelector('.modal.show')) {
                document.body.classList.remove('modal-open');
            }
            el.dispatchEvent(new Event('hidden.bs.modal'));
        }
    }

    class ToastFallback {
        constructor(el, options = {}) {
            this.el = el;
            this.delay = options.delay ?? 2600;
        }
        show() {
            const el = this.el;
            el.style.display = 'block';
            el.classList.add('show');
            window.setTimeout(() => this.hide(), this.delay);
        }
        hide() {
            const el = this.el;
            el.classList.remove('show');
            el.style.display = 'none';
            el.dispatchEvent(new Event('hidden.bs.toast'));
        }
    }

    if (!window.bootstrap.Modal) {
        window.bootstrap.Modal = ModalFallback;
    }
    if (!window.bootstrap.Toast) {
        window.bootstrap.Toast = ToastFallback;
    }

    document.addEventListener('click', (event) => {
        const dismiss = event.target.closest?.('[data-bs-dismiss="modal"]');
        if (dismiss) {
            const modal = dismiss.closest('.modal');
            if (modal) {
                ModalFallback.getOrCreateInstance(modal).hide();
            }
        }
    });
}

const state = {
    token: localStorage.getItem('lingji_token') || '',
    user: safeParse(localStorage.getItem('lingji_user')),
    dashboard: null,
    viewData: null,
    currentView: 'dashboard',
    loading: false,
};

const api = (path, options = {}) => {
    const headers = new Headers(options.headers || {});
    if (state.token) {
        headers.set('Authorization', `Bearer ${state.token}`);
    }
    if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
        headers.set('Content-Type', 'application/json');
    }
    return fetch(`/api${path}`, {
        ...options,
        headers,
    }).then(async (response) => {
        const text = await response.text();
        let payload = null;
        if (text) {
            try {
                payload = JSON.parse(text);
            } catch {
                payload = text;
            }
        }
        if (!response.ok) {
            const message = payload?.message || payload?.error || '请求失败，请稍后重试';
            const error = new Error(message);
            error.status = response.status;
            throw error;
        }
        return payload;
    });
};

function safeParse(value) {
    if (!value) return null;
    try {
        return JSON.parse(value);
    } catch {
        return null;
    }
}

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

function fmtDate(value) {
    if (!value) return '暂无';
    const date = new Date(value);
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function pad(v) {
    return String(v).padStart(2, '0');
}

function roleText(role) {
    return {
        STUDENT: '学生',
        TEACHER: '教师',
        ADMIN: '管理员',
    }[role] || '未知';
}

function showToast(message, variant = 'success') {
    const container = document.getElementById('toastContainer');
    const id = `toast-${Date.now()}`;
    const icon = variant === 'success' ? 'bi-check-circle' : variant === 'warning' ? 'bi-exclamation-triangle' : 'bi-x-circle';
    container.insertAdjacentHTML('beforeend', `
        <div id="${id}" class="toast align-items-center text-bg-${variant} border-0 mb-2" role="alert" aria-live="assertive" aria-atomic="true">
            <div class="d-flex">
                <div class="toast-body"><i class="bi ${icon} me-2"></i>${escapeHtml(message)}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="关闭"></button>
            </div>
        </div>
    `);
    const el = document.getElementById(id);
    const toast = new bootstrap.Toast(el, { delay: 2600 });
    el.addEventListener('hidden.bs.toast', () => el.remove());
    toast.show();
}

function setLoading(loading, text = '正在加载') {
    state.loading = loading;
    const view = document.getElementById('view');
    if (!view) return;
    if (loading) {
        view.innerHTML = `
            <div class="loading-wrap">
                <div class="text-center">
                    <div class="spinner-border text-info mb-3" role="status"></div>
                    <div class="fw-semibold">${escapeHtml(text)}</div>
                    <div class="small text-secondary mt-1">请稍候，数据正在从后端加载。</div>
                </div>
            </div>
        `;
    }
}

function saveSession(user) {
    state.user = user;
    state.token = user?.token || '';
    if (user) {
        localStorage.setItem('lingji_token', state.token);
        localStorage.setItem('lingji_user', JSON.stringify(user));
    } else {
        localStorage.removeItem('lingji_token');
        localStorage.removeItem('lingji_user');
    }
}

async function bootstrap() {
    if (state.token) {
        try {
            const me = await api('/auth/me');
            state.user = me;
            localStorage.setItem('lingji_user', JSON.stringify(me));
            renderShell();
            await loadDashboard();
            return;
        } catch (error) {
            saveSession(null);
        }
    }
    renderLogin();
}

function renderLogin() {
    const app = document.getElementById('app');
    app.innerHTML = `
        <div class="container">
            <div class="login-card">
                <div class="app-hero p-4 p-md-5 glass-card">
                    <div class="d-flex align-items-center gap-3 mb-4">
                        <div class="brand-mark">凌极</div>
                        <div>
                            <div class="small text-info fw-semibold">凌极数字语言实验室软件</div>
                            <h1 class="h3 mb-0">欢迎进入教学工作台</h1>
                        </div>
                    </div>
                    <p class="text-secondary mb-4">这里提供任务发布、录音提交、评分回写和学习记录统计。所有内容都来自真实后端接口。</p>
                    <div class="row g-3 mb-4">
                        <div class="col-4"><div class="stat-card p-3"><div class="small text-secondary">教师</div><div class="h4 mb-0">发布任务</div></div></div>
                        <div class="col-4"><div class="stat-card p-3"><div class="small text-secondary">学生</div><div class="h4 mb-0">提交录音</div></div></div>
                        <div class="col-4"><div class="stat-card p-3"><div class="small text-secondary">管理员</div><div class="h4 mb-0">管理账号</div></div></div>
                    </div>
                    <form id="loginForm" class="glass-card p-4 rounded-4">
                        <div class="mb-3">
                            <label class="form-label">用户名</label>
                            <input class="form-control" id="loginUsername" placeholder="请输入用户名" required>
                        </div>
                        <div class="mb-4">
                            <label class="form-label">密码</label>
                            <input class="form-control" id="loginPassword" type="password" placeholder="请输入密码" required>
                        </div>
                        <button class="btn btn-primary w-100 py-2 fw-semibold" type="submit">登录系统</button>
                       
                    </form>
                </div>
            </div>
        </div>
    `;
    app.querySelector('#loginForm').addEventListener('submit', handleLogin);
}

function renderShell() {
    const app = document.getElementById('app');
    app.innerHTML = `
        <div class="glass-shell">
            <header class="container-fluid py-3">
                <div class="container">
                    <div class="app-hero p-3 p-md-4 d-flex align-items-center justify-content-between gap-3">
                        <div class="d-flex align-items-center gap-3">
                            <div class="brand-mark">凌极</div>
                            <div>
                                <div class="small text-info fw-semibold">凌极数字语言实验室软件</div>
                                <h2 class="h4 mb-0">教学工作台</h2>
                            </div>
                        </div>
                        <div class="d-flex align-items-center gap-3">
                            <div class="text-end">
                                <div class="fw-semibold">${escapeHtml(state.user.name)}</div>
                                <div class="small text-secondary">${escapeHtml(roleText(state.user.role))} · ${escapeHtml(state.user.username)}</div>
                            </div>
                            <button class="btn btn-outline-light" id="logoutBtn"><i class="bi bi-box-arrow-right me-1"></i>退出登录</button>
                        </div>
                    </div>
                </div>
            </header>
            <main class="container pb-4">
                <div class="row g-4">
                    <aside class="col-12 col-lg-3">
                        <div class="sidebar sidebar-wrap glass-card p-3">
                            <div class="d-flex justify-content-between align-items-center mb-3">
                                <div class="section-title">导航菜单</div>
                                <span class="badge badge-soft">${escapeHtml(roleText(state.user.role))}</span>
                            </div>
                            <div class="nav nav-pills flex-column gap-2" id="sideNav"></div>
                        </div>
                    </aside>
                    <section class="col-12 col-lg-9">
                        <div id="view" class="content-card p-3 p-md-4"></div>
                    </section>
                </div>
            </main>
        </div>
    `;
    document.getElementById('logoutBtn').addEventListener('click', logout);
    renderNav();
    bindForms();
}

function renderNav() {
    const nav = document.getElementById('sideNav');
    const items = [];
    items.push({ id: 'dashboard', label: '工作台', icon: 'bi-speedometer2' });
    items.push({ id: 'tasks', label: '任务列表', icon: 'bi-clipboard-check' });
    if (state.user.role === 'STUDENT') {
        items.push({ id: 'records', label: '学习记录', icon: 'bi-graph-up' });
        items.push({ id: 'submissions', label: '我的提交', icon: 'bi-mic' });
    } else if (state.user.role === 'TEACHER') {
        items.push({ id: 'submissions', label: '批阅中心', icon: 'bi-journal-check' });
        items.push({ id: 'users', label: '用户管理', icon: 'bi-people' });
    } else if (state.user.role === 'ADMIN') {
        items.push({ id: 'users', label: '用户管理', icon: 'bi-people' });
        items.push({ id: 'submissions', label: '提交总览', icon: 'bi-journal-check' });
    }
    nav.innerHTML = items.map(item => `
        <button class="nav-link text-start ${state.currentView === item.id ? 'active' : ''}" data-view="${item.id}">
            <i class="bi ${item.icon} me-2"></i>${item.label}
        </button>
    `).join('');
    nav.querySelectorAll('[data-view]').forEach(btn => {
        btn.addEventListener('click', async () => {
            await switchView(btn.dataset.view);
        });
    });
}

async function switchView(view) {
    state.currentView = view;
    renderNav();
    await loadCurrentView();
}

async function loadDashboard() {
    setLoading(true, '正在加载工作台');
    try {
        state.dashboard = await api('/dashboard');
        state.currentView = 'dashboard';
        renderNav();
        renderCurrentView();
    } catch (error) {
        showToast(error.message, 'danger');
    } finally {
        setLoading(false);
    }
}

async function loadCurrentView() {
    setLoading(true, '正在加载内容');
    try {
        switch (state.currentView) {
            case 'dashboard':
                state.dashboard = await api('/dashboard');
                break;
            case 'tasks':
                state.viewData = await api('/tasks');
                break;
            case 'submissions':
                if (state.user.role === 'STUDENT') {
                    state.viewData = await api('/submissions/mine');
                } else {
                    state.viewData = state.dashboard?.submissions || [];
                    if (!state.viewData || !state.viewData.length) {
                        state.viewData = await loadTeacherSubmissions();
                    }
                }
                break;
            case 'records':
                state.viewData = await api('/learning-records/mine');
                break;
            case 'users':
                state.viewData = await api('/users');
                break;
        }
        renderCurrentView();
    } catch (error) {
        showToast(error.message, 'danger');
    } finally {
        setLoading(false);
    }
}

async function loadTeacherSubmissions() {
    const tasks = state.dashboard?.tasks || await api('/tasks');
    const result = [];
    for (const task of tasks) {
        const rows = await api(`/tasks/${task.id}/submissions`);
        result.push(...rows);
    }
    return result;
}

function renderCurrentView() {
    const view = document.getElementById('view');
    if (!view) return;
    switch (state.currentView) {
        case 'dashboard':
            view.innerHTML = renderDashboard();
            bindDashboardEvents();
            break;
        case 'tasks':
            view.innerHTML = renderTasks();
            bindTaskEvents();
            break;
        case 'submissions':
            view.innerHTML = renderSubmissions();
            bindSubmissionEvents();
            break;
        case 'records':
            view.innerHTML = renderRecords();
            break;
        case 'users':
            view.innerHTML = renderUsers();
            bindUserEvents();
            break;
    }
}

function statGrid(stats) {
    if (!stats || !stats.length) {
        return `<div class="empty-state p-4 text-center text-secondary">暂无统计数据</div>`;
    }
    return `
        <div class="row g-3 mb-4">
            ${stats.map(stat => `
                <div class="col-12 col-md-6 col-xl-3">
                    <div class="stat-card p-4 h-100">
                        <div class="small text-secondary">${escapeHtml(stat.title)}</div>
                        <div class="stat-value mt-2">${escapeHtml(stat.value)}</div>
                        <div class="stat-hint small mt-2">${escapeHtml(stat.hint || '')}</div>
                    </div>
                </div>
            `).join('')}
        </div>
    `;
}

function renderDashboard() {
    const data = state.dashboard || { stats: [], tasks: [], submissions: [], users: [] };
    return `
        <div class="d-flex flex-column flex-md-row justify-content-between align-items-md-end gap-3 mb-4">
            <div>
                <div class="section-title">${escapeHtml(data.roleName || '工作台')}</div>
                <div class="helper-text">这里展示后端实时统计和最近数据，适合快速查看当前教学状态。</div>
            </div>
            <div class="d-flex gap-2">
                ${state.user.role !== 'STUDENT' ? `<button class="btn btn-primary" id="quickCreateTask"><i class="bi bi-plus-circle me-1"></i>发布任务</button>` : ''}
                <button class="btn btn-outline-light" id="quickRefresh"><i class="bi bi-arrow-clockwise me-1"></i>刷新</button>
            </div>
        </div>
        ${statGrid(data.stats)}
        <div class="row g-4">
            <div class="col-12 ${state.user.role === 'ADMIN' ? 'col-xl-7' : 'col-xl-12'}">
                <div class="glass-panel rounded-4 p-3 p-md-4 h-100">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <div class="section-title">最近任务</div>
                        <span class="text-secondary small">${data.tasks?.length || 0} 条</span>
                    </div>
                    ${renderTaskTable(data.tasks || [], true)}
                </div>
            </div>
            ${state.user.role === 'ADMIN' ? `
                <div class="col-12 col-xl-5">
                    <div class="glass-panel rounded-4 p-3 p-md-4 h-100">
                        <div class="d-flex justify-content-between align-items-center mb-3">
                            <div class="section-title">最近用户</div>
                            <span class="text-secondary small">${data.users?.length || 0} 条</span>
                        </div>
                        ${renderUserTable(data.users || [], true)}
                    </div>
                </div>
            ` : ''}
        </div>
        ${state.user.role !== 'ADMIN' ? `
            <div class="glass-panel rounded-4 p-3 p-md-4 mt-4">
                <div class="d-flex justify-content-between align-items-center mb-3">
                    <div class="section-title">最近提交</div>
                    <span class="text-secondary small">${data.submissions?.length || 0} 条</span>
                </div>
                ${renderSubmissionTable(data.submissions || [], true)}
            </div>
        ` : ''}
    `;
}

function renderTasks() {
    const items = state.viewData || [];
    return `
        <div class="d-flex flex-column flex-md-row justify-content-between align-items-md-end gap-3 mb-4">
            <div>
                <div class="section-title">任务列表</div>
                <div class="helper-text">所有任务都来自数据库，支持发布、编辑、归档和附件上传。</div>
            </div>
            ${state.user.role !== 'STUDENT' ? `<button class="btn btn-primary" id="createTaskBtn"><i class="bi bi-plus-circle me-1"></i>发布任务</button>` : ''}
        </div>
        ${renderTaskTable(items, false)}
    `;
}

function renderTaskTable(items, compact) {
    if (!items.length) {
        return `<div class="empty-state p-5 text-center text-secondary">暂无任务数据</div>`;
    }
    return `
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead>
                    <tr>
                        <th>标题</th>
                        <th>教师</th>
                        <th>截止时间</th>
                        <th>提交数</th>
                        <th>平均分</th>
                        <th class="text-end">操作</th>
                    </tr>
                </thead>
                <tbody>
                    ${items.map(task => `
                        <tr>
                            <td>
                                <div class="fw-semibold">${escapeHtml(task.title)}</div>
                                <div class="small text-secondary text-truncate" style="max-width: 280px;">${escapeHtml(task.description)}</div>
                            </td>
                            <td>${escapeHtml(task.teacherName || '')}</td>
                            <td>${escapeHtml(fmtDate(task.dueAt))}</td>
                            <td>${escapeHtml(task.submissionCount ?? 0)}</td>
                            <td>${escapeHtml(task.averageScore ?? 0)}</td>
                            <td class="text-end">
                                <div class="btn-group">
                                    <button class="btn btn-sm btn-outline-light view-task" data-id="${task.id}">查看</button>
                                    ${state.user.role !== 'STUDENT' ? `<button class="btn btn-sm btn-outline-info edit-task" data-id="${task.id}">编辑</button>` : ''}
                                    ${state.user.role !== 'STUDENT' ? `<button class="btn btn-sm btn-outline-danger delete-task" data-id="${task.id}">归档</button>` : ''}
                                    ${state.user.role === 'STUDENT' ? `<button class="btn btn-sm btn-primary submit-task" data-id="${task.id}">提交录音</button>` : ''}
                                </div>
                            </td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>
    `;
}

function renderSubmissions() {
    const items = state.viewData || state.dashboard?.submissions || [];
    return `
        <div class="d-flex flex-column flex-md-row justify-content-between align-items-md-end gap-3 mb-4">
            <div>
                <div class="section-title">${state.user.role === 'STUDENT' ? '我的提交' : '批阅中心'}</div>
                <div class="helper-text">${state.user.role === 'STUDENT' ? '这里可以查看自己提交的录音和老师反馈。' : '这里可以查看学生提交、收听录音并直接评分。'}</div>
            </div>
            ${state.user.role === 'STUDENT' ? `<button class="btn btn-primary" id="refreshSubmissions"><i class="bi bi-arrow-clockwise me-1"></i>刷新</button>` : ''}
        </div>
        ${renderSubmissionTable(items, false)}
    `;
}

function renderSubmissionTable(items, compact) {
    if (!items.length) {
        return `<div class="empty-state p-5 text-center text-secondary">暂无提交记录</div>`;
    }
    return `
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead>
                    <tr>
                        <th>任务</th>
                        <th>学生</th>
                        <th>录音</th>
                        <th>评分</th>
                        <th>提交时间</th>
                        <th class="text-end">操作</th>
                    </tr>
                </thead>
                <tbody>
                    ${items.map(item => `
                        <tr>
                            <td>${escapeHtml(item.taskTitle)}</td>
                            <td>${escapeHtml(item.studentName || '')}</td>
                            <td>
                                <audio class="audio-player" controls src="${escapeHtml(item.audioUrl || '')}"></audio>
                                <div class="small text-secondary mt-1">${escapeHtml(item.audioName || '')}</div>
                            </td>
                            <td>
                                ${item.score === null || item.score === undefined ? '<span class="badge text-bg-warning text-dark">待评分</span>' : `<span class="badge text-bg-success">${escapeHtml(item.score)} 分</span>`}
                            </td>
                            <td>${escapeHtml(fmtDate(item.submittedAt))}</td>
                            <td class="text-end">
                                ${state.user.role !== 'STUDENT' ? `<button class="btn btn-sm btn-primary grade-submission" data-id="${item.id}">评分</button>` : ''}
                            </td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>
    `;
}

function renderRecords() {
    const items = state.viewData || [];
    return `
        <div class="d-flex justify-content-between align-items-end gap-3 mb-4">
            <div>
                <div class="section-title">学习记录</div>
                <div class="helper-text">系统根据评分自动生成学习记录，反映你的练习结果。</div>
            </div>
            <button class="btn btn-outline-light" id="refreshRecords"><i class="bi bi-arrow-clockwise me-1"></i>刷新</button>
        </div>
        ${items.length ? `
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead>
                        <tr>
                            <th>任务</th>
                            <th>得分</th>
                            <th>记录时间</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${items.map(item => `
                            <tr>
                                <td>${escapeHtml(item.taskTitle)}</td>
                                <td><span class="badge text-bg-success">${escapeHtml(item.score)} 分</span></td>
                                <td>${escapeHtml(fmtDate(item.submittedAt))}</td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            </div>
        ` : `<div class="empty-state p-5 text-center text-secondary">暂无学习记录</div>`}
    `;
}

function renderUsers() {
    const items = state.viewData || [];
    return `
        <div class="d-flex flex-column flex-md-row justify-content-between align-items-md-end gap-3 mb-4">
            <div>
                <div class="section-title">用户管理</div>
                <div class="helper-text">管理员可新增、修改和停用账号，所有操作都会同步到数据库。</div>
            </div>
            <button class="btn btn-primary" id="createUserBtn"><i class="bi bi-person-plus me-1"></i>新增用户</button>
        </div>
        ${renderUserTable(items, false)}
    `;
}

function renderUserTable(items, compact) {
    if (!items.length) {
        return `<div class="empty-state p-5 text-center text-secondary">暂无用户数据</div>`;
    }
    return `
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead>
                    <tr>
                        <th>用户名</th>
                        <th>姓名</th>
                        <th>角色</th>
                        <th>状态</th>
                        <th>创建时间</th>
                        <th class="text-end">操作</th>
                    </tr>
                </thead>
                <tbody>
                    ${items.map(item => `
                        <tr>
                            <td>${escapeHtml(item.username)}</td>
                            <td>${escapeHtml(item.name)}</td>
                            <td><span class="badge badge-soft">${escapeHtml(roleText(item.role))}</span></td>
                            <td>${item.enabled ? '<span class="badge text-bg-success">启用</span>' : '<span class="badge text-bg-secondary">停用</span>'}</td>
                            <td>${escapeHtml(fmtDate(item.createdAt))}</td>
                            <td class="text-end">
                                <div class="btn-group">
                                    <button class="btn btn-sm btn-outline-info edit-user" data-id="${item.id}">编辑</button>
                                    <button class="btn btn-sm btn-outline-danger disable-user" data-id="${item.id}">${item.enabled ? '停用' : '恢复'}</button>
                                </div>
                            </td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>
    `;
}

function bindDashboardEvents() {
    document.getElementById('quickRefresh')?.addEventListener('click', loadDashboard);
    document.getElementById('quickCreateTask')?.addEventListener('click', () => openTaskModal());
    bindTaskRowEvents();
    bindSubmissionRowEvents();
    bindUserRowEvents();
}

function bindTaskEvents() {
    document.getElementById('createTaskBtn')?.addEventListener('click', () => openTaskModal());
    bindTaskRowEvents();
}

function bindSubmissionEvents() {
    document.getElementById('refreshSubmissions')?.addEventListener('click', loadCurrentView);
    bindSubmissionRowEvents();
}

function bindUserEvents() {
    document.getElementById('createUserBtn')?.addEventListener('click', () => openUserModal());
    bindUserRowEvents();
}

function bindTaskRowEvents() {
    document.querySelectorAll('.view-task').forEach(btn => {
        btn.addEventListener('click', () => showTaskDetail(btn.dataset.id));
    });
    document.querySelectorAll('.edit-task').forEach(btn => {
        btn.addEventListener('click', () => showTaskDetail(btn.dataset.id, true));
    });
    document.querySelectorAll('.submit-task').forEach(btn => {
        btn.addEventListener('click', () => openSubmissionModal(btn.dataset.id));
    });
    document.querySelectorAll('.delete-task').forEach(btn => {
        btn.addEventListener('click', () => confirmDanger('归档任务', '归档后学生将无法继续提交该任务，你确定要继续吗？', async () => {
            await api(`/tasks/${btn.dataset.id}`, { method: 'DELETE' });
            showToast('任务已归档');
            await loadCurrentView();
        }));
    });
}

function bindSubmissionRowEvents() {
    document.querySelectorAll('.grade-submission').forEach(btn => {
        btn.addEventListener('click', () => openGradeModal(btn.dataset.id));
    });
}

function bindUserRowEvents() {
    document.querySelectorAll('.edit-user').forEach(btn => {
        btn.addEventListener('click', () => openUserModal(btn.dataset.id));
    });
    document.querySelectorAll('.disable-user').forEach(btn => {
        btn.addEventListener('click', () => {
            const row = state.viewData?.find(item => String(item.id) === String(btn.dataset.id));
            const actionText = row?.enabled ? '停用' : '恢复';
            confirmDanger(`${actionText}账号`, `你确定要${actionText}该账号吗？此操作会立即同步到数据库。`, async () => {
                await api(`/users/${btn.dataset.id}`, { method: 'DELETE' });
                showToast(`账号已${actionText}`);
                await loadCurrentView();
            });
        });
    });
}

async function showTaskDetail(taskId, editable = false) {
    const task = await api(`/tasks/${taskId}`);
    if (editable && state.user.role !== 'STUDENT') {
        openTaskModal(task);
        return;
    }
    const modalBody = `
        <div class="mb-3">
            <div class="text-secondary small">任务标题</div>
            <div class="fs-5 fw-semibold">${escapeHtml(task.title)}</div>
        </div>
        <div class="mb-3">
            <div class="text-secondary small">任务内容</div>
            <div class="lh-lg">${escapeHtml(task.description)}</div>
        </div>
        <div class="row g-3 mb-3">
            <div class="col-md-4"><div class="text-secondary small">教师</div><div>${escapeHtml(task.teacherName)}</div></div>
            <div class="col-md-4"><div class="text-secondary small">截止时间</div><div>${escapeHtml(fmtDate(task.dueAt))}</div></div>
            <div class="col-md-4"><div class="text-secondary small">平均分</div><div>${escapeHtml(task.averageScore ?? 0)} 分</div></div>
        </div>
        ${task.attachmentUrl ? `<a class="btn btn-outline-info" href="${escapeHtml(task.attachmentUrl)}" target="_blank"><i class="bi bi-paperclip me-1"></i>查看附件</a>` : '<div class="text-secondary">暂无附件</div>'}
    `;
    confirmCustom('任务详情', modalBody, null, '关闭', true);
}

function openTaskModal(task = null) {
    document.getElementById('taskModalTitle').textContent = task ? '编辑任务' : '发布任务';
    document.getElementById('taskId').value = task?.id || '';
    document.getElementById('taskTitle').value = task?.title || '';
    document.getElementById('taskDescription').value = task?.description || '';
    document.getElementById('taskDueAt').value = task?.dueAt ? toLocalDatetimeInput(task.dueAt) : '';
    document.getElementById('taskAttachment').value = '';
    bootstrap.Modal.getOrCreateInstance(document.getElementById('taskModal')).show();
}

function openSubmissionModal(taskId) {
    document.getElementById('submissionTaskId').value = taskId;
    document.getElementById('submissionAudio').value = '';
    document.getElementById('submissionComment').value = '';
    bootstrap.Modal.getOrCreateInstance(document.getElementById('submissionModal')).show();
}

function openGradeModal(submissionId) {
    document.getElementById('gradeSubmissionId').value = submissionId;
    document.getElementById('gradeScore').value = '';
    document.getElementById('gradeComment').value = '';
    bootstrap.Modal.getOrCreateInstance(document.getElementById('gradeModal')).show();
}

function openUserModal(userId = null) {
    const user = userId ? state.viewData.find(item => String(item.id) === String(userId)) : null;
    document.getElementById('userModalTitle').textContent = user ? '编辑用户' : '新增用户';
    document.getElementById('userId').value = user?.id || '';
    document.getElementById('userUsername').value = user?.username || '';
    document.getElementById('userUsername').disabled = Boolean(user);
    document.getElementById('userName').value = user?.name || '';
    document.getElementById('userRole').value = user?.role || 'STUDENT';
    document.getElementById('userPassword').value = '';
    document.getElementById('userEnabled').checked = user ? Boolean(user.enabled) : true;
    bootstrap.Modal.getOrCreateInstance(document.getElementById('userModal')).show();
}

function confirmDanger(title, desc, callback) {
    confirmCustom(title, desc, callback, '确认');
}

function confirmCustom(title, content, callback, btnText = '确认', html = false) {
    const titleEl = document.getElementById('confirmModalTitle');
    const descEl = document.getElementById('confirmModalDesc');
    const btn = document.getElementById('confirmModalBtn');
    titleEl.textContent = title;
    if (html) {
        descEl.innerHTML = content;
    } else {
        descEl.textContent = content;
    }
    btn.textContent = btnText;
    btn.className = callback ? 'btn btn-danger' : 'btn btn-primary';
    btn.onclick = async () => {
        if (callback) {
            await callback();
        }
        bootstrap.Modal.getInstance(document.getElementById('confirmModal')).hide();
    };
    bootstrap.Modal.getOrCreateInstance(document.getElementById('confirmModal')).show();
}

function toLocalDatetimeInput(value) {
    const date = new Date(value);
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

async function handleLogin(event) {
    event.preventDefault();
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value;
    try {
        const result = await api('/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password }),
        });
        saveSession(result.user);
        showToast('登录成功');
        renderShell();
        await loadDashboard();
    } catch (error) {
        showToast(error.message, 'danger');
    }
}

async function logout() {
    try {
        await api('/auth/logout', { method: 'POST' });
    } catch {
        // 退出时即使失败也清理本地状态
    }
    saveSession(null);
    showToast('已退出登录');
    renderLogin();
}

function bindForms() {
    document.getElementById('taskForm')?.addEventListener('submit', handleTaskSubmit);
    document.getElementById('submissionForm')?.addEventListener('submit', handleSubmissionSubmit);
    document.getElementById('gradeForm')?.addEventListener('submit', handleGradeSubmit);
    document.getElementById('userForm')?.addEventListener('submit', handleUserSubmit);
}

async function handleTaskSubmit(event) {
    event.preventDefault();
    const id = document.getElementById('taskId').value;
    const formData = new FormData();
    formData.append('title', document.getElementById('taskTitle').value.trim());
    formData.append('description', document.getElementById('taskDescription').value.trim());
    const dueAt = document.getElementById('taskDueAt').value;
    if (dueAt) {
        formData.append('dueAt', `${dueAt}:00`);
    }
    const attachment = document.getElementById('taskAttachment').files[0];
    if (attachment) {
        formData.append('attachment', attachment);
    }
    try {
        await api(id ? `/tasks/${id}` : '/tasks', {
            method: id ? 'PUT' : 'POST',
            body: formData,
        });
        bootstrap.Modal.getOrCreateInstance(document.getElementById('taskModal')).hide();
        showToast(id ? '任务已更新' : '任务已发布');
        await loadCurrentView();
    } catch (error) {
        showToast(error.message, 'danger');
    }
}

async function handleSubmissionSubmit(event) {
    event.preventDefault();
    const taskId = document.getElementById('submissionTaskId').value;
    const audio = document.getElementById('submissionAudio').files[0];
    const comment = document.getElementById('submissionComment').value.trim();
    if (!audio) {
        showToast('请选择录音文件', 'warning');
        return;
    }
    const formData = new FormData();
    formData.append('audio', audio);
    formData.append('comment', comment);
    try {
        await api(`/tasks/${taskId}/submissions`, {
            method: 'POST',
            body: formData,
        });
        bootstrap.Modal.getOrCreateInstance(document.getElementById('submissionModal')).hide();
        showToast('录音提交成功');
        await loadCurrentView();
    } catch (error) {
        showToast(error.message, 'danger');
    }
}

async function handleGradeSubmit(event) {
    event.preventDefault();
    const submissionId = document.getElementById('gradeSubmissionId').value;
    const score = document.getElementById('gradeScore').value;
    const comment = document.getElementById('gradeComment').value.trim();
    try {
        await api(`/submissions/${submissionId}/grade`, {
            method: 'PATCH',
            body: JSON.stringify({
                score: Number(score),
                comment,
            }),
        });
        bootstrap.Modal.getOrCreateInstance(document.getElementById('gradeModal')).hide();
        showToast('评分已提交');
        await loadCurrentView();
    } catch (error) {
        showToast(error.message, 'danger');
    }
}

async function handleUserSubmit(event) {
    event.preventDefault();
    const id = document.getElementById('userId').value;
    const body = {
        username: document.getElementById('userUsername').value.trim(),
        name: document.getElementById('userName').value.trim(),
        role: document.getElementById('userRole').value,
        password: document.getElementById('userPassword').value.trim() || null,
        enabled: document.getElementById('userEnabled').checked,
    };
    try {
        await api(id ? `/users/${id}` : '/users', {
            method: id ? 'PUT' : 'POST',
            body: JSON.stringify(body),
        });
        bootstrap.Modal.getOrCreateInstance(document.getElementById('userModal')).hide();
        showToast(id ? '用户已更新' : '用户已创建');
        await loadCurrentView();
    } catch (error) {
        showToast(error.message, 'danger');
    }
}

window.addEventListener('DOMContentLoaded', bootstrap);
