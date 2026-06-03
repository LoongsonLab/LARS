window.openFilesMap = window.openFilesMap || new Map();
window.openFilesDirty = window.openFilesDirty || new Map();
window.currentFileKey = window.currentFileKey || null;
window.editorDirty = window.editorDirty || false;
window.executeStale = window.executeStale || true;

function ensureSaveModal() {
    var modal = document.getElementById('saveConfirmModal');
    if (modal) return modal;
    modal = document.createElement('div');
    modal.id = 'saveConfirmModal';
    modal.className = 'hidden fixed inset-0 z-50 flex items-center justify-center bg-black/25';
    modal.innerHTML =
        '<div class="lars-help-dialog rounded-lg shadow-2xl border w-[520px] max-w-[92vw]">' +
        '<div class="lars-help-header px-4 py-3 border-b flex items-center justify-between">' +
        '<div class="text-sm font-semibold lars-help-title">保存修改</div>' +
        '<button id="saveConfirmClose" class="lars-help-close-btn w-6 h-6 rounded flex items-center justify-center"><i class="fa fa-times"></i></button>' +
        '</div>' +
        '<div class="px-4 py-4 text-sm lars-help-content">' +
        '<p id="saveConfirmText"></p>' +
        '</div>' +
        '<div class="px-4 py-3 border-t lars-help-header flex items-center justify-end space-x-2">' +
        '<button id="saveConfirmCancel" class="px-3 py-1.5 text-xs rounded border lars-help-close-btn">取消</button>' +
        '<button id="saveConfirmDiscard" class="px-3 py-1.5 text-xs rounded border lars-help-close-btn">不保存</button>' +
        '<button id="saveConfirmSave" class="px-3 py-1.5 text-xs rounded bg-primary text-white hover:opacity-90">保存并继续</button>' +
        '</div>' +
        '</div>';
    document.body.appendChild(modal);
    return modal;
}

function showSaveConfirmDialog(fileName) {
    return new Promise(function(resolve) {
        var modal = ensureSaveModal();
        var text = modal.querySelector('#saveConfirmText');
        var btnClose = modal.querySelector('#saveConfirmClose');
        var btnCancel = modal.querySelector('#saveConfirmCancel');
        var btnDiscard = modal.querySelector('#saveConfirmDiscard');
        var btnSave = modal.querySelector('#saveConfirmSave');
        var done = false;
        function finish(choice) {
            if (done) return;
            done = true;
            modal.classList.add('hidden');
            resolve(choice);
        }
        text.textContent = '文件 "' + (fileName || '当前文件') + '" 已修改，是否先保存后再继续？';
        btnClose.onclick = function() { finish('cancel'); };
        btnCancel.onclick = function() { finish('cancel'); };
        btnDiscard.onclick = function() { finish('discard'); };
        btnSave.onclick = function() { finish('save'); };
        modal.onclick = function(e) {
            if (e.target === modal) finish('cancel');
        };
        modal.classList.remove('hidden');
    });
}

/**
 * PRD v2.0 F2：File → Save 仅将当前编辑器内容通过浏览器「另存为」或下载保存为 .asm，不调用 POST /api/fs/save。
 * @returns {Promise<{ local: true, name: string }>}
 */
async function saveCurrentEditorToSource() {
    var content = window.getEditorText();
    if (typeof content !== 'string') content = '';
    var rawKey = window.currentFileKey || window.currentFilePath;
    var suggested = 'untitled.asm';
    if (rawKey) {
        var base = String(rawKey).split(/[\\/]+/).pop() || '';
        if (/\.(asm|s)$/i.test(base)) suggested = base;
        else if (base) suggested = base.replace(/\.[^.]+$/, '') + '.asm';
    }

    if (typeof window.showSaveFilePicker === 'function') {
        try {
            var handle = await window.showSaveFilePicker({
                suggestedName: suggested,
                types: [{
                    description: 'LoongArch 汇编源',
                    accept: {
                        'text/plain': ['.asm', '.s', '.S'],
                        'application/octet-stream': ['.asm']
                    }
                }]
            });
            var writable = await handle.createWritable();
            await writable.write(new Blob([content], { type: 'text/plain;charset=utf-8' }));
            await writable.close();
            window.editorDirty = false;
            var savedName = handle.name || suggested;
            window.appendMessage('已保存：' + savedName);
            return { local: true, name: savedName };
        } catch (e) {
            if (e && e.name === 'AbortError') {
                window.appendMessage('已取消保存。');
                throw e;
            }
            var msg = e && e.message ? e.message : String(e);
            window.appendMessage('保存失败：' + msg);
            throw e;
        }
    }

    try {
        var blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
        var url = URL.createObjectURL(blob);
        var a = document.createElement('a');
        a.href = url;
        var dl = /\.asm$/i.test(suggested) ? suggested : (suggested.replace(/\.s$/i, '') + '.asm');
        if (!/\.(asm|s)$/i.test(dl)) dl = dl + '.asm';
        a.download = dl;
        a.style.display = 'none';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
        window.editorDirty = false;
        window.appendMessage('已保存（下载）：' + a.download);
        return { local: true, name: a.download };
    } catch (e2) {
        var msg2 = e2 && e2.message ? e2.message : String(e2);
        window.appendMessage('保存失败：' + msg2);
        throw e2;
    }
}

function actionNeedsSavePrompt(action) {
    return action === 'file-new'
        || action === 'file-open'
        || action === 'file-exit'
        || action === 'run-assemble'
        || action === 'run-go'
        || action === 'run-step'
        || action === 'run-reset'
        || action === 'run-stop'
        || action === 'run-backstep';
}

async function handleActionCore(action) {
    switch (action) {
        case 'file-new':
            window.virtualWorkspace = null;
            window.currentLocalTree = null;
            if (window.projectTree) {
                window.projectTree.innerHTML = '<div class="text-center py-8 text-gray-400"><i class="fa fa-folder-open-o text-3xl mb-3"></i><p class="text-sm">请通过 File -> Open 打开本地文件或文件夹</p></div>';
            }
            window.currentFileKey = null;
            window.currentFilePath = null;
            window.editorDirty = false;
            if (window.fileTabs) {
                window.fileTabs.classList.remove('hidden');
                window.fileTabs.innerHTML = '';
                var newTab = document.createElement('button');
                newTab.className = 'px-4 py-1.5 text-sm border-r border-gray-200 bg-accent/10 shadow-sm flex items-center space-x-2';
                newTab.dataset.filePath = '';
                newTab.innerHTML = '<span>untitled.asm</span><i class="fa fa-circle text-xs text-primary"></i><i class="fa fa-times text-xs text-gray-400 hover:text-gray-700 cursor-pointer tab-close"></i>';
                window.fileTabs.appendChild(newTab);
                var newClose = newTab.querySelector('.tab-close');
                if (newClose) {
                    newClose.addEventListener('click', function(e) {
                        e.stopPropagation();
                        e.preventDefault();
                        closeTabWithUnifiedSavePrompt(newTab, '', true);
                    });
                }
            }
            window.setEditorText('');
            if (typeof window.setActiveMode === 'function') {
                window.setActiveMode('edit');
            }
            window.appendMessage('New file created (unsaved buffer).');
            break;
        case 'file-open':
            if (window.showOpenFileDialog && typeof window.showOpenFileDialog === 'function') {
                window.showOpenFileDialog();
            } else {
                window.appendMessage('Open File dialog is not available.');
            }
            break;
        case 'file-save':
            try {
                await saveCurrentEditorToSource();
            } catch (err) {
                if (err && err.name === 'AbortError') break;
                window.appendMessage('Save failed: ' + (err && err.message ? err.message : String(err)));
            }
            break;
        case 'file-exit':
            window.appendMessage('Exit requested (browser tab will not be closed automatically).');
            break;
        case 'edit-undo':
            document.execCommand && document.execCommand('undo');
            break;
        case 'edit-redo':
            document.execCommand && document.execCommand('redo');
            break;
        case 'edit-cut':
            document.execCommand && document.execCommand('cut');
            break;
        case 'edit-copy':
            document.execCommand && document.execCommand('copy');
            break;
        case 'edit-paste':
            document.execCommand && document.execCommand('paste');
            break;
        case 'run-assemble':
            // 本机已打开文件用 currentFilePath；虚拟工作区（含文件夹模式）仅有逻辑路径 currentFileKey 时，用其 basename 作为 name、整段作为 path 供报错定位
            var effectivePath = window.currentFilePath;
            var nameFromKey = (window.currentFileKey && String(window.currentFileKey).split(/[\\/]+/).pop()) || '';
            var effectiveName = (effectivePath && effectivePath.split(/[\\/]+/).pop()) || nameFromKey || 'buffer.asm';
            var logicalPathForApi = effectivePath || window.currentFileKey || '';
            try {
                // PRD F1 / 路径 B：存在本机绝对路径、或虚拟工作区已选中逻辑文件 → 仅汇编当前编辑器中的该文件源码；否则静默默认示例
                var hasBoundCodeFile = (function() {
                    var p = window.currentFilePath;
                    if (p != null && String(p).trim() !== '') return true;
                    var k = window.currentFileKey;
                    return k != null && String(k).trim() !== '';
                })();
                var res;
                var responsePathLabel = effectivePath || effectiveName;
                if (!hasBoundCodeFile) {
                    // 无 path：后端使用 .env 中 LARS_WEB_DEFAULT_PROGRAM；不要求前端弹出「使用示例」提示
                    res = await fetch(LARS_CONFIG.API_BASE + '/api/run/assemble-web', { method: 'POST', credentials: 'include' });
                } else if (window.editorDirty || !effectivePath) {
                    var source = window.getEditorText();
                    var queryName = encodeURIComponent(effectiveName);
                    var pathQuery = logicalPathForApi
                        ? '&path=' + encodeURIComponent(String(logicalPathForApi).replace(/\\/g, '/'))
                        : '';
                    res = await fetch(LARS_CONFIG.API_BASE + '/api/run/assemble-source?name=' + queryName + pathQuery, {
                        method: 'POST',
                        credentials: 'include',
                        headers: { 'Content-Type': 'text/plain; charset=utf-8' },
                        body: source
                    });
                } else {
                    var path = LARS_CONFIG.API_RUN_PATHS['run-assemble'] + '?path=' + encodeURIComponent(effectivePath);
                    try {
                        res = await fetch(LARS_CONFIG.API_BASE + path, { method: 'POST', credentials: 'include' });
                    } catch (fetchErr) {
                        var src = window.getEditorText();
                        var qn = encodeURIComponent(effectiveName);
                        var pq = logicalPathForApi
                            ? '&path=' + encodeURIComponent(String(logicalPathForApi).replace(/\\/g, '/'))
                            : '';
                        res = await fetch(LARS_CONFIG.API_BASE + '/api/run/assemble-source?name=' + qn + pq, {
                            method: 'POST',
                            credentials: 'include',
                            headers: { 'Content-Type': 'text/plain; charset=utf-8' },
                            body: src
                        });
                    }
                }
                var data = await res.json().catch(function() { return {}; });
                if (!res.ok) {
                    var e = new Error((data && data.error) || 'Assemble failed');
                    e.payload = data;
                    throw e;
                }
                if (typeof window.setActiveMode === 'function') window.setActiveMode('execute');
                if (typeof window.switchToRunIo === 'function') window.switchToRunIo();
                if (data && data.path) {
                    responsePathLabel = data.path;
                }
                var assemblePathLabel = responsePathLabel;
                var lines = window.LARS_MESSAGES && window.LARS_MESSAGES.formatAssembleSuccess
                    ? window.LARS_MESSAGES.formatAssembleSuccess(assemblePathLabel)
                    : ['Assemble: operation completed successfully.'];
                lines.forEach(function(line) { window.appendMessage(line); });
                window.programReadyToRun = true;
                window.lastLarsMessages = '';
                window.clearedLarsMessagesText = '';
                window.clearedLarsMessagesLength = 0;
                window.lastRunIo = '';
                window.clearedRunIoText = '';
                window.clearedRunIoLength = 0;
                if (typeof window.updateRunControlsUI === 'function') window.updateRunControlsUI();
                window.executeStale = false;
                if (typeof window.syncExecuteView === 'function') {
                    await window.syncExecuteView({ followLastWrite: false });
                }
            } catch (err) {
                window.programReadyToRun = false;
                if (typeof window.updateRunControlsUI === 'function') window.updateRunControlsUI();
                var payload = err && err.payload ? err.payload : null;
                var lines = window.LARS_MESSAGES && window.LARS_MESSAGES.formatAssembleError
                    ? window.LARS_MESSAGES.formatAssembleError(payload, err && err.message)
                    : ['Assemble: operation completed with errors.', (err && err.message) || 'Unknown error.'];
                lines.forEach(function(line) { window.appendMessage(line); });
            }
            break;
        case 'run-go':
        case 'run-step':
        case 'run-reset':
        case 'run-stop':
        case 'run-backstep':
            // PRD FR-13：Stop 在 running 时必须可达，不得仅受 programReadyToRun 阻挡（例如编辑器误触导致未汇编标志）
            if (action === 'run-stop') {
                if (!window.programReadyToRun && window.executeRunStateSnapshot !== 'running') {
                    window.appendMessage('Stop：当前无可停止的运行；请先成功汇编，或在 Go 连续运行期间使用 Stop。');
                    break;
                }
            } else if (!window.programReadyToRun) {
                window.appendMessage('请先执行 Assemble 成功汇编后再使用 Go / Step / Reset 等运行操作。');
                break;
            }
            var runPath = LARS_CONFIG.API_RUN_PATHS[action];
            if (runPath) {
                try {
                    var res = await fetch(LARS_CONFIG.API_BASE + runPath, { method: 'POST', credentials: 'include' });
                    var data = await res.json().catch(function() { return {}; });
                    if (!res.ok) {
                        var e = new Error((data && data.error) || (action + ' failed'));
                        e.payload = data;
                        throw e;
                    }
                    if (typeof window.setActiveMode === 'function') window.setActiveMode('execute');
                    var lines = window.LARS_MESSAGES && window.LARS_MESSAGES.formatRunSuccess
                        ? window.LARS_MESSAGES.formatRunSuccess(action, data)
                        : ['API ' + action + ': ' + (data.status || JSON.stringify(data))];
                    lines.forEach(function(line) { window.appendMessage(line); });
                    window.executeStale = false;
                    if (typeof window.syncExecuteView === 'function') {
                        await window.syncExecuteView({
                            followLastWrite: action !== 'run-reset'
                        });
                    }
                } catch (err) {
                    var payload = err && err.payload ? err.payload : null;
                    var lines = window.LARS_MESSAGES && window.LARS_MESSAGES.formatRunError
                        ? window.LARS_MESSAGES.formatRunError(action, payload, err && err.message)
                        : [action + ': failed - ' + ((err && err.message) || 'Unknown error.')];
                    lines.forEach(function(line) { window.appendMessage(line); });
                }
            } else {
                window.appendMessage(action + ': no API path.');
            }
            break;
        case 'settings-font':
            var currentFs = window.editorFontSize || LARS_CONFIG.DEFAULT_FONT_SIZE;
            var inputFs = prompt('请输入编辑器字体大小（单位：px）', String(currentFs));
            if (inputFs == null) break;
            var vFs = parseInt(inputFs, 10);
            if (!isFinite(vFs) || vFs < 8 || vFs > 40) {
                window.appendMessage('Invalid font size, must be 8-40.');
                break;
            }
            window.applyEditorFontSize(vFs);
            window.appendMessage('Editor font size set to ' + vFs + 'px.');
            break;
        case 'settings-theme':
            var nextTheme = window.currentTheme === 'dark' ? 'light' : 'dark';
            window.applyTheme(nextTheme);
            window.appendMessage('Theme switched to ' + nextTheme + '.');
            break;
        case 'help-help':
            showLarsHelpModal();
            break;
        case 'help-about':
            alert('LARS 1.0 Web Mock\nLoongArch Assembler & Runtime Simulator');
            break;
        default:
            break;
    }
}

