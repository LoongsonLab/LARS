var projectTree = document.getElementById('projectTree');
var fsTreeRaw = null;
var DEFAULT_TREE_OPEN = false;

/** 记录当前展开的文件夹路径，刷新后恢复 */
var openFolderPaths = new Set();

/** 记录当前上传的文件夹路径，作为文件树的根目录（服务端树浏览用；虚拟工作区打开时应清空） */
var currentUploadFolderPath = null;

/**
 * 虚拟工作区（PRD）：选择完成后仅在浏览器侧建树；路径 B 下汇编仅提交当前编辑器选中文件，经 assemble-source 写入服务端临时单文件，不在仓库根落盘。
 * @type {{ workspaceId: string, openMode: 'files'|'folder', rootLabel: string, tree: object[], sessionUploadPath: string|null }|null}
 */
window.virtualWorkspace = null;

function normPath(p) {
    if (p == null || p === '') return p;
    return typeof window.normalizeFilePathKey === 'function' ? window.normalizeFilePathKey(p) : p;
}

/**
 * PRD v2.0 F3：多文件或文件夹打开后，清空编辑器与当前文件绑定，提示用户在树中选择文件。
 */
function clearEditorAwaitTreeSelection(hint) {
    window.currentFileKey = null;
    window.currentFilePath = null;
    window.editorDirty = false;
    if (window.openFilesMap) window.openFilesMap.clear();
    if (window.openFilesDirty) window.openFilesDirty.clear();
    if (window.fileTabs) {
        window.fileTabs.classList.remove('hidden');
        window.fileTabs.innerHTML = '';
        var ph = document.createElement('button');
        ph.className = 'px-4 py-1.5 text-sm border-r border-gray-200 bg-gray-50 text-gray-500 flex items-center space-x-2';
        ph.dataset.filePath = '';
        ph.disabled = true;
        ph.innerHTML = '<span>（未选择文件）</span>';
        window.fileTabs.appendChild(ph);
    }
    if (typeof window.setEditorText === 'function') {
        window.setEditorText('');
    }
    window.appendMessage(hint || '请在左侧文件树中选择文件以编辑。');
}

/**
 * 与 actions.js 中「保存修改」弹窗一致：取消 / 不保存 / 保存并继续（覆盖写回源文件）。
 * @param {HTMLElement|null} tab 要移除的标签；fullSessionClear 为 true 时忽略，直接清空 fileTabs
 * @param {string} closingPath 规范化后的文件路径键
 * @param {boolean} fullSessionClear 是否清空整个标签栏（applyOpenedContent 单文件会话）
 */
function closeTabWithUnifiedSavePrompt(tab, closingPath, fullSessionClear) {
    closingPath = normPath(closingPath);
    var fname = (window.openFilesMap.get(closingPath) && window.openFilesMap.get(closingPath).name)
        || (String(closingPath).split(/[\\/]+/).pop() || '当前文件');
    var activeKey = normPath(window.currentFileKey || window.currentFilePath || '');
    var isDirty = window.openFilesDirty.get(closingPath) === true
        || (window.editorDirty === true && activeKey === closingPath);

    function cleanup() {
        window.openFilesMap.delete(closingPath);
        window.openFilesDirty.delete(closingPath);
        var cur = normPath(window.currentFileKey || window.currentFilePath || '');
        if (cur === closingPath) {
            window.currentFileKey = null;
            window.currentFilePath = null;
            window.setEditorText('');
            window.editorDirty = false;
        }
        if (fullSessionClear && window.fileTabs) {
            window.fileTabs.innerHTML = '';
            window.fileTabs.classList.add('hidden');
        } else if (tab && tab.parentNode) {
            tab.remove();
            if (window.fileTabs && window.fileTabs.children.length === 0) {
                window.fileTabs.classList.add('hidden');
            }
        }
    }

    if (!isDirty) {
        cleanup();
        return;
    }
    if (typeof window.showSaveConfirmDialog !== 'function') {
        cleanup();
        return;
    }
    window.showSaveConfirmDialog(fname).then(function(choice) {
        if (choice === 'cancel') return;
        if (choice === 'discard') {
            cleanup();
            return;
        }
        if (choice === 'save') {
            if (activeKey !== closingPath) {
                window.appendMessage('无法保存：当前编辑区不是该文件，已取消关闭。');
                return;
            }
            if (typeof window.saveCurrentEditorToSource !== 'function') {
                window.appendMessage('保存接口不可用。');
                return;
            }
            window.saveCurrentEditorToSource()
                .then(function() { cleanup(); })
                .catch(function(err) {
                    window.appendMessage('Save failed: ' + (err && err.message ? err.message : String(err)));
                });
        }
    });
}

