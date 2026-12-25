(() => {
  const focusableSelector = 'a[href], button, input:not([type="hidden"]), select, textarea, [tabindex]';
  const previousFocus = new WeakMap();
  const modals = [...document.querySelectorAll('[data-employee-modal]')];
  const originalOverflow = document.body.style.overflow;

  function updateScrollLock() {
    document.body.style.overflow = modals.some(modal => !modal.classList.contains('hidden')) ? 'hidden' : originalOverflow;
  }

  function openModal(modal, trigger) {
    if (trigger) previousFocus.set(modal, trigger);
    modal.classList.remove('hidden');
    modal.setAttribute('aria-hidden', 'false');
    updateScrollLock();
    modal.focus();
  }

  function closeModal(modal) {
    modal.classList.add('hidden');
    modal.setAttribute('aria-hidden', 'true');
    modal.querySelectorAll('[data-employee-error]').forEach(error => error.remove());
    updateScrollLock();
    previousFocus.get(modal)?.focus();
  }

  modals.forEach(modal => {
    const close = modal.querySelector('[data-modal-close]');
    modal.querySelectorAll('button[data-modal-close]').forEach(button => {
      button.addEventListener('click', () => closeModal(modal));
    });
    modal.addEventListener('click', event => {
      if (event.target === modal) close.click();
    });
    modal.addEventListener('keydown', event => {
      if (event.key === 'Escape') {
        event.preventDefault();
        close.click();
      }
      if (event.key !== 'Tab') return;
      const focusable = [...modal.querySelectorAll(focusableSelector)]
        .filter(element => !element.disabled && element.tabIndex >= 0 && element.getClientRects().length > 0);
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (!first) {
        event.preventDefault();
        modal.focus();
      } else if (event.shiftKey && (document.activeElement === first || document.activeElement === modal)) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && (document.activeElement === last || document.activeElement === modal)) {
        event.preventDefault();
        first.focus();
      }
    });
    if (!modal.classList.contains('hidden')) openModal(modal);
  });

  document.querySelectorAll('[data-employee-open]').forEach(button => {
    button.addEventListener('click', () => {
      const modal = document.getElementById(button.dataset.employeeOpen);
      if (!modal) return;
      if (modal.id === 'employeeStatusModal') {
        const employee = button.closest('tr').dataset;
        document.getElementById('employeeStatusId').value = employee.id;
        document.getElementById('employeeStatusName').textContent = '#' + employee.id + ' · ' + employee.fullname;
        document.getElementById('employeeAccountStatus').value = employee.status;
      }
      openModal(modal, button);
    });
  });

  document.querySelectorAll('form[data-confirm-message]').forEach(form => {
    form.addEventListener('submit', event => {
      if (form.dataset.confirmMessage && !window.confirm(form.dataset.confirmMessage)) event.preventDefault();
    });
  });
})();
