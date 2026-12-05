// No inline scripts (CSP). Confirm dialogs + client-side file size check.
document.addEventListener('click', function (e) {
    var el = e.target.closest('[data-confirm]');
    if (el && !window.confirm(el.getAttribute('data-confirm'))) {
        e.preventDefault();
    }
});

document.addEventListener('submit', function (e) {
    var inputs = e.target.querySelectorAll('input[type=file][data-max-mb]');
    for (var i = 0; i < inputs.length; i++) {
        var max = parseInt(inputs[i].getAttribute('data-max-mb'), 10) * 1024 * 1024;
        var f = inputs[i].files && inputs[i].files[0];
        if (f && f.size > max) {
            e.preventDefault();
            alert('File is larger than ' + inputs[i].getAttribute('data-max-mb') + ' MB.');
            return;
        }
    }
    var btn = e.target.querySelector('button[type=submit]');
    if (btn && e.target.enctype === 'multipart/form-data') {
        btn.disabled = true;
        btn.textContent = 'Uploading…';
    }
});

// Show the chosen file name in the upload drop zone.
document.addEventListener('change', function (e) {
    var input = e.target;
    if (!input.matches || !input.matches('.dropzone input[type=file]')) return;
    var zone = input.closest('.dropzone');
    var text = zone.querySelector('.dz-text');
    if (input.files && input.files[0]) {
        zone.classList.add('has-file');
        text.textContent = input.files[0].name + ' (' + (input.files[0].size / 1048576).toFixed(1) + ' MB)';
    }
});
