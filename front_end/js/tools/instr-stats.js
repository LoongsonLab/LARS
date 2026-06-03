(function() {
    'use strict';

    var isConnected = false;
    var isPollTimer = null;
    var IS_CATS = ['ALU', 'Jump', 'Branch', 'Memory', 'Other'];
    var isCounts = {};

    function isInitCounts() {
        isCounts = {};
        IS_CATS.forEach(function(c) { isCounts[c] = 0; });
    }

    function isRenderTable() {
        var total = IS_CATS.reduce(function(s, c) { return s + (isCounts[c] || 0); }, 0);
        var totalEl = document.getElementById('isTotal');
        if (totalEl) totalEl.value = String(total);
        IS_CATS.forEach(function(cat) {
            var row = document.querySelector('[data-is-cat="' + cat + '"]');
            if (!row) return;
            var cnt = isCounts[cat] || 0;
            var pct = total > 0 ? ((cnt / total) * 100).toFixed(1) : 0;
            var countEl = row.querySelector('.is-count');
            var barEl = row.querySelector('.is-bar');
            if (countEl) countEl.textContent = String(cnt);
            if (barEl) barEl.style.width = pct + '%';
            row.classList.toggle('bg-secondary/40', cnt > 0);
        });
    }

    function isPollAndUpdate() {
        if (!isConnected) return;
        LARS_API.fetchJson('/api/execute/instruction-stats')
            .then(function(data) {
                if (data && typeof data === 'object') {
                    IS_CATS.forEach(function(c) {
                        if (typeof data[c] === 'number') isCounts[c] = data[c];
                    });
                    isRenderTable();
                }
            })
            .catch(function() {});
    }

    function isConnect() {
        return LARS_API.fetchJson('/api/tools/instruction-stats/connect', { method: 'POST' })
            .then(function() {
                isConnected = true;
                return true;
            })
            .catch(function() {
                return false;
            });
    }

    function isDisconnect() {
        return LARS_API.fetchJson('/api/tools/instruction-stats/disconnect', { method: 'POST' })
            .then(function() {
                isConnected = false;
                return true;
            })
            .catch(function() {
                return false;
            });
    }

    document.addEventListener('instrStatsOpened', function() {
        isInitCounts();
        isRenderTable();

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__isHandler = function() {
                if (window.currentToolId !== 'instruction-statistics') return;
                LARS_API.fetchJson('/api/execute/instruction-stats/reset', { method: 'POST' })
                    .then(function() {
                        isInitCounts();
                        isPollAndUpdate();
                    })
                    .catch(function() {
                        isInitCounts();
                        isRenderTable();
                    });
            };
            resetBtn.addEventListener('click', resetBtn.__isHandler);
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__isHandler = function() {
                if (window.currentToolId !== 'instruction-statistics') return;
                if (!isConnected) {
                    isConnect().then(function(success) {
                        if (success) {
                            connBtn.textContent = 'Disconnect';
                            connBtn.classList.replace('text-primary', 'text-red-500');
                            connBtn.classList.replace('border-primary/60', 'border-red-300');
                            isPollAndUpdate();
                            isPollTimer = setInterval(isPollAndUpdate, 1000);
                        }
                    });
                } else {
                    isDisconnect().then(function(success) {
                        if (success) {
                            connBtn.textContent = 'Connect to LARS';
                            connBtn.classList.replace('text-red-500', 'text-primary');
                            connBtn.classList.replace('border-red-300', 'border-primary/60');
                            clearInterval(isPollTimer);
                            isPollTimer = null;
                        }
                    });
                }
            };
            connBtn.addEventListener('click', connBtn.__isHandler);
        }
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) el.addEventListener('click', function() {
            if (isPollTimer) { clearInterval(isPollTimer); isPollTimer = null; }
            if (isConnected) { isDisconnect(); isConnected = false; }
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.instrStats = {
        pollAndUpdate: isPollAndUpdate,
        initCounts: isInitCounts,
        renderTable: isRenderTable,
        connect: isConnect,
        disconnect: isDisconnect,
        isConnected: function() { return isConnected; }
    };
})();