function renderProjectTree(nodes) {
    if (!projectTree) return;
    projectTree.innerHTML = '';

    if (currentUploadFolderPath) {
        var backButton = document.createElement('button');
        backButton.className = 'w-full px-3 py-2 mb-2 text-sm text-left bg-blue-50 hover:bg-blue-100 text-blue-700 rounded flex items-center';
        backButton.innerHTML = '<i class="fa fa-arrow-left mr-2"></i><span>返回项目根目录</span>';
        backButton.onclick = function() {
            currentUploadFolderPath = null;
            fetchAndRenderProjectTree();
        };
        projectTree.appendChild(backButton);
    }

    function ensurePathExpanded(node, targetPath) {
        if (!targetPath) return false;
        var normTarget = normPath(targetPath);
        var normNodePath = normPath(node.path);
        var shouldExpand = false;

        if (node.type === 'file' && normNodePath === normTarget) {
            return true;
        }

        if (node.type === 'folder' && node.children) {
            for (var i = 0; i < node.children.length; i++) {
                if (ensurePathExpanded(node.children[i], targetPath)) {
                    shouldExpand = true;
                }
            }
        }

        if (shouldExpand && node.type === 'folder') {
            node.open = true;
        }

        return shouldExpand;
    }

    function shouldExpandRootFolder(rootNode, targetPath) {
        if (!rootNode || !targetPath) return false;
        if (rootNode.type === 'folder' && rootNode.path === '.') {
            rootNode.open = true;
            return true;
        }
        return false;
    }

    function ensureRootExpanded(nodes, targetPath) {
        if (!targetPath) return;
        nodes.forEach(function(node) {
            ensurePathExpanded(node, targetPath);
        });
    }

    function renderNodes(list, container, depth) {
        list.forEach(function(node) {
            var row = document.createElement('div');
            row.className = 'folder-tree-row';

            var item = document.createElement('div');
            item.className = 'folder-tree-item';
            item.style.paddingLeft = (0.25 + depth * 1.0) + 'rem';
            row.appendChild(item);

            var isFolder = node.type === 'folder';
            var hasChildren = !!(node.children && node.children.length);
            var toggle = null;
            if (isFolder) {
                toggle = document.createElement('i');
                toggle.className = 'fa fa-caret-right text-gray-400 mr-2';
                item.appendChild(toggle);
            } else {
                var spacer = document.createElement('span');
                spacer.className = 'inline-block mr-2';
                spacer.style.width = '0.55rem';
                item.appendChild(spacer);
            }

            var icon = document.createElement('span');
            icon.className = 'mr-2 folder-tree-node-icon';
            if (isFolder) {
                icon.textContent = '📁';
            } else {
                icon.innerHTML = '<i class="fa fa-file-code-o text-primary"></i>';
            }
            item.appendChild(icon);

            var span = document.createElement('span');
            span.textContent = node.name;
            item.appendChild(span);

            if (node.type === 'file') {
                var fileKey = normPath(node.path || node.name);
                item.dataset.filePath = fileKey;
                var curSel = normPath(window.currentFileKey || window.currentFilePath || '');
                if (curSel && fileKey === curSel) {
                    item.classList.add('folder-tree-active');
                }
                item.addEventListener('click', function() {
                    if (!window.__skipTreeOpenGuard && window.editorDirty) {
                        var currentKey = window.currentFileKey || window.currentFilePath;
                        if (normPath(String(currentKey || '')) !== normPath(node.path || node.name) && typeof window.showSaveConfirmDialog === 'function') {
                            var currentName = currentKey
                                ? ((window.openFilesMap.get(normPath(currentKey)) && window.openFilesMap.get(normPath(currentKey)).name) || String(currentKey).split(/[\\/]+/).pop())
                                : 'untitled.asm';
                            window.showSaveConfirmDialog(currentName).then(function(choice) {
                                if (choice === 'cancel') return;
                                if (choice === 'save' && typeof window.saveCurrentEditorToSource === 'function') {
                                    window.saveCurrentEditorToSource()
                                        .then(function() {
                                            window.__skipTreeOpenGuard = true;
                                            item.click();
                                        })
                                        .catch(function(err) {
                                            window.appendMessage('Save failed: ' + (err && err.message ? err.message : String(err)));
                                        })
                                        .finally(function() {
                                            window.__skipTreeOpenGuard = false;
                                        });
                                    return;
                                }
                                window.__skipTreeOpenGuard = true;
                                item.click();
                                window.__skipTreeOpenGuard = false;
                            });
                            return;
                        }
                    }

                    projectTree.querySelectorAll('.folder-tree-item[data-file-path]').forEach(function(i) {
                        i.classList.remove('folder-tree-active');
                    });
                    item.classList.add('folder-tree-active');

                    if (typeof window.setActiveMode === 'function' && window.executeView && !window.executeView.classList.contains('hidden')) {
                        window.setActiveMode('edit');
                    }

                    if (window.fileTabs) {
                        window.fileTabs.classList.remove('hidden');
                        window.fileTabs.innerHTML = '';
                        var tab = document.createElement('button');
                        tab.className = 'px-4 py-1.5 text-sm border-r border-gray-200 bg-accent/10 shadow-sm flex items-center space-x-2';
                        tab.dataset.filePath = item.dataset.filePath || fileKey;
                        tab.innerHTML = '<span>' + node.name + '</span><i class="fa fa-circle text-xs text-primary"></i><i class="fa fa-times text-xs text-gray-400 hover:text-gray-700 cursor-pointer tab-close"></i>';
                        window.fileTabs.appendChild(tab);

                        var closeIcon = tab.querySelector('.tab-close');
                        if (closeIcon) {
                            closeIcon.addEventListener('click', function(e) {
                                e.stopPropagation();
                                e.preventDefault();
                                var closingPath = normPath(tab.dataset.filePath);
                                closeTabWithUnifiedSavePrompt(tab, closingPath, false);
                            });
                        }
                    }

                    var np = normPath(node.path);
                    // 虚拟工作区用逻辑路径作 currentFileKey；路径 B 下不在仓库根同步，currentFilePath 保持 null（本机绝对路径打开时除外）
                    window.currentFileKey = np;
                    window.currentFilePath = node.serverPath ? normPath(node.serverPath) : null;
                    (async function() {
                        try {
                            var content = '';
                            if (node.file) {
                                content = await readFileText(node.file);
                            } else if (node.handle && typeof node.handle.getFile === 'function') {
                                var file = await node.handle.getFile();
                                content = await readFileText(file);
                            } else {
                                var res = await fetch(LARS_CONFIG.API_BASE + '/api/fs/file?path=' + encodeURIComponent(np), { credentials: 'include' });
                                if (!res.ok) throw new Error(res.statusText);
                                content = await res.text();
                            }
                            content = String(content || '');
                            window.openFilesMap.set(np, {
                                name: node.name,
                                content: content,
                                isVirtual: !!window.virtualWorkspace,
                                serverPath: node.serverPath || null
                            });
                            window.openFilesDirty.set(np, false);
                            window.setEditorText(content);
                            window.editorDirty = false;
                            window.appendMessage('Opened file: ' + node.name);
                        } catch (err) {
                            window.appendMessage('Failed to open file: ' + (err.message || String(err)));
                        }
                    })();

                    async function readFileText(file) {
                        return new Promise(function(resolve, reject) {
                            var reader = new FileReader();
                            reader.onload = function() { resolve(reader.result); };
                            reader.onerror = function() { reject(reader.error); };
                            reader.readAsText(file);
                        });
                    }
                });
            }

            var childContainer = null;
            if (isFolder && hasChildren) {
                childContainer = document.createElement('div');
                childContainer.className = 'folder-tree-children';
                renderNodes(node.children, childContainer, depth + 1);
                row.appendChild(childContainer);

                var isOpen = node.open === true;
                function syncFolderState() {
                    icon.textContent = isOpen ? '📂' : '📁';
                    if (toggle) toggle.className = 'fa ' + (isOpen ? 'fa-caret-down' : 'fa-caret-right') + ' text-gray-400 mr-2';
                    childContainer.style.display = isOpen ? '' : 'none';
                    row.classList.toggle('folder-tree-open', isOpen);
                }
                syncFolderState();

                item.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    isOpen = !isOpen;
                    node.open = isOpen;
                    syncFolderState();
                });
            }

            container.appendChild(row);
        });
    }

    var expandTarget = window.currentFileKey || window.currentFilePath;
    if (expandTarget) {
        nodes.forEach(function(node) {
            shouldExpandRootFolder(node, expandTarget);
            ensurePathExpanded(node, expandTarget);
        });
    }

    renderNodes(nodes, projectTree, 0);
}

