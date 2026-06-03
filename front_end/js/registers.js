var tabRegsInt = document.getElementById('tabRegsInt');
var tabRegsFloat = document.getElementById('tabRegsFloat');
var tabRegsCtrl = document.getElementById('tabRegsCtrl');

window.registerHighlightKey = '';
window.currentRegsTab = 'int';

var NON_EDITABLE_INT_REGISTERS = [0, 31, 32];

function isIntRegisterEditable(number) {
    return NON_EDITABLE_INT_REGISTERS.indexOf(number) === -1;
}

function setRegsTab(tab) {
    window.currentRegsTab = tab;
    var tabs = [tabRegsInt, tabRegsFloat, tabRegsCtrl];
    var names = ['int', 'float', 'ctrl'];
    tabs.forEach(function(t, i) {
        if (t) {
            if (names[i] === tab) {
                t.classList.add('tab-active');
                t.classList.remove('text-gray-600');
            } else {
                t.classList.remove('tab-active');
                t.classList.add('text-gray-600');
            }
        }
    });
    refreshRegisters();
}

if (tabRegsInt) tabRegsInt.addEventListener('click', function() { setRegsTab('int'); });
if (tabRegsFloat) tabRegsFloat.addEventListener('click', function() { setRegsTab('float'); });
if (tabRegsCtrl) tabRegsCtrl.addEventListener('click', function() { setRegsTab('ctrl'); });

async function commitRegisterEdit(input, tab, number) {
    var newValue = input.value.trim();
    if (!newValue) return;
    var originalValue = input.getAttribute('data-original');
    if (newValue === originalValue) return;

    var apiMethod;
    if (tab === 'int') {
        apiMethod = LARS_API.writeIntRegister.bind(LARS_API);
    } else if (tab === 'float') {
        apiMethod = LARS_API.writeFloatRegister.bind(LARS_API);
    } else if (tab === 'ctrl') {
        apiMethod = LARS_API.writeControlRegister.bind(LARS_API);
    }
    if (!apiMethod) return;

    try {
        var data = await apiMethod(number, newValue);
        if (data && data.status === 'ok') {
            input.value = data.value || newValue;
            input.setAttribute('data-original', input.value);
        } else {
            input.value = originalValue || '';
            input.classList.add('border-red-400');
            setTimeout(function() { input.classList.remove('border-red-400'); }, 800);
        }
    } catch (e) {
        input.value = originalValue || '';
        input.classList.add('border-red-400');
        setTimeout(function() { input.classList.remove('border-red-400'); }, 800);
    }
}

function renderRegistersTable(rows) {
    var tbody = document.getElementById('registersTableBody');
    if (!tbody) return;
    var hl = window.registerHighlightKey || '';
    var tab = window.currentRegsTab;

    tbody.innerHTML = (rows || []).map(function(r) {
        var key = (r.name || '') + '#' + (r.number != null ? r.number : '');
        var value = r.value != null ? String(r.value) : '';
        var number = r.number != null ? r.number : '';
        var changed = hl.length > 0 && key === hl;
        var rowClass = changed ? 'table-row-hover bg-yellow-100/60' : 'table-row-hover';

        var editable = false;
        if (tab === 'int') {
            editable = isIntRegisterEditable(number);
        } else if (tab === 'float') {
            editable = true;
        } else if (tab === 'ctrl') {
            editable = true;
        }

        var valueCell;
        if (editable) {
            valueCell = '<input type="text" class="reg-value-input" ' +
                'data-tab="' + tab + '" data-number="' + number + '" ' +
                'data-original="' + value.replace(/"/g, '&quot;') + '" ' +
                'value="' + value.replace(/"/g, '&quot;') + '" ' +
                'style="width:100%;border:1px solid transparent;background:transparent;' +
                'font:inherit;padding:0;outline:none;color:inherit;" ' +
                'onfocus="this.style.borderColor=\'#3b82f6\';this.style.background=\'#fff\'" ' +
                'onblur="this.style.borderColor=\'transparent\';this.style.background=\'transparent\';commitRegisterEdit(this,this.getAttribute(\'data-tab\'),parseInt(this.getAttribute(\'data-number\')))" />';
        } else {
            valueCell = value;
        }

        return '<tr class="' + rowClass + '">' +
            '<td class="font-mono text-[11px]">' + (r.name || '') + '</td>' +
            '<td class="font-mono text-[11px] text-center">' + number + '</td>' +
            '<td class="font-mono text-[11px]">' + valueCell + '</td>' +
            '</tr>';
    }).join('');

    tbody.querySelectorAll('.reg-value-input').forEach(function(input) {
        input.addEventListener('keydown', function(e) {
            if (e.key === 'Enter') {
                e.preventDefault();
                input.blur();
            } else if (e.key === 'Escape') {
                input.value = input.getAttribute('data-original');
                input.blur();
            }
        });
    });
}

async function refreshRegisters() {
    try {
        var data;
        if (window.currentRegsTab === 'int') {
            data = await LARS_API.getIntRegisters();
        } else if (window.currentRegsTab === 'float') {
            data = await LARS_API.getFloatRegisters();
        } else if (window.currentRegsTab === 'ctrl') {
            data = await LARS_API.getControlRegisters();
        }
        var rows = data && Array.isArray(data.registers) ? data.registers : [];
        renderRegistersTable(rows);
    } catch (e) {}
}

function applyRegistersFromSnapshot(reg) {
    if (!reg) return;
    var hk = reg.highlightKey;
    window.registerHighlightKey = (typeof hk === 'string') ? hk : '';
    var tab = reg.activeTab || 'int';
    var rows;
    if (tab === 'float') {
        rows = reg.float && Array.isArray(reg.float.registers) ? reg.float.registers : [];
    } else if (tab === 'ctrl') {
        rows = reg.control && Array.isArray(reg.control.registers) ? reg.control.registers : [];
    } else {
        rows = reg.int && Array.isArray(reg.int.registers) ? reg.int.registers : [];
    }
    if (tab !== window.currentRegsTab) {
        window.currentRegsTab = tab;
        var tabs = [tabRegsInt, tabRegsFloat, tabRegsCtrl];
        var names = ['int', 'float', 'ctrl'];
        tabs.forEach(function(t, i) {
            if (t) {
                if (names[i] === tab) {
                    t.classList.add('tab-active');
                    t.classList.remove('text-gray-600');
                } else {
                    t.classList.remove('tab-active');
                    t.classList.add('text-gray-600');
                }
            }
        });
    }
    renderRegistersTable(rows);
}

window.setRegsTab = setRegsTab;
window.refreshRegisters = refreshRegisters;
window.applyRegistersFromSnapshot = applyRegistersFromSnapshot;
window.renderRegistersTable = renderRegistersTable;
window.commitRegisterEdit = commitRegisterEdit;

refreshRegisters();
