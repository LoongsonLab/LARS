(function() {
    var tabLarsMessages = document.getElementById('tabLarsMessages');
    var tabRunIo = document.getElementById('tabRunIo');
    var tabAiAssistant = document.getElementById('tabAiAssistant');
    var larsMessagesPane = document.getElementById('larsMessagesPane');
    var runIoPane = document.getElementById('runIoPane');
    var aiAssistantPane = document.getElementById('aiAssistantPane');
    var aiAssistantMessages = document.getElementById('aiAssistantMessages');
    var aiQuestionInput = document.getElementById('aiQuestionInput');
    var btnAskAi = document.getElementById('btnAskAi');
    var aiAssistantStatus = document.getElementById('aiAssistantStatus');

    // AI Settings Elements
    var btnAiSettings = document.getElementById('btnAiSettings');
    var aiSettingsPanel = document.getElementById('aiSettingsPanel');
    var inputAiKey = document.getElementById('inputAiKey');
    var inputAiBase = document.getElementById('inputAiBase');
    var inputAiModel = document.getElementById('inputAiModel');
    var btnSaveAiSettings = document.getElementById('btnSaveAiSettings');
    var btnResetAiSettings = document.getElementById('btnResetAiSettings');
    var btnCloseAiSettings = document.getElementById('btnCloseAiSettings');

    function loadSavedAiSettings() {
        var saved = localStorage.getItem('LARS_AI_SETTINGS');
        if (saved) {
            try {
                var settings = JSON.parse(saved);
                if (inputAiKey) inputAiKey.value = settings.openai_api_key || '';
                if (inputAiBase) inputAiBase.value = settings.openai_base_url || '';
                if (inputAiModel) inputAiModel.value = settings.openai_model || 'glm-5';
            } catch (e) {
                console.error('Failed to load AI settings:', e);
            }
        } else {
            if (inputAiModel) inputAiModel.value = 'glm-5';
        }
    }

    function saveAiSettings() {
        var settings = {
            openai_api_key: inputAiKey ? inputAiKey.value.trim() : '',
            openai_base_url: inputAiBase ? inputAiBase.value.trim() : '',
            openai_model: inputAiModel ? inputAiModel.value.trim() : 'glm-5'
        };
        localStorage.setItem('LARS_AI_SETTINGS', JSON.stringify(settings));
        if (aiSettingsPanel) aiSettingsPanel.classList.add('hidden');
    }

    function resetAiSettings() {
        if (inputAiKey) inputAiKey.value = '';
        if (inputAiBase) inputAiBase.value = '';
        if (inputAiModel) inputAiModel.value = 'glm-5';
        localStorage.removeItem('LARS_AI_SETTINGS');
    }

    function getAiSettings() {
        return {
            openai_api_key: inputAiKey ? inputAiKey.value.trim() : '',
            openai_base_url: inputAiBase ? inputAiBase.value.trim() : '',
            openai_model: inputAiModel ? inputAiModel.value.trim() : 'glm-5'
        };
    }

    function switchMessageTab(tab) {
        var tabs = [tabLarsMessages, tabRunIo, tabAiAssistant];
        var panes = [larsMessagesPane, runIoPane, aiAssistantPane];
        tabs.forEach(function(btn) {
            if (!btn) return;
            if (btn.id === tab) {
                btn.classList.add('messages-tab-active');
                btn.classList.remove('text-gray-600');
            } else {
                btn.classList.remove('messages-tab-active');
                btn.classList.add('text-gray-600');
            }
        });
        panes.forEach(function(pane) {
            if (!pane) return;
            var active = (tab === 'tabLarsMessages' && pane === larsMessagesPane)
                || (tab === 'tabRunIo' && pane === runIoPane)
                || (tab === 'tabAiAssistant' && pane === aiAssistantPane);
            pane.classList.toggle('messages-pane-active', active);
            pane.classList.toggle('messages-pane-inactive', !active);
        });
    }

    function hasLarsErrorText(text) {
        if (!text) return false;
        return /(error|errors|exception|failed|terminated with errors|invalid|runtime exception|assemble:\s*operation completed with errors|go:\s*execution terminated with errors|step:\s*execution terminated with errors|reset:\s*execution terminated with errors|stop:\s*execution terminated with errors|backstep:\s*execution terminated with errors|错误|异常|失败)/i.test(String(text));
    }

    function switchToLarsMessagesOnError(text) {
        if (hasLarsErrorText(text)) {
            switchMessageTab('tabLarsMessages');
        }
    }

    function appendAiBubble(role, text, fileOps) {
        if (!aiAssistantMessages) return;
        var wrap = document.createElement('div');
        wrap.className = role === 'user'
            ? 'flex justify-end'
            : 'flex justify-start';

        var bubble = document.createElement('div');
        bubble.className = role === 'user'
            ? 'max-w-[88%] rounded-2xl rounded-br-md bg-primary text-white px-4 py-2 text-sm leading-6 whitespace-pre-wrap shadow-sm'
            : 'max-w-[92%] rounded-2xl rounded-bl-md border border-gray-200 bg-white px-4 py-3 text-sm leading-6 whitespace-pre-wrap text-gray-800 shadow-sm';

        // If there are file operations, show them as a summary before the text
        if (fileOps && fileOps.length > 0) {
            var opsDiv = document.createElement('div');
            opsDiv.style.cssText = 'margin-bottom:8px;padding:6px 10px;border-radius:8px;background:#f0fdf4;border:1px solid #bbf7d0;font-size:13px;';
            var opsHtml = '<strong style="color:#16a34a;">\ud83d\udcc1 \u6587\u4ef6\u64cd\u4f5c\uff1a</strong><br>';
            fileOps.forEach(function(op) {
                var icon = op.op === 'write' ? '\u270f\ufe0f \u5df2\u4fee\u6539' : '\ud83d\udc41\ufe0f \u5df2\u8bfb\u53d6';
                var color = op.op === 'write' ? '#ea580c' : '#6b7280';
                opsHtml += '<span style="color:' + color + ';">' + icon + ': <code>' + escapeHtml(op.path) + '</code></span><br>';
            });
            opsDiv.innerHTML = opsHtml;
            bubble.appendChild(opsDiv);
        }

        var textNode = document.createElement('span');
        textNode.textContent = text || '';
        bubble.appendChild(textNode);

        wrap.appendChild(bubble);
        aiAssistantMessages.appendChild(wrap);
        aiAssistantMessages.scrollTop = aiAssistantMessages.scrollHeight;
        var scroller = aiAssistantMessages.parentElement;
        if (scroller) scroller.scrollTop = scroller.scrollHeight;
    }

    function setAiBusy(busy, hint) {
        if (btnAskAi) btnAskAi.disabled = !!busy;
        if (aiQuestionInput) aiQuestionInput.disabled = !!busy;
        if (aiAssistantStatus) {
            aiAssistantStatus.textContent = hint || (busy ? 'AI 助手正在分析…' : '');
        }
    }

    /**
     * PRD FR-9 / §6.3：AI 请求中的 larsMessages、runIo 须与「本会话快照已渲染到页签」的 DOM 一致，
     * 禁止以 window.lastLarsMessages / window.lastRunIo 为唯一来源（避免错误轮询残留污染）。
     */
    function collectAiContext() {
        var settings = getAiSettings();
        return {
            question: aiQuestionInput ? aiQuestionInput.value : '',
            currentFilePath: window.currentFilePath || window.currentFileKey || '',
            currentCode: typeof window.getEditorText === 'function' ? window.getEditorText() : '',
            larsMessages: larsMessagesPane ? String(larsMessagesPane.textContent || '') : '',
            runIo: runIoPane ? String(runIoPane.textContent || '') : '',
            openai_api_key: settings.openai_api_key,
            openai_base_url: settings.openai_base_url,
            openai_model: settings.openai_model
        };
    }

    function appendAiStreamBubble() {
        if (!aiAssistantMessages) return null;
        var wrap = document.createElement('div');
        wrap.className = 'flex justify-start';

        var bubble = document.createElement('div');
        bubble.className = 'max-w-[92%] rounded-2xl rounded-bl-md border border-gray-200 bg-white px-4 py-3 text-sm leading-6 whitespace-pre-wrap text-gray-800 shadow-sm';

        var textNode = document.createElement('span');
        bubble.appendChild(textNode);

        var cursorSpan = document.createElement('span');
        cursorSpan.className = 'ai-cursor-blink';
        cursorSpan.textContent = '▍';
        cursorSpan.style.cssText = 'color:#6366f1;animation:blink-cursor 0.8s step-end infinite;';
        bubble.appendChild(cursorSpan);

        wrap.appendChild(bubble);
        aiAssistantMessages.appendChild(wrap);
        aiAssistantMessages.scrollTop = aiAssistantMessages.scrollHeight;
        var scroller = aiAssistantMessages.parentElement;
        if (scroller) scroller.scrollTop = scroller.scrollHeight;

        return { wrap: wrap, bubble: bubble, textNode: textNode, cursorSpan: cursorSpan };
    }

    async function askAi() {
        var payload = collectAiContext();
        if (!payload.question || !payload.question.trim()) {
            setAiBusy(false, '请先输入问题。');
            if (aiQuestionInput) aiQuestionInput.focus();
            return;
        }
        switchMessageTab('tabAiAssistant');
        appendAiBubble('user', payload.question.trim());
        if (aiQuestionInput) aiQuestionInput.value = '';
        setAiBusy(true, 'AI 助手正在分析…');

        var streamEls = appendAiStreamBubble();
        var fullText = '';
        var hadError = false;

        await LARS_API.aiAskStream(
            payload,
            function onToken(token) {
                fullText += token;
                if (streamEls && streamEls.textNode) {
                    streamEls.textNode.textContent = fullText;
                    aiAssistantMessages.scrollTop = aiAssistantMessages.scrollHeight;
                    var scroller = aiAssistantMessages.parentElement;
                    if (scroller) scroller.scrollTop = scroller.scrollHeight;
                }
            },
            function onDone() {
                if (streamEls && streamEls.cursorSpan && streamEls.cursorSpan.parentNode) {
                    streamEls.cursorSpan.parentNode.removeChild(streamEls.cursorSpan);
                }
                if (!fullText && !hadError) {
                    if (streamEls && streamEls.textNode) {
                        streamEls.textNode.textContent = '模型没有返回可显示的文本。';
                    }
                }
                setAiBusy(false, '本次问答已完成。');
                refreshPageAfterAiChat();
            },
            function onError(err) {
                hadError = true;
                fullText += (fullText ? '\n' : '') + '请求失败：' + (err || '未知错误');
                if (streamEls && streamEls.textNode) {
                    streamEls.textNode.textContent = fullText;
                }
                setAiBusy(false, '调用失败，请检查后端服务与 API KEY 配置。');
                refreshPageAfterAiChat();
            }
        );
    }

    /** Escape HTML special chars for safe insertion */
    function escapeHtml(s) {
        if (!s) return '';
        return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }

    /** Refresh file tree and reload current file if it was modified by AI */
    async function refreshAfterAiFileOps(fileOps) {
        if (typeof window.openFolderPaths !== 'undefined') {
            fileOps.forEach(function(op) {
                var p = (op.path || '').replace(/\\/g, '/');
                var parts = p.split('/');
                var accumulated = '';
                for (var i = 0; i < parts.length - 1; i++) {
                    accumulated = accumulated ? accumulated + '/' + parts[i] : parts[i];
                    window.openFolderPaths.add(accumulated);
                }
            });
        }
        if (typeof window.fetchAndRenderProjectTree === 'function') {
            window.fetchAndRenderProjectTree();
        }
        var currentPath = window.currentFilePath || window.currentFileKey || '';
        if (currentPath) {
            var writtenPaths = fileOps
                .filter(function(op) { return op.op === 'write'; })
                .map(function(op) { return op.path.replace(/\\/g, '/'); });
            var normalizedCurrent = currentPath.replace(/\\/g, '/');
            var shouldReload = writtenPaths.some(function(wp) {
                return normalizedCurrent.endsWith(wp) || normalizedCurrent === wp;
            });
            if (shouldReload && typeof LARS_API !== 'undefined') {
                try {
                    var content = await LARS_API.fetchText('/api/fs/file?path=' + encodeURIComponent(currentPath));
                    if (typeof window.setEditorText === 'function') {
                        window.setEditorText(content);
                    }
                } catch (e) { /* ignore reload errors */ }
            }
        }
    }

    /** 每次 AI 问答完成后自动刷新页面：文件树 + 当前文件 + 执行视图 */
    async function refreshPageAfterAiChat() {
        if (typeof window.fetchAndRenderProjectTree === 'function') {
            window.fetchAndRenderProjectTree();
        }
        var currentPath = window.currentFilePath || window.currentFileKey || '';
        if (currentPath && typeof LARS_API !== 'undefined') {
            try {
                var content = await LARS_API.fetchText('/api/fs/file?path=' + encodeURIComponent(currentPath));
                if (typeof window.setEditorText === 'function') {
                    window.setEditorText(content);
                }
            } catch (e) { /* ignore */ }
        }
        if (typeof window.refreshExecuteSummary === 'function') window.refreshExecuteSummary();
        if (typeof window.refreshExecuteText === 'function') window.refreshExecuteText(true);
        if (typeof window.refreshExecuteLabels === 'function') window.refreshExecuteLabels();
        if (typeof window.refreshExecuteData === 'function') window.refreshExecuteData();
    }

    if (tabLarsMessages) tabLarsMessages.addEventListener('click', function() { switchMessageTab('tabLarsMessages'); });
    if (tabRunIo) tabRunIo.addEventListener('click', function() { switchMessageTab('tabRunIo'); });
    if (tabAiAssistant) tabAiAssistant.addEventListener('click', function() { switchMessageTab('tabAiAssistant'); });
    if (btnAskAi) btnAskAi.addEventListener('click', askAi);
    
    // AI Settings Listeners
    if (btnAiSettings) {
        btnAiSettings.addEventListener('click', function(e) {
            e.stopPropagation();
            if (aiSettingsPanel) aiSettingsPanel.classList.toggle('hidden');
        });
    }
    if (btnCloseAiSettings) {
        btnCloseAiSettings.addEventListener('click', function(e) {
            e.stopPropagation();
            if (aiSettingsPanel) aiSettingsPanel.classList.add('hidden');
        });
    }
    if (btnSaveAiSettings) btnSaveAiSettings.addEventListener('click', function() {
        saveAiSettings();
    });
    if (btnResetAiSettings) btnResetAiSettings.addEventListener('click', resetAiSettings);
    if (aiSettingsPanel) {
        aiSettingsPanel.addEventListener('click', function(e) { e.stopPropagation(); });
    }
    document.addEventListener('click', function(e) {
        if (aiSettingsPanel && !aiSettingsPanel.classList.contains('hidden')) {
            if (btnAiSettings && btnAiSettings.contains(e.target)) return;
            aiSettingsPanel.classList.add('hidden');
        }
    });

    if (aiQuestionInput) {
        aiQuestionInput.addEventListener('keydown', async function(e) {
            if (e.key === 'Enter' && !e.shiftKey) {
                e.preventDefault();
                await askAi();
            }
        });
    }

    window.switchToRunIo = function() {
        switchMessageTab('tabRunIo');
    };
    window.switchToLarsMessages = function() {
        switchMessageTab('tabLarsMessages');
    };
    window.switchToAiAssistant = function() {
        switchMessageTab('tabAiAssistant');
    };

    loadSavedAiSettings();

    window.appendMessage = function(line) {
        if (!larsMessagesPane) return;
        var next = (line == null ? '' : String(line));
        larsMessagesPane.textContent += (larsMessagesPane.textContent ? '\n' : '') + next;
        window.lastLarsMessages = larsMessagesPane.textContent;
        larsMessagesPane.scrollTop = larsMessagesPane.scrollHeight;
        switchToLarsMessagesOnError(next);
    };

    window.updateLarsMessages = function(text) {
        if (!larsMessagesPane) return;
        window.lastLarsMessages = text || '';
        var display = window.lastLarsMessages;
        if (window.clearedLarsMessagesLength > 0 && display.length >= window.clearedLarsMessagesLength) {
            var expectedCleared = display.substring(0, window.clearedLarsMessagesLength);
            if (expectedCleared === window.clearedLarsMessagesText) {
                display = display.substring(window.clearedLarsMessagesLength);
            }
        }
        if (larsMessagesPane.textContent !== display) {
            larsMessagesPane.textContent = display;
            larsMessagesPane.scrollTop = larsMessagesPane.scrollHeight;
        }
        switchToLarsMessagesOnError(display);
    };

    switchMessageTab('tabLarsMessages');
})();
