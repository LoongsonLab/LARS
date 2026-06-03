window.LARS_MESSAGES = (function() {
    function errText(data, fallback) {
        if (data && typeof data.error === 'string' && data.error.trim()) return data.error.trim();
        if (fallback && String(fallback).trim()) return String(fallback).trim();
        return 'Unknown error.';
    }

    function formatAssembleSuccess(fileName) {
        var name = fileName || 'buffer.asm';
        return [
            'Assemble: assembling ' + name,
            'Assemble: operation completed successfully.'
        ];
    }

    function formatAssembleError(data, fallback) {
        return [
            'Assemble: operation completed with errors.',
            errText(data, fallback)
        ];
    }

    function formatRunSuccess(action, data) {
        if (action === 'run-go') {
            if (data && data.status === 'started') return ['Go: running program'];
        } else if (action === 'run-step') {
            if (data && data.status === 'stepped') return ['Step: instruction executed.'];
        } else if (action === 'run-reset') {
            if (data && data.status === 'reset') return ['Reset: reset completed.'];
        } else if (action === 'run-stop') {
            if (data && data.status === 'stopped') return ['Stop: execution terminated by user.'];
        } else if (action === 'run-backstep') {
            if (data && data.status === 'backstep') return ['Backstep: step back completed.'];
        }
        return [String(action) + ': ' + ((data && data.status) || 'ok')];
    }

    function formatRunError(action, data, fallback) {
        var title = {
            'run-go': 'Go',
            'run-step': 'Step',
            'run-reset': 'Reset',
            'run-stop': 'Stop',
            'run-backstep': 'Backstep'
        }[action] || action;
        return [title + ': execution terminated with errors.', errText(data, fallback)];
    }

    return {
        formatAssembleSuccess: formatAssembleSuccess,
        formatAssembleError: formatAssembleError,
        formatRunSuccess: formatRunSuccess,
        formatRunError: formatRunError
    };
})();
