/**
 * PRD：所有同源 API 须携带 Cookie（HttpOnly 会话），默认合并 credentials: 'include'。
 */
function larsMergeFetchOptions(options) {
    var o = options ? Object.assign({}, options) : {};
    if (!o.credentials) {
        o.credentials = 'include';
    }
    return o;
}

const LARS_API = {
    fetchJson: function(url, options) {
        return fetch(LARS_CONFIG.API_BASE + url, larsMergeFetchOptions(options))
            .then(function(res) {
                return res.text().then(function(text) {
                    var data = {};
                    try {
                        data = text && String(text).trim() ? JSON.parse(text) : {};
                    } catch (e) {
                        data = {};
                    }
                    if (data.errorCode) {
                        try {
                            window.dispatchEvent(new CustomEvent('lars-session-error', { detail: data }));
                        } catch (e2) { /* ignore */ }
                        var err = new Error(data.message || data.errorCode);
                        err.errorCode = data.errorCode;
                        err.status = res.status;
                        throw err;
                    }
                    if (!res.ok) {
                        throw new Error((data && (data.error || data.message)) || ('HTTP ' + res.status));
                    }
                    return data;
                });
            });
    },

    fetchText: function(url, options) {
        return fetch(LARS_CONFIG.API_BASE + url, larsMergeFetchOptions(options))
            .then(function(res) {
                return res.text().then(function(text) {
                    if (!res.ok) {
                        try {
                            var data = text && String(text).trim() ? JSON.parse(text) : {};
                            if (data.errorCode) {
                                window.dispatchEvent(new CustomEvent('lars-session-error', { detail: data }));
                            }
                        } catch (e) { /* ignore */ }
                        throw new Error('HTTP ' + res.status);
                    }
                    return text;
                });
            });
    },

    getSummary: function() {
        return this.fetchJson('/api/state/summary');
    },

    /**
     * 与桌面 Execute 视图一致的统一快照（含文本段高亮、数据段差异、寄存器差异键）。
     */
    getExecuteSnapshot: function(segment, offsetRows, rows) {
        var seg = segment || 'data';
        var off = offsetRows != null ? offsetRows : 0;
        var r = rows != null ? rows : (typeof LARS_CONFIG !== 'undefined' ? LARS_CONFIG.DATA_PREV_NEXT_ROWS : 16);
        return this.fetchJson(
            '/api/execute/snapshot?segment=' + encodeURIComponent(seg)
            + '&offsetRows=' + off
            + '&rows=' + r
        );
    },

    getTextSegment: function() {
        return this.fetchJson('/api/execute/text');
    },

    getLabels: function() {
        return this.fetchJson('/api/execute/labels');
    },

    getDataSegment: function(segment, offsetRows, rows) {
        var seg = segment || 'data';
        var off = offsetRows != null ? offsetRows : 0;
        var r = rows != null ? rows : LARS_CONFIG.DATA_PREV_NEXT_ROWS;
        return this.fetchJson(
            '/api/execute/data?segment=' + encodeURIComponent(seg)
            + '&offsetRows=' + off
            + '&rows=' + r
        );
    },

    getIntRegisters: function() {
        return this.fetchJson('/api/registers');
    },

    getFloatRegisters: function() {
        return this.fetchJson('/api/registers/float');
    },

    getControlRegisters: function() {
        return this.fetchJson('/api/registers/control');
    },

    writeIntRegister: function(number, value) {
        return this.fetchJson('/api/registers/write', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ number: number, value: value })
        });
    },

    writeFloatRegister: function(number, value) {
        return this.fetchJson('/api/registers/float/write', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ number: number, value: value })
        });
    },

    writeControlRegister: function(number, value) {
        return this.fetchJson('/api/registers/control/write', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ number: number, value: value })
        });
    },

    assemble: async function(source, filename) {
        var name = encodeURIComponent(filename || 'buffer.asm');
        return await this.fetchJson('/api/run/assemble-source?name=' + name, {
            method: 'POST',
            headers: { 'Content-Type': 'text/plain; charset=utf-8' },
            body: source
        });
    },

    assembleByPath: async function(path) {
        return await this.fetchJson(LARS_CONFIG.API_RUN_PATHS['run-assemble'] + '?path=' + encodeURIComponent(path), {
            method: 'POST'
        });
    },

    runGo: async function() {
        return await this.fetchJson(LARS_CONFIG.API_RUN_PATHS['run-go'], { method: 'POST' });
    },

    runStep: async function() {
        return await this.fetchJson(LARS_CONFIG.API_RUN_PATHS['run-step'], { method: 'POST' });
    },

    runReset: async function() {
        return await this.fetchJson(LARS_CONFIG.API_RUN_PATHS['run-reset'], { method: 'POST' });
    },

    runStop: async function() {
        return await this.fetchJson(LARS_CONFIG.API_RUN_PATHS['run-stop'], { method: 'POST' });
    },

    runBackstep: async function() {
        return await this.fetchJson(LARS_CONFIG.API_RUN_PATHS['run-backstep'], { method: 'POST' });
    },

    getFileTree: async function() {
        return await this.fetchJson('/api/fs/tree');
    },

    openNativeFile: async function() {
        return await this.fetchJson('/api/fs/open-file');
    },

    saveFileByPath: async function(path, content) {
        var url = LARS_CONFIG.API_BASE + '/api/fs/save?path=' + encodeURIComponent(path);
        try {
            var res = await fetch(url, larsMergeFetchOptions({
                method: 'POST',
                headers: { 'Content-Type': 'text/plain; charset=utf-8' },
                body: content
            }));
            var data = await res.json().catch(function() { return {}; });
            if (!res.ok) {
                throw new Error((data && data.error) || ('Save failed: HTTP ' + res.status));
            }
            return data;
        } catch (err) {
            throw err;
        }
    },

    writeMemory: async function(address, value) {
        return await this.fetchJson('/api/memory/write', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ address: address, value: value })
        });
    },

    toggleBreakpoint: async function(address) {
        return await this.fetchJson('/api/execute/breakpoint/toggle', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ address: address })
        });
    },

    clearBreakpoints: async function() {
        return await this.fetchJson('/api/execute/breakpoints/clear', {
            method: 'POST'
        });
    },

    getInstructionCounts: async function() {
        return await this.fetchJson('/api/execute/instruction-counts');
    },

    resetInstructionCounts: async function() {
        return await this.fetchJson('/api/execute/instruction-counts/reset', { method: 'POST' });
    },

    getInstructionStats: async function() {
        return await this.fetchJson('/api/execute/instruction-stats');
    },

    resetInstructionStats: async function() {
        return await this.fetchJson('/api/execute/instruction-stats/reset', { method: 'POST' });
    },

    askAi: async function(payload) {
        return await this.fetchJson('/api/ai/ask', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json; charset=utf-8' },
            body: JSON.stringify(payload || {})
        });
    },

    aiChat: async function(payload) {
        return await this.fetchJson('/api/ai/chat', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json; charset=utf-8' },
            body: JSON.stringify(payload || {})
        });
    },

    aiAskStream: async function(payload, onToken, onDone, onError) {
        var url = LARS_CONFIG.API_BASE + '/api/ai/ask-stream';
        try {
            var response = await fetch(url, larsMergeFetchOptions({
                method: 'POST',
                headers: { 'Content-Type': 'application/json; charset=utf-8' },
                body: JSON.stringify(payload || {})
            }));
            if (!response.ok) {
                var text = await response.text();
                throw new Error(text || ('HTTP ' + response.status));
            }
            var reader = response.body.getReader();
            var decoder = new TextDecoder('utf-8');
            var buffer = '';
            var currentEvent = '';

            function unescapeJson(s) {
                if (!s) return s;
                try { return JSON.parse('"' + s + '"'); } catch(e) { return s; }
            }

            function processSseChunk(chunk) {
                buffer += chunk;
                var lines = buffer.split('\n');
                buffer = lines.pop();

                for (var i = 0; i < lines.length; i++) {
                    var line = lines[i].trim();
                    if (line.startsWith('event:')) {
                        currentEvent = line.substring(6).trim();
                    } else if (line.startsWith('data:')) {
                        var data = unescapeJson(line.substring(5).trim());
                        if (currentEvent === 'token') {
                            if (onToken) onToken(data);
                        } else if (currentEvent === 'done') {
                            if (onDone) onDone();
                        } else if (currentEvent === 'error') {
                            if (onError) onError(data);
                        }
                    }
                }
            }

            async function pump() {
                var result = await reader.read();
                if (result.done) {
                    if (buffer.trim()) {
                        processSseChunk('\n');
                    }
                    if (onDone) onDone();
                    return;
                }
                processSseChunk(decoder.decode(result.value, { stream: true }));
                return pump();
            }

            return await pump();
        } catch (err) {
            if (onError) onError(err && err.message ? err.message : String(err));
        }
    }
};

window.LARS_API = LARS_API;
