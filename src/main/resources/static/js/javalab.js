/* ==========================================================================
   JavaLab Client Interactions — Progressive Enhancement & Interactive Flows
   ========================================================================== */
(function () {
    'use strict';

    function csrfHeaders() {
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        if (tokenMeta && headerMeta && tokenMeta.content) {
            return { [headerMeta.content]: tokenMeta.content };
        }
        return {};
    }

    function showToast(message) {
        let region = document.getElementById('toast-region');
        if (!region) {
            region = document.createElement('div');
            region.id = 'toast-region';
            region.className = 'toast-region';
            region.setAttribute('aria-live', 'polite');
            document.body.appendChild(region);
        }
        const toast = document.createElement('div');
        toast.className = 'toast';
        toast.textContent = message;
        region.appendChild(toast);
        setTimeout(() => {
            toast.remove();
        }, 3200);
    }

    async function apiFetch(url, options) {
        const headers = Object.assign(
            { 'Content-Type': 'application/json', 'Accept': 'application/json' },
            csrfHeaders(),
            (options && options.headers) || {}
        );
        const resp = await fetch(url, Object.assign({}, options, { headers }));
        if (resp.status === 204) {
            return null;
        }
        const payload = await resp.json().catch(() => null);
        if (!resp.ok) {
            const msg = (payload && payload.message) || 'Request failed (' + resp.status + ')';
            throw new Error(msg);
        }
        return payload;
    }

    /* ----------------------------------------------------------------------
       1. Mobile Sidebar Drawer + Desktop Collapsible Sidebar
       ---------------------------------------------------------------------- */
    function initMobileNav() {
        const toggleBtn = document.getElementById('mobile-menu-toggle');
        const sidebar = document.getElementById('app-sidebar');
        const backdrop = document.getElementById('drawer-backdrop');
        const collapseBtn = document.getElementById('sidebar-collapse-btn');
        const expandBtn = document.getElementById('sidebar-expand-btn');

        function setDesktopCollapsed(collapsed) {
            document.body.classList.toggle('sidebar-collapsed', collapsed);
            try { localStorage.setItem('javalab-sidebar-collapsed', collapsed ? 'true' : 'false'); } catch (_) {}
        }

        try {
            if (localStorage.getItem('javalab-sidebar-collapsed') === 'true') {
                document.body.classList.add('sidebar-collapsed');
            }
        } catch (_) {}

        if (collapseBtn) {
            collapseBtn.addEventListener('click', () => {
                if (window.innerWidth < 1024 && sidebar && backdrop && sidebar.classList.contains('open')) {
                    sidebar.classList.remove('open');
                    backdrop.classList.remove('open');
                    if (toggleBtn) toggleBtn.setAttribute('aria-expanded', 'false');
                } else {
                    setDesktopCollapsed(true);
                }
            });
        }

        if (expandBtn) {
            expandBtn.addEventListener('click', () => setDesktopCollapsed(false));
        }

        if (!toggleBtn || !sidebar || !backdrop) return;

        function setOpen(open) {
            sidebar.classList.toggle('open', open);
            backdrop.classList.toggle('open', open);
            toggleBtn.setAttribute('aria-expanded', String(open));
        }

        toggleBtn.addEventListener('click', () => setOpen(!sidebar.classList.contains('open')));
        backdrop.addEventListener('click', () => setOpen(false));
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && sidebar.classList.contains('open')) {
                setOpen(false);
                toggleBtn.focus();
            }
        });
    }

    /* ----------------------------------------------------------------------
       2. Theme Toggle (Authenticated API + Local Fallback)
       ---------------------------------------------------------------------- */
    function initThemeToggles() {
        const buttons = document.querySelectorAll('[data-theme-toggle]');
        if (!buttons.length) return;

        function applyTheme(themeLower) {
            document.documentElement.setAttribute('data-theme', themeLower);
            try { localStorage.setItem('javalab-theme', themeLower); } catch (_) {}
            buttons.forEach(btn => {
                const label = btn.querySelector('[data-theme-label]');
                if (label) {
                    label.textContent = themeLower === 'dark' ? 'Light mode' : 'Dark mode';
                }
                btn.setAttribute('aria-pressed', String(themeLower === 'dark'));
            });
        }

        const initial = document.documentElement.getAttribute('data-theme') || 'light';
        applyTheme(initial);

        buttons.forEach(btn => {
            btn.addEventListener('click', async () => {
                const current = document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
                const next = current === 'dark' ? 'light' : 'dark';
                applyTheme(next);

                const isAuthenticated = document.body.dataset.authenticated === 'true';
                if (isAuthenticated) {
                    try {
                        await apiFetch('/api/profile/theme', {
                            method: 'PATCH',
                            body: JSON.stringify({ theme: next.toUpperCase() })
                        });
                        showToast('Theme saved: ' + (next === 'dark' ? 'Dark' : 'Light'));
                    } catch (err) {
                        showToast(err.message);
                    }
                }
            });
        });
    }

    /* ----------------------------------------------------------------------
       3. Safe Java Code Highlighting + Copy Controls
       ---------------------------------------------------------------------- */
    const JAVA_KEYWORDS = new Set([
        'public', 'private', 'protected', 'class', 'interface', 'record', 'extends', 'implements',
        'static', 'final', 'void', 'return', 'new', 'if', 'else', 'switch', 'case', 'default',
        'yield', 'for', 'while', 'do', 'break', 'continue', 'try', 'catch', 'finally', 'throw',
        'throws', 'import', 'package', 'var', 'this', 'super', 'instanceof', 'true', 'false', 'null'
    ]);

    const JAVA_TYPES = new Set([
        'int', 'long', 'double', 'float', 'boolean', 'char', 'byte', 'short', 'String', 'Integer',
        'Double', 'Number', 'Object', 'List', 'ArrayList', 'Set', 'HashSet', 'Map', 'HashMap',
        'Stream', 'Optional', 'Path', 'Files', 'Collectors', 'Arrays', 'System', 'Math',
        'Exception', 'RuntimeException', 'IllegalArgumentException', 'NumberFormatException',
        'ArithmeticException', 'AutoCloseable', 'Comparable'
    ]);

    function highlightJavaElement(codeEl) {
        const source = codeEl.textContent || '';
        const tokenRegex = /\/\/[^\n]*|\/\*[\s\S]*?\*\/|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|@[A-Za-z_][A-Za-z0-9_]*|\b\d+(?:[._]\d+)*[lLdDfF]?\b|\b[A-Za-z_][A-Za-z0-9_]*\b/g;

        const frag = document.createDocumentFragment();
        let lastIndex = 0;
        let match;

        while ((match = tokenRegex.exec(source)) !== null) {
            if (match.index > lastIndex) {
                frag.appendChild(document.createTextNode(source.slice(lastIndex, match.index)));
            }
            const token = match[0];
            let cls = null;
            if (token.startsWith('//') || token.startsWith('/*')) {
                cls = 'tok-cmt';
            } else if (token.startsWith('"') || token.startsWith("'")) {
                cls = 'tok-str';
            } else if (token.startsWith('@')) {
                cls = 'tok-ann';
            } else if (/^\d/.test(token)) {
                cls = 'tok-num';
            } else if (JAVA_KEYWORDS.has(token)) {
                cls = 'tok-kw';
            } else if (JAVA_TYPES.has(token)) {
                cls = 'tok-type';
            }

            if (cls) {
                const span = document.createElement('span');
                span.className = cls;
                span.textContent = token;
                frag.appendChild(span);
            } else {
                frag.appendChild(document.createTextNode(token));
            }
            lastIndex = tokenRegex.lastIndex;
        }
        if (lastIndex < source.length) {
            frag.appendChild(document.createTextNode(source.slice(lastIndex)));
        }
        codeEl.textContent = '';
        codeEl.appendChild(frag);
    }

    function initCodeBlocks() {
        document.querySelectorAll('code[data-java-code]').forEach(el => {
            el.dataset.rawCode = el.textContent || '';
            highlightJavaElement(el);
        });

        document.addEventListener('click', async (e) => {
            const btn = e.target.closest('[data-copy-code]');
            if (!btn) return;
            const card = btn.closest('.code-card');
            const codeEl = card && card.querySelector('code');
            const raw = (codeEl && (codeEl.dataset.rawCode || codeEl.textContent)) || '';
            try {
                await navigator.clipboard.writeText(raw);
                const prev = btn.textContent;
                btn.textContent = 'Copied!';
                setTimeout(() => { btn.textContent = prev; }, 1600);
            } catch (_) {
                showToast('Copy failed — select and copy manually.');
            }
        });
    }

    /* ----------------------------------------------------------------------
       4. Bookmarks (Toggle Topic / Lesson / Exercise via REST API)
       ---------------------------------------------------------------------- */
    function initBookmarkButtons() {
        document.addEventListener('click', async (e) => {
            const btn = e.target.closest('[data-bookmark-btn]');
            if (!btn) return;
            e.preventDefault();

            const targetType = btn.dataset.targetType;
            const targetId = Number(btn.dataset.targetId);
            const bookmarkId = btn.dataset.bookmarkId ? Number(btn.dataset.bookmarkId) : null;
            btn.disabled = true;

            try {
                if (bookmarkId) {
                    await apiFetch('/api/bookmarks/' + bookmarkId, { method: 'DELETE' });
                    btn.dataset.bookmarkId = '';
                    btn.classList.remove('bookmarked');
                    btn.setAttribute('aria-pressed', 'false');
                    const label = btn.querySelector('[data-bookmark-label]');
                    if (label) label.textContent = 'Bookmark';
                    showToast('Bookmark removed');

                    const row = btn.closest('[data-bookmark-card]');
                    if (row) row.remove();
                } else {
                    const res = await apiFetch('/api/bookmarks', {
                        method: 'POST',
                        body: JSON.stringify({ targetType, targetId })
                    });
                    const createdId = res && res.data && res.data.id;
                    if (createdId) btn.dataset.bookmarkId = String(createdId);
                    btn.classList.add('bookmarked');
                    btn.setAttribute('aria-pressed', 'true');
                    const label = btn.querySelector('[data-bookmark-label]');
                    if (label) label.textContent = 'Bookmarked';
                    showToast('Saved to Bookmarks');
                }
            } catch (err) {
                showToast(err.message);
            } finally {
                btn.disabled = false;
            }
        });
    }

    /* ----------------------------------------------------------------------
       5. Lesson Complete & Knowledge Check
       ---------------------------------------------------------------------- */
    function initLessonInteractions() {
        const completeBtn = document.getElementById('lesson-complete-btn');
        if (completeBtn) {
            completeBtn.addEventListener('click', async (e) => {
                e.preventDefault();
                const lessonId = completeBtn.dataset.lessonId;
                const currentlyDone = completeBtn.dataset.completed === 'true';
                const nextState = !currentlyDone;
                completeBtn.disabled = true;
                try {
                    const res = await apiFetch('/api/lessons/' + lessonId + '/complete', {
                        method: 'POST',
                        body: JSON.stringify({ completed: nextState })
                    });
                    const data = res.data;
                    completeBtn.dataset.completed = String(data.completed);
                    completeBtn.className = data.completed ? 'btn btn-secondary' : 'btn btn-accent';
                    completeBtn.textContent = data.completed ? 'Completed — Undo' : 'Mark Lesson Complete';

                    const badge = document.getElementById('lesson-status-badge');
                    if (badge) {
                        badge.className = data.completed ? 'badge badge-success' : 'badge badge-gold';
                        badge.textContent = data.completed ? 'Completed' : 'In Progress';
                    }
                    showToast(data.completed
                        ? 'Lesson completed! Course progress: ' + data.overallPercentage + '%'
                        : 'Lesson marked as in progress');
                } catch (err) {
                    showToast(err.message);
                } finally {
                    completeBtn.disabled = false;
                }
            });
        }

        const kcForm = document.getElementById('knowledge-check-form');
        if (kcForm) {
            kcForm.addEventListener('submit', async (e) => {
                e.preventDefault();
                const lessonId = kcForm.dataset.lessonId;
                const selected = kcForm.querySelector('input[name="kcOption"]:checked');
                const feedback = document.getElementById('kc-feedback');
                if (!selected) {
                    feedback.className = 'alert alert-error';
                    feedback.textContent = 'Select an option before checking your answer.';
                    feedback.hidden = false;
                    return;
                }
                try {
                    const res = await apiFetch('/api/lessons/' + lessonId + '/knowledge-check', {
                        method: 'POST',
                        body: JSON.stringify({ selectedAnswer: selected.value })
                    });
                    const r = res.data;
                    feedback.hidden = false;
                    feedback.className = r.correct ? 'alert alert-success' : 'alert alert-error';
                    feedback.textContent = (r.correct ? 'Correct! ' : 'Not quite (expected ' + r.correctAnswer + '). ') + r.explanation;
                } catch (err) {
                    feedback.hidden = false;
                    feedback.className = 'alert alert-error';
                    feedback.textContent = err.message;
                }
            });
        }
    }

    /* ----------------------------------------------------------------------
       6. Interactive Weekly Activity SVG Chart
       ---------------------------------------------------------------------- */
    function initWeeklyCharts() {
        document.querySelectorAll('[data-weekly-chart]').forEach(container => {
            const rawJson = container.getAttribute('data-weekly-chart');
            if (!rawJson) return;
            let days = [];
            try { days = JSON.parse(rawJson); } catch (_) { return; }

            const svg = container.querySelector('svg');
            const tooltip = container.querySelector('.chart-tooltip');
            if (!svg) return;

            const maxVal = Math.max(20, ...days.map(d => d.minutesStudied || 0));
            const width = 460;
            const height = 180;
            const padTop = 18;
            const padBottom = 28;
            const padLeft = 36;
            const plotH = height - padTop - padBottom;
            const slotW = (width - padLeft - 10) / Math.max(1, days.length);
            const barW = Math.min(36, slotW * 0.54);

            svg.setAttribute('viewBox', `0 0 ${width} ${height}`);
            svg.textContent = '';

            // Grid lines (0, half, max)
            [0, 0.5, 1].forEach(ratio => {
                const y = padTop + plotH * (1 - ratio);
                const line = document.createElementNS('http://www.w3.org/2000/svg', 'line');
                line.setAttribute('x1', String(padLeft));
                line.setAttribute('x2', String(width - 6));
                line.setAttribute('y1', String(y));
                line.setAttribute('y2', String(y));
                line.setAttribute('stroke', 'var(--border)');
                line.setAttribute('stroke-dasharray', ratio === 0 ? '' : '3 4');
                svg.appendChild(line);

                const lbl = document.createElementNS('http://www.w3.org/2000/svg', 'text');
                lbl.setAttribute('x', String(padLeft - 8));
                lbl.setAttribute('y', String(y + 4));
                lbl.setAttribute('text-anchor', 'end');
                lbl.setAttribute('fill', 'var(--text-muted)');
                lbl.setAttribute('font-size', '10');
                lbl.textContent = Math.round(maxVal * ratio) + 'm';
                svg.appendChild(lbl);
            });

            days.forEach((day, idx) => {
                const mins = day.minutesStudied || 0;
                const barH = mins === 0 ? 6 : Math.max(10, (mins / maxVal) * plotH);
                const x = padLeft + idx * slotW + (slotW - barW) / 2;
                const y = padTop + plotH - barH;

                const rect = document.createElementNS('http://www.w3.org/2000/svg', 'rect');
                rect.setAttribute('x', String(x));
                rect.setAttribute('y', String(y));
                rect.setAttribute('width', String(barW));
                rect.setAttribute('height', String(barH));
                rect.setAttribute('rx', '7');
                rect.setAttribute('tabindex', '0');
                rect.setAttribute('class', mins > 0 ? 'chart-bar' : 'chart-bar chart-bar-empty');
                rect.setAttribute('aria-label', `${day.dayLabel} (${day.date}): ${mins} min, ${day.lessonsCompleted} lessons, ${day.quizzesTaken} quizzes`);

                const showTip = () => {
                    if (!tooltip) return;
                    tooltip.textContent = `${day.dayLabel} (${day.date}): ${mins} min • ${day.lessonsCompleted} lessons • ${day.quizzesTaken} quizzes`;
                    tooltip.style.left = ((x + barW / 2) / width * 100) + '%';
                    tooltip.style.top = Math.max(0, y - 14) + 'px';
                    tooltip.classList.add('visible');
                };
                const hideTip = () => {
                    if (tooltip) tooltip.classList.remove('visible');
                };

                rect.addEventListener('mouseenter', showTip);
                rect.addEventListener('focus', showTip);
                rect.addEventListener('mouseleave', hideTip);
                rect.addEventListener('blur', hideTip);
                svg.appendChild(rect);

                const xLbl = document.createElementNS('http://www.w3.org/2000/svg', 'text');
                xLbl.setAttribute('x', String(x + barW / 2));
                xLbl.setAttribute('y', String(height - 8));
                xLbl.setAttribute('text-anchor', 'middle');
                xLbl.setAttribute('fill', 'var(--text-muted)');
                xLbl.setAttribute('font-size', '11');
                xLbl.setAttribute('font-weight', '600');
                xLbl.textContent = day.dayLabel;
                svg.appendChild(xLbl);
            });
        });
    }

    /* ----------------------------------------------------------------------
       7. Interactive One-Question-at-a-Time Quiz Runner
       ---------------------------------------------------------------------- */
    function initQuizRunner() {
        const root = document.getElementById('quiz-runner');
        if (!root) return;

        const quizId = Number(root.dataset.quizId);
        let questions = [];
        try {
            questions = JSON.parse(root.dataset.questions || '[]');
        } catch (_) {
            return;
        }
        if (!questions.length) return;

        const state = {
            index: 0,
            answers: {},
            startedAt: Date.now()
        };

        const stageEl = document.getElementById('quiz-stage');
        const resultsEl = document.getElementById('quiz-results');
        const dotsEl = document.getElementById('quiz-dots');
        const progressLabel = document.getElementById('quiz-progress-label');
        const progressFill = document.getElementById('quiz-progress-fill');
        const typeBadge = document.getElementById('quiz-type-badge');
        const promptEl = document.getElementById('quiz-question-prompt');
        const codeCardEl = document.getElementById('quiz-code-card');
        const codeEl = document.getElementById('quiz-code-snippet');
        const answerAreaEl = document.getElementById('quiz-answer-area');
        const hintEl = document.getElementById('quiz-answer-hint');
        const errorBanner = document.getElementById('quiz-error-banner');
        const prevBtn = document.getElementById('quiz-prev-btn');
        const nextBtn = document.getElementById('quiz-next-btn');
        const submitBtn = document.getElementById('quiz-submit-btn');
        const bookmarkBtn = document.getElementById('quiz-exercise-bookmark-btn');

        function clearError() {
            errorBanner.hidden = true;
            errorBanner.textContent = '';
        }

        function renderDots() {
            dotsEl.textContent = '';
            questions.forEach((q, idx) => {
                const dot = document.createElement('button');
                dot.type = 'button';
                dot.className = 'quiz-dot';
                if (idx === state.index) dot.classList.add('current');
                if (state.answers[q.id] && state.answers[q.id].trim() !== '') dot.classList.add('answered');
                dot.textContent = String(idx + 1);
                dot.setAttribute('aria-label', 'Go to question ' + (idx + 1));
                dot.addEventListener('click', () => {
                    clearError();
                    state.index = idx;
                    renderQuestion();
                });
                dotsEl.appendChild(dot);
            });
        }

        function renderQuestion() {
            const q = questions[state.index];
            const total = questions.length;
            progressLabel.textContent = `Question ${state.index + 1} of ${total}`;
            progressFill.style.width = `${Math.round(((state.index + 1) / total) * 100)}%`;
            typeBadge.textContent = q.exerciseTypeLabel;
            promptEl.textContent = q.prompt;

            if (q.codeSnippet) {
                codeCardEl.hidden = false;
                codeEl.textContent = q.codeSnippet;
                codeEl.dataset.rawCode = q.codeSnippet;
                highlightJavaElement(codeEl);
            } else {
                codeCardEl.hidden = true;
            }

            if (bookmarkBtn) {
                bookmarkBtn.dataset.targetId = String(q.id);
                bookmarkBtn.dataset.bookmarkId = q.bookmarkId ? String(q.bookmarkId) : '';
                bookmarkBtn.classList.toggle('bookmarked', Boolean(q.bookmarked));
                bookmarkBtn.setAttribute('aria-pressed', String(Boolean(q.bookmarked)));
            }

            if (q.answerHint) {
                hintEl.hidden = false;
                hintEl.textContent = q.answerHint;
            } else {
                hintEl.hidden = true;
            }

            answerAreaEl.textContent = '';
            const currentAnswer = state.answers[q.id] || '';

            if (q.options && q.options.length > 0) {
                const list = document.createElement('div');
                list.className = 'option-list';
                list.setAttribute('role', 'radiogroup');
                list.setAttribute('aria-label', 'Answer choices');

                q.options.forEach(opt => {
                    const btn = document.createElement('button');
                    btn.type = 'button';
                    btn.className = 'option-card' + (currentAnswer === opt.key ? ' selected' : '');
                    btn.setAttribute('role', 'radio');
                    btn.setAttribute('aria-checked', String(currentAnswer === opt.key));

                    const keySpan = document.createElement('span');
                    keySpan.className = 'option-key';
                    keySpan.textContent = opt.key;

                    const textSpan = document.createElement('span');
                    textSpan.textContent = opt.text;

                    btn.appendChild(keySpan);
                    btn.appendChild(textSpan);
                    btn.addEventListener('click', () => {
                        state.answers[q.id] = opt.key;
                        clearError();
                        renderQuestion();
                    });
                    list.appendChild(btn);
                });
                answerAreaEl.appendChild(list);
            } else {
                const label = document.createElement('label');
                label.className = 'form-label';
                label.setAttribute('for', 'quiz-text-input');
                label.textContent = q.exerciseType === 'PREDICT_OUTPUT' ? 'Predicted Output' : 'Your Answer';

                const input = document.createElement('input');
                input.id = 'quiz-text-input';
                input.type = 'text';
                input.className = 'input';
                input.style.fontFamily = q.exerciseType === 'PREDICT_OUTPUT' ? "'JetBrains Mono', monospace" : 'inherit';
                input.placeholder = q.exerciseType === 'PREDICT_OUTPUT' ? 'Type exact console output...' : 'Type your answer...';
                input.value = currentAnswer;
                input.addEventListener('input', () => {
                    state.answers[q.id] = input.value;
                    clearError();
                    renderDots();
                });

                answerAreaEl.appendChild(label);
                answerAreaEl.appendChild(input);
                setTimeout(() => input.focus(), 0);
            }

            prevBtn.disabled = state.index === 0;
            const isLast = state.index === total - 1;
            nextBtn.hidden = isLast;
            submitBtn.hidden = !isLast;
            renderDots();
        }

        function renderResults(attempt) {
            stageEl.hidden = true;
            resultsEl.hidden = false;
            resultsEl.textContent = '';

            const headerCard = document.createElement('div');
            headerCard.className = 'card';
            headerCard.style.marginBottom = '18px';

            const topRow = document.createElement('div');
            topRow.className = 'card-header-row';
            const title = document.createElement('h2');
            title.className = 'card-title';
            title.textContent = attempt.passed ? 'Great work — Quiz Passed!' : 'Attempt Saved — Review Missed Concepts';

            const badge = document.createElement('span');
            badge.className = 'badge ' + (attempt.passed ? 'badge-success' : 'badge-coral');
            badge.textContent = `${attempt.score}/${attempt.totalQuestions} (${attempt.percentage}%)`;

            topRow.appendChild(title);
            topRow.appendChild(badge);
            headerCard.appendChild(topRow);

            const summaryP = document.createElement('p');
            summaryP.className = 'page-subtitle';
            summaryP.textContent = `Pass threshold: ${attempt.passPercentage}% • Duration: ${attempt.durationSeconds}s. Review every explanation below.`;
            headerCard.appendChild(summaryP);

            const actionRow = document.createElement('div');
            actionRow.style.cssText = 'display:flex;gap:10px;flex-wrap:wrap;margin-top:16px;';

            const retryBtn = document.createElement('button');
            retryBtn.type = 'button';
            retryBtn.className = 'btn btn-primary';
            retryBtn.textContent = 'Retry Quiz';
            retryBtn.addEventListener('click', () => {
                state.index = 0;
                state.answers = {};
                state.startedAt = Date.now();
                resultsEl.hidden = true;
                stageEl.hidden = false;
                renderQuestion();
            });

            const reviewLink = document.createElement('a');
            reviewLink.className = 'btn btn-secondary';
            reviewLink.href = '/practice/attempts/' + attempt.id;
            reviewLink.textContent = 'Open Saved Attempt';

            const progressLink = document.createElement('a');
            progressLink.className = 'btn btn-ghost';
            progressLink.href = '/progress';
            progressLink.textContent = 'View All Progress';

            actionRow.appendChild(retryBtn);
            actionRow.appendChild(reviewLink);
            actionRow.appendChild(progressLink);
            headerCard.appendChild(actionRow);
            resultsEl.appendChild(headerCard);

            attempt.results.forEach((item, idx) => {
                const itemCard = document.createElement('div');
                itemCard.className = 'card';
                itemCard.style.marginBottom = '14px';

                const row = document.createElement('div');
                row.className = 'card-header-row';
                const qTitle = document.createElement('strong');
                qTitle.textContent = `Question ${idx + 1} • ${item.exerciseTypeLabel}`;
                const stBadge = document.createElement('span');
                stBadge.className = 'badge ' + (item.correct ? 'badge-success' : 'badge-danger');
                stBadge.textContent = item.correct ? 'Correct' : 'Incorrect';
                row.appendChild(qTitle);
                row.appendChild(stBadge);
                itemCard.appendChild(row);

                const p = document.createElement('p');
                p.textContent = item.prompt;
                itemCard.appendChild(p);

                if (item.codeSnippet) {
                    const pre = document.createElement('pre');
                    pre.className = 'code-pre';
                    pre.style.borderRadius = '12px';
                    pre.style.background = 'var(--code-bg)';
                    const code = document.createElement('code');
                    code.textContent = item.codeSnippet;
                    highlightJavaElement(code);
                    pre.appendChild(code);
                    itemCard.appendChild(pre);
                }

                const ansMeta = document.createElement('div');
                ansMeta.className = 'card-soft';
                ansMeta.style.marginTop = '12px';
                const yourLine = document.createElement('div');
                yourLine.textContent = 'Your answer: ' + item.submittedAnswer;
                const expectedLine = document.createElement('div');
                expectedLine.style.fontWeight = '700';
                expectedLine.textContent = 'Expected answer: ' + item.correctAnswer;
                const expLine = document.createElement('p');
                expLine.style.margin = '8px 0 0';
                expLine.className = 'muted';
                expLine.textContent = item.explanation;
                ansMeta.appendChild(yourLine);
                if (!item.correct) ansMeta.appendChild(expectedLine);
                ansMeta.appendChild(expLine);
                itemCard.appendChild(ansMeta);

                resultsEl.appendChild(itemCard);
            });
        }

        prevBtn.addEventListener('click', () => {
            if (state.index > 0) {
                clearError();
                state.index--;
                renderQuestion();
            }
        });

        nextBtn.addEventListener('click', () => {
            const q = questions[state.index];
            if (!state.answers[q.id] || state.answers[q.id].trim() === '') {
                errorBanner.hidden = false;
                errorBanner.textContent = 'Please provide an answer before moving to the next question.';
                return;
            }
            clearError();
            state.index++;
            renderQuestion();
        });

        submitBtn.addEventListener('click', async () => {
            const missingIdx = questions.findIndex(q => !state.answers[q.id] || state.answers[q.id].trim() === '');
            if (missingIdx !== -1) {
                state.index = missingIdx;
                renderQuestion();
                errorBanner.hidden = false;
                errorBanner.textContent = `Please answer Question ${missingIdx + 1} before submitting.`;
                return;
            }

            submitBtn.disabled = true;
            submitBtn.textContent = 'Grading...';
            const durationSeconds = Math.max(1, Math.round((Date.now() - state.startedAt) / 1000));
            try {
                const res = await apiFetch('/api/quizzes/' + quizId + '/attempts', {
                    method: 'POST',
                    body: JSON.stringify({ answers: state.answers, durationSeconds })
                });
                renderResults(res.data);
                showToast('Quiz result saved!');
            } catch (err) {
                errorBanner.hidden = false;
                errorBanner.textContent = err.message;
            } finally {
                submitBtn.disabled = false;
                submitBtn.textContent = 'Submit Quiz';
            }
        });

        document.addEventListener('keydown', (e) => {
            if (stageEl.hidden) return;
            const activeTag = document.activeElement && document.activeElement.tagName;
            if (activeTag === 'INPUT' || activeTag === 'TEXTAREA') {
                if (e.key === 'Enter') {
                    e.preventDefault();
                    if (state.index < questions.length - 1) nextBtn.click();
                    else submitBtn.click();
                }
                return;
            }
            const q = questions[state.index];
            if (q && q.options && ['1', '2', '3', '4'].includes(e.key)) {
                const opt = q.options[Number(e.key) - 1];
                if (opt) {
                    state.answers[q.id] = opt.key;
                    clearError();
                    renderQuestion();
                }
            }
        });

        renderQuestion();
    }

    /* ----------------------------------------------------------------------
       8. Java 21 & DSA Playground Workspace
       ---------------------------------------------------------------------- */
    function initPlayground() {
        const workspace = document.getElementById('playground-workspace');
        if (!workspace) return;

        const mode = workspace.dataset.mode || 'dsa';
        const slug = workspace.dataset.slug || '';
        const editor = document.getElementById('playground-editor');
        const starterTemplate = document.getElementById('playground-starter-template');
        const stdinEl = document.getElementById('playground-stdin');
        const runBtn = document.getElementById('playground-run-btn');
        const topRunBtn = document.getElementById('playground-top-run-btn');
        const focusBtn = document.getElementById('playground-focus-btn');
        const resetBtn = document.getElementById('playground-reset-btn');
        const copyBtn = document.getElementById('playground-copy-btn');
        const badgeEl = document.getElementById('playground-run-badge');
        const outputBody = document.getElementById('playground-output-body');
        if (!editor || !runBtn || !outputBody) return;

        let prevSidebarCollapsed = null;
        if (focusBtn) {
            focusBtn.addEventListener('click', () => {
                const nextFocus = !document.body.classList.contains('playground-only');
                document.body.classList.toggle('playground-only', nextFocus);
                focusBtn.setAttribute('aria-pressed', String(nextFocus));
                focusBtn.textContent = nextFocus ? 'Exit Focus Mode' : 'Playground Only';
                if (nextFocus) {
                    prevSidebarCollapsed = document.body.classList.contains('sidebar-collapsed');
                    document.body.classList.add('sidebar-collapsed');
                } else if (prevSidebarCollapsed === false) {
                    document.body.classList.remove('sidebar-collapsed');
                }
            });
        }

        const SANDBOX_PRESETS = {
            hello: {
                code: `import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        var topics = List.of("Syntax", "OOP", "Collections", "Streams");\n        System.out.println("Hello from JavaLab 21 Playground!");\n        topics.stream()\n              .map(String::toUpperCase)\n              .forEach(System.out::println);\n    }\n}`,
                stdin: ''
            },
            scanner: {
                code: `import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.hasNextInt() ? sc.nextInt() : 0;\n        int sum = 0;\n        for (int i = 0; i < n && sc.hasNextInt(); i++) {\n            sum += sc.nextInt();\n        }\n        System.out.println("Sum = " + sum);\n    }\n}`,
                stdin: '4\n10 20 30 40'
            },
            hashmap: {
                code: `import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        String[] words = {"java", "spring", "java", "dsa", "spring", "java"};\n        Map<String, Integer> freq = new LinkedHashMap<>();\n        for (String w : words) {\n            freq.merge(w, 1, Integer::sum);\n        }\n        System.out.println(freq);\n    }\n}`,
                stdin: ''
            },
            recursion: {
                code: `public class Main {\n    static int binarySearch(int[] arr, int target, int lo, int hi) {\n        if (lo > hi) return -1;\n        int mid = lo + (hi - lo) / 2;\n        if (arr[mid] == target) return mid;\n        return arr[mid] < target\n                ? binarySearch(arr, target, mid + 1, hi)\n                : binarySearch(arr, target, lo, mid - 1);\n    }\n\n    public static void main(String[] args) {\n        int[] nums = {2, 5, 8, 12, 16, 23, 38};\n        System.out.println("Index of 16: " + binarySearch(nums, 16, 0, nums.length - 1));\n    }\n}`,
                stdin: ''
            }
        };

        document.querySelectorAll('[data-sandbox-preset]').forEach(btn => {
            btn.addEventListener('click', () => {
                const preset = SANDBOX_PRESETS[btn.dataset.sandboxPreset];
                if (!preset) return;
                editor.value = preset.code;
                if (stdinEl) stdinEl.value = preset.stdin;
                showToast('Loaded preset template');
            });
        });

        editor.addEventListener('keydown', (e) => {
            if (e.key === 'Tab') {
                e.preventDefault();
                const start = editor.selectionStart;
                const end = editor.selectionEnd;
                editor.value = editor.value.substring(0, start) + '    ' + editor.value.substring(end);
                editor.selectionStart = editor.selectionEnd = start + 4;
            } else if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
                e.preventDefault();
                runBtn.click();
            }
        });

        if (resetBtn && starterTemplate) {
            resetBtn.addEventListener('click', () => {
                editor.value = starterTemplate.value;
                showToast('Editor reset to starter template');
            });
        }

        if (copyBtn) {
            copyBtn.addEventListener('click', async () => {
                try {
                    await navigator.clipboard.writeText(editor.value);
                    showToast('Code copied to clipboard');
                } catch (_) {
                    showToast('Copy failed');
                }
            });
        }

        function appendPre(parent, labelText, text) {
            if (!text) return;
            const lbl = document.createElement('div');
            lbl.className = 'muted';
            lbl.style.cssText = 'font-size:0.78rem;font-weight:700;margin-top:10px;';
            lbl.textContent = labelText;
            const pre = document.createElement('pre');
            pre.className = 'console-pre';
            pre.textContent = text;
            parent.appendChild(lbl);
            parent.appendChild(pre);
        }

        async function runCode() {
            const origLabel = runBtn.textContent;
            runBtn.disabled = true;
            if (topRunBtn) topRunBtn.disabled = true;
            runBtn.textContent = 'Running...';
            badgeEl.className = 'badge badge-gold';
            badgeEl.textContent = 'Compiling & Running...';

            try {
                if (mode === 'sandbox') {
                    const res = await apiFetch('/api/playground/run', {
                        method: 'POST',
                        body: JSON.stringify({
                            code: editor.value,
                            stdin: stdinEl ? stdinEl.value : ''
                        })
                    });
                    const r = res.data;
                    badgeEl.className = 'badge ' + (r.success ? 'badge-success' : 'badge-danger');
                    badgeEl.textContent = `${r.status} • ${r.executionMs} ms`;
                    outputBody.textContent = '';

                    if (r.success && !r.stdout && !r.stderr) {
                        const okNote = document.createElement('p');
                        okNote.className = 'muted';
                        okNote.style.margin = '0';
                        okNote.textContent = 'Program compiled and exited cleanly with no output.';
                        outputBody.appendChild(okNote);
                    } else {
                        appendPre(outputBody, 'Standard Output (stdout)', r.stdout);
                        appendPre(outputBody, 'Compiler / Error Output (stderr)', r.stderr);
                    }
                } else {
                    const res = await apiFetch('/api/playground/problems/' + encodeURIComponent(slug) + '/submit', {
                        method: 'POST',
                        body: JSON.stringify({ code: editor.value })
                    });
                    const r = res.data;
                    badgeEl.className = 'badge ' + (r.allPassed ? 'badge-success' : 'badge-coral');
                    badgeEl.textContent = `${r.status} (${r.passedTests}/${r.totalTests}) • ${r.executionMs} ms`;

                    outputBody.textContent = '';
                    const summary = document.createElement('div');
                    summary.className = 'alert ' + (r.allPassed ? 'alert-success' : 'alert-error');
                    summary.style.marginBottom = '10px';
                    summary.textContent = r.allPassed
                        ? `All ${r.totalTests} test cases passed! Solution saved.`
                        : (r.compilerOutput ? 'Compilation or runtime error — see details below.' : `${r.passedTests} of ${r.totalTests} test cases passed.`);
                    outputBody.appendChild(summary);

                    if (r.allPassed) {
                        const probBadge = document.getElementById('dsa-problem-status');
                        if (probBadge) {
                            probBadge.className = 'badge badge-success';
                            probBadge.textContent = 'SOLVED';
                        }
                        showToast('Challenge solved!');
                    }

                    appendPre(outputBody, 'Compiler / Runtime Output', r.compilerOutput);
                    appendPre(outputBody, 'Debug Stdout', r.debugStdout);

                    (r.testCases || []).forEach(tc => {
                        const card = document.createElement('div');
                        card.className = 'test-case-card ' + (tc.passed ? 'pass' : 'fail');

                        const row = document.createElement('div');
                        row.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;';
                        const title = document.createElement('strong');
                        title.textContent = `Test Case ${tc.caseNumber}`;
                        const badge = document.createElement('span');
                        badge.className = 'badge ' + (tc.passed ? 'badge-success' : 'badge-danger');
                        badge.textContent = tc.passed ? 'PASS' : 'FAIL';
                        row.appendChild(title);
                        row.appendChild(badge);
                        card.appendChild(row);

                        const details = document.createElement('div');
                        details.style.cssText = "font-family:'JetBrains Mono',monospace;font-size:0.8rem;";
                        const inLine = document.createElement('div');
                        inLine.textContent = 'Input: ' + tc.input;
                        const expLine = document.createElement('div');
                        expLine.textContent = 'Expected: ' + tc.expected;
                        const actLine = document.createElement('div');
                        actLine.textContent = 'Actual: ' + tc.actual;
                        details.appendChild(inLine);
                        details.appendChild(expLine);
                        details.appendChild(actLine);
                        card.appendChild(details);
                        outputBody.appendChild(card);
                    });
                }
            } catch (err) {
                badgeEl.className = 'badge badge-danger';
                badgeEl.textContent = 'Error';
                outputBody.textContent = '';
                const alert = document.createElement('div');
                alert.className = 'alert alert-error';
                alert.textContent = err.message;
                outputBody.appendChild(alert);
            } finally {
                runBtn.disabled = false;
                if (topRunBtn) topRunBtn.disabled = false;
                runBtn.textContent = origLabel;
            }
        }

        runBtn.addEventListener('click', runCode);
        if (topRunBtn) {
            topRunBtn.addEventListener('click', runCode);
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        initMobileNav();
        initThemeToggles();
        initCodeBlocks();
        initBookmarkButtons();
        initLessonInteractions();
        initWeeklyCharts();
        initQuizRunner();
        initPlayground();
    });
})();