function buildNodesFromFsEntries(data) {
    var rootName = data.rootName || 'project';
    var rootPathPrefix = String(data.rootPath || '').replace(/\\/g, '/').replace(/\/+$/g, '');
    var entries = Array.isArray(data.entries) ? data.entries : [];
    var root = { type: 'folder', name: rootName, path: '.', children: [], open: DEFAULT_TREE_OPEN };
    var folderMap = { '': root };

    entries.forEach(function(entry) {
        if (!entry || !entry.path) return;
        var rawPath = String(entry.path).replace(/\\/g, '/');
        var isDir = entry.type === 'dir';
        var parts = rawPath.split('/').filter(function(seg) { return seg !== ''; });
        if (!parts.length) return;
        var currentPath = '';
        var parent = root;
        for (var i = 0; i < parts.length; i++) {
            var part = parts[i];
            currentPath = currentPath ? currentPath + '/' + part : part;
            var isLast = i === parts.length - 1;
            if (!isLast || isDir) {
                if (!folderMap[currentPath]) {
                    var folderNode = { type: 'folder', name: part, path: currentPath, children: [], open: DEFAULT_TREE_OPEN };
                    folderMap[currentPath] = folderNode;
                    parent.children.push(folderNode);
                }
                parent = folderMap[currentPath];
            } else {
                var absPath = rootPathPrefix ? (rootPathPrefix + '/' + currentPath).replace(/\/+/g, '/') : currentPath;
                parent.children.push({ type: 'file', name: part, path: absPath });
            }
        }
    });

    return [root];
}

