(function() {
    var projectIcon = document.getElementById('projectIcon');
    var projectPanel = document.getElementById('projectPanel');
    var exploreSection = document.getElementById('exploreSection');
    var exploreResizeHandle = document.getElementById('exploreResizeHandle');
    var editorPane = document.getElementById('editorPane');
    var registersPane = document.getElementById('registersPane');
    var registerResizeHandle = document.getElementById('registerResizeHandle');
    var editorRegistersWrap = document.getElementById('editorRegistersWrap');
    var messagesSection = document.getElementById('messagesSection');
    var messagesResizeHandle = document.getElementById('messagesResizeHandle');

    var DEFAULT_PROJECT_WIDTH = 256;
    var MIN_PROJECT_WIDTH = 180;
    var MAX_PROJECT_WIDTH = 520;
    var MIN_REG_WIDTH = 260;
    var DEFAULT_MESSAGES_HEIGHT = 160;
    var MIN_MESSAGES_HEIGHT = 120;

    var isPanelOpen = true;

    function getProjectPanelWidth() {
        if (!projectPanel) return DEFAULT_PROJECT_WIDTH;
        var rectW = Math.round(projectPanel.getBoundingClientRect().width);
        if (rectW > 20) return rectW;
        var fromData = parseInt(projectPanel.dataset.lastWidth || '', 10);
        if (isFinite(fromData) && fromData > 20) return fromData;
        return DEFAULT_PROJECT_WIDTH;
    }

    function openProjectPanel() {
        if (!projectPanel) return;
        var width = getProjectPanelWidth();
        projectPanel.classList.remove('w-0');
        projectPanel.classList.remove('w-64');
        projectPanel.style.width = width + 'px';
        projectPanel.dataset.lastWidth = String(width);
        isPanelOpen = true;
        if (projectIcon) projectIcon.classList.add('sidebar-icon-active');
    }

    function closeProjectPanel() {
        if (!projectPanel) return;
        var width = Math.round(projectPanel.getBoundingClientRect().width);
        if (width > 20) projectPanel.dataset.lastWidth = String(width);
        projectPanel.classList.remove('w-64');
        projectPanel.classList.add('w-0');
        projectPanel.style.width = '0px';
        isPanelOpen = false;
        if (projectIcon) projectIcon.classList.remove('sidebar-icon-active');
    }

    if (projectPanel) {
        var initWidth = Math.round(projectPanel.getBoundingClientRect().width);
        if (initWidth > 20) {
            projectPanel.dataset.lastWidth = String(initWidth);
            projectPanel.classList.remove('w-64');
            projectPanel.style.width = initWidth + 'px';
        }
    }

    if (projectIcon) {
        projectIcon.addEventListener('click', function() {
            if (isPanelOpen) {
                closeProjectPanel();
            } else {
                openProjectPanel();
            }
        });
    }

    var otherIcons = document.querySelectorAll('.sidebar-icon:not(#projectIcon)');
    otherIcons.forEach(function(icon) {
        icon.addEventListener('click', function() {
            closeProjectPanel();
            document.querySelectorAll('.sidebar-icon').forEach(function(el) {
                el.classList.remove('sidebar-icon-active');
            });
            this.classList.add('sidebar-icon-active');
        });
    });

    if (exploreResizeHandle && exploreSection && projectPanel) {
        var startX = 0;
        var startWidth = 0;
        var draggingExplore = false;

        exploreResizeHandle.addEventListener('mousedown', function(e) {
            if (e.button !== 0) return;
            draggingExplore = true;
            startX = e.clientX;
            startWidth = Math.round(projectPanel.getBoundingClientRect().width);
            if (startWidth < MIN_PROJECT_WIDTH) startWidth = getProjectPanelWidth();
            document.body.classList.add('resizing-active');
            e.preventDefault();
        });

        document.addEventListener('mousemove', function(e) {
            if (!draggingExplore) return;
            var sectionRect = exploreSection.getBoundingClientRect();
            var maxByLayout = Math.max(MIN_PROJECT_WIDTH, Math.floor(window.innerWidth * 0.45));
            var maxWidth = Math.min(MAX_PROJECT_WIDTH, maxByLayout);
            var next = startWidth + (e.clientX - startX);
            if (next < MIN_PROJECT_WIDTH) next = MIN_PROJECT_WIDTH;
            if (next > maxWidth) next = maxWidth;

            projectPanel.classList.remove('w-0');
            projectPanel.classList.remove('w-64');
            projectPanel.style.width = next + 'px';
            projectPanel.dataset.lastWidth = String(next);
            if (sectionRect.width > 0) {
                isPanelOpen = true;
                if (projectIcon) projectIcon.classList.add('sidebar-icon-active');
            }
        });

        document.addEventListener('mouseup', function() {
            if (!draggingExplore) return;
            draggingExplore = false;
            document.body.classList.remove('resizing-active');
        });
    }

    if (registerResizeHandle && registersPane && editorPane && editorRegistersWrap) {
        var draggingReg = false;
        var startRegX = 0;
        var startRegWidth = 0;

        var initRegWidth = Math.round(registersPane.getBoundingClientRect().width);
        if (initRegWidth > 20) {
            registersPane.classList.remove('w-1/3');
            registersPane.style.width = initRegWidth + 'px';
            registersPane.style.flex = '0 0 ' + initRegWidth + 'px';
            editorPane.style.flex = '1 1 auto';
        }

        registerResizeHandle.addEventListener('mousedown', function(e) {
            if (e.button !== 0) return;
            draggingReg = true;
            startRegX = e.clientX;
            startRegWidth = Math.round(registersPane.getBoundingClientRect().width);
            document.body.classList.add('resizing-active');
            e.preventDefault();
        });

        document.addEventListener('mousemove', function(e) {
            if (!draggingReg) return;
            var wrapRect = editorRegistersWrap.getBoundingClientRect();
            var maxRegWidth = Math.max(MIN_REG_WIDTH, Math.floor(wrapRect.width * 0.65));
            var nextReg = startRegWidth - (e.clientX - startRegX);
            if (nextReg < MIN_REG_WIDTH) nextReg = MIN_REG_WIDTH;
            if (nextReg > maxRegWidth) nextReg = maxRegWidth;

            registersPane.classList.remove('w-1/3');
            registersPane.style.width = nextReg + 'px';
            registersPane.style.flex = '0 0 ' + nextReg + 'px';
            editorPane.style.flex = '1 1 auto';
        });

        document.addEventListener('mouseup', function() {
            if (!draggingReg) return;
            draggingReg = false;
            document.body.classList.remove('resizing-active');
        });
    }

    if (messagesResizeHandle && messagesSection && editorRegistersWrap) {
        var draggingMessages = false;
        var startMessagesY = 0;
        var startMessagesHeight = 0;

        var initMessagesHeight = Math.round(messagesSection.getBoundingClientRect().height);
        if (initMessagesHeight > 20) {
            messagesSection.style.height = initMessagesHeight + 'px';
            messagesSection.style.flex = '0 0 ' + initMessagesHeight + 'px';
        } else {
            messagesSection.style.height = DEFAULT_MESSAGES_HEIGHT + 'px';
            messagesSection.style.flex = '0 0 ' + DEFAULT_MESSAGES_HEIGHT + 'px';
        }

        messagesResizeHandle.addEventListener('mousedown', function(e) {
            if (e.button !== 0) return;
            draggingMessages = true;
            startMessagesY = e.clientY;
            startMessagesHeight = Math.round(messagesSection.getBoundingClientRect().height);
            document.body.classList.add('resizing-active-y');
            e.preventDefault();
        });

        document.addEventListener('mousemove', function(e) {
            if (!draggingMessages) return;
            var mainRect = editorRegistersWrap.parentElement.getBoundingClientRect();
            var maxMessagesHeight = Math.max(MIN_MESSAGES_HEIGHT, Math.floor(mainRect.height * 0.55));
            var nextMessages = startMessagesHeight - (e.clientY - startMessagesY);
            if (nextMessages < MIN_MESSAGES_HEIGHT) nextMessages = MIN_MESSAGES_HEIGHT;
            if (nextMessages > maxMessagesHeight) nextMessages = maxMessagesHeight;
            messagesSection.style.height = nextMessages + 'px';
            messagesSection.style.flex = '0 0 ' + nextMessages + 'px';
        });

        document.addEventListener('mouseup', function() {
            if (!draggingMessages) return;
            draggingMessages = false;
            document.body.classList.remove('resizing-active-y');
        });
    }
})();

