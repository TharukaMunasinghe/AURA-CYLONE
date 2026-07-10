// ── USER MANAGEMENT JS ──

// ── SEARCH ──
document.getElementById('searchInput').addEventListener('input', function () {
    const q = this.value.toLowerCase();
    document.querySelectorAll('tbody tr').forEach(row => {
        const name  = row.querySelector('.user-name')?.textContent.toLowerCase() || '';
        const email = row.querySelector('.user-email')?.textContent.toLowerCase() || '';
        row.style.display = (name.includes(q) || email.includes(q)) ? '' : 'none';
    });
    updateCount();
});

// ── ROLE FILTER ──
document.querySelectorAll('.filter-btn').forEach(btn => {
    btn.addEventListener('click', function () {
        document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
        this.classList.add('active');
        const role = this.dataset.role;
        document.querySelectorAll('tbody tr').forEach(row => {
            row.style.display = (role === 'ALL' || row.dataset.role === role) ? '' : 'none';
        });
        updateCount();
    });
});

function updateCount() {
    const visible = document.querySelectorAll('tbody tr:not([style*="display: none"])').length;
    const el = document.getElementById('userCount');
    if (el) el.textContent = visible + ' users';
}

// ── TOGGLE ACTIVE/INACTIVE ──
document.querySelectorAll('.toggle-switch input[type=checkbox]').forEach(toggle => {
    toggle.addEventListener('change', function () {
        const userId = this.dataset.userId;
        const active = this.checked;
        const label  = this.closest('.status-toggle').querySelector('.status-label');

        fetch(`/admin/users/${userId}/toggle`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ active: active })
        })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                label.textContent = active ? 'Active' : 'Inactive';
                label.className = 'status-label ' + (active ? 'active' : 'inactive');
                showToast(active ? '✅ User activated' : '⛔ User deactivated');
            }
        })
        .catch(() => showToast('❌ Failed to update user'));
    });
});

// ── VIEW MODAL ──
document.querySelectorAll('.action-btn-view').forEach(btn => {
    btn.addEventListener('click', function () {
        const row = this.closest('tr');
        document.getElementById('modalName').textContent   = row.querySelector('.user-name').textContent;
        document.getElementById('modalEmail').textContent  = row.querySelector('.user-email').textContent;
        document.getElementById('modalRole').textContent   = row.querySelector('.badge').textContent;
        document.getElementById('modalJoined').textContent = row.dataset.joined || '—';
        const isActive = row.querySelector('.toggle-switch input').checked;
        document.getElementById('modalStatus').textContent = isActive ? 'Active' : 'Inactive';
        document.getElementById('viewModal').classList.add('open');
    });
});

// ── DELETE MODAL ──
let pendingDeleteId = null;

document.querySelectorAll('.action-btn-delete').forEach(btn => {
    btn.addEventListener('click', function () {
        const row = this.closest('tr');
        pendingDeleteId = this.dataset.userId;
        document.getElementById('deleteUserName').textContent = row.querySelector('.user-name').textContent;
        document.getElementById('deleteModal').classList.add('open');
    });
});

document.getElementById('confirmDelete').addEventListener('click', function () {
    if (!pendingDeleteId) return;
    fetch(`/admin/users/${pendingDeleteId}`, { method: 'DELETE' })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            // Remove the row from the table
            document.querySelector(`tr[data-user-id="${pendingDeleteId}"]`)?.remove();
            closeAllModals();
            showToast('🗑️ User deleted');
            updateCount();
        }
    })
    .catch(() => showToast('❌ Failed to delete user'));
});

// ── CLOSE MODALS ──
function closeAllModals() {
    document.querySelectorAll('.modal-overlay').forEach(m => m.classList.remove('open'));
}

document.querySelectorAll('.modal-close, .btn-modal-cancel').forEach(btn => {
    btn.addEventListener('click', closeAllModals);
});

document.querySelectorAll('.modal-overlay').forEach(overlay => {
    overlay.addEventListener('click', function (e) {
        if (e.target === this) closeAllModals();
    });
});

// ── TOAST ──
function showToast(msg) {
    const toast = document.getElementById('toast');
    toast.querySelector('.toast-msg').textContent = msg;
    toast.classList.add('show');
    setTimeout(() => toast.classList.remove('show'), 3000);
}