function buildNodesForFolderFromFsEntries(data, folderPath) {
    var entries = Array.isArray(data.entries) ? data.entries : [];
    var normFolder = (folderPath || '').replace(/^[\\/]+|[\\/]+$/g, '');
    var rootName = normFolder ? normFolder.split(/[\\/]+/).slice(-1)[0] : (data.rootName || 'project');
    var root = { type: 'folder', name: rootName, path: normFolder || '.', children: [], open: DEFAULT_TREE_OPEN };
    var folderMap = { '': root };

    entries.forEach(function(entry) {
        if (!entry || !entry.path) return;
        var rel = String(entry.path).replace(/\\/g, '/').replace(/^[\\/]+/g, '');
        if (normFolder && !rel.startsWith(normFolder + '/') && rel !== normFolder) return;
        var suffix = normFolder ? rel.slice(normFolder.length).replace(/^[/\\]+/, '') : rel;
        if (!suffix) return;
        var parts = suffix.split('/').filter(function(seg) { return seg !== ''; });
        if (!parts.length) return;
        var isDir = entry.type === 'dir';
        var currentPath = '';
        var parent = root;
        for (var i = 0; i < parts.length; i++) {
            var part = parts[i];
            currentPath = currentPath ? currentPath + '/' + part : part;
            var isLast = i === parts.length - 1;
            if (!isLast || isDir) {
                if (!folderMap[currentPath]) {
                    var folderNode = { type: 'folder', name: part, path: (normFolder ? normFolder + '/' : '') + currentPath, children: [], open: DEFAULT_TREE_OPEN };
                    folderMap[currentPath] = folderNode;
                    parent.children.push(folderNode);
                }
                parent = folderMap[currentPath];
            } else {
                parent.children.push({ type: 'file', name: part, path: (normFolder ? normFolder + '/' : '') + currentPath });
            }
        }
    });

    return [root];
}

async function fetchAndRenderProjectTree(customPath) {
    // 从服务端拉树时退出浏览器虚拟工作区，避免两套状态并存
    window.virtualWorkspace = null;
    window.currentLocalTree = null;
    try {
        var url = LARS_CONFIG.API_BASE + '/api/fs/tree';
        if (customPath) {
            url += '?path=' + encodeURIComponent(customPath);
        }
        var res = await fetch(url, { credentials: 'include' });
        var data = await res.json();
        fsTreeRaw = data;
        var nodes = buildNodesFromFsEntries(data);
        renderProjectTree(nodes);
    } catch (err) {
        window.appendMessage('Failed to load project tree: ' + (err.message || String(err)));
    }
}

