var toolModal = document.getElementById('toolModal');
var toolModalTitle = document.getElementById('toolModalTitle');
var toolModalDesc = document.getElementById('toolModalDesc');
var toolModalBody = document.getElementById('toolModalBody');
var toolModalClose = document.getElementById('toolModalClose');
var toolModalCancel = document.getElementById('toolModalCancel');
var toolModalConfirm = document.getElementById('toolModalConfirm');
var toolModalHeader = document.getElementById('toolModalHeader');
var toolHelpModal = document.getElementById('toolHelpModal');
var toolHelpModalTitle = document.getElementById('toolHelpModalTitle');
var toolHelpModalBody = document.getElementById('toolHelpModalBody');
var toolHelpModalClose = document.getElementById('toolHelpModalClose');
var toolHelpModalOk = document.getElementById('toolHelpModalOk');
var toolHelpModalHeader = document.getElementById('toolHelpModalHeader');

if (toolModal) toolModal.classList.add('tool-modal');
if (toolHelpModal) toolHelpModal.classList.add('tool-help-modal');

var currentToolId = null;
var isDragging = false;
var dragOffsetX = 0;
var dragOffsetY = 0;
var isHelpDragging = false;
var helpDragOffsetX = 0;
var helpDragOffsetY = 0;

function applyToolMeta(toolId) {
    if (!toolModalDesc) return;
    var meta = {
        'bht-simulator': { desc: 'Branch History Table simulator for analyzing branch prediction.' },
        'bitmap-display': { desc: 'Bitmap display tool for visualizing memory as pixel data.' },
        'cache-simulator': { desc: 'Cache simulator for understanding cache behavior and hit/miss rates.' },
        'digital-lab-sim': { desc: 'Digital Lab simulator for testing digital circuit designs.' },
        'float-representation': { desc: 'Floating point number representation converter.' },
        'instruction-counter': { desc: 'Count executed instructions during program run.' },
        'instruction-statistics': { desc: 'Statistics of executed instruction types.' },
        'intro-tools': { desc: 'Introduction to all available tools in LARS.' },
        'keyboard-display': { desc: 'Keyboard and Display MMIO simulator.' },
        'loongarch-xray': { desc: 'LoongArch instruction X-Ray analysis tool.' },
        'memory-visualization': { desc: 'Memory visualization tool.' },
        'screen-magnifier': { desc: 'Screen magnifier tool.' }
    };
    var m = meta[toolId];
    if (m && m.desc) {
        toolModalDesc.textContent = m.desc;
    } else {
        toolModalDesc.textContent = '';
    }
}

function closeToolModal() {
    autoResetAndDisconnectCurrentTool();
    if (toolModal) {
        toolModal.classList.remove('show');
        toolModal.classList.add('hide');
        setTimeout(function() {
            toolModal.classList.add('hidden');
            toolModal.classList.remove('hide');
        }, 180);
    }
    closeToolHelpModal();
    currentToolId = null;
}

function autoResetAndDisconnectCurrentTool() {
    if (!currentToolId) return;
    var resetBtn = document.getElementById('toolModalReset');
    var connBtn = document.getElementById('toolModalConnect');
    if (resetBtn) {
        try { resetBtn.click(); } catch (e) {}
    }
    if (connBtn) {
        var txt = (connBtn.textContent || '').toLowerCase();
        if (txt.indexOf('disconnect') >= 0 || txt.indexOf('断开') >= 0) {
            try { connBtn.click(); } catch (e) {}
        }
    }
}