async function handleAction(action) {
    if (!actionNeedsSavePrompt(action) || !window.editorDirty) {
        await handleActionCore(action);
        return;
    }
    var rawKey = window.currentFileKey || window.currentFilePath;
    var key = typeof window.normalizeFilePathKey === 'function' && rawKey
        ? window.normalizeFilePathKey(rawKey)
        : rawKey;
    var fileName = (key && window.openFilesMap && window.openFilesMap.get(key) && window.openFilesMap.get(key).name)
        || (key ? key.split(/[\\/]+/).pop() : 'untitled.asm');
    var choice = await showSaveConfirmDialog(fileName);
    if (choice === 'cancel') return;
    if (choice === 'discard') {
        await handleActionCore(action);
        return;
    }
    try {
        await saveCurrentEditorToSource();
        await handleActionCore(action);
    } catch (err) {
        if (err && err.name === 'AbortError') return;
        window.appendMessage('Save failed: ' + (err && err.message ? err.message : String(err)));
    }
}

function bindActionButtons() {
    var dropdowns = [
        document.getElementById('fileDropdown'),
        document.getElementById('editDropdown'),
        document.getElementById('runDropdown'),
        document.getElementById('settingsDropdown'),
        document.getElementById('helpDropdown')
    ];
    dropdowns.forEach(function(drop) {
        if (!drop) return;
        drop.querySelectorAll('button[data-action]').forEach(function(btn) {
            btn.addEventListener('click', function(e) {
                e.stopPropagation();
                var action = btn.dataset.action;
                window.hideAllMenus && window.hideAllMenus();
                handleAction(action);
            });
        });
    });

    document.querySelectorAll('.btn-tool[data-action]').forEach(function(btn) {
        btn.addEventListener('click', function() {
            var action = btn.dataset.action;
            handleAction(action);
        });
    });

    // PRD FR-13 / §5：Execute 顶栏 DOM 若被替换，一次性 querySelector 绑定会丢；改为在 #executeView 上委托点击
    var executeViewRoot = document.getElementById('executeView');
    if (executeViewRoot && !executeViewRoot.dataset.larsActionDelegated) {
        executeViewRoot.dataset.larsActionDelegated = '1';
        executeViewRoot.addEventListener('click', function(ev) {
            var t = ev.target;
            if (!t || typeof t.closest !== 'function') return;
            var btn = t.closest('button[data-action]');
            if (!btn || !executeViewRoot.contains(btn)) return;
            var action = btn.getAttribute('data-action') || btn.dataset.action;
            if (action) handleAction(action);
        });
    }
}

window.handleAction = handleAction;
window.bindActionButtons = bindActionButtons;
window.showSaveConfirmDialog = showSaveConfirmDialog;
window.saveCurrentEditorToSource = saveCurrentEditorToSource;

