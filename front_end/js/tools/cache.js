(function() {
    'use strict';

    var csConnected = false;
    var csPollTimer = null;
    var csBlocks = [];

    function csGetConfig() {
        var g = function(id) {
            var e = document.getElementById(id);
            return e ? e.value : '';
        };
        var numBlocks = parseInt(g('csNumBlocks')) || 8;
        var blockSize = parseInt(g('csBlockSize')) || 4;
        return {
            placement: g('csPlacement') || 'Direct Mapping',
            replace: g('csReplace') || 'LRU',
            setSize: parseInt(g('csSetSize')) || 1,
            numBlocks: numBlocks,
            blockSize: blockSize
        };
    }

    function csRenderBlockTable(state) {
        var container = document.getElementById('csBlockTable');
        if (!container) return;
        var blocks = state.blocks || [];
        container.innerHTML = blocks.map(function(b, i) {
            var bg = 'bg-white', text = 'text-gray-400';
            if (b.lastOp === 'hit') { bg = 'bg-green-400'; text = 'text-white'; }
            if (b.lastOp === 'miss') { bg = 'bg-red-400'; text = 'text-white'; }
            var label = b.valid ? '0x' + (b.tag ?? 0).toString(16).toUpperCase().padStart(4, '0') : String(i);
            return '<div class="w-8 h-5 border border-gray-300 rounded ' + bg + ' ' + text + ' text-[9px] flex items-center justify-center font-mono transition-colors duration-300">' + label + '</div>';
        }).join('');
    }

    function csRenderPerf(state) {
        var setVal = function(id, v) {
            var e = document.getElementById(id);
            if (e) e.value = String(v ?? 0);
        };
        setVal('csAccessCount', state.memoryAccessCount);
        setVal('csHitCount', state.cacheHitCount);
        setVal('csMissCount', state.cacheMissCount);

        var bar = document.getElementById('csHitBar');
        if (bar) {
            var pct = (typeof state.cacheHitRatePercent === 'number')
                ? state.cacheHitRatePercent
                : 0;
            var rounded = pct.toFixed(1);
            bar.style.width = rounded + '%';
            bar.textContent = rounded + '%';
        }
    }

    function csRenderSize(state) {
        var el = document.getElementById('csCacheSize');
        if (!el) return;
        if (typeof state.cacheSizeBytes === 'number') el.value = String(state.cacheSizeBytes);
    }

    function csUpdateLogClear() {
        var ta = document.getElementById('csLog');
        if (ta) ta.value = '';
    }

    function csApplyConfigToBackend() {
        var cfg = csGetConfig();
        return LARS_API.fetchJson('/api/tools/cache/config', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                placementPolicy: cfg.placement,
                replacementPolicy: cfg.replace,
                setSize: cfg.setSize,
                numBlocks: cfg.numBlocks,
                blockSize: cfg.blockSize
            })
        });
    }

    function csFetchState() {
        return LARS_API.fetchJson('/api/tools/cache/state')
            .then(function(state) {
                if (!state) return state;
                csConnected = !!state.connected;
                csBlocks = state.blocks || [];
                csRenderPerf(state);
                csRenderSize(state);
                csRenderBlockTable(state);
                return state;
            });
    }

    function csSetConnectButton(connBtn, connected) {
        if (!connBtn) return;
        if (connected) {
            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Disconnect from LARS</span>';
            connBtn.classList.remove('border-primary/60', 'text-primary', 'hover:bg-primary/10');
            connBtn.classList.add('border-red-400', 'text-red-600', 'hover:bg-red-50');
        } else {
            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
            connBtn.classList.add('border-primary/60', 'text-primary', 'hover:bg-primary/10');
            connBtn.classList.remove('border-red-400', 'text-red-600', 'hover:bg-red-50');
        }
    }

    function csPollAndRender() {
        if (!csConnected) return;
        csFetchState().catch(function() {});
    }

    document.addEventListener('cacheToolOpened', function() {
        var resetBtn = document.getElementById('toolModalReset');
        var connBtn = document.getElementById('toolModalConnect');

        csUpdateLogClear();

        csFetchState().then(function(state) {
            csSetConnectButton(connBtn, csConnected);
            if (csConnected) {
                if (csPollTimer) clearInterval(csPollTimer);
                csPollTimer = setInterval(csPollAndRender, 1000);
            }
        }).catch(function() {});

        ['csPlacement', 'csReplace', 'csSetSize', 'csNumBlocks', 'csBlockSize'].forEach(function(id) {
            var el = document.getElementById(id);
            if (!el) return;
            el.removeEventListener('change', el.__csCfgHandler);
            el.__csCfgHandler = function() {
                if (window.currentToolId !== 'cache-simulator') return;
                if (!csConnected) return;
                csApplyConfigToBackend()
                    .then(function() { return csFetchState(); })
                    .catch(function() {});
            };
            el.addEventListener('change', el.__csCfgHandler);
        });

        if (resetBtn) {
            resetBtn.__csHandler = function() {
                if (window.currentToolId !== 'cache-simulator') return;
                LARS_API.fetchJson('/api/tools/cache/reset', { method: 'POST' })
                    .then(function() { return csFetchState(); })
                    .catch(function() {});
            };
            resetBtn.addEventListener('click', resetBtn.__csHandler);
        }

        if (connBtn) {
            connBtn.__csHandler = function() {
                if (window.currentToolId !== 'cache-simulator') return;
                var nextConnected = !csConnected;

                if (nextConnected) {
                    csApplyConfigToBackend()
                        .then(function() { return LARS_API.fetchJson('/api/tools/cache/connect', { method: 'POST' }); })
                        .then(function() { return csFetchState(); })
                        .then(function(state) {
                            csConnected = !!state.connected;
                            csSetConnectButton(connBtn, csConnected);
                            if (csConnected) {
                                if (csPollTimer) clearInterval(csPollTimer);
                                csPollTimer = setInterval(csPollAndRender, 1000);
                            }
                        })
                        .catch(function(err) {
                            console.error('Cache config/connect failed:', err);
                        });
                } else {
                    if (csPollTimer) { clearInterval(csPollTimer); csPollTimer = null; }
                    LARS_API.fetchJson('/api/tools/cache/disconnect', { method: 'POST' })
                        .then(function() { return csFetchState(); })
                        .then(function(state) {
                            csConnected = !!state.connected;
                            csSetConnectButton(connBtn, csConnected);
                        })
                        .catch(function() {});
                }
            };
            connBtn.addEventListener('click', connBtn.__csHandler);
        }
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (!el) return;
        el.addEventListener('click', function() {
            if (csPollTimer) { clearInterval(csPollTimer); csPollTimer = null; }
            if (csConnected) {
                LARS_API.fetchJson('/api/tools/cache/disconnect', { method: 'POST' }).catch(function() {});
            }
            csConnected = false;
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.cache = {
        fetchState: csFetchState,
        applyConfig: csApplyConfigToBackend,
        pollAndRender: csPollAndRender
    };
})();