(function() {
    var fileMenuButton = document.getElementById('fileMenuButton');
    var editMenuButton = document.getElementById('editMenuButton');
    var runMenuButton = document.getElementById('runMenuButton');
    var settingsMenuButton = document.getElementById('settingsMenuButton');
    var helpMenuButton = document.getElementById('helpMenuButton');
    var toolsMenuButton = document.getElementById('toolsMenuButton');
    var fileDropdown = document.getElementById('fileDropdown');
    var editDropdown = document.getElementById('editDropdown');
    var runDropdown = document.getElementById('runDropdown');
    var settingsDropdown = document.getElementById('settingsDropdown');
    var helpDropdown = document.getElementById('helpDropdown');
    var toolsDropdown = document.getElementById('toolsDropdown');

    var menuMap = [
        [fileMenuButton, fileDropdown],
        [editMenuButton, editDropdown],
        [runMenuButton, runDropdown],
        [settingsMenuButton, settingsDropdown],
        [toolsMenuButton, toolsDropdown],
        [helpMenuButton, helpDropdown]
    ];

    menuMap.forEach(function(item) {
        var dropdown = item[1];
        if (dropdown) {
            dropdown.classList.add('dropdown-menu');
        }
    });

    function hideAllMenus(callback) {
        var visibleMenus = [];
        menuMap.forEach(function(item) {
            var dropdown = item[1];
            if (dropdown && !dropdown.classList.contains('hidden')) {
                visibleMenus.push(dropdown);
                dropdown.classList.remove('show');
                dropdown.classList.add('hide');
            }
        });

        if (visibleMenus.length > 0) {
            setTimeout(function() {
                visibleMenus.forEach(function(dropdown) {
                    dropdown.classList.add('hidden');
                    dropdown.classList.remove('hide');
                });
                if (callback) callback();
            }, 150);
        } else if (callback) {
            callback();
        }
    }

    function showMenu(dropdown) {
        if (!dropdown) return;
        dropdown.classList.remove('hidden', 'hide');
        dropdown.classList.add('show');
    }

    menuMap.forEach(function(item) {
        var button = item[0];
        var dropdown = item[1];
        if (button && dropdown) {
            button.addEventListener('click', function(e) {
                e.stopPropagation();
                var isHidden = dropdown.classList.contains('hidden');
                hideAllMenus(function() {
                    if (isHidden) {
                        showMenu(dropdown);
                    }
                });
            });
        }
    });

    document.addEventListener('click', function() {
        hideAllMenus();
    });

    window.hideAllMenus = hideAllMenus;
})();