async function renderProjectTreeForCurrentFile(filePath) {
    if (window.virtualWorkspace && window.virtualWorkspace.tree && window.virtualWorkspace.tree.length) {
        renderProjectTree(window.virtualWorkspace.tree);
        return;
    }
    if (!filePath) {
        if (projectTree) projectTree.textContent = 'Session files (no absolute path)';
        return;
    }
    if (window.currentLocalTree) {
        renderProjectTree([window.currentLocalTree]);
    } else {
        if (projectTree) projectTree.textContent = 'No folder context.';
    }
}

(function initProjectTree() {
    if (projectTree) {
        projectTree.innerHTML = '<div class="text-center py-8 text-gray-400"><i class="fa fa-folder-open-o text-3xl mb-3"></i><p class="text-sm">请通过 File -> Open 打开本地文件或文件夹</p></div>';
    }
})();

function applyOpenedContent(filePath, fileName, text) {
    var p = String(filePath || '').trim();
    var isAbs = /^[A-Za-z]:[\\/]/.test(p) || p.startsWith('/') || p.startsWith('\\\\');
    if (isAbs) {
        window.virtualWorkspace = null;
        window.currentLocalTree = null;
    }
    if (typeof window.setActiveMode === 'function' && window.executeView && !window.executeView.classList.contains('hidden')) {
        window.setActiveMode('edit');
    }
    if (window.fileTabs) {
        window.fileTabs.classList.remove('hidden');
        window.fileTabs.innerHTML = '';
        var tab = document.createElement('button');
        tab.className = 'px-4 py-1.5 text-sm border-r border-gray-200 bg-accent/10 shadow-sm flex items-center space-x-2';
        tab.dataset.filePath = isAbs ? normPath(filePath) : (filePath || fileName);
        tab.innerHTML = '<span>' + fileName + '</span><i class="fa fa-circle text-xs text-primary"></i><i class="fa fa-times text-xs text-gray-400 hover:text-gray-700 cursor-pointer tab-close"></i>';
        window.fileTabs.appendChild(tab);

        var closeIcon = tab.querySelector('.tab-close');
        if (closeIcon) {
            closeIcon.addEventListener('click', function(e) {
                e.stopPropagation();
                e.preventDefault();
                var closingPath = normPath(tab.dataset.filePath);
                closeTabWithUnifiedSavePrompt(tab, closingPath, true);
            });
        }
    }

    window.lastLarsMessages = '';
    window.setEditorText(text);
    var key = isAbs ? normPath(filePath) : (filePath || fileName);
    window.openFilesMap.set(key, { name: fileName, content: text });
    window.currentFilePath = isAbs ? key : null;
    window.currentFileKey = key;
    window.openFilesDirty.set(key, false);
    window.appendMessage('Opened file: ' + (filePath || fileName));
    if (window.currentFilePath) {
        renderProjectTreeForCurrentFile(window.currentFilePath);
    } else {
        if (window.virtualWorkspace && window.virtualWorkspace.tree) {
            renderProjectTreeForCurrentFile(null);
        } else if (projectTree) {
            projectTree.textContent = 'Session files (no absolute path)';
        }
    }
}

window.renderProjectTree = renderProjectTree;
window.buildNodesFromFsEntries = buildNodesFromFsEntries;
window.buildNodesForFolderFromFsEntries = buildNodesForFolderFromFsEntries;
window.fetchAndRenderProjectTree = fetchAndRenderProjectTree;
window.renderProjectTreeForCurrentFile = renderProjectTreeForCurrentFile;
window.applyOpenedContent = applyOpenedContent;
window.projectTree = projectTree;
window.fsTreeRaw = fsTreeRaw;

/**
 * 读取本地 File/Blob 为 UTF-8 文本（虚拟工作区按需读盘）
 */
function readFileTextForVirtual(file) {
    return new Promise(function(resolve, reject) {
        var reader = new FileReader();
        reader.onload = function() { resolve(String(reader.result || '')); };
        reader.onerror = function() { reject(reader.error); };
        reader.readAsText(file);
    });
}

function newVirtualWorkspaceId() {
    return 'ws_' + Date.now().toString(36) + '_' + Math.random().toString(36).slice(2, 8);
}

/**
 * 多选文件时按 basename 去重逻辑名（PRD 4.2.2 同名冲突）
 */
