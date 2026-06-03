(function() {
    'use strict';

    var mvConnected = false;
    var mvPollTimer = null;

    var mvCounterColors = [
        { count: 0, color: '#000000' },
        { count: 1, color: '#0000ff' },
        { count: 2, color: '#008000' },
        { count: 3, color: '#ffff00' },
        { count: 5, color: '#ffa500' },
        { count: 10, color: '#ff0000' }
    ];

    function mvGetColorForCount(count) {
        var result = mvCounterColors[0].color;
        for (var i = 0; i < mvCounterColors.length; i++) {
            if (count >= mvCounterColors[i].count) {
                result = mvCounterColors[i].color;
            }
        }
        return result;
    }

    function mvGetConfig() {
        var v = function(id) {
            var e = document.getElementById(id);
            return e ? parseInt(e.value, 10) : 0;
        };
        var selBase = document.getElementById('mvBaseAddr');
        return {
            wordsPerUnit: v('mvWordsPerUnit') || 1,
            unitW: v('mvUnitW') || 16,
            unitH: v('mvUnitH') || 16,
            dispW: v('mvDispW') || 128,
            dispH: v('mvDispH') || 128,
            baseAddr: selBase ? selBase.value : '0x10010000',
            drawHash: document.getElementById('mvDrawHash') ? document.getElementById('mvDrawHash').checked : true
        };
    }

    function mvApplyConfigToBackend() {
        var cfg = mvGetConfig();
        var selBase = document.getElementById('mvBaseAddr');
        var baseAddrStr = '0x10010000';
        if (selBase && selBase.value) {
            baseAddrStr = selBase.value;
        }

        LARS_API.fetchJson('/api/tools/memviz/config?wordsPerUnit=' + cfg.wordsPerUnit + '&unitWidth=' + cfg.unitW + '&unitHeight=' + cfg.unitH + '&displayWidth=' + cfg.dispW + '&displayHeight=' + cfg.dispH + '&baseAddress=' + baseAddrStr + '&drawHashMarks=' + cfg.drawHash, { method: 'POST' })
            .then(function() {
                mvPollAndRender();
            })
            .catch(function(err) {
                console.error('MemViz config error:', err);
            });
    }

    function mvResizeCanvas(cfg) {
        var c = document.getElementById('memVizCanvas');
        if (!c) return;
        
        // Calculate dimensions based on config
        var cols = Math.floor(cfg.dispW / cfg.unitW);
        var rows = Math.floor(cfg.dispH / cfg.unitH);
        var actualW = cols * cfg.unitW;
        var actualH = rows * cfg.unitH;

        c.width = actualW;
        c.height = actualH;
        c.style.width = actualW + 'px';
        c.style.height = actualH + 'px';
        c.style.maxWidth = 'none';
        c.style.maxHeight = 'none';
        c.style.transform = 'none';
        // Reset image rendering and display
        c.style.imageRendering = 'pixelated';
        c.style.display = 'block';
    }

    function mvPollAndRender() {
        var toolModal = document.getElementById('toolModal');
        if (toolModal.classList.contains('hidden') || window.currentToolId !== 'memory-visualization') return;

        LARS_API.fetchJson('/api/tools/memviz/state')
            .then(function(data) {
                if (data) {
                    mvConnected = data.connected;
                    var connBtn = document.getElementById('toolModalConnect');
                    if (connBtn) {
                        if (mvConnected) {
                            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Disconnect from LARS</span>';
                            connBtn.classList.remove('border-primary/60', 'text-primary', 'hover:bg-primary/10');
                            connBtn.classList.add('border-red-400', 'text-red-600', 'hover:bg-red-50');
                        } else {
                            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
                            connBtn.classList.add('border-primary/60', 'text-primary', 'hover:bg-primary/10');
                            connBtn.classList.remove('border-red-400', 'text-red-600', 'hover:bg-red-50');
                        }
                    }

                    var c = document.getElementById('memVizCanvas');
                    if (!c) return;
                    var ctx = c.getContext('2d');
                    var cfg = mvGetConfig();

                    // Adjust canvas size based on data from backend
                    if (data.rows > 0 && data.columns > 0) {
                        var targetW = data.columns * cfg.unitW;
                        var targetH = data.rows * cfg.unitH;
                        if (c.width !== targetW || c.height !== targetH) {
                            c.width = targetW;
                            c.height = targetH;
                            c.style.width = targetW + 'px';
                            c.style.height = targetH + 'px';
                        }
                    }

                    ctx.fillStyle = '#000000';
                    ctx.fillRect(0, 0, c.width, c.height);

                    if (data.grid && data.grid.length > 0) {
                        var rows = data.rows || Math.ceil(data.grid.length / data.columns);
                        var cols = data.columns || Math.floor(cfg.dispW / cfg.unitW);
                        
                        for (var r = 0; r < rows; r++) {
                            for (var col = 0; col < cols; col++) {
                                var idx = r * cols + col;
                                if (idx < data.grid.length) {
                                    var count = data.grid[idx];
                                    if (count > 0) {
                                        ctx.fillStyle = mvGetColorForCount(count);
                                        ctx.fillRect(col * cfg.unitW, r * cfg.unitH, cfg.unitW, cfg.unitH);
                                    }
                                }
                            }
                        }
                    }

                    if (cfg.drawHash && data.rows > 0 && data.columns > 0) {
                        ctx.strokeStyle = '#ffffff';
                        ctx.lineWidth = 1;
                        ctx.beginPath();
                        for (var j = 0; j <= data.columns; j++) {
                            var x = j * cfg.unitW;
                            ctx.moveTo(x, 0);
                            ctx.lineTo(x, data.rows * cfg.unitH);
                        }
                        for (var i = 0; i <= data.rows; i++) {
                            var y = i * cfg.unitH;
                            ctx.moveTo(0, y);
                            ctx.lineTo(data.columns * cfg.unitW, y);
                        }
                        ctx.stroke();
                    }
                }
            })
            .catch(function(err) {
                console.error('MemViz fetch state error:', err);
            });
    }

    function mvFillDemo() {
        var c = document.getElementById('memVizCanvas');
        if (!c) return;
        var ctx = c.getContext('2d');
        var cfg = mvGetConfig();
        var cols = Math.floor(cfg.dispW / cfg.unitW);
        var rows = Math.floor(cfg.dispH / cfg.unitH);
        
        // Ensure canvas size is correct for demo too
        var actualW = cols * cfg.unitW;
        var actualH = rows * cfg.unitH;
        if (c.width !== actualW || c.height !== actualH) {
            c.width = actualW;
            c.height = actualH;
            c.style.width = actualW + 'px';
            c.style.height = actualH + 'px';
        }

        ctx.fillStyle = '#000000';
        ctx.fillRect(0, 0, c.width, c.height);

        for (var r = 0; r < rows; r++) {
            for (var col = 0; col < cols; col++) {
                var count = Math.floor(Math.random() * 15);
                ctx.fillStyle = mvGetColorForCount(count);
                ctx.fillRect(col * cfg.unitW, r * cfg.unitH, cfg.unitW, cfg.unitH);
            }
        }

        if (cfg.drawHash) {
            ctx.strokeStyle = '#ffffff';
            ctx.lineWidth = 1;
            ctx.beginPath();
            for (var j = 0; j <= cols; j++) {
                var x = j * cfg.unitW;
                ctx.moveTo(x, 0);
                ctx.lineTo(x, rows * cfg.unitH);
            }
            for (var i = 0; i <= rows; i++) {
                var y = i * cfg.unitH;
                ctx.moveTo(0, y);
                ctx.lineTo(cols * cfg.unitW, y);
            }
            ctx.stroke();
        }
    }

    function mvClear() {
        var c = document.getElementById('memVizCanvas');
        if (!c) return;
        var ctx = c.getContext('2d');
        ctx.fillStyle = '#000000';
        ctx.fillRect(0, 0, c.width, c.height);
    }

    function mvHandleReset() {
        if (window.currentToolId !== 'memory-visualization') return;
        LARS_API.fetchJson('/api/tools/memviz/reset', { method: 'POST' })
            .then(function() {
                mvPollAndRender();
            });
    }

    function mvHandleConnect() {
        if (window.currentToolId !== 'memory-visualization') return;
        var endpoint = mvConnected ? '/api/tools/memviz/disconnect' : '/api/tools/memviz/connect';
        LARS_API.fetchJson(endpoint, { method: 'POST' })
            .then(function() {
                mvPollAndRender();
            });
    }

    document.addEventListener('memVizOpenedV2', function onMemVizOpen() {
        var cfg = mvGetConfig();
        mvResizeCanvas(cfg);
        mvPollAndRender();

        ['mvWordsPerUnit', 'mvUnitW', 'mvUnitH', 'mvDispW', 'mvDispH', 'mvBaseAddr', 'mvDrawHash'].forEach(function(id) {
            var el = document.getElementById(id);
            if (el) {
                el.onchange = function() {
                    mvResizeCanvas(mvGetConfig());
                    mvApplyConfigToBackend();
                };
            }
        });

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.onclick = mvHandleReset;
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.onclick = mvHandleConnect;
        }

        if (mvPollTimer) clearInterval(mvPollTimer);
        mvPollTimer = setInterval(function() {
            if (window.currentToolId === 'memory-visualization' && mvConnected) {
                mvPollAndRender();
            }
        }, 500);
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) {
            el.addEventListener('click', function() {
                if (mvPollTimer) {
                    clearInterval(mvPollTimer);
                    mvPollTimer = null;
                }
                
                // If the closed tool was memory-visualization, reset and disconnect
                if (window.currentToolId === 'memory-visualization') {
                    // Reset backend state
                    LARS_API.fetchJson('/api/tools/memviz/reset', { method: 'POST' });
                    
                    // Disconnect if connected
                    if (mvConnected) {
                        LARS_API.fetchJson('/api/tools/memviz/disconnect', { method: 'POST' })
                            .then(function() {
                                mvConnected = false;
                            });
                    }
                }
            });
        }
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.memviz = {
        pollAndRender: mvPollAndRender,
        applyConfig: mvApplyConfigToBackend,
        fillDemo: mvFillDemo,
        clear: mvClear,
        getColorForCount: mvGetColorForCount
    };
})();
