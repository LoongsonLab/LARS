(function() {
    'use strict';

    var bhtEntries = 16;
    var bhtHistorySize = 1;
    var bhtInitTake = false;
    var bhtConnected = false;
    var bhtPollTimer = null;
    var bhtState = [];

    function bhtInitState() {
        bhtState = Array.from({ length: bhtEntries }, function() {
            return {
                history: '0',
                correct: 0,
                incorrect: 0,
                precision: 0,
                prediction: 'NOT TAKE'
            };
        });
    }

    function bhtRebuildTable() {
        var tbody = document.getElementById('bhtTableBody');
        if (!tbody) return;
        tbody.innerHTML = bhtState.map(function(row, i) {
            var predClass = row.prediction === 'TAKE' ? 'text-green-600' : 'text-gray-500';
            var precisionStr = row.precision != null ? row.precision.toFixed(2) : '—';
            return '<tr class="hover:bg-secondary/30" data-bht-row="' + i + '">'
                + '<td class="px-2 py-0.5 border border-gray-100 text-center">' + i + '</td>'
                + '<td class="px-2 py-0.5 border border-gray-100 text-center bht-history">' + row.history + '</td>'
                + '<td class="px-2 py-0.5 border border-gray-100 text-center bht-pred ' + predClass + '">' + row.prediction + '</td>'
                + '<td class="px-2 py-0.5 border border-gray-100 text-center bht-correct text-green-600">' + row.correct + '</td>'
                + '<td class="px-2 py-0.5 border border-gray-100 text-center bht-incorrect text-red-500">' + row.incorrect + '</td>'
                + '<td class="px-2 py-0.5 border border-gray-100 text-center bht-rate">' + precisionStr + '</td>'
                + '</tr>';
        }).join('');
    }

    function bhtLog(msg) {
        var ta = document.getElementById('bhtLog');
        if (!ta) return;
        ta.value = msg;
        ta.scrollTop = ta.scrollHeight;
    }

    function bhtApplyConfig() {
        var elE = document.getElementById('bhtEntries');
        var elH = document.getElementById('bhtHistory');
        var elI = document.getElementById('bhtInitVal');
        if (!elE || !elH || !elI) return;
        bhtEntries = parseInt(elE.value, 10);
        bhtHistorySize = parseInt(elH.value, 10);
        bhtInitTake = elI.value === 'take';

        LARS_API.fetchJson('/api/tools/bht/config?entries=' + bhtEntries + '&history=' + bhtHistorySize + '&initVal=' + bhtInitTake, { method: 'POST' })
            .then(function() {
                bhtPollAndUpdate();
            })
            .catch(function(err) {
                console.error('BHT config error:', err);
            });
    }

    function bhtPollAndUpdate() {
        var toolModal = document.getElementById('toolModal');
        if (toolModal.classList.contains('hidden') || window.currentToolId !== 'bht-simulator') return;

        LARS_API.fetchJson('/api/tools/bht/state')
            .then(function(data) {
                if (data && data.entries) {
                    bhtState = data.entries;
                    bhtEntries = bhtState.length;
                    bhtRebuildTable();

                    var el = function(id) { return document.getElementById(id); };
                    if (el('bhtCurAddr')) el('bhtCurAddr').textContent = data.address || '—';
                    if (el('bhtCurIndex')) el('bhtCurIndex').textContent = data.index || '—';
                    if (el('bhtCurInstr')) el('bhtCurInstr').textContent = data.instruction || '—';

                    bhtLog(data.log || '');

                    bhtConnected = data.connected;
                    var connBtn = document.getElementById('toolModalConnect');
                    if (connBtn) {
                        if (bhtConnected) {
                            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Disconnect from LARS</span>';
                            connBtn.classList.remove('border-primary/60', 'text-primary', 'hover:bg-primary/10');
                            connBtn.classList.add('border-red-400', 'text-red-600', 'hover:bg-red-50');
                        } else {
                            connBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
                            connBtn.classList.add('border-primary/60', 'text-primary', 'hover:bg-primary/10');
                            connBtn.classList.remove('border-red-400', 'text-red-600', 'hover:bg-red-50');
                        }
                    }

                    document.querySelectorAll('[data-bht-row]').forEach(function(tr) {
                        tr.classList.remove('bg-yellow-100');
                    });
                    if (data.index && data.index !== '—') {
                        var targetRow = document.querySelector('[data-bht-row="' + data.index + '"]');
                        if (targetRow) targetRow.classList.add('bg-yellow-100');
                    }
                }
            })
            .catch(function(err) {
                console.error('BHT fetch state error:', err);
            });
    }

    document.addEventListener('bhtToolOpened', function onBhtOpen() {
        bhtInitState();
        bhtRebuildTable();
        bhtPollAndUpdate();

        ['bhtEntries', 'bhtHistory', 'bhtInitVal'].forEach(function(id) {
            var el = document.getElementById(id);
            if (el) {
                el.removeEventListener('change', bhtApplyConfig);
                el.addEventListener('change', bhtApplyConfig);
            }
        });

        var resetBtn = document.getElementById('toolModalReset');
        if (resetBtn) {
            resetBtn.__bhtHandler = function() {
                if (window.currentToolId !== 'bht-simulator') return;
                LARS_API.fetchJson('/api/tools/bht/reset', { method: 'POST' })
                    .then(function() {
                        bhtPollAndUpdate();
                    });
            };
            resetBtn.addEventListener('click', resetBtn.__bhtHandler);
        }

        var connBtn = document.getElementById('toolModalConnect');
        if (connBtn) {
            connBtn.__bhtHandler = function() {
                if (window.currentToolId !== 'bht-simulator') return;
                var endpoint = bhtConnected ? '/api/tools/bht/disconnect' : '/api/tools/bht/connect';
                LARS_API.fetchJson(endpoint, { method: 'POST' })
                    .then(function() {
                        bhtPollAndUpdate();
                    });
            };
            connBtn.addEventListener('click', connBtn.__bhtHandler);
        }

        if (bhtPollTimer) clearInterval(bhtPollTimer);
        bhtPollTimer = setInterval(function() {
            if (window.currentToolId === 'bht-simulator' && bhtConnected) {
                bhtPollAndUpdate();
            }
        }, 500);
    });

    var closeModalObserver = new MutationObserver(function(mutations) {
        mutations.forEach(function(mutation) {
            if (mutation.target.classList.contains('hidden') && window.currentToolId !== 'bht-simulator') {
                if (bhtPollTimer) {
                    clearInterval(bhtPollTimer);
                    bhtPollTimer = null;
                }
            }
        });
    });
    closeModalObserver.observe(document.getElementById('toolModal'), { attributes: true, attributeFilter: ['class'] });

    window.LARS_TOOLS = window.LARS_TOOLS || {};
    window.LARS_TOOLS.bht = {
        pollAndUpdate: bhtPollAndUpdate,
        applyConfig: bhtApplyConfig,
        rebuildTable: bhtRebuildTable
    };
})();
