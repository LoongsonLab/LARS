(function() {
    'use strict';

    var fpPollTimer = null;
    var fpConnected = false;
    var fpAttachedReg = 'None';

    function hexToFloat32(hex) {
        var n = parseInt(hex, 16);
        if (isNaN(n)) return null;
        var buf = new ArrayBuffer(4);
        new Uint32Array(buf)[0] = n;
        return new Float32Array(buf)[0];
    }

    function float32ToHex(f) {
        var buf = new ArrayBuffer(4);
        new Float32Array(buf)[0] = f;
        return (new Uint32Array(buf)[0]).toString(16).toUpperCase().padStart(8, '0');
    }

    function hexToParts(hex) {
        var n = parseInt(hex, 16) >>> 0;
        var sign = (n >>> 31) & 1;
        var exp = (n >>> 23) & 0xFF;
        var frac = n & 0x7FFFFF;
        return { sign: sign, exp: exp, frac: frac };
    }

    function partsToHex(sign, expBits, fracBits) {
        var s = parseInt(sign, 2) || 0;
        var e = parseInt(expBits, 2) || 0;
        var f = parseInt(fracBits, 2) || 0;
        return ((s << 31) | (e << 23) | f).toString(16).toUpperCase().padStart(8, '0');
    }

    function currentHexValue() {
        return (document.getElementById('fpHex')?.value || '')
            .replace(/[^0-9a-fA-F]/g, '')
            .toUpperCase()
            .padStart(8, '0')
            .slice(0, 8);
    }

    function syncAttachedRegister() {
        if (fpAttachedReg === 'None') return Promise.resolve();
        return LARS_API.fetchJson('/api/tools/float-rep/open', { method: 'POST' })
            .catch(function() {})
            .then(function() {
                return LARS_API.fetchJson('/api/tools/float-rep/set', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ reg: fpAttachedReg, hex: currentHexValue() })
                });
            })
            .catch(function() {});
    }

    function fpUpdateFromHex(hex) {
        hex = (hex || '').replace(/[^0-9a-fA-F]/g, '').padStart(8, '0').slice(0, 8);
        var parts = hexToParts(hex);
        var floatValue = hexToFloat32(hex);

        var hexIn = document.getElementById('fpHex');
        var decIn = document.getElementById('fpDecimal');
        var signIn = document.getElementById('fpSign');
        var expIn = document.getElementById('fpExp');
        var fracIn = document.getElementById('fpFrac');

        if (hexIn) hexIn.value = hex.toUpperCase();
        if (decIn) decIn.value = floatValue !== null ? floatValue : 'NaN';
        if (signIn) signIn.value = parts.sign.toString();
        if (expIn) expIn.value = parts.exp.toString(2).padStart(8, '0');
        if (fracIn) fracIn.value = parts.frac.toString(2).padStart(23, '0');
    }

    function fpUpdateFromDecimal(decStr) {
        var f = parseFloat(decStr);
        if (isNaN(f)) return;
        var hex = float32ToHex(f);
        fpUpdateFromHex(hex);
    }

    function fpUpdateFromBinary(sign, expBits, fracBits) {
        sign = (sign || '').replace(/[^01]/g, '0').slice(0, 1) || '0';
        expBits = (expBits || '').replace(/[^01]/g, '').padStart(8, '0').slice(0, 8);
        fracBits = (fracBits || '').replace(/[^01]/g, '').padStart(23, '0').slice(0, 23);
        var hex = partsToHex(sign, expBits, fracBits);
        fpUpdateFromHex(hex);
    }

    function isEditingFloatRepFields() {
        var active = document.activeElement;
        if (!active) return false;
        return ['fpHex', 'fpDecimal', 'fpSign', 'fpExp', 'fpFrac'].indexOf(active.id) >= 0;
    }

    function fpPollRegister() {
        if (fpAttachedReg === 'None') return;
        if (isEditingFloatRepFields()) return;
        var regName = fpAttachedReg;
        LARS_API.fetchJson('/api/registers/float')
            .then(function(data) {
                if (!data || !Array.isArray(data.registers)) return;
                var reg = data.registers.find(function(r) {
                    return r.name === regName || ('$f' + r.number) === regName;
                });
                if (reg && reg.hexValue) {
                    fpUpdateFromHex(reg.hexValue.replace('0x', '').replace('0X', ''));
                } else if (reg && typeof reg.value === 'string' && reg.value.startsWith('0x')) {
                    fpUpdateFromHex(reg.value.slice(2));
                }
            })
            .catch(function() {});
    }

    document.addEventListener('floatRepOpened', function() {
        fpUpdateFromHex('40490FDB');
        LARS_API.fetchJson('/api/tools/float-rep/open', { method: 'POST' }).catch(function(){});

        var hexIn = document.getElementById('fpHex');
        if (hexIn) hexIn.addEventListener('keydown', function(e) {
            if (e.key === 'Enter') {
                fpUpdateFromHex(hexIn.value);
                syncAttachedRegister();
            }
        });

        var decIn = document.getElementById('fpDecimal');
        if (decIn) decIn.addEventListener('keydown', function(e) {
            if (e.key === 'Enter') {
                fpUpdateFromDecimal(decIn.value);
                syncAttachedRegister();
            }
        });

        ['fpSign', 'fpExp', 'fpFrac'].forEach(function(id) {
            var el = document.getElementById(id);
            if (el) el.addEventListener('keydown', function(e) {
                if (e.key !== 'Enter') return;
                var s = document.getElementById('fpSign')?.value || '0';
                var ex = document.getElementById('fpExp')?.value || '00000000';
                var fr = document.getElementById('fpFrac')?.value || '00000000000000000000000';
                fpUpdateFromBinary(s, ex, fr);
                syncAttachedRegister();
            });
        });

        var regSel = document.getElementById('fpRegSel');
        if (regSel) regSel.addEventListener('change', function() {
            fpAttachedReg = regSel.value;
            if (fpAttachedReg !== 'None') {
                fpConnected = true;
                fpPollRegister();
            }
        });

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__fpHandler = function() {
                if (window.currentToolId !== 'float-representation') return;
                fpConnected = !fpConnected;
                if (fpConnected) {
                    connBtn.textContent = 'Disconnect';
                    connBtn.classList.replace('text-primary', 'text-red-500');
                    connBtn.classList.replace('border-primary/60', 'border-red-300');
                    LARS_API.fetchJson('/api/tools/float-rep/open', { method: 'POST' }).catch(function(){});
                    fpPollTimer = setInterval(fpPollRegister, 800);
                } else {
                    connBtn.textContent = 'Connect to LARS';
                    connBtn.classList.replace('text-red-500', 'text-primary');
                    connBtn.classList.replace('border-red-300', 'border-primary/60');
                    clearInterval(fpPollTimer);
                }
            };
            connBtn.addEventListener('click', connBtn.__fpHandler);
        }

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__fpHandler = function() {
                if (window.currentToolId !== 'float-representation') return;
                fpUpdateFromHex('40490FDB');
                syncAttachedRegister();
            };
            resetBtn.addEventListener('click', resetBtn.__fpHandler);
        }
    });

    ['toolModalClose', 'toolModalCancel'].forEach(function(id) {
        var el = document.getElementById(id);
        if (el) el.addEventListener('click', function() {
            if (fpPollTimer) { clearInterval(fpPollTimer); fpPollTimer = null; fpConnected = false; }
        });
    });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.floatRep = {
        updateFromHex: fpUpdateFromHex,
        updateFromDecimal: fpUpdateFromDecimal,
        updateFromBinary: fpUpdateFromBinary,
        pollRegister: fpPollRegister,
        syncAttachedRegister: syncAttachedRegister
    };
})();
