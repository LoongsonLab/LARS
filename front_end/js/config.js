const LARS_CONFIG = {
    API_BASE: '',
    API_RUN_PATHS: {
        'run-assemble': '/api/run/assemble-web',
        'run-go': '/api/run/go',
        'run-step': '/api/run/step',
        'run-reset': '/api/run/reset',
        'run-stop': '/api/run/stop',
        'run-backstep': '/api/run/backstep'
    },
    DEFAULT_FONT_SIZE: 13,
    DEFAULT_THEME: 'light',
    /** 与 ApiServer DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT 一致：每页行数（每行 32 字节） */
    DATA_PREV_NEXT_ROWS: 16
};

window.editorFontSize = window.editorFontSize || LARS_CONFIG.DEFAULT_FONT_SIZE;
window.currentTheme = window.currentTheme || LARS_CONFIG.DEFAULT_THEME;
window.currentFilePath = window.currentFilePath || null;

/** 统一文件路径作为 Map 键：反斜杠转正斜杠、盘符大写，避免同一文件出现两套键导致缓存/保存错位 */
window.normalizeFilePathKey = function(p) {
    if (p == null || p === '') return p;
    var s = String(p).trim().replace(/\\/g, '/');
    if (/^[a-z]:/i.test(s)) {
        s = s.charAt(0).toUpperCase() + s.slice(1);
    }
    return s;
};
