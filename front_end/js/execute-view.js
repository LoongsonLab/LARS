/**
 * Execute 视图：仅负责渲染；数据/寄存器高亮与 Swing 一致（最后一次访存 / 最后一次寄存器写），
 * 由服务端 {@code GuiHighlightMirror} + /api/execute/snapshot 提供。
 * guiSerial 在 Swing 刷新后递增，供轮询同步。
 */
window.executeStale = window.executeStale !== undefined ? window.executeStale : true;
window.dataSegmentSegment = window.dataSegmentSegment || 'data';
window.dataSegmentOffsetRows = window.dataSegmentOffsetRows || 0;

var currentPcRaw = null;
var cachedTextRows = null;
var executeRefreshInterval = null;
var dataSegmentSkipChangeHandler = false;

if (typeof window.dataSegmentHighlightAddress !== 'number') {
    window.dataSegmentHighlightAddress = -1;
}

window.lastAppliedGuiSerial = -1;

function parseAddressStr(s) {
    if (!s || typeof s !== 'string') return NaN;
    var t = s.trim();
    if (t.startsWith('0x') || t.startsWith('0X')) return parseInt(t, 16);
    return parseInt(t, 10);
}

function refreshExecuteSummaryFromSnapshot(sum) {
    if (!sum) return;
    currentPcRaw = (typeof sum.pcRaw === 'number') ? sum.pcRaw : null;
    var el = function(id) { return document.getElementById(id); };
    if (el('executePc')) el('executePc').textContent = sum.pc != null ? sum.pc : '0x0000000004000000';
    if (el('executeLastInstr')) el('executeLastInstr').textContent = sum.lastInstruction != null ? sum.lastInstruction : '-';
    if (el('executeSteps')) el('executeSteps').textContent = sum.stepsExecuted != null ? String(sum.stepsExecuted) : '0';
    if (el('executeRunState')) {
        el('executeRunState').textContent = sum.runState != null ? sum.runState : 'paused';
        el('executeRunState').className = (sum.runState === 'running') ? 'font-semibold text-blue-600' : 'font-semibold text-green-600';
    }
    // PRD FR-13：与顶栏 Stop 启用条件同步（运行中须可点）
    window.executeRunStateSnapshot = sum.runState != null ? sum.runState : 'paused';
    if (typeof window.updateRunControlsUI === 'function') {
        window.updateRunControlsUI();
    }
}

function renderExecuteText(rows) {
    var container = document.getElementById('execTextSegment');
    if (!container) return;
    if (!rows || !rows.length) {
        container.innerHTML = '<div class="p-2 text-gray-400 text-[11px]">No text segment.</div>';
        return;
    }
    var header = '<table class="text-[11px] font-mono border-collapse w-max" style="min-width: 940px;">' +
        '<thead class="bg-secondary/30"><tr>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-center" style="width:32px">Bkpt</th>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Addr</th>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Code</th>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Basic</th>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Source</th>' +
        '</tr></thead><tbody>';
    var body = rows.map(function(r) {
        var isCurrent = currentPcRaw != null && typeof r.addr === 'number' && r.addr === currentPcRaw;
        var rowClass = isCurrent ? 'table-row-hover bg-blue-100/60' : 'table-row-hover';
        var hasBp = r.breakpoint === true;
        var bpClass = hasBp ? 'text-green-600' : 'text-gray-300';
        var bpSymbol = hasBp ? '\u2713' : '';
        return '<tr class="' + rowClass + '" data-addr="' + (r.addr != null ? r.addr : '') + '">' +
            '<td class="px-1 py-0.5 border border-gray-100 text-center cursor-pointer select-none bp-toggle ' + bpClass + '" data-addr="' + (r.addr != null ? r.addr : '') + '" title="Click to toggle breakpoint">' + bpSymbol + '</td>' +
            '<td class="px-1 py-0.5 border border-gray-100">' + (r.address || '') + '</td>' +
            '<td class="px-1 py-0.5 border border-gray-100">' + (r.code || '') + '</td>' +
            '<td class="px-1 py-0.5 border border-gray-100">' + (r.basic || '') + '</td>' +
            '<td class="px-1 py-0.5 border border-gray-100 whitespace-nowrap">' + (r.source || '') + '</td>' +
            '</tr>';
    }).join('');
    container.innerHTML = header + body + '</tbody></table>';

    container.querySelectorAll('.bp-toggle').forEach(function(el) {
        el.addEventListener('click', async function(e) {
            e.stopPropagation();
            var addr = el.getAttribute('data-addr');
            if (addr == null || addr === '') return;
            try {
                var data = await LARS_API.toggleBreakpoint(addr);
                if (data && data.status === 'ok') {
                    var isBp = data.breakpoint === true;
                    el.textContent = isBp ? '\u2713' : '';
                    el.classList.toggle('text-green-600', isBp);
                    el.classList.toggle('text-gray-300', !isBp);
                }
            } catch (e) {}
        });
    });
}