var codeEditor = document.getElementById('codeEditor');
var lineNumberColumn = document.getElementById('lineNumberColumn');
var showLineNumbersCheckbox = document.getElementById('showLineNumbers');
var editorStatus = document.getElementById('editorStatus');
var messagesPane = document.getElementById('messagesPane');
var larsMessagesPane = document.getElementById('larsMessagesPane');
var runIoPane = document.getElementById('runIoPane');
var tabLarsMessages = document.getElementById('tabLarsMessages');
var tabRunIo = document.getElementById('tabRunIo');
var btnClearMessages = document.getElementById('btnClearMessages');
var tabEdit = document.getElementById('tabEdit');
var tabExecute = document.getElementById('tabExecute');
var editView = document.getElementById('editView');
var executeView = document.getElementById('executeView');
var runSpeedSlider = document.getElementById('runSpeedSlider');
var runSpeedLabel = document.getElementById('runSpeedLabel');
var fileTabs = document.getElementById('fileTabs');

/** 是否已对本会话中的程序成功汇编；未成功时除 Assemble 外 Run 相关控件禁用 */
window.programReadyToRun = false;

/**
 * 最近一次执行快照中的 runState（如 running / paused），供 PRD FR-13：运行中 Stop 不得被「未汇编」门闸误挡。
 */
window.executeRunStateSnapshot = window.executeRunStateSnapshot || 'paused';

