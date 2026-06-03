(function() {
    'use strict';

    const TOOL_META = {
        'bht-simulator':        { icon: 'fa-microchip',    version: 'Version 1.0' },
        'bitmap-display':       { icon: 'fa-th',           version: 'Version 1.0' },
        'cache-simulator':      { icon: 'fa-database',     version: 'Version 1.2' },
        'digital-lab-sim':      { icon: 'fa-flask',        version: 'Version 1.0' },
        'float-representation': { icon: 'fa-calculator',   version: 'Version 1.1' },
        'instruction-counter':  { icon: 'fa-tachometer',   version: 'Version 1.0' },
        'instruction-statistics':{ icon: 'fa-bar-chart',   version: 'Version 1.0' },
        'intro-tools':          { icon: 'fa-info-circle',  version: 'Version 1.0' },
        'keyboard-display':     { icon: 'fa-keyboard-o',   version: 'Version 1.4' },
        'loongarch-xray':       { icon: 'fa-search',       version: 'Version 1.0' },
        'memory-visualization': { icon: 'fa-map',          version: 'Version 1.0' },
        'screen-magnifier':     { icon: 'fa-search-plus',  version: 'Version 1.0' },
    };

    function applyToolMeta(toolId) {
        const meta = TOOL_META[toolId] || { icon: 'fa-wrench', version: '' };
        const iconEl = document.getElementById('toolModalIcon');
        const verEl  = document.getElementById('toolModalVersion');
        if (iconEl) { iconEl.className = 'fa ' + meta.icon + ' text-primary'; }
        if (verEl)  { verEl.textContent = meta.version; }
    }

    function getToolModalBody(toolId) {
        switch (toolId) {

            case 'bht-simulator':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Configuration</div>
                    <div class="p-3 flex flex-wrap gap-x-6 gap-y-2">
                      <div class="flex items-center gap-2">
                        <label class="text-[11px] text-gray-600 whitespace-nowrap"># of BHT entries</label>
                        <select id="bhtEntries" class="border border-gray-200 rounded px-2 py-0.5 text-[11px]">
                          <option>8</option><option selected>16</option><option>32</option>
                        </select>
                      </div>
                      <div class="flex items-center gap-2">
                        <label class="text-[11px] text-gray-600 whitespace-nowrap">BHT history size</label>
                        <select id="bhtHistory" class="border border-gray-200 rounded px-2 py-0.5 text-[11px]">
                          <option selected>1</option><option>2</option>
                        </select>
                      </div>
                      <div class="flex items-center gap-2">
                        <label class="text-[11px] text-gray-600 whitespace-nowrap">Initial value</label>
                        <select id="bhtInitVal" class="border border-gray-200 rounded px-2 py-0.5 text-[11px]">
                          <option selected>NOT TAKE</option><option>TAKE</option>
                        </select>
                      </div>
                    </div>
                  </div>
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Current Branch Instruction</div>
                    <div class="p-3 grid grid-cols-3 gap-3">
                      <div>
                        <div class="text-[10px] text-gray-500 mb-0.5">Instruction</div>
                        <div id="bhtCurInstr" class="border border-gray-200 rounded px-2 py-1 font-mono text-[11px] bg-gray-50 text-center">—</div>
                      </div>
                      <div>
                        <div class="text-[10px] text-gray-500 mb-0.5">@ Address</div>
                        <div id="bhtCurAddr" class="border border-gray-200 rounded px-2 py-1 font-mono text-[11px] bg-gray-50 text-center">—</div>
                      </div>
                      <div>
                        <div class="text-[10px] text-gray-500 mb-0.5">-&gt; BHT Index</div>
                        <div id="bhtCurIndex" class="border border-gray-200 rounded px-2 py-1 font-mono text-[11px] bg-gray-50 text-center">—</div>
                      </div>
                    </div>
                  </div>
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Branch History Table</div>
                    <div class="overflow-auto" style="max-height:120px">
                      <table class="w-full text-[11px] font-mono border-collapse">
                        <thead class="bg-primary/10 sticky top-0">
                          <tr><th class="px-2 py-1 border border-gray-200 text-center">Index</th><th class="px-2 py-1 border border-gray-200 text-center">History</th><th class="px-2 py-1 border border-gray-200 text-center">Prediction</th><th class="px-2 py-1 border border-gray-200 text-center">Correct</th><th class="px-2 py-1 border border-gray-200 text-center">Incorrect</th><th class="px-2 py-1 border border-gray-200 text-center">Hit%</th></tr>
                        </thead>
                        <tbody id="bhtTableBody">
                          ${Array.from({length:8},(_,i)=>`<tr class="hover:bg-secondary/30" data-bht-row="${i}"><td class="px-2 py-0.5 border border-gray-100 text-center">${i}</td><td class="px-2 py-0.5 border border-gray-100 text-center bht-history">0</td><td class="px-2 py-0.5 border border-gray-100 text-center bht-pred">NOT TAKE</td><td class="px-2 py-0.5 border border-gray-100 text-center bht-correct">0</td><td class="px-2 py-0.5 border border-gray-100 text-center bht-incorrect">0</td><td class="px-2 py-0.5 border border-gray-100 text-center bht-rate">—</td></tr>`).join('')}
                        </tbody>
                      </table>
                    </div>
                  </div>
                  <div>
                    <div class="text-[11px] text-gray-600 mb-1 font-medium">Log</div>
                    <textarea id="bhtLog" class="w-full border border-gray-200 rounded px-2 py-1 font-mono text-[10px] bg-gray-50 resize-none" rows="4" readonly placeholder="Simulation log will appear here..."></textarea>
                  </div>
                </div>`;

            case 'bitmap-display':
                return `
                <div class="flex gap-3">
                  <div class="flex-none w-52 space-y-2">
                    <div class="border border-gray-200 rounded">
                      <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Display Settings</div>
                      <div class="p-3 space-y-2">
                        <div class="flex items-center justify-between">
                          <label class="text-[11px] text-gray-600">Unit Width (px)</label>
                          <select id="bmUnitW" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                            <option selected>1</option><option>2</option><option>4</option><option>8</option><option>16</option><option>32</option>
                          </select>
                        </div>
                        <div class="flex items-center justify-between">
                          <label class="text-[11px] text-gray-600">Unit Height (px)</label>
                          <select id="bmUnitH" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                            <option selected>1</option><option>2</option><option>4</option><option>8</option><option>16</option><option>32</option>
                          </select>
                        </div>
                        <div class="flex items-center justify-between">
                          <label class="text-[11px] text-gray-600">Display Width (px)</label>
                          <select id="bmDispW" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                            <option>64</option><option>128</option><option>256</option><option selected>512</option><option>1024</option>
                          </select>
                        </div>
                        <div class="flex items-center justify-between">
                          <label class="text-[11px] text-gray-600">Display Height (px)</label>
                          <select id="bmDispH" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                            <option>64</option><option>128</option><option selected>256</option><option>512</option><option>1024</option>
                          </select>
                        </div>
                        <div class="flex items-center justify-between">
                          <label class="text-[11px] text-gray-600">Base address</label>
                          <select id="bmBaseAddr" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-32 font-mono">
                            <option value="0x10000000">0x10000000 (global data)</option>
                            <option value="0x10010000">0x10010000 (static data)</option>
                            <option value="0x10040000" selected>0x10040000 (heap)</option>
                            <option value="0xffff0000">0xffff0000 (memory map)</option>
                          </select>
                        </div>
                      </div>
                    </div>
                  </div>
                  <div class="flex-1 border border-gray-200 rounded overflow-hidden bg-black flex items-start justify-start" style="min-height:160px">
                    <canvas id="bitmapCanvas" width="128" height="128" style="image-rendering:pixelated;display:block" class="block"></canvas>
                  </div>
                </div>`;

            case 'cache-simulator':
                return `
                <div class="space-y-3">
                  <div class="flex gap-3">
                    <div class="flex-none w-64">
                      <div class="border border-gray-200 rounded">
                        <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Cache Organization</div>
                        <div class="p-3 space-y-2">
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Placement Policy</label>
                            <select id="csPlacement" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-36">
                              <option selected>Direct Mapping</option>
                              <option>Fully Associative</option>
                              <option>N-way Set Associative</option>
                            </select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Block Replacement Policy</label>
                            <select id="csReplace" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                              <option selected>LRU</option><option>Random</option>
                            </select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Set size (blocks)</label>
                            <select id="csSetSize" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                              <option selected>1</option><option>2</option><option>4</option><option>8</option>
                            </select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Number of blocks</label>
                            <select id="csNumBlocks" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                              <option>1</option><option>2</option><option>4</option><option selected>8</option><option>16</option><option>32</option><option>64</option><option>128</option>
                            </select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Cache block size (words)</label>
                            <select id="csBlockSize" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20">
                              <option>1</option><option>2</option><option selected>4</option><option>8</option><option>16</option><option>32</option>
                            </select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Cache size (bytes)</label>
                            <input id="csCacheSize" type="text" readonly value="128" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20 font-mono bg-gray-50 text-right">
                          </div>
                        </div>
                      </div>
                    </div>
                    <div class="flex-1 space-y-2">
                      <div class="border border-gray-200 rounded">
                        <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Cache Performance</div>
                        <div class="p-3 space-y-2">
                          <div class="flex items-center justify-between">
                            <span class="text-[11px] text-gray-600">Memory Access Count</span>
                            <input id="csAccessCount" type="text" readonly value="0" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-24 font-mono bg-gray-50 text-right">
                          </div>
                          <div class="flex items-center justify-between">
                            <span class="text-[11px] text-gray-600">Cache Hit Count</span>
                            <input id="csHitCount" type="text" readonly value="0" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-24 font-mono bg-gray-50 text-right">
                          </div>
                          <div class="flex items-center justify-between">
                            <span class="text-[11px] text-gray-600">Cache Miss Count</span>
                            <input id="csMissCount" type="text" readonly value="0" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-24 font-mono bg-gray-50 text-right">
                          </div>
                          <div class="flex items-center justify-between">
                            <span class="text-[11px] text-gray-600">Cache Hit Rate</span>
                            <div class="w-36 bg-gray-200 rounded-full h-3 overflow-hidden">
                              <div id="csHitBar" class="bg-blue-500 h-3 rounded-full text-[9px] text-white flex items-center justify-center" style="width:0%">0%</div>
                            </div>
                          </div>
                        </div>
                      </div>
                      <div class="border border-gray-200 rounded">
                        <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center flex justify-between items-center">
                          <span>Cache Block Table</span>
                          <div class="flex items-center gap-2 text-[10px] font-normal">
                            <span class="flex items-center gap-1"><span class="inline-block w-2.5 h-2.5 rounded bg-white border border-gray-300"></span>empty</span>
                            <span class="flex items-center gap-1"><span class="inline-block w-2.5 h-2.5 rounded bg-green-400"></span>hit</span>
                            <span class="flex items-center gap-1"><span class="inline-block w-2.5 h-2.5 rounded bg-red-400"></span>miss</span>
                          </div>
                        </div>
                        <div id="csBlockTable" class="p-2 flex flex-wrap gap-1">
                          ${Array.from({length:8},(_,i)=>'<div class="w-8 h-5 border border-gray-300 rounded bg-white text-[9px] flex items-center justify-center font-mono text-gray-400">'+i+'</div>').join('')}
                        </div>
                      </div>
                    </div>
                  </div>
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 flex items-center justify-between">
                      <span>Runtime Log</span>
                      <label class="flex items-center gap-1 font-normal"><input id="csLogEnabled" type="checkbox" class="mr-1">Enabled</label>
                    </div>
                    <textarea id="csLog" class="w-full px-2 py-1 font-mono text-[10px] bg-gray-50 resize-none border-0" rows="3" readonly placeholder="Cache access log (enable above)..."></textarea>
                  </div>
                </div>`;

            case 'digital-lab-sim':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Digital Lab Simulator</div>
                    <div class="p-3 space-y-3">
                      <div class="text-[11px] text-gray-600">两位七段数码管 + 16 键十六进制键盘 + 计数器中断</div>
                      <div class="flex flex-wrap gap-6 items-start">
                        <div class="flex items-center gap-3">
                          <span class="text-[11px] text-gray-600 w-20">7-seg</span>
                          <div id="dlSegPair" class="flex items-end gap-2">
                            <div class="dl-7seg w-14 h-24 relative">
                              ${['a','b','c','d','e','f','g','h'].map(s=>`<div class="dl-7seg-seg dl-7seg-${s}"></div>`).join('')}
                            </div>
                            <div class="dl-7seg w-14 h-24 relative">
                              ${['a','b','c','d','e','f','g','h'].map(s=>`<div class="dl-7seg-seg dl-7seg-${s}"></div>`).join('')}
                            </div>
                          </div>
                        </div>
                        <div>
                          <div class="text-[11px] text-gray-600 mb-1">Hex Keyboard</div>
                          <div id="dlHexKeys" class="grid grid-cols-4 gap-2">
                            ${Array.from({length:16},(_,i)=>`<button data-hex-idx="${i}" class="px-3 py-2 text-[12px] border border-gray-300 rounded hover:bg-secondary/30">${i.toString(16)}</button>`).join('')}
                          </div>
                        </div>
                        <div class="flex flex-col gap-2">
                          <label class="inline-flex items-center gap-2 text-[11px] text-gray-700">
                            <input id="dlCounterEnable" type="checkbox" class="mr-1">
                            启用计数器中断 (写 0xFFFF0013)
                          </label>
                          <div class="text-[10px] text-gray-500">开启后约每 30 指令触发一次中断 (Cause bit10)</div>
                        </div>
                      </div>
                    </div>
                  </div>
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700">MMIO Address Map</div>
                    <table class="w-full text-[11px] font-mono">
                      <tbody>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1 text-gray-500">右七段字节</td><td class="px-3 py-1 text-primary">0xFFFF0010</td></tr>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1 text-gray-500">左七段字节</td><td class="px-3 py-1 text-primary">0xFFFF0011</td></tr>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1 text-gray-500">键盘行/中断使能</td><td class="px-3 py-1 text-primary">0xFFFF0012</td></tr>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1 text-gray-500">计数器中断开关</td><td class="px-3 py-1 text-primary">0xFFFF0013</td></tr>
                        <tr><td class="px-3 py-1 text-gray-500">按键行列读数</td><td class="px-3 py-1 text-primary">0xFFFF0014</td></tr>
                      </tbody>
                    </table>
                  </div>
                </div>`;

            case 'float-representation':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">32-bit IEEE 754 Floating Point Representation</div>
                    <div class="p-3 space-y-3">
                      <div class="flex items-center gap-2">
                        <label class="text-[11px] text-gray-600 w-28">Hexadecimal</label>
                        <input type="text" id="fpHex" maxlength="8" value="40490FDB" class="flex-1 border border-gray-200 rounded px-2 py-1 font-mono text-[13px] text-red-600 text-right uppercase bg-white">
                        <span class="text-[10px] text-gray-400">← Hex representation</span>
                      </div>
                      <div class="flex items-center gap-2">
                        <label class="text-[11px] text-gray-600 w-28">Binary</label>
                        <div class="flex gap-1 items-end">
                          <div class="flex flex-col items-center">
                            <input type="text" id="fpSign" maxlength="1" value="0" class="w-8 border border-gray-200 rounded px-1 py-1 font-mono text-[12px] text-center bg-white">
                            <span class="text-[9px] text-gray-500 mt-0.5">sign</span>
                          </div>
                          <div class="flex flex-col items-center">
                            <input type="text" id="fpExp" maxlength="8" value="10000000" class="w-24 border border-gray-200 rounded px-1 py-1 font-mono text-[12px] text-center bg-white">
                            <span class="text-[9px] text-gray-500 mt-0.5">exponent (8-bit)</span>
                          </div>
                          <div class="flex flex-col items-center">
                            <input type="text" id="fpFrac" maxlength="23" value="10010010000111111011011" class="w-52 border border-gray-200 rounded px-1 py-1 font-mono text-[12px] text-center bg-white">
                            <span class="text-[9px] text-gray-500 mt-0.5">fraction (23-bit)</span>
                          </div>
                        </div>
                        <span class="text-[10px] text-gray-400">← Binary representation</span>
                      </div>
                      <div class="bg-gray-50 border border-gray-100 rounded px-3 py-2 font-mono text-[11px] text-center text-gray-700">
                        (-1)<sup>0</sup> &times; 2<sup>(128-127)</sup> &times; <u>1</u>.10010010000111111011011 = 3.1415927
                      </div>
                      <div class="flex items-center gap-2">
                        <label class="text-[11px] text-gray-600 w-28">Decimal</label>
                        <input type="text" id="fpDecimal" value="3.1415927" class="flex-1 border border-gray-200 rounded px-2 py-1 font-mono text-[13px] text-blue-600 text-right bg-white">
                        <span class="text-[10px] text-gray-400">← Decimal floating point value</span>
                      </div>
                    </div>
                  </div>
                  <div class="flex items-center gap-2">
                    <label class="text-[11px] text-gray-600 whitespace-nowrap">LoongArch FP Register of interest:</label>
                    <select id="fpRegSel" class="border border-gray-200 rounded px-2 py-0.5 text-[11px]">
                      <option selected>None</option>
                      ${Array.from({length:32},(_,i)=>`<option>$f${i}</option>`).join('')}
                    </select>
                    <span class="text-[10px] text-gray-400">Attach to selected FP register</span>
                  </div>
                  <div class="text-[11px] text-gray-500 bg-secondary/10 rounded px-3 py-1.5 border border-secondary/40">
                    Modify any value then press the Enter key to update all values.
                  </div>
                </div>`;

            case 'instruction-counter':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Counting the number of instructions executed</div>
                    <div class="p-3">
                      <div class="flex items-center justify-between mb-3">
                        <span class="text-[11px] font-semibold text-gray-700">Instructions so far:</span>
                        <input id="icTotal" type="text" readonly value="0" class="border border-gray-200 rounded px-2 py-0.5 text-[12px] font-mono w-28 text-right bg-gray-50">
                      </div>
                      <table class="w-full text-[11px]">
                        <thead><tr class="border-b border-gray-200"><th class="text-left py-1 text-gray-600 font-medium">Format</th><th class="text-right py-1 text-gray-600 font-medium w-20">Count</th><th class="py-1 pl-3 text-gray-600 font-medium">Percentage</th></tr></thead>
                        <tbody id="icTableBody">
                          ${[
                            'TWO_R_TYPE','THREE_R_TYPE','FOUR_R_TYPE',
                            'TWO_R_I8_TYPE','TWO_R_I12_TYPE','TWO_R_I14_TYPE','TWO_R_I16_TYPE',
                            'JUMP_TYPE','ONE_R_I21_TYPE','ONE_R_I20_TYPE','I26_TYPE','SYSCALL'
                          ].map(t => `<tr class="border-b border-gray-100 hover:bg-secondary/20" data-ic-type="${t}">
                            <td class="py-1 font-mono text-[10px] text-gray-700">${t}</td>
                            <td class="py-1 text-right font-mono w-20 ic-count">0</td>
                            <td class="py-1 pl-3"><div class="bg-gray-200 rounded-full h-2.5 w-full overflow-hidden"><div class="bg-primary h-2.5 rounded-full ic-bar" style="width:0%"></div></div></td>
                          </tr>`).join('')}
                        </tbody>
                      </table>
                    </div>
                  </div>
                </div>`;

            case 'instruction-statistics':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Instruction Statistics by Category</div>
                    <div class="p-3">
                      <div class="flex items-center justify-between mb-3">
                        <span class="text-[11px] font-semibold text-gray-700">Total:</span>
                        <input id="isTotal" type="text" readonly value="0" class="border border-gray-200 rounded px-2 py-0.5 text-[12px] font-mono w-28 text-right bg-gray-50">
                      </div>
                      <table class="w-full text-[11px]">
                        <thead><tr class="border-b border-gray-200"><th class="text-left py-1 text-gray-600 font-medium">Category</th><th class="text-right py-1 text-gray-600 font-medium w-20">Count</th><th class="py-1 pl-3 text-gray-600 font-medium">Percentage</th></tr></thead>
                        <tbody id="isTableBody">
                          ${[
                            ['ALU', 'bg-blue-400'],
                            ['Jump', 'bg-green-400'],
                            ['Branch', 'bg-yellow-400'],
                            ['Memory', 'bg-orange-400'],
                            ['Other', 'bg-gray-400']
                          ].map(([cat, color]) => `<tr class="border-b border-gray-100 hover:bg-secondary/20" data-is-cat="${cat}">
                            <td class="py-1 text-gray-700"><span class="inline-block w-2 h-2 rounded-full ${color} mr-1"></span>${cat}</td>
                            <td class="py-1 text-right font-mono w-20 is-count">0</td>
                            <td class="py-1 pl-3"><div class="bg-gray-200 rounded-full h-2.5 w-full overflow-hidden"><div class="${color} h-2.5 rounded-full is-bar" style="width:0%"></div></div></td>
                          </tr>`).join('')}
                        </tbody>
                      </table>
                    </div>
                  </div>
                </div>`;

            case 'intro-tools':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Introduction to LARS Tools</div>
                    <div class="p-3 text-[11px] text-gray-600 leading-relaxed">
                      LARS provides a variety of tools to aid in exploration of computer architecture concepts. All tools are connected to the running LoongArch program and respond to its memory and register accesses in real time.
                    </div>
                  </div>
                  <div class="space-y-1.5">
                    ${[
                      ['fa-microchip',   'BHT Simulator',                   '演示分支历史表（BHT）预测行为，实时追踪命中率与失误率。'],
                      ['fa-database',    'Data Cache Simulator',            '可视化缓存命中/缺失及替换策略，支持直接映射、全关联与组关联。'],
                      ['fa-th',          'Bitmap Display',                  '将内存区域映射为像素阵列，每个字对应一个 RGB 颜色像素。'],
                      ['fa-flask',       'Digital Lab Sim',                 '通过 MMIO 与 7 段数码管、拨码开关进行交互式 I/O 实验。'],
                      ['fa-calculator',  'Floating Point Representation',   '直观展示 IEEE 754 单精度浮点数的符号、指数、尾数字段。'],
                      ['fa-tachometer',  'Instruction Counter',             '统计已执行指令总数及各格式类型的分布比例。'],
                      ['fa-bar-chart',   'Instruction Statistics',          '按 ALU/Jump/Branch/Memory/Other 分类统计指令执行频率。'],
                      ['fa-keyboard-o',  'Keyboard and Display MMIO Sim',   '通过 MMIO 寄存器模拟键盘输入与字符显示，支持中断驱动 I/O。'],
                      ['fa-search',      'LoongArch X-Ray',                 '以结构化方式浏览 LoongArch 指令集编码与操作码含义。'],
                      ['fa-map',         'Memory Reference Visualization',  '以热力图形式可视化程序内存访问模式与时序分布。'],
                      ['fa-search-plus', 'Screen Magnifier',                '放大工作区任意区域，方便课堂投影与录屏展示。'],
                    ].map(([icon, name, desc]) => `
                      <div class="flex items-start gap-2 px-3 py-2 border border-gray-200 rounded hover:bg-secondary/20 transition-colors cursor-pointer" data-intro-name="${name}">
                        <i class="fa ${icon} text-primary mt-0.5 w-4 flex-none"></i>
                        <div><span class="font-medium text-gray-700">${name}</span><span class="text-gray-500 ml-2">${desc}</span></div>
                      </div>`).join('')}
                  </div>
                </div>`;

            case 'keyboard-display':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700">DISPLAY: Store to Transmitter Data 0xffff000c</div>
                    <div class="p-2 bg-gray-900 min-h-[80px]">
                      <textarea id="kdDisplay" class="w-full bg-transparent text-green-400 font-mono text-[11px] resize-none border-0 outline-none" rows="5" readonly placeholder="Display output will appear here..."></textarea>
                    </div>
                    <div class="px-3 py-1.5 border-t border-gray-200 flex flex-wrap items-center gap-3 text-[11px]">
                      <label class="flex items-center gap-1"><input id="kdDad" type="checkbox" checked class="mr-1">DAD (Display After Delay)</label>
                      <div class="flex items-center gap-1">
                        <span class="text-gray-600">Delay technique</span>
                        <select id="kdDelayTech" class="border border-gray-200 rounded px-2 py-0.5 text-[11px]">
                          <option>Fixed transmitter delay, select using slider</option>
                          <option>Uniformly distributed delay, min=1, max=slider</option>
                          <option>'Normally' distributed delay</option>
                        </select>
                      </div>
                      <div class="flex items-center gap-1">
                        <span class="text-gray-600">Delay length:</span>
                        <input id="kdDelaySlider" type="range" min="0" max="40" value="4" class="w-24">
                        <span id="kdDelayLabel" class="font-mono text-[10px]">5 instr</span>
                      </div>
                      <button class="px-2 py-0.5 border border-gray-300 rounded text-[11px] hover:bg-gray-100">Font</button>
                    </div>
                  </div>
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700">KEYBOARD: Characters typed here stored to Receiver Data 0xffff0004</div>
                    <textarea id="kdKeyboard" class="w-full px-3 py-2 font-mono text-[12px] bg-white resize-none border-0 outline-none" rows="3" placeholder="Type here to simulate keyboard input..."></textarea>
                  </div>
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700">MMIO Register Map</div>
                    <table class="w-full text-[11px] font-mono">
                      <thead><tr class="bg-primary/10"><th class="px-3 py-1 text-left text-gray-600 font-medium">Register</th><th class="px-3 py-1 text-left text-gray-600 font-medium">Address</th><th class="px-3 py-1 text-left text-gray-600 font-medium">Description</th></tr></thead>
                      <tbody>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1">Receiver Control</td><td class="px-3 py-1 text-primary">0xffff0000</td><td class="px-3 py-1 text-gray-500">keyboard Ready bit</td></tr>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1">Receiver Data</td><td class="px-3 py-1 text-primary">0xffff0004</td><td class="px-3 py-1 text-gray-500">keyboard character</td></tr>
                        <tr class="border-b border-gray-100"><td class="px-3 py-1">Transmitter Control</td><td class="px-3 py-1 text-primary">0xffff0008</td><td class="px-3 py-1 text-gray-500">display Ready bit</td></tr>
                        <tr><td class="px-3 py-1">Transmitter Data</td><td class="px-3 py-1 text-primary">0xffff000c</td><td class="px-3 py-1 text-gray-500">display character</td></tr>
                      </tbody>
                    </table>
                  </div>
                </div>`;

            case 'loongarch-xray':
                return `
                <div class="space-y-2">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">LoongArch X-Ray — Datapath Visualization</div>
                    <div class="p-2 space-y-2">
                      <div class="flex items-center gap-2 flex-wrap">
                        <label class="text-[11px] text-gray-600 whitespace-nowrap">Instruction (hex)</label>
                        <input type="text" id="xrayHexInput" value="02800001" maxlength="8" class="border border-gray-200 rounded px-2 py-0.5 font-mono text-[12px] w-24 uppercase">
                        <button id="xrayDecodeBtn" class="px-2 py-0.5 text-[10px] rounded bg-primary text-white hover:bg-blue-500">Decode</button>
                        <button id="xrayAnimateBtn" class="px-2 py-0.5 text-[10px] rounded bg-green-600 text-white hover:bg-green-500">Animate</button>
                        <button id="xrayResetAnimBtn" class="px-2 py-0.5 text-[10px] rounded bg-gray-500 text-white hover:bg-gray-400">Reset</button>
                      </div>
                      <div class="overflow-x-auto">
                        <div id="xrayBitsRow" class="flex w-full min-w-[280px]"></div>
                      </div>
                      <div id="xrayApiHint" class="text-[9px] text-gray-500">等待 Decode 或连接 LARS…</div>
                      <div class="pt-2 mt-1 border-t border-gray-100">
                        <div class="text-[11px] font-semibold text-red-600 mb-0.5">Instruction</div>
                        <div id="xrayInstructionAsm" class="font-mono text-[12px] text-gray-900 leading-snug break-all">—</div>
                      </div>
                    </div>
                  </div>
                  <div class="flex gap-2 flex-1 min-h-0">
                    <div class="flex-1 border border-gray-200 rounded overflow-hidden" style="min-height:400px;">
                      <div class="overflow-auto w-full h-full flex items-center justify-center" id="xrayCanvasContainer">
                        <canvas id="xrayDatapathCanvas" width="1102" height="1162" style="display:block;"></canvas>
                      </div>
                    </div>
                    <div class="flex-none w-48 space-y-2">
                      <div class="border border-gray-200 rounded">
                        <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Legend</div>
                        <div class="p-2 grid grid-cols-1 gap-1 text-[10px] text-gray-600">
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(255,255,0)"></span><span>R-type</span></div>
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(255,165,0)"></span><span>I-type</span></div>
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(0,255,255)"></span><span>ONE_R_I20</span></div>
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(255,0,255)"></span><span>BRANCH</span></div>
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(0,255,0)"></span><span>LOAD</span></div>
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(255,0,0)"></span><span>STORE/J-type</span></div>
                          <div class="flex items-center gap-1"><span class="w-3 h-3 rounded" style="background:rgb(128,128,128)"></span><span>Inactive</span></div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>`;

            case 'memory-visualization':
                return `
                <div class="space-y-3">
                  <div class="flex gap-3">
                    <div class="flex-none w-52 space-y-2">
                      <div class="border border-gray-200 rounded">
                        <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Visualization Settings</div>
                        <div class="p-3 space-y-2">
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Words per unit</label>
                            <select id="mvWordsPerUnit" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20"><option selected>1</option><option>2</option><option>4</option><option>8</option></select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Unit width (px)</label>
                            <select id="mvUnitW" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20"><option>1</option><option>2</option><option>4</option><option selected>16</option><option>32</option></select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Unit height (px)</label>
                            <select id="mvUnitH" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20"><option>1</option><option>2</option><option>4</option><option selected>16</option><option>32</option></select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Display width (px)</label>
                            <select id="mvDispW" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20"><option>64</option><option selected>128</option><option>256</option><option>512</option></select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Display height (px)</label>
                            <select id="mvDispH" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-20"><option>64</option><option selected>128</option><option>256</option><option>512</option></select>
                          </div>
                          <div class="flex items-center justify-between">
                            <label class="text-[11px] text-gray-600">Base address</label>
                            <select id="mvBaseAddr" class="border border-gray-200 rounded px-2 py-0.5 text-[11px] w-32 font-mono">
                              <option value="0x00400000">0x00400000 (text)</option>
                              <option value="0x10000000">0x10000000 (global data)</option>
                              <option value="0x10010000" selected>0x10010000 (static data)</option>
                              <option value="0x10040000">0x10040000 (heap)</option>
                              <option value="0xffff0000">0xffff0000 (memory map)</option>
                            </select>
                          </div>
                          <label class="flex items-center gap-1 text-[11px] text-gray-600"><input type="checkbox" id="mvDrawHash" checked class="mr-1">Draw hash marks</label>
                        </div>
                      </div>
                    </div>
                    <div class="flex-1 border border-gray-200 rounded overflow-hidden flex items-center justify-center bg-gray-50" style="min-height:160px">
                      <canvas id="memVizCanvas" width="160" height="160" style="image-rendering:pixelated; display: block;" class="border border-gray-300 shadow-sm"></canvas>
                    </div>
                  </div>
                </div>`;

            case 'screen-magnifier':
                return `
                <div class="space-y-3">
                  <div class="border border-gray-200 rounded">
                    <div class="px-3 py-1.5 bg-secondary/20 border-b border-gray-200 text-[11px] font-semibold text-gray-700 text-center">Screen Magnifier</div>
                    <div class="p-3 space-y-3">
                      <div class="flex items-center gap-3">
                        <label class="text-[11px] text-gray-600 whitespace-nowrap">Zoom level</label>
                        <input type="range" id="smZoomSlider" min="100" max="400" value="200" step="25" class="flex-1">
                        <span id="smZoomLabel" class="text-[11px] font-mono w-12 text-right">200%</span>
                      </div>
                      <div class="flex items-center gap-3">
                        <label class="text-[11px] text-gray-600 whitespace-nowrap">Capture area</label>
                        <select id="smAreaSelect" class="border border-gray-200 rounded px-2 py-0.5 text-[11px]">
                          <option>Code Editor</option>
                          <option>Register Panel</option>
                          <option>Text Segment</option>
                          <option>Data Segment</option>
                          <option selected>Entire Window</option>
                        </select>
                      </div>
                      <div id="smMagnifiedView" class="border-2 border-dashed border-primary/40 rounded bg-secondary/10 overflow-auto" style="min-height:120px;max-height:260px;">
                        <div class="flex items-center justify-center h-full">
                          <div class="text-center text-[11px] text-gray-400">
                            <i class="fa fa-search-plus text-2xl text-primary/40 block mb-2"></i>
                            Magnified view will appear here<br>
                            <span class="text-[10px]">Connect to LARS to activate</span>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>`;

            default:
                return `<p class="text-[11px] text-gray-600">该工具暂未配置详细界面，仅用于占位展示。</p>`;
        }
    }

    window.TOOL_META = TOOL_META;
    window.applyToolMeta = applyToolMeta;
    window.getToolModalBody = getToolModalBody;
})();