function renderExecuteLabels(labels) {
    var container = document.getElementById('execLabels');
    if (!container) return;
    if (!labels || !labels.length) {
        container.innerHTML = '<div class="p-2 text-gray-400 text-[11px]">No labels.</div>';
        return;
    }
    var header = '<table class="w-full text-[11px] font-mono border-collapse">' +
        '<thead class="bg-secondary/30"><tr>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Label</th>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Address</th>' +
        '</tr></thead><tbody>';
    var body = labels.map(function(l) {
        return '<tr class="table-row-hover">' +
            '<td class="px-1 py-0.5 border border-gray-100">' + (l.name || '') + '</td>' +
            '<td class="px-1 py-0.5 border border-gray-100">' + (l.address || '') + '</td>' +
            '</tr>';
    }).join('');
    container.innerHTML = header + body + '</tbody></table>';
}

function renderExecuteDataFromSnapshot(d) {
    var container = document.getElementById('execDataSegment');
    if (!container || !d) return;
    var rows = d.rows || [];
    var highlightAddress = (typeof window.dataSegmentHighlightAddress === 'number' && window.dataSegmentHighlightAddress >= 0)
        ? window.dataSegmentHighlightAddress
        : -1;
    if (!rows.length) {
        container.innerHTML = '<div class="p-2 text-gray-400 text-[11px]">No data segment.</div>';
        return;
    }
    var header = '<table class="w-full text-[11px] font-mono border-collapse">' +
        '<thead class="bg-secondary/30"><tr>' +
        '<th class="px-1 py-0.5 border border-gray-200 text-left">Address</th>' +
        Array.from({length: 8}, function(_, i) { return '<th class="px-1 py-0.5 border border-gray-200 text-left">+' + (i*4) + '</th>'; }).join('') +
        '</tr></thead><tbody>';
    var body = rows.map(function(r) {
        var addr = r.address || '';
        var values = (r.values || []).slice(0, 8).map(function(v) { return v || ''; });
        var rowStart = parseAddressStr(addr);
        var cellsHtml = values.map(function(v, idx) {
            var cellAddr = (rowStart >= 0 ? rowStart + idx * 4 : -1);
            var isHighlight = (cellAddr === highlightAddress);
            var cellClass = 'px-1 py-0.5 border border-gray-100';
            if (isHighlight) cellClass += ' bg-blue-200';
            return '<td class="' + cellClass + '">' + v + '</td>';
        }).join('');
        return '<tr class="table-row-hover">' +
            '<td class="px-1 py-0.5 border border-gray-100 font-semibold">' + addr + '</td>' +
            cellsHtml + '</tr>';
    }).join('');
    container.innerHTML = header + body + '</tbody></table>';
}

/**
 * @param {object} snap
 * @param {{followLastWrite?: boolean}} options
 */