/** 须先成功汇编才可用的运行动作（不含 Stop：Stop 在 running 时亦须可达） */
var RUN_ACTIONS_NEED_ASSEMBLE = ['run-go', 'run-step', 'run-reset', 'run-backstep', 'run-pause'];

function updateRunControlsUI() {
    var assembled = !!window.programReadyToRun;
    var running = window.executeRunStateSnapshot === 'running';
    document.querySelectorAll('button[data-action]').forEach(function(btn) {
        var a = btn.getAttribute('data-action');
        // PRD FR-13：Stop 在 Go 连续运行期间必须可点；不得与 programReadyToRun 完全绑定
        if (a === 'run-stop') {
            var stopOk = assembled || running;
            btn.disabled = !stopOk;
            btn.setAttribute('aria-disabled', stopOk ? 'false' : 'true');
            btn.classList.toggle('opacity-50', !stopOk);
            btn.classList.toggle('cursor-not-allowed', !stopOk);
            btn.classList.toggle('pointer-events-none', !stopOk);
            if (!stopOk) {
                btn.setAttribute('title', '请先成功汇编并使用 Go 进入运行后，或运行中再使用 Stop。');
            } else {
                btn.removeAttribute('title');
            }
            return;
        }
        if (RUN_ACTIONS_NEED_ASSEMBLE.indexOf(a) === -1) return;
        btn.disabled = !assembled;
        btn.setAttribute('aria-disabled', assembled ? 'false' : 'true');
        btn.classList.toggle('opacity-50', !assembled);
        btn.classList.toggle('cursor-not-allowed', !assembled);
        btn.classList.toggle('pointer-events-none', !assembled);
    });
    if (runSpeedSlider) {
        runSpeedSlider.disabled = !assembled;
        runSpeedSlider.classList.toggle('opacity-50', !assembled);
        runSpeedSlider.classList.toggle('cursor-not-allowed', !assembled);
    }
    if (runSpeedLabel) {
        runSpeedLabel.classList.toggle('text-gray-400', !assembled);
        runSpeedLabel.classList.toggle('text-gray-800', assembled);
    }
    var runSpeedWrap = document.getElementById('executeRunSpeedWrap');
    if (runSpeedWrap) {
        runSpeedWrap.classList.toggle('opacity-50', !assembled);
        runSpeedWrap.classList.toggle('pointer-events-none', !assembled);
    }
}

function applyEditorFontSize(px) {
    window.editorFontSize = px;
    if (codeEditor) {
        codeEditor.style.fontSize = px + 'px';
    }
    if (lineNumberColumn) {
        lineNumberColumn.style.fontSize = px + 'px';
    }
}

function applyTheme(theme) {
    window.currentTheme = theme;
    var root = document.body || document.documentElement;
    if (theme === 'dark') {
        root.classList.add('theme-dark');
    } else {
        root.classList.remove('theme-dark');
    }
}

applyEditorFontSize(window.editorFontSize || LARS_CONFIG.DEFAULT_FONT_SIZE);
applyTheme(window.currentTheme || LARS_CONFIG.DEFAULT_THEME);

function appendMessage(text) {
    var time = new Date().toLocaleTimeString();
    var line = document.createElement('div');
    line.className = 'mt-1';
    line.textContent = '[' + time + '] ' + text;
    var targetPane = larsMessagesPane || messagesPane;
    if (targetPane) {
        targetPane.appendChild(line);
        targetPane.scrollTop = targetPane.scrollHeight;
    }
}

/** PRD：后端返回 SESSION_* 等错误时，由 api.js 派发此事件，统一写入 Lars Messages */
window.addEventListener('lars-session-error', function(ev) {
    var d = ev && ev.detail ? ev.detail : {};
    var msg = '[会话] ' + (d.message || d.errorCode || '请刷新页面后重试');
    appendMessage(msg);
});

window.lastLarsMessages = '';

