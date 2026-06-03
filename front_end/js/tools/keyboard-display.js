(function() {
    'use strict';

    var kdConnected = false;
    var kdPollTimer = null;
    var kdKeyQueue = [];
    var kdDelay = 5;
    var kdSending = false;

    function kdAppendDebug(msg) {
        var ta = document.getElementById('kdDebugLog');
        if (!ta) return;
        var time = new Date().toLocaleTimeString();
        ta.value += '[' + time + '] ' + msg + '\n';
        var lines = ta.value.split('\n');
        if (lines.length > 120) {
            ta.value = lines.slice(lines.length - 120).join('\n');
        }
        ta.scrollTop = ta.scrollHeight;
    }

    function kdAppendDisplay(ch) {
        var ta = document.getElementById('kdDisplay');
        if (!ta) return;
        if (ch === '\n' || ch === '\r') {
            ta.value += '\n';
        } else {
            ta.value += ch;
        }
        ta.scrollTop = ta.scrollHeight;
    }

    function kdWriteKeyToMMIO(charCode) {
        return LARS_API.fetchJson('/api/memory/write', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ address: '0xffff0004', value: charCode })
        })
            .then(function() {
                return LARS_API.fetchJson('/api/memory/write', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ address: '0xffff0000', value: 1 })
                });
            })
            .then(function() {
                kdAppendDebug('WRITE RX data=0x' + charCode.toString(16) + ' (' + charCode + ')');
            })
            .catch(function() {
                kdAppendDebug('WRITE RX failed');
            });
    }

    function kdTrySendOneKey() {
        if (!kdConnected || kdSending || kdKeyQueue.length === 0) return;
        kdSending = true;

        LARS_API.fetchJson('/api/memory/read?address=0xffff0000')
            .then(function(data) {
                var ready = (data && typeof data.value === 'number') ? data.value : 0;
                if (ready === 0 && kdKeyQueue.length > 0) {
                    var code = kdKeyQueue.shift();
                    return kdWriteKeyToMMIO(code);
                }
            })
            .catch(function() {
                kdAppendDebug('READ RX ctrl failed');
            })
            .finally(function() {
                kdSending = false;
            });
    }

    function kdPollDisplay() {
        LARS_API.fetchJson('/api/memory/read?address=0xffff000c')
            .then(function(data) {
                if (data && typeof data.value === 'number' && data.value > 0) {
                    kdAppendDisplay(String.fromCharCode(data.value));
                    kdAppendDebug('READ TX data=0x' + data.value.toString(16) + ' (' + data.value + ')');
                    LARS_API.fetchJson('/api/memory/write', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ address: '0xffff000c', value: 0 })
                    }).catch(function() {});
                }
            })
            .catch(function() {
                kdAppendDebug('READ TX failed');
            });
    }

    function kdUpdateConnectButton() {
        var connBtn = document.getElementById('toolModalConnect');
        if (!connBtn) return;
        if (kdConnected) {
            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Disconnect from LARS</span>';
            connBtn.classList.remove('border-primary/60', 'text-primary', 'hover:bg-primary/10');
            connBtn.classList.add('border-red-400', 'text-red-600', 'hover:bg-red-50');
        } else {
            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
            connBtn.classList.add('border-primary/60', 'text-primary', 'hover:bg-primary/10');
            connBtn.classList.remove('border-red-400', 'text-red-600', 'hover:bg-red-50');
        }
    }

    function kdPollAndUpdate() {
        var toolModal = document.getElementById('toolModal');
        if (toolModal.classList.contains('hidden') || window.currentToolId !== 'keyboard-display') return;

        LARS_API.fetchJson('/api/tools/keyboard/state')
            .then(function(data) {
                if (data) {
                    kdConnected = data.connected;
                    kdUpdateConnectButton();
                    if (data.display !== undefined) {
                        var ta = document.getElementById('kdDisplay');
                        if (ta && ta.value !== data.display) {
                            ta.value = data.display;
                            ta.scrollTop = ta.scrollHeight;
                        }
                    }
                }
            })
            .catch(function(err) {
                console.error('Keyboard fetch state error:', err);
            });

        if (kdConnected) {
            kdTrySendOneKey();
        }
    }

    document.addEventListener('keyboardDisplayOpened', function() {
        kdConnected = false;
        kdUpdateConnectButton();

        LARS_API.fetchJson('/api/tools/keyboard/open', { method: 'POST' })
            .then(function() {
                kdAppendDebug('Desktop keyboard tool opened');
            })
            .catch(function(err) {
                kdAppendDebug('Failed to open desktop tool: ' + err.message);
            });

        var slider = document.getElementById('kdDelaySlider');
        var label = document.getElementById('kdDelayLabel');
        if (slider && label) {
            if (slider.__kdInputHandler) slider.removeEventListener('input', slider.__kdInputHandler);
            slider.__kdInputHandler = function() {
                kdDelay = parseInt(slider.value) + 1;
                label.textContent = kdDelay + ' instr';
            };
            slider.addEventListener('input', slider.__kdInputHandler);
        }

        var kbd = document.getElementById('kdKeyboard');
        var kdPrevLen = 0;
        if (kbd) {
            if (kbd.__kdKeyupHandler) kbd.removeEventListener('keyup', kbd.__kdKeyupHandler);
            kdPrevLen = kbd.value.length;
            kbd.__kdKeyupHandler = function() {
                var text = kbd.value;
                if (text.length > kdPrevLen) {
                    var newChars = text.slice(kdPrevLen);
                    newChars.split('').forEach(function(ch) { kdKeyQueue.push(ch.charCodeAt(0)); });
                    kdPrevLen = text.length;
                } else if (text.length < kdPrevLen) {
                    kdPrevLen = text.length;
                }

                if (kdConnected && kdKeyQueue.length > 0) {
                    kdTrySendOneKey();
                }
            };
            kbd.addEventListener('keyup', kbd.__kdKeyupHandler);
        }

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            if (resetBtn.__kdHandler) resetBtn.removeEventListener('click', resetBtn.__kdHandler);
            resetBtn.__kdHandler = function() {
                if (window.currentToolId !== 'keyboard-display') return;
                var ta = document.getElementById('kdDisplay');
                var kb = document.getElementById('kdKeyboard');
                if (ta) ta.value = '';
                if (kb) { kb.value = ''; kdPrevLen = 0; }
                var dbg = document.getElementById('kdDebugLog');
                if (dbg) dbg.value = '';
                kdKeyQueue = [];
                LARS_API.fetchJson('/api/tools/keyboard/reset', { method: 'POST' })
                    .then(function() {
                        kdAppendDebug('Reset completed');
                    });
            };
            resetBtn.addEventListener('click', resetBtn.__kdHandler);
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            if (connBtn.__kdHandler) connBtn.removeEventListener('click', connBtn.__kdHandler);
            connBtn.__kdHandler = function() {
                if (window.currentToolId !== 'keyboard-display') return;
                var endpoint = kdConnected ? '/api/tools/keyboard/disconnect' : '/api/tools/keyboard/connect';
                LARS_API.fetchJson(endpoint, { method: 'POST' })
                    .then(function() {
                        kdConnected = !kdConnected;
                        kdUpdateConnectButton();
                        if (kdConnected) {
                            kdAppendDebug('Connected to LARS');
                        } else {
                            kdAppendDebug('Disconnected from LARS');
                        }
                    })
                    .catch(function(err) {
                        kdAppendDebug('Connect/Disconnect failed: ' + err.message);
                    });
            };
            connBtn.addEventListener('click', connBtn.__kdHandler);
        }

        if (kdPollTimer) clearInterval(kdPollTimer);
        kdPollTimer = setInterval(function() {
            kdPollAndUpdate();
        }, 200);
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) el.addEventListener('click', function() {
            if (kdPollTimer) { clearInterval(kdPollTimer); kdPollTimer = null; kdConnected = false; }
            LARS_API.fetchJson('/api/tools/keyboard/disconnect', { method: 'POST' }).catch(function() {});
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.keyboardDisplay = {
        pollDisplay: kdPollDisplay,
        trySendOneKey: kdTrySendOneKey,
        appendDebug: kdAppendDebug,
        appendDisplay: kdAppendDisplay,
        pollAndUpdate: kdPollAndUpdate
    };
})();