function getToolHelpHtml(toolId) {
    var basic = toolModalDesc ? toolModalDesc.textContent : '';
    var map = {
        'bht-simulator': '用于观察分支预测命中率。先 Connect，再 Step/Go 执行，关注 Current Branch 与表项变化；Reset 清空统计。',
        'bitmap-display': '用于把内存映射成像素。设置宽高、单位尺寸和基地址后 Connect；程序写入对应地址即可实时显示。',
        'cache-simulator': '用于观察缓存命中/缺失。连接后执行程序，查看命中率、访问计数与块表颜色变化。',
        'digital-lab-sim': '本工具包含三部分：两位七段数码管、十六进制键盘与计数器中断。七段数码管由地址 0xFFFF0010（右）与 0xFFFF0011（左）的字节控制，各 bit 对应段位 a~g 与小数点（bit0→a，bit7→点）。十六进制键盘：向 0xFFFF0012 写入行选择（bit0~3 置位为 1、2、4、8 之一）并可用 bit7 使能键盘中断；按键结果从 0xFFFF0014 读取（高4位为行、低4位为列，为 0 表示无按键）。计数器：向 0xFFFF0013 写入非零即开启中断，每执行约 30 条指令触发一次，异常 Cause 寄存器第10位（计数器）或第11位（键盘）置位。Connect 后会同时打开并连接应用版工具，网页与应用版操作互相同步。',
        'float-representation': '用于十六进制/二进制/十进制浮点互转与字段理解。输入后按 Enter 可联动更新。',
        'instruction-counter': '用于统计执行指令总数及格式占比。连接后运行程序即可实时累计。',
        'instruction-statistics': '用于按类别统计指令执行分布（ALU/Jump/Branch/Memory/Other）。',
        'intro-tools': '用于查看全部工具概览与用途，适合作为入口说明。',
        'keyboard-display': '用于模拟键盘输入与显示 MMIO。上半区观察输出，下半区键入字符作为输入。',
        'loongarch-xray': '用于解析 32 位指令编码。输入指令字后 Decode，查看字段位段与语义。',
        'memory-visualization': '用于观察内存访问热度与分布，适合分析程序访问模式。',
        'screen-magnifier': '用于局部放大显示区域，适合投屏或演示细节。'
    };
    var detail = map[toolId] || '该工具暂无详细帮助。';
    return ''
        + '<div class="space-y-3">'
        + '  <div class="text-[11px] text-gray-600 leading-relaxed">' + (basic || '') + '</div>'
        + '  <div class="border border-gray-200 rounded p-3 bg-secondary/10 text-[11px] leading-relaxed">' + detail + '</div>'
        + '  <div class="text-[11px] text-gray-500">关闭主工具窗时会自动执行 Reset且断开与 LARS 的连接。</div>'
        + '</div>';
}

function openToolHelpModal() {
    if (!currentToolId || !toolHelpModal) return;
    if (toolHelpModalTitle) {
        var t = toolModalTitle ? toolModalTitle.textContent : 'Tool';
        toolHelpModalTitle.textContent = t + ' - Help';
    }
    if (toolHelpModalBody) {
        toolHelpModalBody.innerHTML = getToolHelpHtml(currentToolId);
    }
    var container = document.getElementById('toolHelpModalContainer');
    if (container) {
        var rect = container.getBoundingClientRect();
        toolHelpModal.style.left = Math.max(20, (window.innerWidth - rect.width) / 2 + 40) + 'px';
        toolHelpModal.style.top = Math.max(20, (window.innerHeight - rect.height) / 2 + 30) + 'px';
    }
    toolHelpModal.classList.remove('hidden', 'hide');
    requestAnimationFrame(function() {
        toolHelpModal.classList.add('show');
    });
}

function closeToolHelpModal() {
    if (toolHelpModal) {
        toolHelpModal.classList.remove('show');
        toolHelpModal.classList.add('hide');
        setTimeout(function() {
            toolHelpModal.classList.add('hidden');
            toolHelpModal.classList.remove('hide');
        }, 150);
    }
}

function openToolModal(toolId, title) {
    console.log('openToolModal called:', toolId, title);
    console.log('toolModal element:', toolModal);
    console.log('getToolModalBody:', typeof getToolModalBody);
    closeToolHelpModal();
    currentToolId = toolId;
    if (toolModalTitle) toolModalTitle.textContent = title || 'Tool';
    
    var container = document.getElementById('toolModalContainer');
    if (container) {
        if (toolId === 'loongarch-xray') {
            container.style.width = '1450px';
        } else {
            container.style.width = '800px';
            container.style.height = '';
        }
    }

    if (toolModalBody) {
        var bodyHtml = getToolModalBody(toolId);
        console.log('bodyHtml length:', bodyHtml ? bodyHtml.length : 0);
        toolModalBody.innerHTML = bodyHtml;
    }
    applyToolMeta(toolId);

    if (toolModal) {
        toolModal.classList.remove('hidden', 'hide');
        var container = document.getElementById('toolModalContainer');
        if (container) {
            var rect = container.getBoundingClientRect();
            toolModal.style.left = Math.max(0, (window.innerWidth - rect.width) / 2) + 'px';
            toolModal.style.top = Math.max(0, (window.innerHeight - rect.height) / 2) + 'px';
        }
        requestAnimationFrame(function() {
            toolModal.classList.add('show');
        });
    } else {
        console.error('toolModal is null!');
    }

    window.hideAllMenus && window.hideAllMenus();

    requestAnimationFrame(function() {
        console.log('[tools-modal.js] Dispatching event for toolId:', toolId);
        var events = {
            'bht-simulator': 'bhtToolOpened',
            'bitmap-display': 'bitmapToolOpened',
            'cache-simulator': 'cacheToolOpened',
            'digital-lab-sim': 'digitalLabOpened',
            'float-representation': 'floatRepOpened',
            'instruction-counter': 'instrCounterOpened',
            'instruction-statistics': 'instrStatsOpened',
            'intro-tools': 'introToolsOpened',
            'keyboard-display': 'keyboardDisplayOpened',
            'loongarch-xray': 'loongarchXRayOpened',
            'memory-visualization': 'memVizOpenedV2',
            'screen-magnifier': 'screenMagnifierOpened'
        };
        var evt = events[toolId];
        console.log('[tools-modal.js] Event name:', evt);
        if (evt) {
            document.dispatchEvent(new Event(evt));
            console.log('[tools-modal.js] Event dispatched');
        }
    });
}

