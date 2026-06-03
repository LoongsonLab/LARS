(function() {
    'use strict';

    var dlConnected = false;
    var dlPollTimer = null;

    function setSegByte(el, byteVal) {
        if (!el) return;
        var bits = [
            (byteVal >> 0) & 1, // a
            (byteVal >> 1) & 1, // b
            (byteVal >> 2) & 1, // c
            (byteVal >> 3) & 1, // d
            (byteVal >> 4) & 1, // e
            (byteVal >> 5) & 1, // f
            (byteVal >> 6) & 1, // g
            (byteVal >> 7) & 1  // dot (h)
        ];
        var segEls = el.querySelectorAll('.dl-7seg-seg');
        segEls.forEach(function(segEl, idx) {
            segEl.classList.toggle('active', !!bits[idx]);
        });
    }

    function dlRenderTwoSegs(leftByte, rightByte) {
        var pair = document.getElementById('dlSegPair');
        if (!pair) return;
        var segs = pair.querySelectorAll('.dl-7seg');
        if (segs.length >= 2) {
            setSegByte(segs[0], leftByte);
            setSegByte(segs[1], rightByte);
        }
    }

    function dlPollSegDisplay() {
        console.log('[DEBUG] dlPollSegDisplay called');
        Promise.all([
            LARS_API.fetchJson('/api/memory/read?address=0xFFFF0010&size=byte'),
            LARS_API.fetchJson('/api/memory/read?address=0xFFFF0011&size=byte')
        ]).then(function(res) {
            console.log('[DEBUG] dlPollSegDisplay response:', res);
            var rightByte = (res[0] && typeof res[0].value === 'number') ? (res[0].value & 0xFF) : 0;
            var leftByte  = (res[1] && typeof res[1].value === 'number') ? (res[1].value & 0xFF) : 0;
            console.log('[DEBUG] dlPollSegDisplay bytes: right=' + rightByte + ' left=' + leftByte);
            dlRenderTwoSegs(leftByte, rightByte);
        }).catch(function(err) {
            console.log('[DEBUG] dlPollSegDisplay error:', err);
            dlRenderTwoSegs(0, 0);
        });
    }

    function dlCounterWrite(enabled) {
        LARS_API.fetchJson('/api/memory/write', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ address: '0xFFFF0013', value: enabled ? 1 : 0 })
        }).catch(function() {});
    }

    console.log('[digital-lab.js] Script loaded, registering digitalLabOpened listener');

    document.addEventListener('digitalLabOpened', function() {
        console.log('[digital-lab.js] digitalLabOpened event received');
        // 样式（仅一次性注入）
        if (!document.getElementById('dl7segStyles')) {
            var style = document.createElement('style');
            style.id = 'dl7segStyles';
            style.textContent = ''
                + '.dl-7seg-seg{position:absolute;background:#94a3b8;opacity:.2;transition:opacity .15s}'
                + '.dl-7seg-seg.active{opacity:1;background:#ef4444}'
                + '.dl-7seg-a{top:2px;left:8px;right:8px;height:6px;border-radius:3px}'
                + '.dl-7seg-b{top:8px;right:2px;width:6px;bottom:50%;margin-bottom:6px;border-radius:3px}'
                + '.dl-7seg-c{bottom:8px;right:2px;width:6px;top:50%;margin-top:6px;border-radius:3px}'
                + '.dl-7seg-d{bottom:2px;left:8px;right:8px;height:6px;border-radius:3px}'
                + '.dl-7seg-e{bottom:8px;left:2px;width:6px;top:50%;margin-top:6px;border-radius:3px}'
                + '.dl-7seg-f{top:8px;left:2px;width:6px;bottom:50%;margin-bottom:6px;border-radius:3px}'
                + '.dl-7seg-g{top:calc(50% - 3px);left:8px;right:8px;height:6px;border-radius:3px}'
                + '.dl-7seg-h{right:0;bottom:0;width:8px;height:8px;border-radius:9999px;margin:6px;background:#94a3b8}'
                + '.dl-7seg-h.active{background:#ef4444;opacity:1}';
            document.head.appendChild(style);
        }

        var hex = document.getElementById('dlHexKeys');
        console.log('[digital-lab.js] hex element:', hex);
        if (hex) {
            console.log('[digital-lab.js] Adding click listener to hex keys');
            hex.addEventListener('click', function(e) {
                var btn = e.target.closest('[data-hex-idx]');
                if (!btn) return;
                var idx = parseInt(btn.getAttribute('data-hex-idx'));
                console.log('[digital-lab.js] Button clicked, idx=' + idx);
                var allBtns = hex.querySelectorAll('[data-hex-idx]');
                var wasSelected = btn.classList.contains('bg-yellow-400');
                allBtns.forEach(function(b) { b.classList.remove('bg-yellow-400'); });
                if (wasSelected) {
                    LARS_API.fetchJson('/api/tools/digital-lab/key', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ index: -1, pressed: false })
                    }).catch(function() {});
                } else {
                    btn.classList.add('bg-yellow-400');
                    LARS_API.fetchJson('/api/tools/digital-lab/key', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ index: idx, pressed: true })
                    }).catch(function(err) { console.log('[digital-lab.js] key POST error:', err); });
                }
            });
        }

        var counterCk = document.getElementById('dlCounterEnable');
        if (counterCk) {
            counterCk.addEventListener('change', function() {
                dlCounterWrite(!!counterCk.checked);
            });
        }

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__dlHandler = function() {
                if (window.currentToolId !== 'digital-lab-sim') return;
                dlRenderTwoSegs(0, 0);
                if (counterCk) { counterCk.checked = false; dlCounterWrite(false); }
            };
            resetBtn.addEventListener('click', resetBtn.__dlHandler);
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__dlHandler = function() {
                console.log('[DEBUG] Connect button clicked, currentToolId=' + window.currentToolId);
                if (window.currentToolId !== 'digital-lab-sim') return;
                dlConnected = !dlConnected;
                console.log('[DEBUG] dlConnected=' + dlConnected);
                if (dlConnected) {
                    connBtn.innerHTML = '<i class="fa fa-unlink text-[10px]"></i><span>Disconnect</span>';
                    connBtn.classList.replace('text-primary', 'text-red-500');
                    // 打开应用版并连接
                    LARS_API.fetchJson('/api/tools/digital-lab/open', { method: 'POST' })
                        .catch(function() {});
                    console.log('[DEBUG] Starting poll timer');
                    dlPollTimer = setInterval(dlPollSegDisplay, 300);
                } else {
                    connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
                    connBtn.classList.replace('text-red-500', 'text-primary');
                    clearInterval(dlPollTimer);
                }
            };
            connBtn.addEventListener('click', connBtn.__dlHandler);
        }
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) el.addEventListener('click', function() {
            if (dlPollTimer) { clearInterval(dlPollTimer); dlPollTimer = null; dlConnected = false; }
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.digitalLab = {
        pollSegDisplay: dlPollSegDisplay
    };
})();