function applyExecuteSnapshot(snap, options) {
    if (!snap) return;
    options = options || {};
    var followLastWrite = options.followLastWrite !== false;
    var memNav = snap.lastMemoryAccess || snap.lastMemoryWrite;

    refreshExecuteSummaryFromSnapshot(snap.summary);

    if (snap.text) {
        var th = snap.text.highlightPc;
        currentPcRaw = (typeof th === 'number') ? th : (snap.summary && typeof snap.summary.pcRaw === 'number' ? snap.summary.pcRaw : null);
        cachedTextRows = snap.text.rows || [];
        renderExecuteText(cachedTextRows);
    }

    if (Array.isArray(snap.labels)) {
        renderExecuteLabels(snap.labels);
    }

    if (snap.data) {
        // PRD FR-11「手选优先」：轮询与普通刷新（followLastWrite === false）时不得用 snap.data 覆盖
        // 用户在下拉中选中的段/页，否则会出现选 heap 后被快照打回 .data 的现象。
        if (followLastWrite) {
            window.dataSegmentSegment = snap.data.segment || window.dataSegmentSegment || 'data';
            window.dataSegmentOffsetRows = typeof snap.data.offsetRows === 'number' ? snap.data.offsetRows : 0;
        }

        if (followLastWrite && memNav && typeof memNav.addressRaw === 'number' && memNav.addressRaw >= 0) {
            window.dataSegmentSegment = memNav.segment || window.dataSegmentSegment;
            window.dataSegmentOffsetRows = typeof memNav.offsetRows === 'number' ? memNav.offsetRows : 0;
            window.dataSegmentHighlightAddress = memNav.addressRaw;
            var sel = document.getElementById('dataSegmentSelector');
            if (sel) {
                dataSegmentSkipChangeHandler = true;
                sel.value = window.dataSegmentSegment;
                setTimeout(function() { dataSegmentSkipChangeHandler = false; }, 0);
            }
        } else {
            window.dataSegmentHighlightAddress = typeof snap.data.highlightAddress === 'number' ? snap.data.highlightAddress : -1;
        }
        var dsSel = document.getElementById('dataSegmentSelector');
        if (dsSel && dsSel.value !== window.dataSegmentSegment) {
            dataSegmentSkipChangeHandler = true;
            dsSel.value = window.dataSegmentSegment;
            setTimeout(function() { dataSegmentSkipChangeHandler = false; }, 0);
        }
        renderExecuteDataFromSnapshot(snap.data);
    }

    if (snap.registers && typeof window.applyRegistersFromSnapshot === 'function') {
        window.applyRegistersFromSnapshot(snap.registers);
    }

    if (typeof snap.larsMessages === 'string' && typeof window.updateLarsMessages === 'function') {
        window.updateLarsMessages(snap.larsMessages);
    }

    if (typeof snap.runIo === 'string' && window.runIoPane) {
        window.lastRunIo = snap.runIo;
        var displayRunIo = snap.runIo;
        if (window.clearedRunIoLength > 0 && snap.runIo.length >= window.clearedRunIoLength) {
            var expectedCleared = snap.runIo.substring(0, window.clearedRunIoLength);
            if (expectedCleared === window.clearedRunIoText) {
                displayRunIo = snap.runIo.substring(window.clearedRunIoLength);
            }
        }
        
        var currentRunIo = window.runIoPane.textContent || '';
        if (displayRunIo !== currentRunIo) {
            window.runIoPane.textContent = displayRunIo;
            window.runIoPane.scrollTop = window.runIoPane.scrollHeight;
        }
    }

    window.lastAppliedGuiSerial = typeof snap.guiSerial === 'number' ? snap.guiSerial : window.lastAppliedGuiSerial;
}

async function syncExecuteView(options) {
    var seg = window.dataSegmentSegment || 'data';
    var off = window.dataSegmentOffsetRows || 0;
    var rows = (typeof LARS_CONFIG !== 'undefined' && LARS_CONFIG.DATA_PREV_NEXT_ROWS) ? LARS_CONFIG.DATA_PREV_NEXT_ROWS : 16;
    try {
        var snap = await LARS_API.getExecuteSnapshot(seg, off, rows);
        applyExecuteSnapshot(snap, options || {});
    } catch (e) {}
}