var larsHelpContent = {
intro: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Introduction</h4>' +
'<p>LARS, the <b>L</b>oongArch <b>A</b>ssembly and <b>R</b>untime <b>S</b>imulator, will assemble and simulate the execution of LoongArch assembly language programs. It can be used either from a command line or through its integrated development environment (IDE). LARS is written in Java and requires at least Release 1.5 of the J2SE Java Runtime Environment (JRE) to work. It is distributed as an executable JAR file.</p>' +
'<p>As of Release 4.0, LARS assembles and simulates approximately 50 basic instructions of the LoongArch-32 instruction set, 13 pseudo-instructions or instruction variations, the 22 syscall functions mainly for console and file I/O defined by SPIM, and an additional 18 syscalls for other uses such as MIDI output, random number generation and more. These are listed in separate help tabs. It supports seven different memory addressing modes for load and store instructions: <tt>label</tt>, <tt>immed</tt>, <tt>label+immed</tt>, <tt>($reg)</tt>, <tt>label($reg)</tt>, <tt>immed($reg)</tt>, and <tt>label+immed($reg)</tt>, where <tt>immed</tt> is an integer up to 32 bits. A setting is available to disallow use of pseudo-instructions and extended instruction formats and memory addressing modes.</p>' +
'<p>Our guiding reference in implementing the instruction set has been <i>Fundamentals of Assembly Language Programming Based on LoongArch</i> (by Sun Guoyun, Ao Qi, and Wang Rui) summarizes the integer instructions of LoongArch-32 in Chapter 3, which focuses on the basic integer instructions of LoongArch. At the same time, the <i>la-asm-manual</i> summarizes the pseudo-instructions of LoongArch-32.</p>' +
'<p>The LARS IDE provides program editing and assembling but its real strength is its support for interactive debugging. The programmer can easily set and remove execution breakpoints or step through execution forward or backward (undo) while viewing and directly editing register and memory contents.</p>',

ide: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Using LARS through its Integrated Development Environment (IDE)</h4>' +
'<p>The IDE is invoked when LARS is run with no command arguments, e.g. <tt>java -jar LARS.jar</tt>. It may also be launched from a graphical interface by double-clicking the <tt>LARS.jar</tt> icon that represents this executable JAR file. The IDE provides basic editing, assembling and execution capabilities. Hopefully it is intuitive to use. Here are comments on some features.</p>' +
'<ul>' +
'<li><b>Menus and Toolbar</b>: Most menu items have equivalent toolbar icons. If the function of a toolbar icon is not obvious, just hover the mouse over it and a tool tip will soon appear. Nearly all menu items also have keyboard shortcuts. Any menu item not appropriate in a given situation is disabled.</li>' +
'<li><b>Editor</b>: LARS includes two integrated text editors. The default editor, new in Release 4.0, features syntax-aware color highlighting of most LoongArch language elements and popup instruction guides. The original, generic, text editor without these features is still available and can be selected in the Editor Settings dialog. It supports a single font which can be modified in the Editor Settings dialog. The bottom border of either editor includes the cursor line and column position and there is a checkbox to display line numbers. They are displayed outside the editing area. If you use an external editor, LARS provides a convenience setting that will automatically assemble a file as soon as it is opened. See the Settings menu.</li>' +
'<li><b>Message Areas</b>: There are two tabbed message areas at the bottom of the screen. The <i>Run I/O</i> tab is used at runtime for displaying console output and entering console input as program execution progresses. You have the option of entering console input into a pop-up dialog then echoes to the message area. The <i>LARS Messages</i> tab is used for other messages such as assembly or runtime errors and informational messages. You can click on assembly error messages to select the corresponding line of code in the editor.</li>' +
'<li><b>LoongArch Registers</b>: LoongArch registers are displayed at all times, even when you are editing and not running a program. While writing your program, this serves as a useful reference for register names and their conventional uses (hover mouse over the register name to see tool tips). There are three register tabs: the Register File (integer registers $0 through $31 plus StableCountHigh, StableCountLow and the Program Counter), selected Coprocessor 0 registers (exceptions and interrupts), and Coprocessor 1 floating point registers.</li>' +
'<li><b>Assembly</b>: Select <i>Assemble</i> from the <i>Run</i> menu or the corresponding toolbar icon to assemble the file currently in the Edit tab. Prior to Release 3.1, only one file could be assembled and run at a time. Releases 3.1 and later provide a primitive Project capability. To use it, go to the <i>Settings</i> menu and check <i>Assemble operation applies to all files in current directory.</i> Subsequently, the assembler will assemble the current file as the "main" program and also assemble all other assembly files (*.asm; *.s) in the same directory. The results are linked and if all these operations were successful the program can be executed. Labels that are declared global with the ".globl" directive may be referenced in any of the other files in the project. There is also a setting that permits automatic loading and assembly of a selected exception handler file. LARS uses the LoongArch32 starting address for exception handlers: 0x80000180.</li>' +
'<li><b>Execution</b>: Once a LoongArch program successfully assembles, the registers are initialized and three windows in the Execute tab are filled: <i>Text Segment</i>, <i>Data Segment</i>, and <i>Program Labels</i>. The major execution-time features are described below.</li>' +
'<li><b>Labels Window</b>: Display of the Labels window (symbol table) is controlled through the Settings menu. When displayed, you can click on any label or its associated address to center and highlight the contents of that address in the Text Segment window or Data Segment window as appropriate.</li>' +
'</ul>' +
'<p>The assembler and simulator are invoked from the IDE when you select the <i>Assemble</i>, <i>Go</i>, or <i>Step</i> operations from the <i>Run</i> menu or their corresponding toolbar icons or keyboard shortcuts. LARS messages are displayed on the <i>LARS Messages</i> tab of the message area at the bottom of the screen. Runtime console input and output is handled in the <i>Run I/O</i> tab.</p>',

debugging: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Interactive Debugging Features</h4>' +
'<p>LARS provides many features for interactive debugging through its Execute pane. Features include:</p>' +
'<ul>' +
'<li>In <i>Step</i> mode, the next instruction to be simulated is highlighted and memory content displays are updated at each step.</li>' +
'<li>Select the <i>Go</i> option if you want to simulate continually. It can also be used to continue simulation from a paused (step, breakpoint, pause) state.</li>' +
'<li>Breakpoints are easily set and reset using the check boxes next to each instruction displayed in the Text Segment window. <i>New in Release 3.8:</i> You can temporarily suspend breakpoints using Toggle Breakpoints in the Run menu or by clicking the "Bkpt" column header in the Text Segment window. Repeat, to re-activate.</li>' +
'<li>When running in the <i>Go</i> mode, you can select the simulation speed using the Run Speed slider. Available speeds range from .05 instructions per second (20 seconds between steps) up to 30 instructions per second, then above this offers an "unlimited" speed. When using "unlimited" speed, code highlighting and memory display updating are turned off while simulating (but it executes really fast!). When a breakpoint is reached, highlighting and updating occur. Run speed can be adjusted while the program is running.</li>' +
'<li>When running in the <i>Go</i> mode, you can pause or stop simulation at any time using the <i>Pause</i> or <i>Stop</i> features. The former will pause execution and update the display, as if you were stepping or at a breakpoint. The latter will terminate execution and display final memory and register values. If running at "unlimited" speed, the system may not respond immediately but it will respond.</li>' +
'<li>You have the ability to interactively step "backward" through program execution one instruction at a time to "undo" execution steps. It will buffer up to 2000 of the most recent execution steps (this limit is stored in a properties file and can be changed). It will undo changes made to LoongArch memory, registers or condition flags, but not console or file I/O. This should be a great debugging aid. It is available anytime execution is paused and at termination (even if terminated due to exception).</li>' +
'<li>When program execution is paused or terminated, select <i>Reset</i> to reset all memory cells and registers to their initial post-assembly values. In fact, Reset is implemented by re-assembling the program.</li>' +
'<li>Memory addresses and values, and register values, can be viewed in either decimal or hexadecimal format. All data are stored in little-endian byte order (each word consists of byte 3 followed by byte 2 then 1 then 0). Note that each word can hold 4 characters of a string and those 4 characters will appear in the reverse order from that of the string literal.</li>' +
'<li>Data segment contents are displayed 512 bytes at a time (with scrolling) starting with the data segment base address (0x10010000). Navigation buttons are provided to change the display to the next section of memory, the previous, or back to the initial (home) range. A combo box is also provided to view memory contents in the vicinity of the stack pointer (contents of LoongArch $sp register), thread pointer (contents of LoongArch $tp register), the heap base address (0x10040000), .extern globals (0x10000000), the kernel data segment (0x90000000), or memory-mapped IO (MMIO, 0xFFFF0000). Meanwhile, raw text segment contents can also be displayed.</li>' +
'<li>Contents of any data segment memory word and almost any LoongArch register can be modified by editing its displayed table cell. Double-click on a cell to edit it and press the Enter key when finished typing the new value. If you enter an invalid 32-bit integer, the word INVALID appears in the cell and memory/register contents are not affected. Values can be entered in either decimal or hexadecimal (leading "0x"). Negative hexadecimal values can be entered in either two\'s complement or signed format. Note that three of the integer registers (zero, program counter, return address) cannot be edited.</li>' +
'<li>If the setting for Self-Modifying Code is enabled (disabled by default, look in the Settings menu), text segment binary code can be modified using the same technique described above. It can also be modified by double-clicking on a cell in the Text Segment display\'s Code column.</li>' +
'<li>Contents of cells representing floating point registers can be edited as described above and will accept valid hexadecimal or decimal floating point values. Since each double-precision register overlays two single-precision registers, any changes to a double-precision register will affect one or both of the displayed contents of its corresponding single-precision registers. Changes to a single-precision register will affect the display of its corresponding double-precision register. Values entered in hexadecimal need to conform to IEEE-754 format. Values entered in decimal are entered using decimal points and E-notation (e.g. 12.5e3 is 12.5 times 10 cubed).</li>' +
'<li>Cell contents can be edited during program execution and once accepted will apply starting with the next instruction to be executed.</li>' +
'<li>Clicking on a Labels window entry will cause the location associated with that label to be centered and highlighted in the Text Segment or Data Segment window as appropriate. Note the Labels window is not displayed by default but can be by selecting it from the Settings menu.</li>' +
'</ul>',

settings: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Configuration Settings</h4>' +
'<p>Releases 3.0 and later include a Settings menu. The Editor and Exception Handler items launch a dialog but the rest are each controlled by a checkbox for selecting or deselecting it (checked means true, unchecked means false). Settings and their default values are:</p>' +
'<ol>' +
'<li><b>Display the Labels window in the Execute tab.</b> Default value is <b>false</b>. If selected, the Labels window, which shows the name and associated address for each label defined in the program, will be displayed to the right of the Text Segment.</li>' +
'<li><b>Provide program arguments to the LoongArch program.</b> Default value is <b>false</b>. New in Release 3.5. If selected, a text field will appear at the top of the Text Segment Display. Any argument values in this text field at the time of program execution will be stored in LoongArch memory prior to execution. The argument count (argc) will be placed in register $a0, and the address of an array of null-terminated strings containing the arguments (argv) will be placed in register $a1. These values are also available on the runtime stack ($sp).</li>' +
'<li><b>Popup Dialog for input syscalls (5,6,7,8,12).</b> New in Release 4.0. Default value is <b>false</b>. If selected, runtime console input will be entered using popup dialogs (this was the only option prior to Release 4.0). Otherwise, input is entered directly into the Run I/O tab at the bottom of the screen.</li>' +
'<li><b>Display memory addresses in hexadecimal.</b> Default value is <b>true</b>. If deselected, addresses will be displayed in decimal. This setting can also be toggled in a checkbox on the lower border of the Data Segment Window.</li>' +
'<li><b>Display memory and register contents in hexadecimal.</b> Default value is <b>true</b>. If deselected, values will be displayed in decimal. This setting can also be toggled in a checkbox on the lower border of the Data Segment Window.</li>' +
'<li><b>Assemble a file automatically as soon as it is opened,</b> and initialize the File Open dialog with the most-recently opened file. Default value is <b>false</b>. This is convenient if you use an external editor for composing your programs.</li>' +
'<li><b>Assemble applies to all files in directory.</b> Default value is <b>false</b>. If selected, the file currently open in the editor will become the "main" program in a multi-file assemble-and-link operation involving all assembly files (*.asm; *.s) in its directory. If successful, execution will begin with the currently open file.</li>' +
'<li><b>Assembler warnings are considered errors.</b> Default value is <b>false</b>. New in Release 3.5. If selected, the assemble operation will fail if any warnings are produced. At this time, all assembler warnings relate to unrecognized or ignored directives. LARS may be able to assemble code produced by compilers for other LoongArch assemblers if this setting is deselected.</li>' +
'<li><b>Initialize Program Counter to global \'main\' if defined.</b> Default value is <b>false</b>. New in Release 3.8. If selected, the Program Counter will be initialized to the address of the text segment statement with the global label \'main\' if it exists. If it does not exist or if the setting is not selected, the Program Counter will be initialized to the default text segment starting address.</li>' +
'<li><b>Permit programs to use extended (pseudo) instructions and formats.</b> Default value is <b>true</b>. This includes all memory addressing modes other than the LoongArch native mode (16 bit constant offset added to register content).</li>' +
'<li><b>Assemble and execute programs using delayed branching.</b> Default value is <b>false</b>. LoongArch processors use delayed branches as part of the pipelined design, but it can be confusing to programmers. With delayed branching, the instruction following a branch or jump instruction <i>will always be executed</i> even if the branch condition is true! Assemblers and, failing that, programmers, often deal with this by following branches and jumps with a "<tt>nop</tt>" instruction. The LARS assembler does <i>not</i> insert a <tt>nop</tt>. When delayed branching was introduced in Release 3.3, the machine code generated for a branch instruction depended on this setting since its target value is relative to the Program Counter (<i>PC-relative addressing</i>). Although technically correct, this led to confusion in the LARS community because the generated code did not match textbook examples. Starting with Release 3.4, the relative branching offset is always calculated as if delayed branching is enabled even when it is not. The runtime simulation adjusts accordingly.</li>' +
'<li><b>Self-modifying code.</b> Default value is <b>false</b>. New in Release 4.4. If selected, a running LoongArch program can write to a user text segment address and can branch/jump to a user data segment address. These capabilities permit a program to dynamically generate and/or modify its binary code. Also permits interactive modification of text segment contents through either the Data Segment or Text Segment windows.</li>' +
'<li><b>The Editor dialog.</b> Use it to view and modify editor font settings. New with Release 3.3.</li>' +
'<li><b>The Highlighting dialog.</b> Use it to modify color and font settings for the highlighting of table items in the Text Segment window, Data Segment window, Registers window, Coprocessor0 window and Coprocessor1 window. Highlighting occurs during timed, stepped, and backstepped simulation. Color and font for normal (non-highlighted) display can also be set separately for even-numbered and odd-numbered display rows but not individually by windows. New with Release 3.6.</li>' +
'<li><b>The Exception Handler dialog.</b> It has the setting: Include this exception handler in all assemble operations. Default value is <b>false</b>. If selected, a button to browse to the desired file is enabled. New with Release 3.2.</li>' +
'<li><b>The Memory Configuration dialog.</b> Use it to select from among available LoongArch address space configurations. The default configuration is derived from SPIM; it was only one available from LARS 1.0 through LARS 3.6. New with Release 3.7.</li>' +
'</ol>' +
'<p>Beginning with Release 3.2, settings are retained from one interactive session to the next. Settings are stored in a system-dependent way as specified by <tt>java.util.prefs.Preferences</tt>. Windows systems use the Registry. These settings are independent of command options given when using LARS from a command line; neither affects the other. We anticipate future releases will include additional settings and preferences.</p>',

tools: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Cool Capability: Plug-in Tools</h4>' +
'<p>Beginning with Release 2.0, LARS is capable of running externally-developed software that interacts with an executing LoongArch program and LoongArch system resources. The requirements for such a program are:</p>' +
'<ol>' +
'<li>It implements the <tt>LARS.tools.LARSTool</tt> interface.</li>' +
'<li>It is part of the <tt>LARS.tools</tt> package.</li>' +
'<li>It compiles cleanly into a ".class" file, stored in the <tt>LARS/tools</tt> directory.</li>' +
'</ol>' +
'<p>LARS will detect all qualifying tools upon startup and include them in its Tools menu. When a tool\'s menu item is selected, an instance of it will be created using its no-argument constructor and its <tt>action()</tt> method will be invoked. If no qualifying tools are found at LARS startup, the Tools menu will not appear.</p>' +
'<p>To use such a tool, load and assemble a LoongArch program of interest then select the desired tool from the Tools menu. The tool\'s window will open and depending on how it is written it will either need to be "connected" to the LoongArch program by clicking a button or will already be connected. Run the LoongArch program as you normally would, to initiate tool interaction with the executing program.</p>' +
'<p>Beginning with Release 3.2, the abstract class <tt>LARS.tools.AbstractLARSToolAndApplication</tt> is included in the LARS distribution to provide a substantial framework for implementing your own LARS Tool. A subclass that extends it by implementing at least its two abstract methods can be run not only from the Tools menu but also as a free-standing application that uses the LARS assembler and simulator in the background.</p>' +
'<p>Several Tools developed by subclassing <tt>AbstractLARSToolAndApplication</tt> are included with LARS: an Introduction to Tools, a Data Cache Simulator, a Memory Reference Visualizer, and a Floating Point tool. The last one is quite useful even when not connected to a LoongArch program because it displays binary, hexadecimal and decimal representations for a 32 bit floating point value; when any of them is modified the other two are updated as well.</p>' +
'<p>Release 3.5 includes new tools, most notably a keyboard and display simulator that allows you to perform memory-mapped I/O (MMIO) using polled and interrupt-driven techniques as described in various references. Click its Help button for more details.</p>' +
'<p>If you wish to develop your own LARS Tool, you will first need to extract the LARS distribution from its JAR file if you have not already done so. All LARS tools must be stored in the <tt>LARS/tools</tt> directory.</p>' +
'<h4>Cool Capability: Extending the syscall set or reassigning syscall numbers</h4>' +
'<p>Beginning with Release 3.1, system calls (<tt>syscall</tt> instruction) are implemented using a technique similar to that for tools. This permits anyone to add a new syscall by defining a new class that meets these requirements:</p>' +
'<ol>' +
'<li>It implements the <tt>LARS.LoongArch.instructions.syscalls.Syscall</tt> interface, or extends the <tt>LARS.LoongArch.instructions.syscalls.AbstractSyscall</tt> class (which provides default implementations of everything except the <tt>simulate()</tt> method).</li>' +
'<li>It is part of the <tt>LARS.LoongArch.instructions.syscalls</tt> package.</li>' +
'<li>It compiles cleanly into a ".class" file, stored in the <tt>LARS/LoongArch/instructions/syscalls</tt> directory.</li>' +
'</ol>' +
'<p>LARS will detect all qualifying syscall classes upon startup and the runtime simulator will invoke them when the <tt>syscall</tt> instruction is simulated and register <tt>$v0</tt> contains the corresponding integer service number.</p>' +
'<p>Syscalls and syscall number assignments in LARS match those of SPIM for syscalls 1 through 17. However if you wish to change syscall number assignments, you may do so by editing the <tt>Syscall.properties</tt> file included in the release (this requires extraction from the JAR file).</p>' +
'<h4>Cool Capability: Extending the instruction set</h4>' +
'<p>You can add customized pseudo-instructions to the LoongArch instruction set by editing the <tt>PseudoOps.txt</tt> file included in the LARS distribution. Instruction specification formats are explained in the file itself. The specification of a pseudo-instruction is one line long. It consists of an example of the instruction, constructed using available instruction specification symbols, followed by a tab-separated list of the basic LoongArch instructions it will expand to. Each is an instruction template constructed using instruction specification symbols combined with special template specification symbols. The latter permit substitution at program assembly time of operands from the user\'s program into the expanded pseudo-instruction.</p>' +
'<p><tt>PseudoOps.txt</tt> is read and processed at LARS startup, and error messages will be produced if a specification is not correctly formatted. Note that if you wish to edit it you first have to extract it from the JAR file.</p>',

command: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Using LARS from a command line</h4>' +
'<p>LARS can be run from a command interpreter to assemble and execute a LoongArch program in a batch fashion. The format for running LARS from a command line is:</p>' +
'<p style="text-align:center"><tt>java -jar lars.jar <i>[options]</i> program.asm <i>[more files...]</i> <i>[</i>pa arg1<i> [more args...]]</i></tt></p>' +
'<p>Items in <i>[ ]</i> are optional. Valid options (not case sensitive, separated by spaces) are:</p>' +
'<table class="help-table"><tr><th>Option</th><th style="text-align:left">Description</th></tr>' +
'<tr><td class="opt"><tt>a</tt></td><td>assemble only, do not simulate</td></tr>' +
'<tr><td class="opt"><tt>ae<i>n</i></tt></td><td>terminate LARS with integer exit code <i>n</i> if assembly error occurs</td></tr>' +
'<tr><td class="opt"><tt>ascii</tt></td><td>display memory or register contents interpreted as ASCII codes. (alternatives are <tt>dec</tt> and <tt>hex</tt>)</td></tr>' +
'<tr><td class="opt"><tt>b</tt></td><td>brief - do not display register/memory address along with contents</td></tr>' +
'<tr><td class="opt"><tt>d</tt></td><td>display LARS debugging statements (of interest mainly to LARS developer)</td></tr>' +
'<tr><td class="opt"><tt>db</tt></td><td>LoongArch delayed branching is enabled.</td></tr>' +
'<tr><td class="opt"><tt>dec</tt></td><td>display memory or register contents in decimal. (alternatives are <tt>ascii</tt> and <tt>hex</tt>)</td></tr>' +
'<tr><td class="opt"><tt>dump</tt></td><td>dump memory contents to file. Option has 3 arguments, e.g. <tt>dump &lt;segment&gt; &lt;format&gt; &lt;file&gt;</tt>. Current supported segments are <tt>.text</tt> and <tt>.data</tt>. Also supports an address range. Current supported dump formats are <tt>Binary</tt>, <tt>HexText</tt>, <tt>BinaryText</tt>, <tt>AsciiText</tt>.</td></tr>' +
'<tr><td class="opt"><tt>hex</tt></td><td>display memory or register contents in hexadecimal - this is the default. (alternatives are <tt>ascii</tt> and <tt>dec</tt>)</td></tr>' +
'<tr><td class="opt"><tt>h</tt></td><td>display this help. Use this option by itself and with no filename.</td></tr>' +
'<tr><td class="opt"><tt>ic</tt></td><td>display instruction count; the number of LoongArch basic instructions \'executed\'</td></tr>' +
'<tr><td class="opt"><tt>mc</tt></td><td>set memory configuration. Option has 1 argument, e.g. <tt>mc &lt;config&gt;</tt>. Possible values are <tt>Default</tt>, <tt>CompactDataAtZero</tt>, or <tt>CompactTextAtZero</tt>.</td></tr>' +
'<tr><td class="opt"><tt>me</tt></td><td>display LARS messages to standard err instead of standard out.</td></tr>' +
'<tr><td class="opt"><tt>nc</tt></td><td>copyright notice will not be displayed.</td></tr>' +
'<tr><td class="opt"><tt>np</tt></td><td>pseudo-instructions or extended instruction formats are not permitted.</td></tr>' +
'<tr><td class="opt"><tt>p</tt></td><td>project option - will assemble the specified file and all other assembly files in its directory.</td></tr>' +
'<tr><td class="opt"><tt>se<i>n</i></tt></td><td>terminate LARS with exit code <i>n</i> if simulate (run) error occurs</td></tr>' +
'<tr><td class="opt"><tt>sm</tt></td><td>start execution at statement having global label \'main\' if defined</td></tr>' +
'<tr><td class="opt"><tt>smc</tt></td><td>Self Modifying Code - Program can write and execute in either text or data segment</td></tr>' +
'<tr><td class="opt"><tt>we</tt></td><td>assembler warnings will be considered errors.</td></tr>' +
'<tr><td class="opt"><i>n</i></td><td>where <i>n</i> is an integer maximum count of execution steps to simulate. If 0, negative or not specified, there is no maximum.</td></tr>' +
'<tr><td class="opt"><tt>$</tt><i>reg</i></td><td>where <i>reg</i> is number or name of register whose content to display at end of run. Option may be repeated.</td></tr>' +
'<tr><td class="opt"><i>reg_name</i></td><td>where <i>reg_name</i> is the name of register whose content to display at end of run. Option may be repeated. $ not required.</td></tr>' +
'<tr><td class="opt"><i>m</i>-<i>n</i></td><td>memory address range from <i>m</i> to <i>n</i> whose contents to display at end of run. Option may be repeated.</td></tr>' +
'<tr><td class="opt"><tt>pa</tt></td><td>program arguments - all remaining space-separated items are argument values provided to the LoongArch program via $a0 (argc) and $a1 (argv). <i>This option and its arguments must be the last items in the command!</i></td></tr>' +
'</table>' +
'<p><b>Example:</b> <tt>java -jar lars.jar h</tt> &mdash; Displays command options and explanations.</p>' +
'<p><b>Example:</b> <tt>java -jar lars.jar $s0 $s1 0x10010000-0x10010010 fibonacci.asm</tt> &mdash; Assemble and run <tt>fibonacci.asm</tt>. At the end, display registers <tt>$s0</tt>, <tt>$s1</tt>, and memory 0x10010000 through 0x10010010.</p>' +
'<p><b>Example:</b> <tt>java -jar lars.jar a fibonacci.asm</tt> &mdash; Assemble only, do not simulate.</p>' +
'<p><b>Example:</b> <tt>java -jar lars.jar 100000 infinite.asm</tt> &mdash; Run for a maximum of 100,000 steps.</p>' +
'<p><b>Example:</b> <tt>java -jar lars.jar p major.asm</tt> &mdash; Assemble <tt>major.asm</tt> and all other files in the same directory.</p>' +
'<p><b>Example:</b> <tt>java -jar lars.jar major.asm minor.asm sub.asm</tt> &mdash; Assemble and link multiple files.</p>' +
'<p><b>Example:</b> <tt>java -jar lars.jar a dump .text HexText hexcode.txt fibonacci.asm</tt> &mdash; Assemble and dump text segment to file.</p>',

limits: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>Operating Requirements</h4>' +
'<p>LARS is written in Java and requires at least Release 1.5 of the J2SE Java Runtime Environment (JRE) to work. The graphical IDE is implemented using Swing. It has been tested on Windows XP, Vista and 7; Mac OS X; and is also being used under Linux.</p>' +
'<h4>Some LARS Assembler and Simulator Limitations</h4>' +
'<p>Releases 3.0 and later assemble and simulate nearly all the LoongArch32 basic instructions and pseudo-instructions recorded in the LoongArch Architecture 32-bit Simplified Edition Reference Manual V1.02. The instructions listed in Appendix B regarding the LoongArch32 simplified edition, as well as the pseudo-instructions from CHAPTER 9 Pseudo Instruction in la-asm-manual, have been realized.</p>' +
'<p>Limitations of LARS as of Release 1.0 include:</p>' +
'<ul>' +
'<li>Memory segments (text, data, stack, kernel text, kernel data) are limited to 4MB each starting at their respective base addresses.</li>' +
'<li>There is no pipelined mode (but delayed branching is supported).</li>' +
'<li>If you open a file which is a link or shortcut to another file, LARS will <em>not</em> open the target file. The file open dialog is implemented using Java Swing\'s JFileChooser, which does not support links.</li>' +
'<li>Very few configuration changes, besides those in the Settings menu, are saved from one session to the next. The editor settings, which include font settings and display of line numbers, are saved.</li>' +
'<li>The IDE will work only with the LARS assembler. It cannot be used with any other compiler, assembler, or simulator. The LARS assembler and simulator can be used either through the IDE or from a command prompt.</li>' +
'<li><em>Bug:</em> The error message highlighter does not automatically select the code for the first assembly error if the file containing the error is not open at the time of assembly (assemble-on-open, assemble-all).</li>' +
'<li><em>Bug:</em> The Screen Magnifier screen capture feature does not appear to work properly under Windows Vista.</li>' +
'<li><em>Bug:</em> There appears to be a memory leak in the Editor. Several different people have independently reported the same behavior: severe slowdown in editor response during an extended interactive session. If LARS is exited and restarted, this behavior disappears and the editor responds instantly to actions.</li>' +
'<li><em>Not a bug, but documented here anyway:</em> LoongArch Branch instruction target addresses are represented by the relative number of words to branch. With Release 3.4, this value reflects delayed branching, regardless of whether the Delayed Branching setting is enabled or not. The generated binary code for branches will now match that of examples in the <em>Computer Organization and Design</em> textbook.</li>' +
'</ul>',

history: '<h3>LARS - LoongArch Assembly and Runtime Simulator</h3>' +
'<h4>Release 1.0 &mdash; May 2024</h4>' +
'<h4>LARS Release History</h4>' +
'<p>LARS 1.0 was released in May 2024. Enhancements and bug fixes include:</p>' +
'<ul>' +
'<li>The Keyboard and Display MMIO Simulator tool has been enhanced at the suggestion of Eric Wang at Washington State University. Until now, all characters written to the display via the Data Transmitter location (low order byte of memory word 0xFFFF000C) were simply streamed to the tools\' display window. Mr. Wang requested the ability to treat the display window as a virtual text-based terminal by being able to programmatically clear the window or set the (x,y) position of a text cursor. Controlled placement of the text cursor (which is not displayed) allows you to, among other things, develop 2D text-mode games.' +
'<ul>' +
'<li>To clear the window, place ASCII/Unicode 12 decimal in the Data Transmitter byte. This is the non-printing Form Feed character.</li>' +
'<li>To set the text cursor to a specified (x,y) position, where x is the column and y is the row, place ASCII/Unicode 7 in the Data Transmitter byte, and place the (x,y) position in the unused upper 24 bits of the Data Transmitter word. Place the X-position in bits 20-31 and the Y-position in bits 8-19. Position (0,0) is the upper-left corner of the display.</li>' +
'<li>You can resize the display window to desired dimensions prior to running your LoongArch program. Dimensions are dynamically displayed in the upper border. Note that the tool now contains a splitter between the display window and the keyboard window. Once the program is running, changes to the display size does not affect cursor positioning.</li>' +
'</ul></li>' +
'<li>Installed the LoongArch X-ray Tool developed by Marcio Roberto and colleagues at the Federal Center of Technological Education of Minas Gerais in Brazil. This tool animates a display of the LoongArch datapath. The animation occurs while stepping through program execution.</li>' +
'<li>Context-sensitive help in the editor should now be easier to read. It was implemented as a menu of disabled items, which caused their text to be dimmed. The items are now enabled for greater visibility but clicking them will only make the list disappear.</li>' +
'<li>Bug Fix: Fixed an editor problem that affects certain European keyboards. The syntax-highlighting editor ignored the Alt key, which some European keyboards require to produce the # or $ characters in particular.</li>' +
'<li>Bug Fix: Source code references to Coprocessor 1 floating point registers (e.g. $f12) within macro definitions were erroneously flagged as syntax errors. LARS permits SPIM-style macro parameters (which start with $ instead of %) and did not correctly distinguish them from floating point register names. This has been fixed.</li>' +
'<li>Bug Fix: Corrected a bug that caused the Data Segment window to sometimes display incorrect values at the upper boundary of simulated memory segments.</li>' +
'</ul>',

_syscalls: '<h3>SYSCALL functions available in LARS</h3>' +
'<h4>Introduction</h4>' +
'<p>A number of system services, mainly for input and output, are available for use by your LoongArch program. They are described in the table below.</p>' +
'<p>LARS register contents are not affected by a system call, except for result registers as specified in the table below.</p>' +
'<h4>How to use SYSCALL system services</h4>' +
'<p>Step 1. Load the service number in register $a7.<br>' +
'Step 2. Load argument values, if any, in $a0, $a1, $a2, or $f12 as specified.<br>' +
'Step 3. Issue the SYSCALL instruction.<br>' +
'Step 4. Retrieve return values, if any, from result registers as specified.</p>' +
'<p><strong>Example: display the value stored in $t0 on the console</strong></p>' +
'<pre>li  $a7, 1           # service 1 is print integer\nadd $a0, $t0, $zero  # load desired value into argument register\nsyscall</pre>' +
'<h4>Table of Available Services</h4>' +
'<table class="help-table"><tr><th>Service</th><th>Code in $a7</th><th>Arguments</th><th>Result</th></tr>' +
'<tr><td>print integer</td><td class="center">1</td><td>$a0 = integer to print</td><td>&nbsp;</td></tr>' +
'<tr><td>print float</td><td class="center">2</td><td>$f12 = float to print</td><td>&nbsp;</td></tr>' +
'<tr><td>print double</td><td class="center">3</td><td>$f12 = double to print</td><td>&nbsp;</td></tr>' +
'<tr><td>print string</td><td class="center">4</td><td>$a0 = address of null-terminated string to print</td><td>&nbsp;</td></tr>' +
'<tr><td>read integer</td><td class="center">5</td><td>&nbsp;</td><td>$v0 contains integer read</td></tr>' +
'<tr><td>read float</td><td class="center">6</td><td>&nbsp;</td><td>$f0 contains float read</td></tr>' +
'<tr><td>read double</td><td class="center">7</td><td>&nbsp;</td><td>$f0 contains double read</td></tr>' +
'<tr><td>read string</td><td class="center">8</td><td>$a0 = address of input buffer<br>$a1 = maximum number of characters to read</td><td><i>See note below table</i></td></tr>' +
'<tr><td>sbrk (allocate heap memory)</td><td class="center">9</td><td>$a0 = number of bytes to allocate</td><td>$v0 contains address of allocated memory</td></tr>' +
'<tr><td>exit (terminate execution)</td><td class="center">10</td><td>&nbsp;</td><td>&nbsp;</td></tr>' +
'<tr><td>print character</td><td class="center">11</td><td>$a0 = character to print</td><td><i>See note below table</i></td></tr>' +
'<tr><td>read character</td><td class="center">12</td><td>&nbsp;</td><td>$v0 contains character read</td></tr>' +
'<tr><td>open file</td><td class="center">13</td><td>$a0 = address of filename string<br>$a1 = flags<br>$a2 = mode</td><td>$v0 contains file descriptor (negative if error)</td></tr>' +
'<tr><td>read from file</td><td class="center">14</td><td>$a0 = file descriptor<br>$a1 = address of buffer<br>$a2 = max characters to read</td><td>$v0 contains number of characters read (0 if EOF, negative if error)</td></tr>' +
'<tr><td>write to file</td><td class="center">15</td><td>$a0 = file descriptor<br>$a1 = address of buffer<br>$a2 = number of characters to write</td><td>$v0 contains number of characters written (negative if error)</td></tr>' +
'<tr><td>close file</td><td class="center">16</td><td>$a0 = file descriptor</td><td>&nbsp;</td></tr>' +
'<tr><td>exit2 (terminate with value)</td><td class="center">17</td><td>$a0 = termination result</td><td>&nbsp;</td></tr>' +
'<tr><td>time (system time)</td><td class="center">30</td><td>&nbsp;</td><td>$a0 = low 32 bits of system time<br>$a1 = high 32 bits of system time</td></tr>' +
'<tr><td>MIDI out</td><td class="center">31</td><td>$a0 = pitch (0-127)<br>$a1 = duration in ms<br>$a2 = instrument (0-127)<br>$a3 = volume (0-127)</td><td>Generate tone and return immediately</td></tr>' +
'<tr><td>sleep</td><td class="center">32</td><td>$a0 = sleep time in milliseconds</td><td>Causes the Java thread to sleep for the specified number of milliseconds</td></tr>' +
'<tr><td>MIDI out synchronous</td><td class="center">33</td><td>$a0 = pitch (0-127)<br>$a1 = duration in ms<br>$a2 = instrument (0-127)<br>$a3 = volume (0-127)</td><td>Generate tone and return upon completion</td></tr>' +
'<tr><td>print integer in hexadecimal</td><td class="center">34</td><td>$a0 = integer to print</td><td>Displayed as 8 hex digits, left-padded with zeroes</td></tr>' +
'<tr><td>print integer in binary</td><td class="center">35</td><td>$a0 = integer to print</td><td>Displayed as 32 bits, left-padded with zeroes</td></tr>' +
'<tr><td>print integer as unsigned</td><td class="center">36</td><td>$a0 = integer to print</td><td>Displayed as unsigned decimal value</td></tr>' +
'<tr><td>set seed</td><td class="center">40</td><td>$a0 = i.d. of pseudorandom number generator<br>$a1 = seed</td><td>No values are returned</td></tr>' +
'<tr><td>random int</td><td class="center">41</td><td>$a0 = i.d. of pseudorandom number generator</td><td>$a0 contains pseudorandom, uniformly distributed int value</td></tr>' +
'<tr><td>random int range</td><td class="center">42</td><td>$a0 = i.d. of pseudorandom number generator<br>$a1 = upper bound</td><td>$a0 contains pseudorandom int value in range 0 &lt;= [int] &lt; [upper bound]</td></tr>' +
'<tr><td>random float</td><td class="center">43</td><td>$a0 = i.d. of pseudorandom number generator</td><td>$f0 contains pseudorandom float in range 0.0 &lt;= f &lt; 1.0</td></tr>' +
'<tr><td>random double</td><td class="center">44</td><td>$a0 = i.d. of pseudorandom number generator</td><td>$f0 contains pseudorandom double in range 0.0 &lt;= d &lt; 1.0</td></tr>' +
'<tr><td>ConfirmDialog</td><td class="center">50</td><td>$a0 = address of message string</td><td>$a0 contains value of chosen option (0: Yes, 1: No, 2: Cancel)</td></tr>' +
'<tr><td>InputDialogInt</td><td class="center">51</td><td>$a0 = address of message string</td><td>$a0 contains int read<br>$a1 contains status (0: OK, -1: parse error, -2: Cancel, -3: no data)</td></tr>' +
'<tr><td>InputDialogFloat</td><td class="center">52</td><td>$a0 = address of message string</td><td>$f0 contains float read<br>$a1 contains status</td></tr>' +
'<tr><td>InputDialogDouble</td><td class="center">53</td><td>$a0 = address of message string</td><td>$f0 contains double read<br>$a1 contains status</td></tr>' +
'<tr><td>InputDialogString</td><td class="center">54</td><td>$a0 = address of message string<br>$a1 = address of buffer<br>$a2 = max characters</td><td>$a1 contains status (0: OK, -2: Cancel, -3: no data, -4: exceeded max)</td></tr>' +
'<tr><td>MessageDialog</td><td class="center">55</td><td>$a0 = address of message string<br>$a1 = message type (0: error, 1: info, 2: warning, 3: question)</td><td>N/A</td></tr>' +
'<tr><td>MessageDialogInt</td><td class="center">56</td><td>$a0 = address of message string<br>$a1 = int value to display</td><td>N/A</td></tr>' +
'<tr><td>MessageDialogFloat</td><td class="center">57</td><td>$a0 = address of message string<br>$f12 = float value to display</td><td>N/A</td></tr>' +
'<tr><td>MessageDialogDouble</td><td class="center">58</td><td>$a0 = address of message string<br>$f12 = double value to display</td><td>N/A</td></tr>' +
'<tr><td>MessageDialogString</td><td class="center">59</td><td>$a0 = address of message string<br>$a1 = address of string to display</td><td>N/A</td></tr>' +
'</table>' +
'<p><b>Service 8</b> - Follows semantics of UNIX \'fgets\'. For specified length n, string can be no longer than n-1.</p>' +
'<p><b>Service 11</b> - Prints ASCII character corresponding to contents of low-order byte.</p>' +
'<p><b>Service 13</b> - LARS implements three flag values: 0 for read-only, 1 for write-only with create, and 9 for write-only with create and append.</p>' +
'<p><b>Service 17</b> - If the program is run under control of the LARS GUI, the exit code in $a0 is ignored.</p>',

_exceptions: '<h3>Writing and Using LoongArch Exception Handlers in LARS</h3>' +
'<h4>Introduction</h4>' +
'<p><i>Exception handlers</i>, also known as <i>trap handlers</i> or <i>interrupt handlers</i>, can easily be incorporated into a LoongArch program.</p>' +
'<p>Although the same mechanism services all three, <i>exceptions</i>, <i>traps</i> and <i>interrupts</i> are all distinct from each other. Exceptions are caused by exceptional conditions that occur at runtime such as invalid memory address references. Traps are caused by instructions constructed especially for this purpose. Interrupts are caused by external devices.</p>' +
'<h4>Essential Facts</h4>' +
'<ul>' +
'<li>LARS simulates basic elements of the LoongArch32 exception mechanism.</li>' +
'<li>When an exception occurs:<ol>' +
'<li>Coprocessor 0 register $5 (ESTAT) bits 15-21 are set to the exception type</li>' +
'<li>Coprocessor 0 register $6 (ERA) is set to the address of the instruction that triggered the exception</li>' +
'<li>If the exception was caused by an invalid memory address, Coprocessor 0 register $7 (BADV) is set to the invalid address</li>' +
'<li>Execution flow jumps to the LoongArch instruction at memory location <tt>0x800000180</tt></li>' +
'</ol></li>' +
'<li>There are three ways to include an exception handler:<ol>' +
'<li>Write the exception handler in the same file as the regular program</li>' +
'<li>Write the exception handler in a separate file in the same directory and select "Assemble all files in directory"</li>' +
'<li>Write the exception handler in a separate file and use the "Exception Handler..." dialog in the Settings menu</li>' +
'</ol></li>' +
'<li>If there is no instruction at location <tt>0x800000180</tt>, LARS will terminate with an appropriate error message.</li>' +
'<li>The exception handler can return control using the <tt>eret</tt> instruction. Be sure to increment $6 by 4 before returning to skip the instruction that caused the exception.</li>' +
'<li>Exception Ecodes declared in <tt>lars.simulator.Exceptions</tt>:<br>' +
'INTERRUPT=0x0, PAGE_INTERRUPT_LOAD=0x1, PAGE_INTERRUPT_STORE=0x2, PAGE_INTERRUPT_FETCH=0x3, ' +
'PAGE_INTERRUPT_MODIFY=0x4, PAGE_PLV_INTERRUPT=0x7, ADDRESS_EXCEPTION_FETCH=0x8, ' +
'ADDRESS_EXCEPTION_MEMORY=0x8, ALIGN_EXCEPTION=0x9, SYSCALL_EXCEPTION=0xb, ' +
'BREAKPOINT_EXCEPTION=0xc, INSTRUCTION_NOT_EXIST=0xd, INSTRUCTION_PLV_EXCEPTION=0xe, ' +
'FLOATING_POINT_DISABLE=0xf, FLOATING_POINT_EXCEPTION=0x12, TLB_REWRITE_EXCEPTION=0x3f</li>' +
'<li>When writing a non-trivial exception handler, save general purpose register contents first, then restore them before returning.</li>' +
'</ul>',

_macros: '<h3>Writing and Using Macros</h3>' +
'<h4>.macro, .end_macro, .eqv and .include directives</h4>' +
'<h4>Introduction to macros</h4>' +
'<p>A <b>macro</b> is a pattern-matching and replacement facility that provides a simple mechanism to name a frequently used sequence of instructions. This permits the programmer to specify the instruction sequence by invoking the macro. It follows the axiom "define once, use many times."</p>' +
'<p>Macros are like procedures but operate differently. Procedures follow particular protocols for call and return. Macros operate by substituting the macro body for each use at the time of assembly (<i>macro expansion</i>).</p>' +
'<p>As a simple example:</p>' +
'<pre>.macro done\nli $v0,10\nsyscall\n.end_macro</pre>' +
'<p>Then invoke it with: <tt>done</tt></p>' +
'<h4>How to define macros</h4>' +
'<p>The first line begins with a <tt>.macro</tt> directive followed by an optional list of formal parameters. Each formal parameter begins with <tt>%</tt> (or <tt>$</tt> for SPIM compatibility). The body may contain data segments as well as text segments. The definition finishes with <tt>.end_macro</tt>.</p>' +
'<h4>How to use macros</h4>' +
'<p>Form a statement consisting of the macro name and one token for each argument. Arguments may be separated by spaces or commas, and optionally surrounded by parentheses.</p>' +
'<h4>Notes</h4>' +
'<ul>' +
'<li>A macro definition must appear before its use. No forward references.</li>' +
'<li>All macro definitions are local in each file and cannot be global.</li>' +
'<li>Nested macro definitions are not supported.</li>' +
'<li>A macro definition can contain a call to a previously-defined macro.</li>' +
'<li>Labels in macro body will be suffixed with "_M#" during expansion.</li>' +
'<li>Two macros with same name but different parameter counts are different.</li>' +
'<li>Each argument can only be a single token.</li>' +
'</ul>' +
'<h4>Examples</h4>' +
'<p>Printing an integer:</p>' +
'<pre>.macro print_int (%x)\n  li $v0, 1\n  add $a0, $zero, %x\n  syscall\n.end_macro\n\nprint_int ($s0)\nprint_int (10)</pre>' +
'<p>Printing a string:</p>' +
'<pre>.macro print_str (%str)\n  .data\nmyLabel: .asciiz %str\n  .text\n  li $v0, 4\n  la $a0, myLabel\n  syscall\n.end_macro\n\nprint_str ("test1")\nprint_str ("test2")</pre>' +
'<h4>The .eqv directive</h4>' +
'<p>The <tt>.eqv</tt> directive substitutes an arbitrary string for an identifier, similar to <tt>#define</tt> in C. It is local to the file and must be defined prior to use.</p>' +
'<pre>.eqv  LIMIT      20\n.eqv  CTR        $t2\n.eqv  CLEAR_CTR  add  CTR, $zero, 0</pre>' +
'<h4>The .include directive</h4>' +
'<p>The <tt>.include</tt> directive substitutes the contents of a specified file for the directive during assembly preprocessing, like <tt>#include</tt> in C. This permits sharing macro and .eqv definitions across files.</p>' +
'<pre>.include "macros.asm"</pre>'
};

