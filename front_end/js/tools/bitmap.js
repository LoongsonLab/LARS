(function() {
    'use strict';

    var bmConnected = false;
    var bmPollTimer = null;

    function bmGetConfig() {
        var v = function(id) {
            var e = document.getElementById(id);
            return e ? parseInt(e.value, 10) : 0;
        };
        var selBase = document.getElementById('bmBaseAddr');
        return {
            unitW: v('bmUnitW') || 1,
            unitH: v('bmUnitH') || 1,
            dispW: v('bmDispW') || 512,
            dispH: v('bmDispH') || 256,
            baseAddr: selBase ? selBase.value : '0x10040000'
        };
    }

    function bmApplyConfigToBackend() {
        var cfg = bmGetConfig();
        var selBase = document.getElementById('bmBaseAddr');
        var baseAddrStr = '0x10040000';
        if (selBase && selBase.options[selBase.selectedIndex]) {
            baseAddrStr = selBase.options[selBase.selectedIndex].text.split(' ')[0];
        }

        LARS_API.fetchJson('/api/tools/bitmap/config?unitWidth=' + cfg.unitW + '&unitHeight=' + cfg.unitH + '&displayWidth=' + cfg.dispW + '&displayHeight=' + cfg.dispH + '&baseAddress=' + baseAddrStr, { method: 'POST' })
            .then(function() {
                bmPollAndRender();
            })
            .catch(function(err) {
                console.error('Bitmap config error:', err);
            });
    }

    function bmResizeCanvas(cfg) {
        var c = document.getElementById('bitmapCanvas');
        if (!c) return;
        c.width = cfg.dispW;
        c.height = cfg.dispH;
        c.style.width = cfg.dispW + 'px';
        c.style.height = cfg.dispH + 'px';
        c.style.maxWidth = 'none';
        c.style.maxHeight = 'none';
        c.style.transform = 'none';
    }

    function bmPollAndRender() {
        var toolModal = document.getElementById('toolModal');
        if (toolModal.classList.contains('hidden') || window.currentToolId !== 'bitmap-display') return;

        LARS_API.fetchJson('/api/tools/bitmap/state')
            .then(function(data) {
                if (data) {
                    bmConnected = data.connected;
                    var connBtn = document.getElementById('toolModalConnect');
                    if (connBtn) {
                        if (bmConnected) {
                            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Disconnect from LARS</span>';
                            connBtn.classList.remove('border-primary/60', 'text-primary', 'hover:bg-primary/10');
                            connBtn.classList.add('border-red-400', 'text-red-600', 'hover:bg-red-50');
                        } else {
                            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
                            connBtn.classList.add('border-primary/60', 'text-primary', 'hover:bg-primary/10');
                            connBtn.classList.remove('border-red-400', 'text-red-600', 'hover:bg-red-50');
                        }
                    }

                    var c = document.getElementById('bitmapCanvas');
                    if (!c) return;
                    var ctx = c.getContext('2d');
                    var cfg = bmGetConfig();

                    ctx.fillStyle = 'black';
                    ctx.fillRect(0, 0, c.width, c.height);

                    if (data.pixels && data.pixels.length > 0) {
                        data.pixels.forEach(function(p) {
                            ctx.fillStyle = p.color;
                            ctx.fillRect(p.c * cfg.unitW, p.r * cfg.unitH, cfg.unitW, cfg.unitH);
                        });
                    }
                }
            })
            .catch(function(err) {
                console.error('Bitmap fetch state error:', err);
            });
    }

    function bmFillDemo() {
        var c = document.getElementById('bitmapCanvas');
        if (!c) return;
        var ctx = c.getContext('2d');
        var w = c.width, h = c.height;
        for (var y = 0; y < h; y++) {
            for (var x = 0; x < w; x++) {
                ctx.fillStyle = 'rgb(' + ((x * 256 / w) & 255) + ',' + ((y * 256 / h) & 255) + ',' + (((x + y) * 128 / (w + h)) & 255) + ')';
                ctx.fillRect(x, y, 1, 1);
            }
        }
    }

    function bmClear() {
        var c = document.getElementById('bitmapCanvas');
        if (!c) return;
        var ctx = c.getContext('2d');
        ctx.fillStyle = '#000';
        ctx.fillRect(0, 0, c.width, c.height);
    }

    document.addEventListener('bitmapToolOpened', function onBitmapOpen() {
        var cfg = bmGetConfig();
        bmResizeCanvas(cfg);
        bmPollAndRender();

        ['bmUnitW', 'bmUnitH', 'bmDispW', 'bmDispH', 'bmBaseAddr'].forEach(function(id) {
            var el = document.getElementById(id);
            if (el) {
                el.removeEventListener('change', bmApplyConfigToBackend);
                el.addEventListener('change', function() {
                    bmResizeCanvas(bmGetConfig());
                    bmApplyConfigToBackend();
                });
            }
        });

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__bmHandler = function() {
                if (window.currentToolId !== 'bitmap-display') return;
                LARS_API.fetchJson('/api/tools/bitmap/reset', { method: 'POST' })
                    .then(function() {
                        bmPollAndRender();
                    });
            };
            resetBtn.removeEventListener('click', resetBtn.__bmHandler);
            resetBtn.addEventListener('click', resetBtn.__bmHandler);
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__bmHandler = function() {
                if (window.currentToolId !== 'bitmap-display') return;
                var endpoint = bmConnected ? '/api/tools/bitmap/disconnect' : '/api/tools/bitmap/connect';
                LARS_API.fetchJson(endpoint, { method: 'POST' })
                    .then(function() {
                        bmPollAndRender();
                    });
            };
            connBtn.addEventListener('click', connBtn.__bmHandler);
        }

        if (bmPollTimer) clearInterval(bmPollTimer);
        bmPollTimer = setInterval(function() {
            if (window.currentToolId === 'bitmap-display' && bmConnected) {
                bmPollAndRender();
            }
        }, 500);
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) {
            el.addEventListener('click', function() {
                if (bmPollTimer) {
                    clearInterval(bmPollTimer);
                    bmPollTimer = null;
                }
            });
        }
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.bitmap = {
        pollAndRender: bmPollAndRender,
        applyConfig: bmApplyConfigToBackend,
        fillDemo: bmFillDemo,
        clear: bmClear
    };
})();
