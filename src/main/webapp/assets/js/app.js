function togglePassword(inputId, buttonId) {
    const input = document.getElementById(inputId);
    const btn = document.getElementById(buttonId);
    if (!input || !btn) return;
    const isPassword = input.type === 'password';
    input.type = isPassword ? 'text' : 'password';
    btn.innerHTML = isPassword
        ? '<i class="fa-solid fa-eye-slash"></i> <span>\u1EA8n</span>'
        : '<i class="fa-solid fa-eye"></i> <span>Hi\u1EC7n</span>';
}

document.addEventListener('DOMContentLoaded', function () {
    if (document.body.classList.contains('easy-mode')) {
        document.documentElement.classList.add('easy-mode-root');
    }
    const toast = document.getElementById('flashToast');
    if (toast) {
        setTimeout(() => {
            toast.style.opacity = '0';
            toast.style.transform = 'translateX(20px)';
            setTimeout(() => toast.remove(), 300);
        }, 4000);
    }
});