function invokeLarsTool(toolId) {
    try {
        if (window.larsInvokeTool && typeof window.larsInvokeTool === 'function') {
            window.larsInvokeTool(toolId);
            return;
        }
        if (window.larsTools && window.larsTools[toolId] && typeof window.larsTools[toolId].open === 'function') {
            window.larsTools[toolId].open();
            return;
        }
        console.log('Tool clicked:', toolId);
    } catch (err) {
        console.error('invokeLarsTool error:', err);
    }
}

function bindToolsDropdown() {
    var toolsDropdown = document.getElementById('toolsDropdown');
    if (!toolsDropdown) {
        console.warn('bindToolsDropdown: toolsDropdown not found');
        return;
    }
    var buttons = toolsDropdown.querySelectorAll('button[data-tool-id]');
    console.log('bindToolsDropdown: found', buttons.length, 'tool buttons');
    buttons.forEach(function(btn) {
        btn.addEventListener('click', function(e) {
            e.stopPropagation();
            var toolId = btn.dataset.toolId;
            var title = btn.dataset.toolTitle || 'Tool';
            console.log('Tool button clicked:', toolId, title);
            openToolModal(toolId, title);
        });
    });
}

if (toolModalClose) {
    toolModalClose.addEventListener('click', closeToolModal);
}

if (toolModalCancel) {
    toolModalCancel.addEventListener('click', closeToolModal);
}

if (toolModalConfirm) {
    toolModalConfirm.addEventListener('click', function() {
        openToolHelpModal();
    });
}

if (toolModalHeader) {
    toolModalHeader.addEventListener('mousedown', function(e) {
        if (e.target.id === 'toolModalClose') return;
        isDragging = true;
        var rect = toolModal.getBoundingClientRect();
        dragOffsetX = e.clientX - rect.left;
        dragOffsetY = e.clientY - rect.top;
        toolModalHeader.style.cursor = 'grabbing';
        e.preventDefault();
    });

    document.addEventListener('mousemove', function(e) {
        if (!isDragging) return;
        var newX = e.clientX - dragOffsetX;
        var newY = e.clientY - dragOffsetY;

        var container = document.getElementById('toolModalContainer');
        if (container) {
            var rect = container.getBoundingClientRect();
            newX = Math.max(0, Math.min(newX, window.innerWidth - rect.width));
            newY = Math.max(0, Math.min(newY, window.innerHeight - rect.height));
        }

        toolModal.style.left = newX + 'px';
        toolModal.style.top = newY + 'px';
    });

    document.addEventListener('mouseup', function() {
        if (isDragging) {
            isDragging = false;
            if (toolModalHeader) toolModalHeader.style.cursor = 'move';
        }
    });
}

if (toolHelpModalClose) {
    toolHelpModalClose.addEventListener('click', closeToolHelpModal);
}
if (toolHelpModalOk) {
    toolHelpModalOk.addEventListener('click', closeToolHelpModal);
}
if (toolHelpModalHeader) {
    toolHelpModalHeader.addEventListener('mousedown', function(e) {
        if (e.target.id === 'toolHelpModalClose') return;
        isHelpDragging = true;
        var rect = toolHelpModal.getBoundingClientRect();
        helpDragOffsetX = e.clientX - rect.left;
        helpDragOffsetY = e.clientY - rect.top;
        toolHelpModalHeader.style.cursor = 'grabbing';
        e.preventDefault();
    });
    document.addEventListener('mousemove', function(e) {
        if (!isHelpDragging) return;
        var newX = e.clientX - helpDragOffsetX;
        var newY = e.clientY - helpDragOffsetY;
        var container = document.getElementById('toolHelpModalContainer');
        if (container) {
            var rect = container.getBoundingClientRect();
            newX = Math.max(0, Math.min(newX, window.innerWidth - rect.width));
            newY = Math.max(0, Math.min(newY, window.innerHeight - rect.height));
        }
        toolHelpModal.style.left = newX + 'px';
        toolHelpModal.style.top = newY + 'px';
    });
    document.addEventListener('mouseup', function() {
        if (isHelpDragging) {
            isHelpDragging = false;
            toolHelpModalHeader.style.cursor = 'move';
        }
    });
}