function buildFlatSyntheticRootFromFileList(files) {
    var used = {};
    var children = [];
    (files || []).forEach(function(file) {
        var base = file.name || 'untitled.asm';
        var logical = base;
        var n = 2;
        while (used[logical]) {
            var dot = base.lastIndexOf('.');
            var stem = dot > 0 ? base.slice(0, dot) : base;
            var ext = dot > 0 ? base.slice(dot) : '';
            logical = stem + ' (' + (n++) + ')' + ext;
        }
        used[logical] = true;
        children.push({
            type: 'file',
            name: logical,
            path: logical.replace(/\\/g, '/'),
            file: file,
            handle: null,
            syncState: 'local',
            serverPath: null
        });
    });
    children.sort(function(a, b) { return a.name.localeCompare(b.name); });
    return {
        type: 'folder',
        name: '已选文件',
        path: '.',
        children: children,
        open: true,
        handle: null
    };
}

/**
 * webkitdirectory 降级：由 File.webkitRelativePath 还原目录树（不预读正文）
 */
function buildVirtualTreeFromWebkitFileList(files) {
    var rootLabel = '已选文件夹';
    var root = { type: 'folder', name: rootLabel, path: '.', children: [], open: true, handle: null };
    var folderMap = { '': root };

    function ensureFolder(parts) {
        var cur = '';
        var parent = root;
        for (var i = 0; i < parts.length; i++) {
            var seg = parts[i];
            cur = cur ? cur + '/' + seg : seg;
            if (!folderMap[cur]) {
                var fn = { type: 'folder', name: seg, path: cur, children: [], open: false, handle: null };
                folderMap[cur] = fn;
                parent.children.push(fn);
            }
            parent = folderMap[cur];
        }
        return parent;
    }

    var maxWarn = 1200;
    var list = Array.prototype.slice.call(files || [], 0, maxWarn);
    if ((files || []).length > maxWarn) {
        window.appendMessage('提示：文件夹内条目过多，已仅载入前 ' + maxWarn + ' 个文件以避免浏览器卡顿。');
    }

    list.forEach(function(file) {
        var wr = String(file.webkitRelativePath || file.name || '').replace(/\\/g, '/');
        var segments = wr.split('/').filter(function(s) { return s !== ''; });
        if (!segments.length) return;
        if (!rootLabel || rootLabel === '已选文件夹') rootLabel = segments[0];
        root.name = rootLabel;
        var relParts;
        if (segments.length >= 2) relParts = segments.slice(1);
        else relParts = [segments[0]];
        var fname = relParts[relParts.length - 1];
        var dirParts = relParts.slice(0, -1);
        var parent = dirParts.length ? ensureFolder(dirParts) : root;
        var fpath = dirParts.length ? dirParts.join('/') + '/' + fname : fname;
        parent.children.push({
            type: 'file',
            name: fname,
            path: fpath.replace(/\\/g, '/'),
            file: file,
            handle: null,
            syncState: 'local',
            serverPath: null
        });
    });

    function sortRec(node) {
        if (!node.children) return;
        node.children.sort(function(a, b) {
            if (a.type === 'folder' && b.type !== 'folder') return -1;
            if (a.type !== 'folder' && b.type === 'folder') return 1;
            return a.name.localeCompare(b.name);
        });
        node.children.forEach(function(c) { if (c.type === 'folder') sortRec(c); });
    }
    sortRec(root);
    return root;
}

/**
 * File System Access API：懒加载目录树（仅结构 + handle，选中时再读文件）
 */
