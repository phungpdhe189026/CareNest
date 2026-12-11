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

  document.querySelectorAll('[data-employee-filter]').forEach(button => {
    button.addEventListener('click', () => {
      const filters = document.getElementById(button.getAttribute('aria-controls'));
      filters.hidden = !filters.hidden;
      button.setAttribute('aria-expanded', String(!filters.hidden));
    });
  });

  document.querySelectorAll('form[data-confirm-message]').forEach(form => {
    form.addEventListener('submit', event => {
      if (form.dataset.confirmMessage && !window.confirm(form.dataset.confirmMessage)) event.preventDefault();
    });
  });

  document.querySelectorAll('[data-edit-caregiver]').forEach(button => {
    button.addEventListener('click', () => {
      const modal = document.getElementById('editCaregiverModal');
      const form = modal.querySelector('form');
      const data = button.dataset;
      // Reset before filling another row, including password and service checkboxes.
      form.reset();
      const fields = {
        caregiverId: data.id, fullName: data.fullname, gender: data.gender || 'FEMALE',
        age: data.age, phone: data.phone, email: data.email, password: '',
        experienceYears: data.experience || '0',
        licenseExpiryDate: data.expiry, baseAddress: data.address
      };
      Object.entries(fields).forEach(([name, value]) => {
        const el = form.elements.namedItem(name);
        if (el) el.value = value || '';
      });
      const selectedIds = (data.serviceIds || '').split(',').map(id => id.trim()).filter(Boolean);
      form.querySelectorAll('input[name="serviceIds"]').forEach(checkbox => {
        checkbox.checked = selectedIds.includes(checkbox.value);
      });
      document.getElementById('editCaregiverModalTitle').textContent = 'Chi tiết & Cập nhật Caregiver #' + data.id;
      openModal(modal, button);
    });
  });
})();