function updateLarsMessages(messages) {
    if (typeof messages !== 'string') return;
    if (messages === window.lastLarsMessages) return;
    
    var displayMessages = messages;
    if (window.clearedLarsMessagesLength > 0 && messages.length >= window.clearedLarsMessagesLength) {
        var expectedCleared = messages.substring(0, window.clearedLarsMessagesLength);
        if (expectedCleared === window.clearedLarsMessagesText) {
            displayMessages = messages.substring(window.clearedLarsMessagesLength);
        }
    }
    
    window.lastLarsMessages = messages;
    if (!displayMessages.trim()) return;
    var lines = displayMessages.split('\n');
    var hasError = false;
    lines.forEach(function(line) {
        var trimmed = line.trim();
        if (!trimmed) return;
        if (trimmed.indexOf('Error') !== -1 || trimmed.indexOf('error') !== -1 || trimmed.indexOf('terminated with errors') !== -1) {
            hasError = true;
        }
        window.appendMessage(trimmed);
    });
    if (hasError && typeof window.programReadyToRun !== 'undefined') {
        window.programReadyToRun = false;
        if (typeof window.updateRunControlsUI === 'function') {
            window.updateRunControlsUI();
        }
    }
}

window.currentMessagesTab = 'larsMessages';
window.messagesTabTransitioning = false;

function setMessagesTab(tab) {
    if (window.messagesTabTransitioning || window.currentMessagesTab === tab) return;
    if (!larsMessagesPane || !runIoPane || !tabLarsMessages || !tabRunIo) return;
    
    window.messagesTabTransitioning = true;
    var outgoingPane = tab === 'runIo' ? larsMessagesPane : runIoPane;
    var incomingPane = tab === 'runIo' ? runIoPane : larsMessagesPane;
    var outgoingTab = tab === 'runIo' ? tabLarsMessages : tabRunIo;
    var incomingTab = tab === 'runIo' ? tabRunIo : tabLarsMessages;
    
    outgoingTab.classList.remove('messages-tab-active');
    outgoingTab.classList.add('text-gray-600', 'hover:bg-secondary/20');
    incomingTab.classList.add('messages-tab-active');
    incomingTab.classList.remove('text-gray-600', 'hover:bg-secondary/20');
    
    outgoingPane.classList.add('messages-pane-fade-out');
    
    setTimeout(function() {
        outgoingPane.classList.remove('messages-pane-active');
        outgoingPane.classList.add('messages-pane-inactive');
        outgoingPane.classList.remove('messages-pane-fade-out');
        
        incomingPane.classList.remove('messages-pane-inactive');
        incomingPane.classList.add('messages-pane-fade-in');
        
        setTimeout(function() {
            incomingPane.classList.remove('messages-pane-fade-in');
            incomingPane.classList.add('messages-pane-active');
            window.currentMessagesTab = tab;
            window.messagesTabTransitioning = false;
        }, 300);
    }, 150);
}

function switchToRunIo() {
    setMessagesTab('runIo');
}

if (tabLarsMessages) {
    tabLarsMessages.addEventListener('click', function() {
        setMessagesTab('larsMessages');
    });
}

if (tabRunIo) {
    tabRunIo.addEventListener('click', function() {
        setMessagesTab('runIo');
    });
}

window.clearedLarsMessagesText = '';
window.clearedLarsMessagesLength = 0;
window.clearedRunIoText = '';
window.clearedRunIoLength = 0;

if (btnClearMessages) {
    btnClearMessages.addEventListener('click', function() {
        if (window.currentMessagesTab === 'runIo') {
            if (runIoPane) {
                window.clearedRunIoText = window.lastRunIo || '';
                window.clearedRunIoLength = window.clearedRunIoText.length;
                runIoPane.textContent = '';
            }
        } else {
            var targetPane = larsMessagesPane || messagesPane;
            if (targetPane) {
                window.clearedLarsMessagesText = window.lastLarsMessages || '';
                window.clearedLarsMessagesLength = window.clearedLarsMessagesText.length;
                targetPane.innerHTML = '';
                appendMessage('Messages cleared.');
            }
        }
    });
}

function getEditorText() {
    if (!codeEditor) return '';
    var lineEls = Array.from(codeEditor.children).filter(function(el) {
        return el && el.classList && el.classList.contains('editor-line');
    });
    if (lineEls.length > 0) {
        return lineEls.map(function(el) {
            return String(el.textContent || '').replace(/\u200B/g, '');
        }).join('\n');
    }
    return String(codeEditor.innerText || '').replace(/\u200B/g, '');
}