var larsHelpTabs = [
    { key: 'intro', label: 'Intro' },
    { key: 'ide', label: 'IDE' },
    { key: 'debugging', label: 'Debugging' },
    { key: 'settings', label: 'Settings' },
    { key: 'tools', label: 'Tools' },
    { key: 'command', label: 'Command' },
    { key: 'limits', label: 'Limits' },
    { key: 'history', label: 'History' }
];

function showLarsHelpModal() {
    var existing = document.getElementById('larsHelpModal');
    if (existing) {
        existing.classList.remove('hidden');
        return;
    }
    var modal = document.createElement('div');
    modal.id = 'larsHelpModal';
    modal.className = 'fixed inset-0 z-50 flex items-center justify-center bg-black/30';

    var larsTabBtns = larsHelpTabs.map(function(t) {
        return '<button class="help-lars-tab px-3 py-1.5 text-xs font-medium transition-colors text-gray-600 hover:text-primary" data-help-key="' + t.key + '">' + t.label + '</button>';
    }).join('');

    var loongArchSubTabs = [
        { key: 'basic', label: 'Basic Instructions' },
        { key: 'extended', label: 'Extended (pseudo) Instructions' },
        { key: 'directives', label: 'Directives' },
        { key: 'syscalls', label: 'Syscalls' },
        { key: 'exceptions', label: 'Exceptions' },
        { key: 'macros', label: 'Macros' }
    ];
    var laSubBtns = loongArchSubTabs.map(function(t) {
        return '<button class="help-la-subtab px-3 py-1.5 text-xs font-medium transition-colors text-gray-600 hover:text-primary" data-sub-key="' + t.key + '">' + t.label + '</button>';
    }).join('');

    var operandKey = '<div class="la-operand-key">' +
        '<h4>Operand Key for Example Instructions</h4>' +
        '<table class="help-table compact"><tr><td><tt>label, target</tt></td><td>any textual label</td></tr>' +
        '<tr><td><tt>$t1, $t2, $t3</tt></td><td>any integer register</td></tr>' +
        '<tr><td><tt>$f2, $f4, $f6</tt></td><td><i>even-numbered</i> floating point register</td></tr>' +
        '<tr><td><tt>$f0, $f1, $f3</tt></td><td><i>any</i> floating point register</td></tr>' +
        '<tr><td><tt>$8</tt></td><td>any Coprocessor 0 register</td></tr>' +
        '<tr><td><tt>1</tt></td><td>condition flag (0 to 7)</td></tr>' +
        '<tr><td><tt>10</tt></td><td>unsigned 5-bit integer (0 to 31)</td></tr>' +
        '<tr><td><tt>-100</tt></td><td>signed 16-bit integer (-32768 to 32767)</td></tr>' +
        '<tr><td><tt>100</tt></td><td>unsigned 16-bit integer (0 to 65535)</td></tr>' +
        '<tr><td><tt>100000</tt></td><td>signed 32-bit integer</td></tr></table></div>';

    modal.innerHTML =
        '<div class="lars-help-dialog rounded-lg shadow-2xl border flex flex-col" style="width:900px;max-width:95vw;max-height:88vh;min-height:420px">' +
        '<div class="lars-help-header px-4 py-2.5 border-b flex items-center justify-between flex-shrink-0">' +
        '<div class="flex items-center space-x-2"><i class="fa fa-question-circle text-primary"></i><span class="text-sm font-semibold lars-help-title">Help</span></div>' +
        '<button id="larsHelpClose" class="lars-help-close-btn w-6 h-6 rounded flex items-center justify-center"><i class="fa fa-times"></i></button>' +
        '</div>' +
        '<div class="flex border-b lars-help-tabbar px-2 flex-shrink-0">' +
        '<button class="help-main-tab px-4 py-1.5 text-xs font-semibold transition-colors border-b-2 border-primary text-primary" data-main="lars">LARS</button>' +
        '<button class="help-main-tab px-4 py-1.5 text-xs font-semibold transition-colors text-gray-600 hover:text-primary" data-main="loongarch">LoongArch</button>' +
        '</div>' +
        '<div id="helpLarsSection" class="flex-shrink-0">' +
        '<div class="flex border-b lars-help-tabbar px-2 flex-shrink-0">' + larsTabBtns + '</div>' +
        '</div>' +
        '<div id="helpLoongArchSection" class="hidden flex-shrink-0">' +
        '<div class="flex border-b lars-help-tabbar px-2 flex-shrink-0">' + laSubBtns + '</div>' +
        '</div>' +
        '<div id="larsHelpBody" class="flex-1 overflow-auto p-5 text-sm leading-relaxed lars-help-content" style="min-height:300px"></div>' +
        '</div>';
    document.body.appendChild(modal);

    function close() { modal.classList.add('hidden'); }
    modal.querySelector('#larsHelpClose').onclick = close;
    modal.onclick = function(e) { if (e.target === modal) close(); };

    var body = modal.querySelector('#larsHelpBody');
    var mainTabs = modal.querySelectorAll('.help-main-tab');
    var larsSection = modal.querySelector('#helpLarsSection');
    var laSection = modal.querySelector('#helpLoongArchSection');
    var larsTabs = modal.querySelectorAll('.help-lars-tab');
    var laSubTabs = modal.querySelectorAll('.help-la-subtab');
    var currentMain = null;
    var currentLarsKey = null;
    var currentLaSubKey = null;

    function activateMainTab(main) {
        currentMain = main;
        mainTabs.forEach(function(btn) {
            if (btn.getAttribute('data-main') === main) {
                btn.classList.add('border-b-2', 'border-primary', 'text-primary');
                btn.classList.remove('text-gray-600');
            } else {
                btn.classList.remove('border-b-2', 'border-primary', 'text-primary');
                btn.classList.add('text-gray-600');
            }
        });
        if (main === 'lars') {
            larsSection.classList.remove('hidden');
            laSection.classList.add('hidden');
            if (!currentLarsKey) loadLarsTab(larsHelpTabs[0].key);
        } else {
            larsSection.classList.add('hidden');
            laSection.classList.remove('hidden');
            if (!currentLaSubKey) loadLaSubTab('basic');
        }
    }

    function loadLarsTab(key) {
        currentLarsKey = key;
        larsTabs.forEach(function(btn) {
            if (btn.getAttribute('data-help-key') === key) {
                btn.classList.add('border-b-2', 'border-primary', 'text-primary');
                btn.classList.remove('text-gray-600');
            } else {
                btn.classList.remove('border-b-2', 'border-primary', 'text-primary');
                btn.classList.add('text-gray-600');
            }
        });
        body.innerHTML = '<div class="prose max-w-none">' + (larsHelpContent[key] || '<p>Content not available.</p>') + '</div>';
    }

    var laBasicInstrs = [
["add.d $t1,$t2,$t3","64-bit Addition without overflow : set $t1 to ($t2 add $t3) no overflow"],
["add.w $t1,$t2,$t3","Addition without overflow : set $t1 to ($t2 add $t3) no overflow"],
["addi.d $t1,$t2,-1000","Addition without overflow : set $t1 to ($t2 add immediate) no overflow"],
["addi.w $t1,$t2,-1000","Addition without overflow : set $t1 to ($t2 add immediate) no overflow"],
["and $t1,$t2,$t3","Bitwise AND : Set $t1 to bitwise AND of $t2 and $t3"],
["and.d $t1,$t2,$t3","64-bit Bitwise AND : Set $t1 to bitwise AND of $t2 and $t3"],
["andi $t1,$t2,1000","Bitwise AND immediate : Set $t1 to bitwise AND of $t2 and zero-extended 12-bit immediate"],
["b label","Branch unconditionally : Branch to statement at label's address"],
["bceqz $fcc0,label","Equals to 0 to branch to the target address"],
["bcnez $fcc0,label","Not equals to 0 to branch to the target address"],
["beq $t1,$t2,label","Branch if equal : Branch if $t1 and $t2 are equal"],
["bge $t1,$t2,label","Branch if greater or equal : Branch if $t1 >= $t2"],
["bgeu $t1,$t2,label","Branch if greater or equal unsigned : Branch if $t1 >= $t2 (unsigned)"],
["bl label","Branch and link : Branch to label and save return address to $ra"],
["blt $t1,$t2,label","Branch if less than : Branch if $t1 < $t2"],
["bltu $t1,$t2,label","Branch if less than unsigned : Branch if $t1 < $t2 (unsigned)"],
["bne $t1,$t2,label","Branch if not equal : Branch if $t1 and $t2 are not equal"],
["break 100","Break execution with code : Terminate with specified exception code"],
["div.d $t1,$t2,$t3","64-bit Division : set $t1 to ($t2 div $t3)"],
["div.du $t1,$t2,$t3","64-bit Division unsigned : set $t1 to ($t2 divu $t3)"],
["div.w $t1,$t2,$t3","Division : set $t1 to ($t2 div $t3)"],
["div.wu $t1,$t2,$t3","Division unsigned : set $t1 to ($t2 divu $t3)"],
["fabs.d $f0,$f1","Floating point absolute value double precision"],
["fabs.s $f0,$f1","Floating point absolute value single precision"],
["fadd.d $f0,$f1,$f3","Floating point addition double precision"],
["fadd.s $f0,$f1,$f3","Floating point addition single precision"],
["fclass.d $f0,$f1","Floating point type judgment double precision"],
["fclass.s $f0,$f1","Floating point type judgment single precision"],
["fcmp.caf.d $fcc0,$f1,$f2","FP compare double : Set condition flag to false"],
["fcmp.caf.s $fcc0,$f1,$f2","FP compare single : Set condition flag to false"],
["fcmp.ceq.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 == $f2"],
["fcmp.ceq.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 == $f2"],
["fcmp.cle.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 <= $f2"],
["fcmp.cle.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 <= $f2"],
["fcmp.clt.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 < $f2"],
["fcmp.clt.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 < $f2"],
["fcmp.cne.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 != $f2"],
["fcmp.cne.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 != $f2"],
["fcmp.cor.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 comparable to $f2"],
["fcmp.cor.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 comparable to $f2"],
["fcmp.cueq.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 == or unordered $f2"],
["fcmp.cueq.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 == or unordered $f2"],
["fcmp.cule.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 unordered or <= $f2"],
["fcmp.cule.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 unordered or <= $f2"],
["fcmp.cult.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 unordered or < $f2"],
["fcmp.cult.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 unordered or < $f2"],
["fcmp.cun.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 unordered with $f2"],
["fcmp.cun.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 unordered with $f2"],
["fcmp.cune.d $fcc0,$f1,$f2","FP compare double : Set flag if $f1 unordered or != $f2"],
["fcmp.cune.s $fcc0,$f1,$f2","FP compare single : Set flag if $f1 unordered or != $f2"],
["fcmp.saf.d $fcc0,$f1,$f2","FP compare double signaling : Set flag to false"],
["fcmp.saf.s $fcc0,$f1,$f2","FP compare single signaling : Set flag to false"],
["fcmp.seq.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 == $f2"],
["fcmp.seq.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 == $f2"],
["fcmp.sle.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 <= $f2"],
["fcmp.sle.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 <= $f2"],
["fcmp.slt.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 < $f2"],
["fcmp.slt.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 < $f2"],
["fcmp.sne.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 != $f2"],
["fcmp.sne.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 != $f2"],
["fcmp.sor.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 ordered with $f2"],
["fcmp.sor.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 ordered with $f2"],
["fcmp.sueq.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 unordered or == $f2"],
["fcmp.sueq.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 unordered or == $f2"],
["fcmp.sule.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 unordered or <= $f2"],
["fcmp.sule.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 unordered or <= $f2"],
["fcmp.sult.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 unordered or < $f2"],
["fcmp.sult.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 unordered or < $f2"],
["fcmp.sun.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 unordered"],
["fcmp.sun.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 unordered"],
["fcmp.sune.d $fcc0,$f1,$f2","FP compare double signaling : Set flag if $f1 unordered or != $f2"],
["fcmp.sune.s $fcc0,$f1,$f2","FP compare single signaling : Set flag if $f1 unordered or != $f2"],
["fcopysign.d $f0,$f1,$f2","FP copy sign double : Copy sign of $f2 to magnitude of $f1"],
["fcopysign.s $f0,$f1,$f2","FP copy sign single : Copy sign of $f2 to magnitude of $f1"],
["fcvt.d.s $f0,$f1","Convert single to double precision"],
["fcvt.d.w $ft1,$t2","Convert word to double precision"],
["fcvt.s.d $f0,$f1","Convert double to single precision"],
["fcvt.w.d $t1,$ft2","Convert double precision to word"],
["fdiv.d $f0,$f1,$f3","Floating point division double precision"],
["fdiv.s $f0,$f1,$f3","Floating point division single precision"],
["ffint.d.w $f0,$f1","Convert integer to FP double"],
["ffint.s.w $f0,$f1","Convert integer to FP single"],
["fld.d $f1,$t2,-1000","Load double into FPU from memory"],
["fld.s $f1,$t2,-1000","Load single into FPU from memory"],
["fmadd.d $f0,$f1,$f2,$f3","FP multiply-add double : $f0 = $f1 * $f2 + $f3"],
["fmadd.s $f0,$f1,$f2,$f3","FP multiply-add single : $f0 = $f1 * $f2 + $f3"],
["fmax.d $f0,$f1,$f2","FP maximum double"],
["fmax.s $f0,$f1,$f2","FP maximum single"],
["fmaxa.d $f0,$f1,$f2","FP absolute maximum double"],
["fmaxa.s $f0,$f1,$f2","FP absolute maximum single"],
["fmin.d $f0,$f1,$f2","FP minimum double"],
["fmin.s $f0,$f1,$f2","FP minimum single"],
["fmina.d $f0,$f1,$f2","FP absolute minimum double"],
["fmina.s $f0,$f1,$f2","FP absolute minimum single"],
["fmov.d $f0,$f1","Move double-precision FP value"],
["fmov.s $f0,$f1","Move single-precision FP value"],
["fmsub.d $f0,$f1,$f2,$f3","FP multiply-sub double : $f0 = $f1 * $f2 - $f3"],
["fmsub.s $f0,$f1,$f2,$f3","FP multiply-sub single : $f0 = $f1 * $f2 - $f3"],
["fmul.d $f0,$f1,$f3","Floating point multiplication double"],
["fmul.s $f0,$f1,$f3","Floating point multiplication single"],
["fneg.d $f0,$f1","FP negate double"],
["fneg.s $f0,$f1","FP negate single"],
["fnmadd.d $f0,$f1,$f2,$f3","FP negative multiply-add double"],
["fnmadd.s $f0,$f1,$f2,$f3","FP negative multiply-add single"],
["fnmsub.d $f0,$f1,$f2,$f3","FP negative multiply-sub double"],
["fnmsub.s $f0,$f1,$f2,$f3","FP negative multiply-sub single"],
["frecip.d $f0,$f1","FP reciprocal double"],
["frecip.s $f0,$f1","FP reciprocal single"],
["frsqrt.d $f0,$f1","FP reciprocal square root double"],
["frsqrt.s $f0,$f1","FP reciprocal square root single"],
["fsel $f0,$f1,$f2,$fcc0","Conditional FP select : if $fcc0==0 then $f1 else $f2"],
["fsqrt.d $f0,$f1","FP square root double"],
["fsqrt.s $f0,$f1","FP square root single"],
["fst.d $f1,$t2,-1000","Store double from FPU to memory"],
["fst.s $f1,$t2,-1000","Store single from FPU to memory"],
["fsub.d $f0,$f1,$f3","Floating point subtraction double"],
["fsub.s $f0,$f1,$f3","Floating point subtraction single"],
["ftint.d.w $f0,$f1","Convert FP double to integer"],
["ftint.s.w $f0,$f1","Convert FP single to integer"],
["ftintrm.w.d $f0,$f1","Convert FP double to int (round toward -inf)"],
["ftintrm.w.s $f0,$f1","Convert FP single to int (round toward -inf)"],
["ftintrne.w.d $f0,$f1","Convert FP double to int (round to nearest even)"],
["ftintrne.w.s $f0,$f1","Convert FP single to int (round to nearest even)"],
["ftintrp.w.d $f0,$f1","Convert FP double to int (round toward +inf)"],
["ftintrp.w.s $f0,$f1","Convert FP single to int (round toward +inf)"],
["ftintrz.w.d $f0,$f1","Convert FP double to int (round toward zero)"],
["ftintrz.w.s $f0,$f1","Convert FP single to int (round toward zero)"],
["jirl $t1,$t2,-1000","Jump indirect and link : Set $t1 to PC then jump to $t2 + offset"],
["ld.b $t1,$t2,-1000","Load byte (sign-extended)"],
["ld.bu $t1,$t2,-1000","Load byte (zero-extended)"],
["ld.d $t1,$t2,-1000","Load double word"],
["ld.h $t1,$t2,-1000","Load halfword (sign-extended)"],
["ld.hu $t1,$t2,-1000","Load halfword (zero-extended)"],
["ld.w $t1,$t2,-1000","Load word"],
["lu12i.d $t1,-100000","Load upper immediate doubleword"],
["lu12i.w $t1,-100000","Load upper immediate : Set high 20 bits, low 12 bits to 0"],
["lu32i.d $t1,-100000","Load upper immediate doubleword : Set bits 51:32"],
["lu52i.d $t1,$t2,-1000","Load upper immediate doubleword : Set bits 63:52"],
["mod.d $t1,$t2,$t3","64-bit Modulo : set $t1 to ($t2 mod $t3)"],
["mod.du $t1,$t2,$t3","64-bit Modulo unsigned : set $t1 to ($t2 modu $t3)"],
["mod.w $t1,$t2,$t3","Modulo : set $t1 to ($t2 mod $t3)"],
["mod.wu $t1,$t2,$t3","Modulo unsigned : set $t1 to ($t2 modu $t3)"],
["movcf2fr $f0,$fcc1","Move condition flag lowest bit to FP register"],
["movcf2gr $t0,$fcc1","Move condition flag lowest bit to general register"],
["movfcsr2gr $t0,$fcsr0","Move FP control status register to general register"],
["movfr2cf $fcc0,$f1","Move FP register lowest bit to condition flag"],
["movfr2gr.d $t1,$f2","Move FP low 64 bits to general register"],
["movfr2gr.s $t1,$f2","Move FP low 32 bits to general register"],
["movfrh2gr.d $t1,$f2","Move FP high 32 bits to general register"],
["movfrh2gr.s $t1,$f2","Move FP high 32 bits to general register"],
["movgr2cf $fcc0,$t1","Move general register lowest bit to condition flag"],
["movgr2fcsr $fcsr0,$t1","Move general register to FP control status register"],
["movgr2fr.d $f0,$t1","Move 64-bit general register to FP register"],
["movgr2fr.w $f0,$t1","Move low 32 bits to FP register low 32 bits"],
["movgr2frh.d $f0,$t1","Move general register to FP register high 64 bits"],
["movgr2frh.w $f0,$t1","Move general register to FP register high 32 bits"],
["mul.d $t1,$t2,$t3","64-bit Multiplication : set $t1 to ($t2 mul $t3)"],
["mul.w $t1,$t2,$t3","Multiplication : set $t1 to ($t2 mul $t3)"],
["mulh.d $t1,$t2,$t3","64-bit Multiplication high : set $t1 to high bits of ($t2 mul $t3)"],
["mulh.du $t1,$t2,$t3","64-bit Multiplication high unsigned"],
["mulh.w $t1,$t2,$t3","Multiplication high : set $t1 to high bits of ($t2 mul $t3)"],
["mulh.wu $t1,$t2,$t3","Multiplication high unsigned"],
["nor $t1,$t2,$t3","Bitwise NOR"],
["nor.d $t1,$t2,$t3","64-bit Bitwise NOR"],
["or $t1,$t2,$t3","Bitwise OR"],
["or.d $t1,$t2,$t3","64-bit Bitwise OR"],
["ori $t1,$t2,1000","Bitwise OR immediate"],
["pcaddu12i $t1,-100000","PC-add upper immediate"],
["rdcntvh.d $t1","Read high 64 bits of StableCounter"],
["rdcntvh.w $t1","Read high 32 bits of StableCounter"],
["rdcntvl.d $t1","Read low 64 bits of StableCounter"],
["rdcntvl.w $t1","Read low 32 bits of StableCounter"],
["sll.d $t1,$t2,$t3","64-bit Shift left logical variable"],
["sll.w $t1,$t2,$t3","Shift left logical variable"],
["slli.d $t1,$t2,32","64-bit Shift left logical immediate"],
["slli.w $t1,$t2,10","Shift left logical immediate"],
["slt $t1,$t2,$t3","Set less than : $t1 = ($t2 < $t3) ? 1 : 0"],
["slti $t1,$t2,-1000","Set less than immediate"],
["sltu $t1,$t2,$t3","Set less than unsigned"],
["sltui $t1,$t2,-1000","Set less than immediate unsigned"],
["sra.d $t1,$t2,$t3","64-bit Shift right arithmetic variable"],
["sra.w $t1,$t2,$t3","Shift right arithmetic variable"],
["srai.d $t1,$t2,32","64-bit Shift right arithmetic immediate"],
["srai.w $t1,$t2,10","Shift right arithmetic immediate"],
["srl.d $t1,$t2,$t3","64-bit Shift right logical variable"],
["srl.w $t1,$t2,$t3","Shift right logical variable"],
["srli.d $t1,$t2,32","64-bit Shift right logical immediate"],
["srli.w $t1,$t2,10","Shift right logical immediate"],
["st.b $t1,$t2,-1000","Store byte"],
["st.d $t1,$t2,-1000","Store double word"],
["st.h $t1,$t2,-1000","Store halfword"],
["st.w $t1,$t2,-1000","Store word"],
["sub.d $t1,$t2,$t3","64-bit Subtraction : set $t1 to ($t2 sub $t3)"],
["sub.w $t1,$t2,$t3","Subtraction : set $t1 to ($t2 sub $t3)"],
["syscall $t1","Issue a system call specified by value in $a0"],
["xor $t1,$t2,$t3","Bitwise XOR"],
["xor.d $t1,$t2,$t3","64-bit Bitwise XOR"],
["xori $t1,$t2,1000","Bitwise XOR immediate"]
    ];

    var laExtendedInstrs = [
["move $t1,$t2","Set $t1 to contents of $t2"],
["nop","Null instruction"],
["li $t1,100000","Load Immediate : Load 32-bit immediate into $t1"],
["la $t1,($t2)","Load Address : Set $t1 to contents of $t2"],
["la $t1,-1000","Load Address : Set $t1 to 12-bit immediate (sign-extended)"],
["la $t1,1000","Load Address : Set $t1 to 12-bit immediate (zero-extended)"],
["la $t1,100000000","Load Address : Set $t1 to 32-bit immediate"],
["la $t1,label","Load Address : Set $t1 to label's address"],
["la $t1,1000($t2)","Load Address : Set $t1 to sum of $t2 and 12-bit immediate"],
["la $t1,100000000($t2)","Load Address : Set $t1 to sum of $t2 and 32-bit immediate"],
["la $t1,label($t2)","Load Address : Set $t1 to sum of $t2 and label's address"],
["la $t1,label+100000000","Load Address : Set $t1 to sum of label and 32-bit immediate"],
["la $t1,label+100000000($t2)","Load Address : Set $t1 to sum of label, immediate and $t2"],
["ld.w $t1,($t2)","Load Word from ($t2)"],
["ld.w $t1,-1000","Load Word from immediate address"],
["ld.w $t1,1000","Load Word from unsigned immediate address"],
["ld.w $t1,100000000","Load Word from 32-bit address"],
["ld.w $t1,1000($t2)","Load Word from $t2 + offset"],
["ld.w $t1,100000000($t2)","Load Word from $t2 + 32-bit offset"],
["ld.w $t1,label","Load Word from label"],
["ld.w $t1,label($t2)","Load Word from label($t2)"],
["ld.w $t1,label+100000000","Load Word from label + offset"],
["ld.w $t1,label+100000000($t2)","Load Word from label + offset($t2)"],
["st.w $t1,($t2)","Store Word to ($t2)"],
["st.w $t1,-1000","Store Word to immediate address"],
["st.w $t1,1000","Store Word to unsigned immediate address"],
["st.w $t1,100000000","Store Word to 32-bit address"],
["st.w $t1,1000($t2)","Store Word to $t2 + offset"],
["st.w $t1,100000000($t2)","Store Word to $t2 + 32-bit offset"],
["st.w $t1,label","Store Word to label"],
["st.w $t1,label($t2)","Store Word to label($t2)"],
["st.w $t1,label+100000000","Store Word to label + offset"],
["st.w $t1,label+100000000($t2)","Store Word to label + offset($t2)"],
["ld.d $t1,($t2)","Load Double Word from ($t2)"],
["ld.d $t1,-1000","Load Double Word from immediate address"],
["ld.d $t1,1000","Load Double Word from unsigned immediate address"],
["ld.d $t1,100000000","Load Double Word from 32-bit address"],
["ld.d $t1,1000($t2)","Load Double Word from $t2 + offset"],
["ld.d $t1,100000000($t2)","Load Double Word from $t2 + 32-bit offset"],
["ld.d $t1,label","Load Double Word from label"],
["ld.d $t1,label($t2)","Load Double Word from label($t2)"],
["ld.d $t1,label+100000000","Load Double Word from label + offset"],
["ld.d $t1,label+100000000($t2)","Load Double Word from label + offset($t2)"],
["st.d $t1,($t2)","Store Double Word to ($t2)"],
["st.d $t1,-1000","Store Double Word to immediate address"],
["st.d $t1,1000","Store Double Word to unsigned immediate address"],
["st.d $t1,100000000","Store Double Word to 32-bit address"],
["st.d $t1,1000($t2)","Store Double Word to $t2 + offset"],
["st.d $t1,100000000($t2)","Store Double Word to $t2 + 32-bit offset"],
["st.d $t1,label","Store Double Word to label"],
["st.d $t1,label($t2)","Store Double Word to label($t2)"],
["st.d $t1,label+100000000","Store Double Word to label + offset"],
["st.d $t1,label+100000000($t2)","Store Double Word to label + offset($t2)"],
["jr $t1","Jump register : jirl $zero, $rd, 0"],
["li.w $t1,-1000","Load 12-bit immediate (sign-extended)"],
["li.w $t1,1000","Load 12-bit immediate (zero-extended)"],
["li.w $t1,100000","Load 32-bit immediate"],
["li.d $t1,-1000","Load 12-bit immediate into double (sign-extended)"],
["li.d $t1,1000","Load 12-bit immediate into double (zero-extended)"],
["li.d $t1,100000","Load 32-bit immediate into double"],
["li.d $t1,0x100000000","Load 64-bit immediate"],
["li.d $t1,-100000","Load 32-bit immediate into double (sign-extended)"],
["bgt $t1,$t2,label","Branch if greater than"],
["bgt $t1,$t2,1000","Branch if greater than (immediate offset)"],
["bgtu $t1,$t2,label","Branch if greater than unsigned"],
["bgtu $t1,$t2,1000","Branch if greater than unsigned (immediate offset)"],
["ble $t1,$t2,label","Branch if less or equal"],
["ble $t1,$t2,-1000","Branch if less or equal (immediate offset)"],
["bleu $t1,$t2,label","Branch if less or equal unsigned"],
["bleu $t1,$t2,1000","Branch if less or equal unsigned (immediate offset)"],
["bltz $t1,label","Branch if less than zero"],
["bltz $t1,1000","Branch if less than zero (immediate offset)"],
["bgtz $t1,label","Branch if greater than zero"],
["bgtz $t1,1000","Branch if greater than zero (immediate offset)"],
["blez $t1,label","Branch if less or equal zero"],
["blez $t1,1000","Branch if less or equal zero (immediate offset)"],
["bgez $t1,label","Branch if greater or equal zero"],
["bgez $t1,100000","Branch if greater or equal zero (immediate offset)"]
    ];

    var laDirectives = [
[".align","Align next data item on specified byte boundary"],
[".ascii","Store string in Data segment without null terminator"],
[".asciz","Store string in Data segment with null terminator"],
[".byte","Store listed values as 8-bit bytes"],
[".common","Universal symbol, similar to uninitialized global variables"],
[".data","Subsequent items stored in Data segment"],
[".double","Store listed values as double precision floating point"],
[".endm","End macro definition"],
[".equ","Define a symbolic constant"],
[".extern","Declare global data field with label and byte length"],
[".float","Store listed values as single precision floating point"],
[".globl","Declare labels as global for cross-file referencing"],
[".half","Store listed values as 16-bit halfwords"],
[".include","Insert contents of specified file"],
[".kdata","Subsequent items stored in Kernel Data segment"],
[".ktext","Subsequent items stored in Kernel Text segment"],
[".local","A universal symbol, similar to uninitialized local variable"],
[".macro","Begin macro definition"],
[".set","Set assembler variables (currently ignored)"],
[".size","Set the size of symbols"],
[".space","Reserve specified number of bytes in Data segment"],
[".string","Store string in Data segment with null terminator"],
[".text","Subsequent items stored in Text segment"],
[".type","Define a symbol type (e.g. @function, @object)"],
[".word","Store listed values as 32-bit words"]
    ];

    function renderInstrTable(data) {
        var rows = data.map(function(ins) {
            return '<tr><td class="la-instr-example"><tt>' + ins[0] + '</tt></td><td>' + ins[1] + '</td></tr>';
        }).join('');
        return '<table class="help-table la-instr-table"><thead><tr><th style="width:260px">Example</th><th>Description</th></tr></thead><tbody>' + rows + '</tbody></table>';
    }

    function renderDirTable(data) {
        var rows = data.map(function(d) {
            return '<tr><td class="la-dir-name"><tt>' + d[0] + '</tt></td><td>' + d[1] + '</td></tr>';
        }).join('');
        return '<table class="help-table la-dir-table"><thead><tr><th style="width:160px">Directive</th><th>Description</th></tr></thead><tbody>' + rows + '</tbody></table>';
    }

    function loadLaSubTab(subKey) {
        currentLaSubKey = subKey;
        laSubTabs.forEach(function(btn) {
            if (btn.getAttribute('data-sub-key') === subKey) {
                btn.classList.add('border-b-2', 'border-primary', 'text-primary');
                btn.classList.remove('text-gray-600');
            } else {
                btn.classList.remove('border-b-2', 'border-primary', 'text-primary');
                btn.classList.add('text-gray-600');
            }
        });

        if (subKey === 'basic') {
            body.innerHTML = operandKey + renderInstrTable(laBasicInstrs);
        } else if (subKey === 'extended') {
            body.innerHTML = operandKey + renderInstrTable(laExtendedInstrs);
        } else if (subKey === 'directives') {
            body.innerHTML = renderDirTable(laDirectives);
        } else if (subKey === 'syscalls') {
            body.innerHTML = '<div class="prose max-w-none">' + larsHelpContent._syscalls + '</div>';
        } else if (subKey === 'exceptions') {
            body.innerHTML = '<div class="prose max-w-none">' + larsHelpContent._exceptions + '</div>';
        } else if (subKey === 'macros') {
            body.innerHTML = '<div class="prose max-w-none">' + larsHelpContent._macros + '</div>';
        }
    }

    mainTabs.forEach(function(btn) {
        btn.addEventListener('click', function() { activateMainTab(btn.getAttribute('data-main')); });
    });
    larsTabs.forEach(function(btn) {
        btn.addEventListener('click', function() {
            activateMainTab('lars');
            loadLarsTab(btn.getAttribute('data-help-key'));
        });
    });
    laSubTabs.forEach(function(btn) {
        btn.addEventListener('click', function() {
            activateMainTab('loongarch');
            loadLaSubTab(btn.getAttribute('data-sub-key'));
        });
    });

    activateMainTab('lars');
}

window.showLarsHelpModal = showLarsHelpModal;

(function() {
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', bindActionButtons);
    } else {
        bindActionButtons();
    }
})();
