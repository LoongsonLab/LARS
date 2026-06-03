(function() {
    'use strict';

    var icConnected = false;
    var icPollTimer = null;
    var icCounts = {};
    var IC_TYPES = ['TWO_R_TYPE', 'THREE_R_TYPE', 'FOUR_R_TYPE',
        'TWO_R_I8_TYPE', 'TWO_R_I12_TYPE', 'TWO_R_I14_TYPE', 'TWO_R_I16_TYPE',
        'JUMP_TYPE', 'ONE_R_I21_TYPE', 'ONE_R_I20_TYPE', 'I26_TYPE', 'SYSCALL'];

    function icInitCounts() {
        icCounts = {};
        IC_TYPES.forEach(function(t) { icCounts[t] = 0; });
    }

    function icRenderTable() {
        var total = IC_TYPES.reduce(function(s, t) { return s + (icCounts[t] || 0); }, 0);
        var totalEl = document.getElementById('icTotal');
        if (totalEl) totalEl.value = String(total);

        IC_TYPES.forEach(function(t) {
            var row = document.querySelector('[data-ic-type="' + t + '"]');
            if (!row) return;
            var cnt = icCounts[t] || 0;
            var pct = total > 0 ? ((cnt / total) * 100).toFixed(1) : 0;
            var countEl = row.querySelector('.ic-count');
            var barEl = row.querySelector('.ic-bar');
            if (countEl) countEl.textContent = String(cnt);
            if (barEl) barEl.style.width = pct + '%';
            row.classList.toggle('bg-secondary/40', cnt > 0);
        });
    }

    function icPollAndUpdate() {
        if (!icConnected) return;
        LARS_API.fetchJson('/api/execute/instruction-counts')
            .then(function(data) {
                if (data && typeof data === 'object') {
                    IC_TYPES.forEach(function(t) {
                        if (typeof data[t] === 'number') icCounts[t] = data[t];
                    });
                    icRenderTable();
                }
            })
            .catch(function() {});
    }

    function icConnect() {
        return LARS_API.fetchJson('/api/tools/instruction-counter/connect', { method: 'POST' })
            .then(function() {
                icConnected = true;
                return true;
            })
            .catch(function() {
                return false;
            });
    }

    function icDisconnect() {
        return LARS_API.fetchJson('/api/tools/instruction-counter/disconnect', { method: 'POST' })
            .then(function() {
                icConnected = false;
                return true;
            })
            .catch(function() {
                return false;
            });
    }

    document.addEventListener('instrCounterOpened', function() {
        icInitCounts();
        icRenderTable();

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__icHandler = function() {
                if (window.currentToolId !== 'instruction-counter') return;
                LARS_API.fetchJson('/api/execute/instruction-counts/reset', { method: 'POST' })
                    .then(function() {
                        icInitCounts();
                        icPollAndUpdate();
                    })
                    .catch(function() {
                        icInitCounts();
                        icRenderTable();
                    });
            };
            resetBtn.addEventListener('click', resetBtn.__icHandler);
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__icHandler = function() {
                if (window.currentToolId !== 'instruction-counter') return;
                if (!icConnected) {
                    icConnect().then(function(success) {
                        if (success) {
                            connBtn.textContent = 'Disconnect';
                            connBtn.classList.replace('text-primary', 'text-red-500');
                            connBtn.classList.replace('border-primary/60', 'border-red-300');
                            icPollAndUpdate();
                            icPollTimer = setInterval(icPollAndUpdate, 1000);
                        }
                    });
                } else {
                    icDisconnect().then(function(success) {
                        if (success) {
                            connBtn.textContent = 'Connect to LARS';
                            connBtn.classList.replace('text-red-500', 'text-primary');
                            connBtn.classList.replace('border-red-300', 'border-primary/60');
                            clearInterval(icPollTimer);
                            icPollTimer = null;
                        }
                    });
                }
            };
            connBtn.addEventListener('click', connBtn.__icHandler);
        }
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) el.addEventListener('click', function() {
            if (icPollTimer) { clearInterval(icPollTimer); icPollTimer = null; }
            if (icConnected) { icDisconnect(); icConnected = false; }
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.instrCounter = {
        pollAndUpdate: icPollAndUpdate,
        initCounts: icInitCounts,
        renderTable: icRenderTable,
        connect: icConnect,
        disconnect: icDisconnect,
        isConnected: function() { return icConnected; }
    };
})();
