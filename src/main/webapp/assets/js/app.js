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

(function () {
    const DEFAULT_DISMISS_MS = 5000;

    function dismissNoticeElement(el, isFloatingRight) {
        if (!el || !el.isConnected || el.dataset.dismissing === '1') return;
        el.dataset.dismissing = '1';
        el.style.transition = 'opacity 0.35s ease, transform 0.35s ease';
        el.style.opacity = '0';
        el.style.transform = isFloatingRight ? 'translateX(20px)' : 'translateY(-6px)';
        setTimeout(() => {
            if (el.isConnected) el.remove();
        }, 360);
    }

    function attachCloseButton(el, isFloatingRight) {
        if (el.hasAttribute('data-no-close') || el.querySelector('[data-notice-close]')) return;
        const computed = window.getComputedStyle(el);
        if (computed.position === 'static') {
            el.style.position = 'relative';
        }
        const currentPadRight = parseFloat(computed.paddingRight) || 0;
        if (currentPadRight < 36) {
            el.style.paddingRight = '2.5rem';
        }
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.setAttribute('data-notice-close', '1');
        btn.setAttribute('aria-label', '\u0110\u00F3ng th\u00F4ng b\u00E1o');
        btn.innerHTML = '<i class="fa-solid fa-xmark"></i>';
        btn.style.cssText = 'position:absolute;top:0.55rem;right:0.65rem;width:1.5rem;height:1.5rem;display:inline-flex;align-items:center;justify-content:center;border:none;background:transparent;color:currentColor;opacity:0.6;cursor:pointer;border-radius:0.5rem;';
        btn.addEventListener('mouseenter', () => { btn.style.opacity = '1'; });
        btn.addEventListener('mouseleave', () => { btn.style.opacity = '0.6'; });
        btn.addEventListener('click', () => dismissNoticeElement(el, isFloatingRight));
        el.appendChild(btn);
    }

    function bindAutoDismiss(el, forcedMs) {
        if (!el || el.dataset.autoDismissBound === '1') return;
        el.dataset.autoDismissBound = '1';

        const parsed = parseInt(el.dataset.autoDismiss || '', 10);
        const delayMs = Number.isFinite(forcedMs) && forcedMs > 0
            ? forcedMs
            : (Number.isFinite(parsed) && parsed > 0 ? parsed : DEFAULT_DISMISS_MS);
        const isFloatingRight = el.id === 'flashToast'
            || Boolean(el.closest('#shiftToastContainer, #apptToastContainer'));

        if (isFloatingRight) {
            el.classList.add('pointer-events-auto', 'shadow-lg');
        }

        el.style.opacity = '0';
        el.style.transform = isFloatingRight ? 'translateX(16px)' : 'translateY(-6px)';
        el.style.transition = 'opacity 0.25s ease, transform 0.25s ease';
        requestAnimationFrame(() => {
            requestAnimationFrame(() => {
                if (el.dataset.dismissing !== '1') {
                    el.style.opacity = '1';
                    el.style.transform = 'translate(0, 0)';
                }
            });
        });

        attachCloseButton(el, isFloatingRight);
        setTimeout(() => dismissNoticeElement(el, isFloatingRight), delayMs);
    }

    window.initAutoDismissNotices = function (root) {
        const scope = root || document;
        scope.querySelectorAll('#flashToast, [data-auto-dismiss], .staff-notice, #shiftToastContainer > div, #apptToastContainer > div')
            .forEach(el => bindAutoDismiss(el));
    };

    document.addEventListener('DOMContentLoaded', function () {
        if (document.body.classList.contains('easy-mode')) {
            document.documentElement.classList.add('easy-mode-root');
        }
        window.initAutoDismissNotices(document);
    });
})();