function updateLineNumbersFromEditor() {
    if (!lineNumberColumn || !codeEditor) return;
    var lineDivs = Array.from(codeEditor.querySelectorAll(':scope > .editor-line'));
    var domCount = lineDivs.length > 0 ? lineDivs.length : 0;

    var txt = String(codeEditor.innerText || '').replace(/\u200B/g, '');
    var innerCount = (txt.length === 0) ? 1 : (txt.split(/\r?\n/).length || 1);

    var baseCount = Math.max(domCount, innerCount, 1);
    var lines = baseCount + 1;

    lineNumberColumn.innerHTML = '';
    for (var i = 1; i <= lines; i++) {
        var d = document.createElement('div');
        d.textContent = String(i);
        lineNumberColumn.appendChild(d);
    }
}

function renderEditorLine(div, line) {
    var raw = String(line || '');
    if (!raw) {
        div.innerHTML = '<br>';
        return;
    }

    var hashIdx = raw.indexOf('#');
    var codePart = hashIdx >= 0 ? raw.slice(0, hashIdx) : raw;
    var commentPart = hashIdx >= 0 ? raw.slice(hashIdx) : '';

    var renderCodePart = function(part) {
        if (!part) return;

        var trimmed = part.trim();
        if (trimmed.endsWith(':') && trimmed.indexOf(' ') === -1 && trimmed.indexOf('\t') === -1) {
            div.appendChild(document.createTextNode(part));
            return;
        }

        var m = part.match(/^(\s*)(.*)$/);
        var leading = m ? m[1] : '';
        var rest = m ? m[2] : part;

        var tokenEnd = (function() {
            var i = rest.search(/[ \t]/);
            return i >= 0 ? i : -1;
        })();

        if (tokenEnd === -1) {
            if (rest) {
                div.appendChild(document.createTextNode(leading));
                var span = document.createElement('span');
                span.className = 'text-primary';
                span.textContent = rest;
                div.appendChild(span);
            } else {
                div.appendChild(document.createTextNode(part));
            }
            return;
        }

        var token = rest.slice(0, tokenEnd);
        var afterToken = rest.slice(tokenEnd);

        if (!token) {
            div.appendChild(document.createTextNode(part));
            return;
        }

        div.appendChild(document.createTextNode(leading));
        var span = document.createElement('span');
        span.className = 'text-primary';
        span.textContent = token;
        div.appendChild(span);
        div.appendChild(document.createTextNode(afterToken));
    };

    div.textContent = '';
    renderCodePart(codePart);

    if (commentPart) {
        var cspan = document.createElement('span');
        cspan.className = 'text-green-600';
        cspan.textContent = commentPart;
        div.appendChild(cspan);
    }
}

function setEditorText(text) {
    if (!codeEditor) return;
    codeEditor.innerHTML = '';
    codeEditor.setAttribute('contenteditable', 'true');
    window.editorDirty = false;
    window.executeStale = true;
    window.programReadyToRun = false;
    updateRunControlsUI();
    text.split(/\r?\n/).forEach(function(line) {
        var div = document.createElement('div');
        div.className = 'editor-line';
        renderEditorLine(div, line);
        codeEditor.appendChild(div);
    });
    updateLineNumbersFromEditor();
}

function updateLineNumbers() {
    updateLineNumbersFromEditor();
}

var editorChangeDebounceTimer = null;
function onEditorContentChanged() {
    window.editorDirty = true;
    window.executeStale = true;
    window.programReadyToRun = false;
    updateRunControlsUI();

    updateLineNumbersFromEditor();

    try {
        var text = getEditorText();
        var rawKey = window.currentFileKey || window.currentFilePath;
        var key = typeof window.normalizeFilePathKey === 'function' && rawKey
            ? window.normalizeFilePathKey(rawKey)
            : rawKey;
        if (key && window.openFilesMap) {
            var prev = window.openFilesMap.get(key);
            window.openFilesMap.set(key, {
                name: (prev && prev.name) ? prev.name : (key.split(/[\\/]+/).pop() || key),
                content: text
            });
            if (window.openFilesDirty) {
                window.openFilesDirty.set(key, true);
            }
        }
    } catch (err) {}

    if (executeView && !executeView.classList.contains('hidden')) {
        if (typeof window.invalidateExecuteViewCaches === 'function') {
            window.invalidateExecuteViewCaches();
        }
    }
}