function invalidateExecuteViewCaches() {
    window.cachedTextRows = null;
    window.dataSegmentHighlightAddress = -1;
    window.lastAppliedGuiSerial = -1;
    if (typeof window.registerHighlightKey !== 'undefined') {
        window.registerHighlightKey = '';
    }
    if (typeof window.renderExecuteText === 'function') window.renderExecuteText([]);
    if (typeof window.renderExecuteLabels === 'function') window.renderExecuteLabels([]);
    var emptyData = { rows: [], highlightAddress: -1 };
    if (typeof window.renderExecuteDataFromSnapshot === 'function') {
        window.renderExecuteDataFromSnapshot(emptyData);
    }
}

function startExecuteRefresh() {
    if (executeRefreshInterval) return;
    executeRefreshInterval = setInterval(async function() {
        var executeHidden = !window.executeView || window.executeView.classList.contains('hidden');
        if (window.executeStale && !executeHidden) {
            await syncExecuteView({ followLastWrite: false });
            window.executeStale = false;
            return;
        }
        try {
            var snap = await LARS_API.getExecuteSnapshot(
                window.dataSegmentSegment || 'data',
                window.dataSegmentOffsetRows || 0,
                (LARS_CONFIG && LARS_CONFIG.DATA_PREV_NEXT_ROWS) || 16
            );
            if (!snap || typeof snap.guiSerial !== 'number') return;
            if (typeof snap.larsMessages === 'string' && typeof window.updateLarsMessages === 'function') {
                window.updateLarsMessages(snap.larsMessages);
            }
            if (executeHidden) return;
            if (snap.guiSerial !== window.lastAppliedGuiSerial) {
                applyExecuteSnapshot(snap, { followLastWrite: false });
            }
        } catch (e) {}
    }, 650);
}

function stopExecuteRefresh() {
    if (executeRefreshInterval) {
        clearInterval(executeRefreshInterval);
        executeRefreshInterval = null;
    }
}

window.refreshExecuteSummary = function() {
    return syncExecuteView({ followLastWrite: false });
};
window.refreshExecuteText = function(forceReload) {
    if (!forceReload && cachedTextRows) {
        renderExecuteText(cachedTextRows);
        return Promise.resolve();
    }
    return syncExecuteView({ followLastWrite: false });
};
window.refreshExecuteLabels = function() {
    return syncExecuteView({ followLastWrite: false });
};
window.refreshExecuteData = function() {
    return syncExecuteView({ followLastWrite: false });
};
window.refreshExecuteDataWithStepHighlight = function() {
    return syncExecuteView({ followLastWrite: true });
};
window.applyExecuteSnapshot = applyExecuteSnapshot;
window.syncExecuteView = syncExecuteView;
window.invalidateExecuteViewCaches = invalidateExecuteViewCaches;
window.renderExecuteText = renderExecuteText;
window.renderExecuteLabels = renderExecuteLabels;
window.renderExecuteDataFromSnapshot = renderExecuteDataFromSnapshot;
window.startExecuteRefresh = startExecuteRefresh;
window.stopExecuteRefresh = stopExecuteRefresh;

(function initDataSegmentControls() {
    var dataSegSelector = document.getElementById('dataSegmentSelector');
    var dataPrevBtn = document.getElementById('dataPrevBtn');
    var dataNextBtn = document.getElementById('dataNextBtn');
    function pageRows() {
        return LARS_CONFIG.DATA_PREV_NEXT_ROWS;
    }
    if (dataSegSelector) {
        dataSegSelector.addEventListener('change', function() {
            if (dataSegmentSkipChangeHandler) {
                dataSegmentSkipChangeHandler = false;
                return;
            }
            window.dataSegmentSegment = dataSegSelector.value || 'data';
            window.dataSegmentOffsetRows = 0;
            syncExecuteView({ followLastWrite: false });
        });
    }
    if (dataPrevBtn) {
        dataPrevBtn.addEventListener('click', function() {
            var step = pageRows();
            window.dataSegmentOffsetRows = Math.max(0, window.dataSegmentOffsetRows - step);
            syncExecuteView({ followLastWrite: false });
        });
    }
    if (dataNextBtn) {
        dataNextBtn.addEventListener('click', function() {
            window.dataSegmentOffsetRows += pageRows();
            syncExecuteView({ followLastWrite: false });
        });
    }
})();
