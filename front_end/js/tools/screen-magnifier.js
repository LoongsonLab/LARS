(function() {
    'use strict';

    var smConnected = false;
    var smPollTimer = null;
    var smZoom = 200;
    var smArea = 'Entire Window';

    function smGetSourceEl() {
        var map = {
            'Code Editor': document.getElementById('codeEditor'),
            'Register Panel': document.getElementById('registersTableBody'),
            'Text Segment': document.getElementById('execTextSegment'),
            'Data Segment': document.getElementById('execDataSegment'),
            'Entire Window': document.body
        };
        return map[smArea] || document.body;
    }

    function smCapture() {
        var view = document.getElementById('smMagnifiedView');
        if (!view) return;
        var src = smGetSourceEl();
        if (!src) return;
        var zoom = smZoom / 100;
        var srcRect = src.getBoundingClientRect();
        var scaledW = Math.round(srcRect.width * zoom);
        var scaledH = Math.round(srcRect.height * zoom);
        var clone = src.cloneNode(true);
        clone.removeAttribute('contenteditable');
        clone.querySelectorAll('[contenteditable]').forEach(function(el) { el.removeAttribute('contenteditable'); });
        clone.querySelectorAll('input,textarea,select,button').forEach(function(el) { el.setAttribute('disabled', 'disabled'); });
        var wrapper = document.createElement('div');
        wrapper.style.cssText = ['position:relative', 'overflow:hidden', 'width:' + scaledW + 'px', 'height:' + scaledH + 'px', 'flex-shrink:0', 'border-radius:4px', 'background:#fff', 'box-shadow:0 0 0 1px rgba(116,168,255,0.4)'].join(';');
        clone.style.cssText = ['transform-origin:top left', 'transform:scale(' + zoom + ')', 'width:' + srcRect.width + 'px', 'height:' + srcRect.height + 'px', 'overflow:hidden', 'pointer-events:none', 'position:absolute', 'top:0', 'left:0'].join(';');
        wrapper.appendChild(clone);
        var badge = document.createElement('div');
        badge.style.cssText = 'position:absolute;bottom:4px;right:4px;background:rgba(0,0,0,0.55);color:#74A8FF;font-size:10px;padding:1px 5px;border-radius:3px;font-family:monospace;pointer-events:none;z-index:10;';
        badge.textContent = smZoom + '%  ' + smArea;
        wrapper.appendChild(badge);
        view.innerHTML = '';
        view.style.cssText = 'overflow:auto;display:flex;align-items:flex-start;justify-content:flex-start;padding:6px;background:#f9fafb;';
        view.appendChild(wrapper);
    }

    document.addEventListener('screenMagnifierOpened', function() {
        smZoom = 200;
        smArea = 'Entire Window';
        smConnected = false;
        if (smPollTimer) { clearInterval(smPollTimer); smPollTimer = null; }

        var slider = document.getElementById('smZoomSlider');
        var label = document.getElementById('smZoomLabel');
        if (slider) {
            slider.value = smZoom;
            slider.addEventListener('input', function() {
                smZoom = parseInt(slider.value);
                if (label) label.textContent = smZoom + '%';
                smCapture();
            });
        }

        var areaSelect = document.getElementById('smAreaSelect');
        if (areaSelect) {
            areaSelect.value = smArea;
            areaSelect.addEventListener('change', function() {
                smArea = areaSelect.value;
                smCapture();
            });
        }

        requestAnimationFrame(function() { smCapture(); });

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__smHandler = function() {
                if (window.currentToolId !== 'screen-magnifier') return;
                smConnected = !smConnected;
                if (smConnected) {
                    connBtn.innerHTML = '<i class="fa fa-refresh text-[10px]"></i><span> Auto Refresh: ON</span>';
                    connBtn.classList.replace('text-primary', 'text-green-600');
                    connBtn.classList.replace('border-primary/60', 'border-green-400');
                    smCapture();
                    smPollTimer = setInterval(smCapture, 800);
                } else {
                    connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span> Auto Refresh: OFF</span>';
                    connBtn.classList.replace('text-green-600', 'text-primary');
                    connBtn.classList.replace('border-green-400', 'border-primary/60');
                    if (smPollTimer) { clearInterval(smPollTimer); smPollTimer = null; }
                }
            };
            connBtn.addEventListener('click', connBtn.__smHandler);
        }

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__smHandler = function() {
                if (window.currentToolId !== 'screen-magnifier') return;
                smCapture();
            };
            resetBtn.addEventListener('click', resetBtn.__smHandler);
        }
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) el.addEventListener('click', function() {
            if (smPollTimer) { clearInterval(smPollTimer); smPollTimer = null; smConnected = false; }
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.screenMagnifier = {
        capture: smCapture
    };
})();