if (codeEditor) {
    codeEditor.addEventListener('mousedown', function(e) {
        requestAnimationFrame(function() {
            try {
                codeEditor.setAttribute('contenteditable', 'true');
                codeEditor.focus();
            } catch (err) {}
        });
    });
    codeEditor.addEventListener('focus', function() {
        try {
            codeEditor.setAttribute('contenteditable', 'true');
        } catch (err) {}
    });
    codeEditor.addEventListener('input', function() {
        if (editorChangeDebounceTimer) clearTimeout(editorChangeDebounceTimer);
        editorChangeDebounceTimer = setTimeout(onEditorContentChanged, 80);
    });
}

updateLineNumbersFromEditor();
updateRunControlsUI();

if (showLineNumbersCheckbox) {
    showLineNumbersCheckbox.addEventListener('change', function() {
        if (lineNumberColumn) {
            lineNumberColumn.style.display = this.checked ? 'block' : 'none';
        }
    });
}

var currentMode = 'edit';
var isTransitioning = false;

if (editView) {
    editView.classList.add('view-panel');
}
if (executeView) {
    executeView.classList.add('view-panel');
}

function setActiveMode(mode) {
    if (isTransitioning || currentMode === mode) return;

    var outgoing = currentMode;
    var incoming = mode;

    var outgoingView = outgoing === 'edit' ? editView : executeView;
    var incomingView = incoming === 'edit' ? editView : executeView;

    if (!outgoingView || !incomingView) return;

    isTransitioning = true;

    if (incoming === 'edit') {
        if (tabEdit) tabEdit.classList.add('tab-active');
        if (tabExecute) tabExecute.classList.remove('tab-active');
    } else {
        if (tabEdit) tabEdit.classList.remove('tab-active');
        if (tabExecute) tabExecute.classList.add('tab-active');
    }

    outgoingView.classList.add('fade-out');

    setTimeout(function() {
        outgoingView.classList.add('hidden');
        outgoingView.classList.remove('fade-out');

        incomingView.classList.remove('hidden');
        incomingView.classList.add('slide-in-' + (incoming === 'execute' ? 'right' : 'left'));

        setTimeout(function() {
            incomingView.classList.remove('slide-in-right', 'slide-in-left');
            currentMode = mode;
            isTransitioning = false;
            if (incoming === 'execute') {
                if (typeof window.startExecuteRefresh === 'function') window.startExecuteRefresh();
                window.executeStale = true;
            } else if (incoming === 'edit') {
                if (typeof window.stopExecuteRefresh === 'function') window.stopExecuteRefresh();
            }
        }, 300);
    }, 150);
}

if (tabEdit) {
    tabEdit.addEventListener('click', function() {
        setActiveMode('edit');
    });
}

if (tabExecute) {
    tabExecute.addEventListener('click', function() {
        setActiveMode('execute');
    });
}

if (runSpeedSlider && runSpeedLabel) {
    runSpeedSlider.addEventListener('input', function() {
        var val = this.value;
        runSpeedLabel.textContent = val + ' inst/s';
    });
}

window.appendMessage = appendMessage;
window.updateLarsMessages = updateLarsMessages;
window.getEditorText = getEditorText;
window.setEditorText = setEditorText;
window.setActiveMode = setActiveMode;
window.updateLineNumbers = updateLineNumbers;
window.updateLineNumbersFromEditor = updateLineNumbersFromEditor;
window.renderEditorLine = renderEditorLine;
window.onEditorContentChanged = onEditorContentChanged;
window.applyEditorFontSize = applyEditorFontSize;
window.applyTheme = applyTheme;
window.codeEditor = codeEditor;
window.lineNumberColumn = lineNumberColumn;
window.editView = editView;
window.executeView = executeView;
window.fileTabs = fileTabs;
window.messagesPane = messagesPane;
window.larsMessagesPane = larsMessagesPane;
window.runIoPane = runIoPane;
window.setMessagesTab = setMessagesTab;
window.switchToRunIo = switchToRunIo;
window.updateRunControlsUI = updateRunControlsUI;