var isResizing = false;
var resizeDirection = '';
var resizeStartX = 0;
var resizeStartY = 0;
var resizeStartWidth = 0;
var resizeStartHeight = 0;
var resizeStartLeft = 0;
var resizeStartTop = 0;
var resizeModal = null;
var resizeModalContainer = null;

function initModalResize() {
    var handles = document.querySelectorAll('.modal-resize-handle');
    handles.forEach(function(handle) {
        handle.addEventListener('mousedown', function(e) {
            if (window.currentToolId !== 'loongarch-xray') return;
            
            e.preventDefault();
            e.stopPropagation();
            
            var direction = handle.dataset.resize;
            var container = handle.closest('.modal-resizable');
            var modal = container ? container.parentElement : null;
            
            if (!container || !modal) return;
            
            isResizing = true;
            resizeDirection = direction;
            resizeModal = modal;
            resizeModalContainer = container;
            
            var rect = container.getBoundingClientRect();
            var modalRect = modal.getBoundingClientRect();
            
            resizeStartX = e.clientX;
            resizeStartY = e.clientY;
            resizeStartWidth = rect.width;
            resizeStartHeight = rect.height;
            resizeStartLeft = modalRect.left;
            resizeStartTop = modalRect.top;
            
            document.body.style.userSelect = 'none';
        });
    });
    
    document.addEventListener('mousemove', function(e) {
        if (!isResizing || !resizeModalContainer) return;
        
        var deltaX = e.clientX - resizeStartX;
        var deltaY = e.clientY - resizeStartY;
        
        var newWidth = resizeStartWidth;
        var newHeight = resizeStartHeight;
        var newLeft = resizeStartLeft;
        var newTop = resizeStartTop;
        
        var minWidth = parseInt(resizeModalContainer.style.minWidth) || 300;
        var minHeight = parseInt(resizeModalContainer.style.minHeight) || 200;
        var maxWidth = window.innerWidth * 0.96;
        var maxHeight = window.innerHeight * 0.88;
        
        if (resizeDirection.indexOf('e') !== -1) {
            newWidth = Math.max(minWidth, Math.min(maxWidth, resizeStartWidth + deltaX));
        }
        if (resizeDirection.indexOf('w') !== -1) {
            var potentialWidth = resizeStartWidth - deltaX;
            if (potentialWidth >= minWidth && potentialWidth <= maxWidth) {
                newWidth = potentialWidth;
                newLeft = resizeStartLeft + deltaX;
            }
        }
        if (resizeDirection.indexOf('s') !== -1) {
            newHeight = Math.max(minHeight, Math.min(maxHeight, resizeStartHeight + deltaY));
        }
        if (resizeDirection.indexOf('n') !== -1) {
            var potentialHeight = resizeStartHeight - deltaY;
            if (potentialHeight >= minHeight && potentialHeight <= maxHeight) {
                newHeight = potentialHeight;
                newTop = resizeStartTop + deltaY;
            }
        }
        
        resizeModalContainer.style.width = newWidth + 'px';
        resizeModalContainer.style.height = newHeight + 'px';
        resizeModal.style.left = newLeft + 'px';
        resizeModal.style.top = newTop + 'px';
        
        triggerResizeCallback(resizeModalContainer);
    });
    
    document.addEventListener('mouseup', function() {
        if (isResizing) {
            isResizing = false;
            resizeModal = null;
            resizeModalContainer = null;
            document.body.style.userSelect = '';
        }
    });
}

function triggerResizeCallback(container) {
    var resizeEvent = new CustomEvent('modalResize', {
        detail: {
            width: container.offsetWidth,
            height: container.offsetHeight
        }
    });
    container.dispatchEvent(resizeEvent);
    
    var canvas = container.querySelector('canvas');
    if (canvas && window.currentToolId === 'loongarch-xray') {
        if (typeof resizeXrayCanvas === 'function') {
            resizeXrayCanvas();
        }
    }
}

initModalResize();

window.currentToolId = currentToolId;
window.openToolModal = openToolModal;
window.closeToolModal = closeToolModal;
window.openToolHelpModal = openToolHelpModal;
window.closeToolHelpModal = closeToolHelpModal;
window.invokeLarsTool = invokeLarsTool;
window.bindToolsDropdown = bindToolsDropdown;
window.toolModal = toolModal;
window.toolModalBody = toolModalBody;

bindToolsDropdown();