async function buildLocalFolderTreeLazy(dirHandle) {
    var rootTitle = dirHandle.name || 'folder';
    async function walk(dh, rel) {
        var node = {
            type: 'folder',
            name: rel === '.' ? rootTitle : rel.split('/').pop(),
            path: rel,
            children: [],
            open: rel === '.',
            handle: dh
        };
        var list = [];
        try {
            for await (var ent of dh.entries()) {
                list.push(ent);
            }
        } catch (e) {
            console.error(e);
        }
        list.sort(function(a, b) {
            var ak = a[1].kind;
            var bk = b[1].kind;
            if (ak !== bk) return ak === 'directory' ? -1 : 1;
            return String(a[0]).localeCompare(String(b[0]));
        });
        for (var i = 0; i < list.length; i++) {
            var name = list[i][0];
            var h = list[i][1];
            var childRel = rel === '.' ? name : rel + '/' + name;
            if (h.kind === 'file') {
                node.children.push({
                    type: 'file',
                    name: name,
                    path: childRel.replace(/^\.\//, ''),
                    handle: h,
                    file: null,
                    syncState: 'local',
                    serverPath: null
                });
            } else {
                node.children.push(await walk(h, childRel));
            }
        }
        return node;
    }
    return await walk(dirHandle, '.');
}

async function pickMultipleLocalFiles() {
    if (typeof window.showOpenFilePicker === 'function') {
        try {
            var handles = await window.showOpenFilePicker({ multiple: true });
            var out = [];
            for (var i = 0; i < handles.length; i++) {
                out.push(await handles[i].getFile());
            }
            return out;
        } catch (e) {
            if (e && e.name === 'AbortError') return [];
            window.appendMessage('系统文件多选不可用，已降级为浏览器多选框：' + (e && e.message ? e.message : String(e)));
        }
    }
    return await new Promise(function(resolve) {
        var input = document.createElement('input');
        input.type = 'file';
        input.multiple = true;
        input.accept = '.asm,.txt,.s,.S';
        input.style.display = 'none';
        input.onchange = function() {
            var arr = Array.prototype.slice.call(input.files || []);
            if (input.parentNode) input.parentNode.removeChild(input);
            resolve(arr);
        };
        document.body.appendChild(input);
        input.click();
    });
}

async function pickLocalDirectoryChoice() {
    if (typeof window.showDirectoryPicker === 'function') {
        try {
            var dh = await window.showDirectoryPicker();
            return { kind: 'handle', handle: dh };
        } catch (e) {
            if (e && e.name === 'AbortError') return null;
            window.appendMessage('系统文件夹选择不可用，已降级为 webkitdirectory：' + (e && e.message ? e.message : String(e)));
        }
    }
    var files = await new Promise(function(resolve) {
        var input = document.createElement('input');
        input.type = 'file';
        input.multiple = true;
        input.webkitdirectory = true;
        input.style.display = 'none';
        input.onchange = function() {
            var arr = Array.prototype.slice.call(input.files || []);
            if (input.parentNode) input.parentNode.removeChild(input);
            resolve(arr);
        };
        document.body.appendChild(input);
        input.click();
    });
    return { kind: 'webkit', files: files || [] };
}

window.showOpenFileDialog = async function() {
    var existing = document.getElementById('openFileBrowseModal');
    if (existing) existing.remove();

    var modal = document.createElement('div');
    modal.id = 'openFileBrowseModal';
    modal.className = 'fixed inset-0 z-50 flex items-center justify-center bg-black/30';
    modal.innerHTML =
        '<div class="lars-help-dialog rounded-lg shadow-2xl border flex flex-col" style="width:500px;max-width:92vw;max-height:80vh">' +
        '<div class="lars-help-header px-5 py-3 border-b flex items-center justify-between flex-shrink-0">' +
        '<span class="text-base font-semibold lars-help-title">打开工作区</span>' +
        '<button id="openBrowseClose" class="lars-help-close-btn w-7 h-7 rounded flex items-center justify-center text-base"><i class="fa fa-times"></i></button>' +
        '</div>' +
        '<div class="px-5 py-6 flex-1 flex flex-col items-center justify-center text-center">' +
        '<i class="fa fa-folder-open-o text-5xl text-gray-400 mb-4"></i>' +
        '<p class="text-sm text-gray-600 mb-6">请选择载入方式</p>' +
        '<div class="flex flex-col w-full space-y-3">' +
        '<button id="btnSelectFile" class="px-6 py-3 bg-primary text-white rounded hover:opacity-90 flex items-center justify-center">' +
        '<i class="fa fa-file-o mr-2"></i>选择文件' +
        '</button>' +
        '<button id="btnSelectFolder" class="px-6 py-3 bg-gray-100 text-gray-700 rounded hover:bg-gray-200 flex items-center justify-center">' +
        '<i class="fa fa-folder-o mr-2"></i>选择文件夹' +
        '</button>' +
        '</div>' +
        '<p class="text-xs text-gray-400 mt-4 leading-relaxed">选择完成后在浏览器中建立左侧文件树；单文件将直接载入编辑器。<br/>多文件或文件夹载入后编辑器为空，请在树中选择文件后再编辑；Assemble 仅汇编当前选中的单个文件。</p>' +
        '</div>' +
        '</div>';
    document.body.appendChild(modal);

    function closeModal() {
        modal.remove();
    }
    modal.querySelector('#openBrowseClose').onclick = closeModal;
    modal.onclick = function(e) {
        if (e.target === modal) closeModal();
    };

    var btnSelectFile = modal.querySelector('#btnSelectFile');
    var btnSelectFolder = modal.querySelector('#btnSelectFolder');

    btnSelectFile.onclick = async function() {
        try {
            var files = await pickMultipleLocalFiles();
            if (!files || !files.length) {
                closeModal();
                return;
            }
            var root = buildFlatSyntheticRootFromFileList(files);
            currentUploadFolderPath = null;
            window.virtualWorkspace = {
                workspaceId: newVirtualWorkspaceId(),
                openMode: 'files',
                rootLabel: '已选文件',
                tree: [root],
                sessionUploadPath: null
            };
            window.currentLocalTree = root;
            renderProjectTree([root]);
            closeModal();

            // PRD v2.0 F3：恰好 1 个文件则编辑器显示其内容；多个文件则清空编辑器
            if (files.length === 1 && root.children && root.children[0]) {
                var onlyNode = root.children[0];
                var txt = await readFileTextForVirtual(files[0]);
                if (typeof window.setActiveMode === 'function' && window.executeView && !window.executeView.classList.contains('hidden')) {
                    window.setActiveMode('edit');
                }
                if (window.fileTabs) {
                    window.fileTabs.classList.remove('hidden');
                    window.fileTabs.innerHTML = '';
                    var tab = document.createElement('button');
                    tab.className = 'px-4 py-1.5 text-sm border-r border-gray-200 bg-accent/10 shadow-sm flex items-center space-x-2';
                    var key = normPath(onlyNode.path);
                    tab.dataset.filePath = key;
                    tab.innerHTML = '<span>' + onlyNode.name + '</span><i class="fa fa-circle text-xs text-primary"></i><i class="fa fa-times text-xs text-gray-400 hover:text-gray-700 cursor-pointer tab-close"></i>';
                    window.fileTabs.appendChild(tab);
                    var closeIcon = tab.querySelector('.tab-close');
                    if (closeIcon) {
                        closeIcon.addEventListener('click', function(e) {
                            e.stopPropagation();
                            e.preventDefault();
                            closeTabWithUnifiedSavePrompt(tab, key, true);
                        });
                    }
                }
                window.setEditorText(txt);
                window.openFilesMap = new Map();
                window.openFilesDirty = new Map();
                var nk = normPath(onlyNode.path);
                window.openFilesMap.set(nk, { name: onlyNode.name, content: txt, isVirtual: true, serverPath: null });
                window.openFilesDirty.set(nk, false);
                window.currentFileKey = nk;
                window.currentFilePath = null;
                window.editorDirty = false;
                window.appendMessage('已打开文件：' + onlyNode.name);
            } else {
                clearEditorAwaitTreeSelection('已载入多个文件。请在左侧文件树中选择文件以编辑。');
            }
        } catch (err) {
            if (err && err.name === 'AbortError') return;
            window.appendMessage('选择文件失败: ' + (err && err.message ? err.message : String(err)));
        }
    };

    btnSelectFolder.onclick = async function() {
        try {
            var picked = await pickLocalDirectoryChoice();
            if (!picked) {
                closeModal();
                return;
            }
            currentUploadFolderPath = null;
            var root;
            var label;
            if (picked.kind === 'handle') {
                label = picked.handle.name || 'folder';
                root = await buildLocalFolderTreeLazy(picked.handle);
            } else {
                var fl = picked.files || [];
                if (!fl.length) {
                    closeModal();
                    return;
                }
                root = buildVirtualTreeFromWebkitFileList(fl);
                label = root.name || 'folder';
            }
            window.virtualWorkspace = {
                workspaceId: newVirtualWorkspaceId(),
                openMode: 'folder',
                rootLabel: label,
                tree: [root],
                sessionUploadPath: null
            };
            window.currentLocalTree = root;
            renderProjectTree([root]);
            clearEditorAwaitTreeSelection('已载入文件夹「' + label + '」。请在左侧文件树中选择文件以编辑。');
            closeModal();
        } catch (err) {
            if (err && err.name === 'AbortError') return;
            window.appendMessage('选择文件夹失败: ' + (err && err.message ? err.message : String(err)));
        }
    };
};
