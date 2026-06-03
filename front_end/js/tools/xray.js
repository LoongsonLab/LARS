(function() {
    'use strict';

    // Constants
    const CANVAS_WIDTH = 1102;
    const CANVAS_HEIGHT = 1162;
    const TIMER_PERIOD = 10; // 10ms as in Java
    const IMAGE_PATH = 'images/DatapathLA.png';

    const XRAY_FIELD_STYLES = {
        blue:   { border: 'border-blue-300',   bg: 'bg-blue-100',   bit: 'text-blue-700',   label: 'text-blue-600' },
        green:  { border: 'border-green-300',  bg: 'bg-green-100',  bit: 'text-green-700',  label: 'text-green-600' },
        orange: { border: 'border-orange-300', bg: 'bg-orange-100', bit: 'text-orange-700', label: 'text-orange-600' },
        purple: { border: 'border-purple-300', bg: 'bg-purple-100', bit: 'text-purple-700', label: 'text-purple-600' }
    };

    async function fetchXrayGui(hexClean) {
        const h = (hexClean || '00000000').replace(/^0x/i, '').padStart(8, '0');
        const base = (typeof LARS_CONFIG !== 'undefined' && LARS_CONFIG.API_BASE) ? LARS_CONFIG.API_BASE : '';
        if (!base) return null;
        const url = base + '/api/tools/loongarch-xray/fields?hex=' + encodeURIComponent(h);
        try {
            const res = await fetch(url, { credentials: 'include' });
            if (!res.ok) return null;
            return await res.json().catch(function() { return null; });
        } catch (e) { return null; }
    }

    function renderXrayBitsRowFromSegments(bits, segments) {
        const row = document.getElementById('xrayBitsRow');
        if (!row || !segments || !segments.length) return;
        row.innerHTML = '';
        segments.forEach((seg) => {
            const st = XRAY_FIELD_STYLES[seg.colorKey] || XRAY_FIELD_STYLES.blue;
            const i0 = Number(seg.start) || 0;
            const n = Number(seg.len) || 0;
            const hi = 31 - i0;
            const lo = n > 0 ? 31 - (i0 + n - 1) : i0;
            const col = document.createElement('div');
            col.className = 'flex flex-col items-center min-w-0';
            col.style.flex = String(n || 1);
            const inner = document.createElement('div');
            inner.className = 'flex w-full';
            for (let i = 0; i < n; i++) {
                const ch = bits.charAt(i0 + i) || '0';
                const cell = document.createElement('span');
                cell.className = 'flex-1 min-w-[14px] h-5 border font-mono flex items-center justify-center text-[8px] ' +
                    st.border + ' ' + st.bg + ' ' + st.bit;
                cell.textContent = ch;
                inner.appendChild(cell);
            }
            const lab = document.createElement('span');
            lab.className = 'text-[8px] mt-0.5 whitespace-nowrap ' + st.label;
            lab.textContent = seg.label + ' [' + hi + ':' + lo + ']';
            col.appendChild(inner);
            col.appendChild(lab);
            row.appendChild(col);
        });
    }

    function setXrayInstructionAsm(text) {
        const el = document.getElementById('xrayInstructionAsm');
        if (!el) return;
        const t = (text != null && String(text).trim() !== '') ? String(text).trim() : '—';
        el.textContent = t;
    }

    // State
    let canvas, ctx, datapathImg;
    let animationTimer = null;
    let vertexTraversed = [];
    let instructionCode = '0'.repeat(32);
    let instructionFormat = '';
    let instructionType = 'Rtype'; // Default
    let isConnected = false;
    let pollTimer = null;

    // Vertex Class (Equivalent to Java Vertex)
    class Vertex {
        constructor(config, instrType) {
            this.numIndex = config.numIndex;
            this.name = config.name;
            this.init = config.init;
            this.end = config.end;
            this.current = config.init;
            this.otherAxis = config.otherAxis;
            this.isMovingXaxis = config.isMovingXaxis;
            this.isText = config.isText;
            this.targetVertexStr = config.targetVertex;
            
            // Parse color
            const colorStr = config.colors[instrType] || config.colors['Rtype'];
            const rgb = colorStr.split('#').map(Number);
            this.color = `rgb(${rgb[0]}, ${rgb[1]}, ${rgb[2]})`;
            
            this.active = true;
            this.firstInteraction = true;
            
            // Determine direction based on init/end
            if (this.isMovingXaxis) {
                this.direction = this.init < this.end ? 'RIGHT' : 'LEFT';
            } else {
                this.direction = this.init < this.end ? 'DOWN' : 'UP';
            }
        }

        isActive() { return this.active; }
        setActive(a) { this.active = a; }
        isFirstInteraction() { return this.firstInteraction; }
        setFirstInteraction(f) { this.firstInteraction = f; }
    }

    // Initialize Tool
    function init() {
        console.log('Initializing X-Ray tool...');
        canvas = document.getElementById('xrayDatapathCanvas');
        if (!canvas) {
            console.error('Canvas xrayDatapathCanvas not found');
            return;
        }
        ctx = canvas.getContext('2d');
        
        if (!window.XRAY_CONFIG) {
            console.error('XRAY_CONFIG not found! Make sure xray-config.js is loaded.');
            return;
        }
        
        datapathImg = new Image();
        datapathImg.onload = () => {
            console.log('Datapath image loaded');
            drawStatic();
        };
        datapathImg.onerror = () => {
            console.error('Failed to load datapath image from:', IMAGE_PATH);
        };
        datapathImg.src = IMAGE_PATH;

        initEventListeners();
    }

    // Draw static background
    function drawStatic() {
        if (!datapathImg.complete) return;
        // Adjust canvas size to match image
        if (canvas.width !== datapathImg.width || canvas.height !== datapathImg.height) {
            canvas.width = datapathImg.width;
            canvas.height = datapathImg.height;
        }
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        ctx.drawImage(datapathImg, 0, 0);
    }

    // Instruction Decoding Logic (Ported from Java)
    /**
     * @param {object} [xrayGuiFromApi] /api/execute/pc 的 xrayGui，或省略后由 /fields 拉取
     * @param {string} [assemblyFromApi] /api/execute/pc 的 assembly（可打印汇编一行）
     */
    function decodeInstruction(hex, xrayGuiFromApi, assemblyFromApi) {
        const cleanHex = hex.replace(/^0x/, '').padStart(8, '0');
        const word = parseInt(cleanHex, 16) >>> 0;
        const bits = (word >>> 0).toString(2).padStart(32, '0');
        instructionCode = bits;

        const op31_26 = bits.substring(0, 6);
        const op31_22 = bits.substring(0, 10);

        if (op31_22 === '0000000001' || op31_22 === '0000000010' || op31_22 === '0000000011') {
            instructionFormat = 'THREE_R_TYPE';
            instructionType = 'Rtype';
        } else if (op31_22.startsWith('0000001')) {
            instructionFormat = 'TWO_R_I12_TYPE';
            if (/000000[0-1][0-1][0-1][0-1]/.test(op31_22)) {
                instructionType = 'Itype';
            } else if (['0010100000', '0010100001', '0010100010', '0010101000', '0010101001'].includes(op31_22)) {
                instructionType = 'LOADtype';
            } else if (['0010100100', '0010100101', '0010100110'].includes(op31_22)) {
                instructionType = 'STOREtype';
            } else {
                instructionType = 'Itype';
            }
        } else if (op31_22.startsWith('00010')) {
            instructionFormat = 'ONE_R_I20_TYPE';
            instructionType = 'ONE_R_I20_type';
        } else if (op31_26 === '010100') {
            instructionFormat = 'I26_TYPE';
            instructionType = 'B';
        } else if (op31_26 === '010101') {
            instructionFormat = 'I26_TYPE';
            instructionType = 'BL';
        } else if (['010110', '010111', '011000', '011001', '011010', '011011', '011100', '011101'].includes(op31_26)) {
            instructionFormat = 'TWO_R_I16_BRANCH_TYPE';
            instructionType = 'BRANCHtype';
        } else if (op31_22.startsWith('01011')) {
            instructionFormat = 'JUMP_TYPE';
            instructionType = 'Jtype';
        } else {
            instructionFormat = 'THREE_R_TYPE';
            instructionType = 'Rtype';
        }

        updateUI(cleanHex, bits, xrayGuiFromApi, assemblyFromApi);
    }

    function updateUI(hex, bits, xrayGuiFromApi, assemblyFromApi) {
        function applyXrayGui(xg) {
            const hint = document.getElementById('xrayApiHint');
            if (xg && xg.segments && xg.segments.length) {
                const bitsUse = (bits && /^[01]{32}$/.test(bits)) ? bits : '0'.repeat(32);
                renderXrayBitsRowFromSegments(bitsUse, xg.segments);
                setXrayInstructionAsm(xg.assembly);
                if (hint) {
                    hint.textContent = '后端已同步（' + (xg.format || '') + '）';
                    hint.className = 'text-[9px] text-green-700';
                }
            } else {
                const row = document.getElementById('xrayBitsRow');
                if (row) row.innerHTML = '';
                setXrayInstructionAsm(null);
                if (hint) {
                    hint.textContent = '未获取字段：请确认 LARS 已启动且 front_end/js/config.js 中 API_BASE 与 ApiServer 端口一致';
                    hint.className = 'text-[9px] text-amber-700';
                }
            }
        }

        const hintEl = document.getElementById('xrayApiHint');
        if (xrayGuiFromApi && xrayGuiFromApi.segments && xrayGuiFromApi.segments.length) {
            const merged = Object.assign({}, xrayGuiFromApi);
            if (assemblyFromApi !== undefined && assemblyFromApi !== null) {
                merged.assembly = assemblyFromApi;
            }
            applyXrayGui(merged);
        } else {
            if (hintEl) {
                hintEl.textContent = '正在请求 ' + ((typeof LARS_CONFIG !== 'undefined' && LARS_CONFIG.API_BASE) ? LARS_CONFIG.API_BASE : '') + '/api/tools/loongarch-xray/fields …';
                hintEl.className = 'text-[9px] text-gray-500';
            }
            fetchXrayGui(hex).then(applyXrayGui);
        }
    }

    // Animation Loop
    function startAnimation() {
        if (animationTimer) clearInterval(animationTimer);
        
        // Reset all vertices
        vertexTraversed = [];
        const startVertexConfig = window.XRAY_CONFIG.DATAPATH_MAP[0];
        vertexTraversed.push(new Vertex(startVertexConfig, instructionType));
        
        animationTimer = setInterval(executeAnimation, TIMER_PERIOD);
    }

    function executeAnimation() {
        drawStatic(); // 1. 先重绘背景图片（覆盖掉上一帧的所有线段）
        
        // 2. 遍历并绘制所有已触达的顶点
        for (let i = 0; i < vertexTraversed.length; i++) {
            const v = vertexTraversed[i];
            
            // 执行绘制逻辑（内部会根据 v.isActive() 决定绘制长度）
            if (v.isMovingXaxis) {
                if (v.direction === 'RIGHT') printTrackLtoR(v);
                else printTrackRtoL(v);
            } else {
                // 与 LoongArchXray.java 一致：init<end → movingUpside → printTrackUtoD；
                // init>end → movingDownside → isText 用 printTextDtoU，否则 printTrackDtoU（Java 命名 DtoU）
                if (v.direction === 'DOWN') {
                    printTrackDtoU(v);
                } else {
                    if (v.isText) printTextDtoU(v);
                    else printTrackUtoD(v);
                }
            }
            
            // 3. 与 LoongArchXray.executeAnimation 一致：inactive 时加入 target（按 numIndex 去重，不依赖 firstInteraction；
            //    printTextDtoU 会在首帧 active 时把 firstInteraction 置 false，旧逻辑会导致文本顶点永远不连出边）
            if (!v.isActive() && v.targetVertexStr) {
                const targets = v.targetVertexStr.split('#').map(Number);
                targets.forEach(targetIdx => {
                    const targetConfig = window.XRAY_CONFIG.DATAPATH_MAP[targetIdx];
                    if (targetConfig) {
                        const alreadyExists = vertexTraversed.some(existV => existV.numIndex === targetIdx);
                        if (!alreadyExists) {
                            vertexTraversed.push(new Vertex(targetConfig, instructionType));
                        }
                    }
                });
            }
        }
    }

    // Drawing Methods (Equivalent to Java printTrack methods)
    function printTrackLtoR(v) {
        ctx.fillStyle = v.color;
        const start = v.init;
        const end = v.end;
        const y = v.otherAxis;
        
        if (v.isActive()) {
            for (let x = start; x <= v.current; x++) {
                ctx.fillRect(x, y, 3, 3);
            }
            if (v.current >= end) {
                v.setActive(false);
            } else {
                v.current++;
            }
        } else {
            for (let x = start; x <= end; x++) {
                ctx.fillRect(x, y, 3, 3);
            }
        }
    }

    function printTrackRtoL(v) {
        ctx.fillStyle = v.color;
        const start = v.init;
        const end = v.end;
        const y = v.otherAxis;
        
        if (v.isActive()) {
            for (let x = start; x >= v.current; x--) {
                ctx.fillRect(x, y, 3, 3);
            }
            if (v.current <= end) {
                v.setActive(false);
            } else {
                v.current--;
            }
        } else {
            for (let x = start; x >= end; x--) {
                ctx.fillRect(x, y, 3, 3);
            }
        }
    }

    function printTrackDtoU(v) {
        ctx.fillStyle = v.color;
        const start = v.init;
        const end = v.end;
        const x = v.otherAxis;
        
        if (v.isActive()) {
            for (let y = start; y <= v.current; y++) {
                ctx.fillRect(x, y, 3, 3);
            }
            if (v.current >= end) {
                v.setActive(false);
            } else {
                v.current++;
            }
        } else {
            for (let y = start; y <= end; y++) {
                ctx.fillRect(x, y, 3, 3);
            }
        }
    }

    function printTrackUtoD(v) {
        ctx.fillStyle = v.color;
        const start = v.init;
        const end = v.end;
        const x = v.otherAxis;
        
        if (v.isActive()) {
            for (let y = start; y >= v.current; y--) {
                ctx.fillRect(x, y, 3, 3);
            }
            if (v.current <= end) {
                v.setActive(false);
            } else {
                v.current--;
            }
        } else {
            for (let y = start; y >= end; y--) {
                ctx.fillRect(x, y, 3, 3);
            }
        }
    }

    /**
     * 与 LoongArchXray.printTextDtoU 中 TextLayout 文案一致（ALU / PC+4 / WRITING）。
     */
    function getXrayTextLabel(code, vertexName) {
        const h = (n) => code.substring(0, n);
        const h6 = h(6);
        const h7 = h(7);
        const h10 = h(10);
        const h14 = h(14);
        const h17 = h(17);

        if (vertexName === 'ALU_VALUE') {
            if (h17 === '00000000000100000' ||
                /^0000001010$/.test(h10) ||
                /^(0010100000|0010100001|0010100010|001010100[01])$/.test(h10) ||
                /^(0010100100|0010100101|0010100110)$/.test(h10) ||
                /^010011$/.test(h6) ||
                /^010101$/.test(h6)) {
                return 'op_add';
            }
            if (h17 === '00000000000100010') return 'op_sub';
            if (h17 === '00000000000100100' || /^0000001000$/.test(h10)) return 'op_slt';
            if (h17 === '00000000000100101' || /^0000001001$/.test(h10)) return 'op_sltu';
            if (h17 === '00000000000101001' || /^0000001101$/.test(h10)) return 'op_and';
            if (h17 === '00000000000101000') return 'op_nor';
            if (h17 === '00000000000101010' || /^0000001110$/.test(h10)) return 'op_or';
            if (h17 === '00000000000101011' || /^0000001111$/.test(h10)) return 'op_xor';
            if (h17 === '00000000000101110' || /^00000000010000$/.test(h14)) return 'op_sll';
            if (h17 === '00000000000101111' || /^00000000010001$/.test(h14)) return 'op_srl';
            if (h17 === '00000000000110000' || /^00000000010010$/.test(h14)) return 'op_sra';
            if (/^0001010$/.test(h7)) return 'op_lui';
            return ' ';
        }

        let label = vertexName;
        if ((h6 === '010011' ||
                /^0101[01][01]$/.test(h6) ||
                /^0110[01][01]$/.test(h6)) &&
                vertexName === 'PC+4') {
            label = 'PC+OFFSET';
        }
        if (vertexName === 'WRITING') {
            if (!/^(0010100000|0010100001|0010100010|001010100[01])$/.test(h10)) {
                label = ' ';
            }
        }
        return label;
    }

    /**
     * 与 LoongArchXray.printTextDtoU 一致：仅 active 时绘制红色标签，current 从 init 递减至 end（无 fillRect 轨道）。
     */
    function printTextDtoU(v) {
        if (!v.isActive()) return;

        const label = getXrayTextLabel(instructionCode, v.name);
        ctx.font = 'bold 13px Verdana, Arial, sans-serif';
        ctx.fillStyle = 'rgb(255,0,0)';
        ctx.textBaseline = 'alphabetic';
        ctx.fillText(label, v.otherAxis, v.current);

        if (v.current === v.end) {
            v.setActive(false);
        }
        v.current--;
    }

    // Event Listeners
    function initEventListeners() {
        const decodeBtn = document.getElementById('xrayDecodeBtn');
        const animateBtn = document.getElementById('xrayAnimateBtn');
        const resetBtn = document.getElementById('xrayResetAnimBtn');
        const hexInput = document.getElementById('xrayHexInput');
        const connectBtn = document.getElementById('toolModalConnect');
        
        if (decodeBtn) {
            decodeBtn.onclick = () => {
                const hex = hexInput.value || '00000000';
                decodeInstruction(hex, null, null);
            };
        }
        
        if (animateBtn) {
            animateBtn.onclick = () => {
                const hex = hexInput.value || '00000000';
                decodeInstruction(hex, null, null);
                startAnimation();
            };
        }
        
        if (resetBtn) {
            resetBtn.onclick = () => {
                if (animationTimer) clearInterval(animationTimer);
                animationTimer = null;
                vertexTraversed = [];
                currentPC = -1; // Reset PC tracking to allow initial poll to just decode
                isInitialPoll = true; // Mark next poll as initial
                drawStatic();
            };
        }

        if (connectBtn) {
            connectBtn.onclick = () => {
                isConnected = !isConnected;
                if (isConnected) {
                    connectBtn.innerHTML = '<i class="fa fa-unlink text-[10px]"></i><span>Disconnect</span>';
                    connectBtn.classList.replace('text-primary', 'text-red-500');
                    
                    // Trigger Java tool open and connect
                    LARS_API.fetchJson('/api/tools/loongarch-xray/open', { method: 'POST' })
                        .then(data => {
                            console.log('Java LoongArch X-Ray connected:', data);
                            pollLars();
                            pollTimer = setInterval(pollLars, 500);
                        })
                        .catch(err => console.error('Failed to connect Java X-Ray:', err));
                } else {
                    connectBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
                    connectBtn.classList.replace('text-red-500', 'text-primary');
                    if (pollTimer) clearInterval(pollTimer);
                }
            };
        }
    }

    let currentPC = -1;
    let isInitialPoll = true;

    function pollLars() {
        if (!isConnected) return;
        LARS_API.fetchJson('/api/execute/pc')
            .then(data => {
                const pcNum = data && (typeof data.pcRaw === 'number' ? data.pcRaw : parseInt(String(data.pcRaw), 10));
                if (data != null && !Number.isNaN(pcNum)) {
                    const pc = pcNum;
                    let cleanHex;
                    if (data.valueRaw !== undefined && data.valueRaw !== null && typeof data.valueRaw === 'number') {
                        cleanHex = (data.valueRaw >>> 0).toString(16).padStart(8, '0');
                    } else {
                        cleanHex = (data.value || '00000000').replace(/^0x/i, '').padStart(8, '0');
                    }
                    const inputEl = document.getElementById('xrayHexInput');

                    if (pc !== currentPC) {
                        console.log(`PC Changed: 0x${currentPC === -1 ? '?' : currentPC.toString(16)} -> 0x${pc.toString(16)}, Instr: 0x${cleanHex}`);

                        const isAssemblyJump = (currentPC === 0 || currentPC === -1) && pc !== 0;
                        const shouldAnimate = !isInitialPoll && !isAssemblyJump;

                        currentPC = pc;
                        isInitialPoll = false;

                        inputEl.value = cleanHex.toUpperCase();
                        decodeInstruction(cleanHex, data.xrayGui || null, data.assembly);

                        if (shouldAnimate) {
                            console.log('Auto-triggering animation for step');
                            startAnimation();
                        } else {
                            console.log('PC updated (Connect/Assemble/Reset). UI updated, animation ready for next step.');
                            drawStatic();
                        }
                    }
                }
            })
            .catch(err => {
                console.error('Polling error:', err);
            });
    }

    // Modal Event (Fixed name)
    document.addEventListener('loongarchXRayOpened', function() {
        console.log('LoongArch X-Ray tool opened');
        init();
        currentPC = -1; // Reset PC tracking for new opening
        isInitialPoll = true; // Mark next poll as initial
        decodeInstruction('02800001', null, null); // Default addi.w $r1, $r0, 1
        
        // Ensure buttons are reset
        const connectBtn = document.getElementById('toolModalConnect');
        if (connectBtn) {
            isConnected = false;
            connectBtn.innerHTML = '<i class="fa fa-plug text-[10px]"></i><span>Connect to LARS</span>';
            // Restore default tool modal button style
            connectBtn.className = 'flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs font-medium transition-colors border border-primary/20 text-primary hover:bg-primary/5';
        }
    });

    // Clean up
    ['toolModalClose', 'toolModalCancel'].forEach(id => {
        const el = document.getElementById(id);
        if (el) el.addEventListener('click', () => {
            if (animationTimer) clearInterval(animationTimer);
            if (pollTimer) clearInterval(pollTimer);
            isConnected = false;
        });
    });

    window.resizeXrayCanvas = function() {
        if (!canvas || !datapathImg || !datapathImg.complete) return;
        
        var container = document.getElementById('xrayCanvasContainer');
        if (!container) return;
        
        var containerWidth = container.clientWidth;
        var containerHeight = container.clientHeight;
        var imgRatio = CANVAS_WIDTH / CANVAS_HEIGHT;
        
        var displayWidth, displayHeight;
        
        if (containerWidth / containerHeight > imgRatio) {
            displayHeight = containerHeight;
            displayWidth = displayHeight * imgRatio;
        } else {
            displayWidth = containerWidth;
            displayHeight = displayWidth / imgRatio;
        }
        
        canvas.style.width = displayWidth + 'px';
        canvas.style.height = displayHeight + 'px';
        
        drawStatic();
        if (animationTimer) {
            drawActiveVertices();
        }
    };

})();
