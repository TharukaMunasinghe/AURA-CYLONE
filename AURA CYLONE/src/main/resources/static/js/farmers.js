// ── APPROVE FARMER ──
document.querySelectorAll('.btn-approve-big').forEach(btn => {
    btn.addEventListener('click', function () {
        const id   = this.dataset.profileId;
        const card = this.closest('.farmer-card');

        fetch(`/admin/farmers/${id}/approve`, { method: 'POST' })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                // Update status badge
                const badge = card.querySelector('.farmer-status-badge');
                if (badge) badge.innerHTML = '<span class="badge badge-approved">✓ Approved</span>';
                // Replace action buttons with approved note
                const actions = card.querySelector('.farmer-actions');
                if (actions) {
                    actions.outerHTML = '<div class="farmer-approved-note">✅ This farmer is approved and can submit products.</div>';
                }
                showToast('✅ Farmer approved successfully!');
            }
        })
        .catch(() => showToast('❌ Failed to approve farmer'));
    });
});

// ── REJECT FARMER ──
document.querySelectorAll('.btn-reject-big').forEach(btn => {
    btn.addEventListener('click', function () {
        const id   = this.dataset.profileId;
        const card = this.closest('.farmer-card');

        if (!confirm('Are you sure you want to reject this farmer profile?')) return;

        fetch(`/admin/farmers/${id}/reject`, { method: 'POST' })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                const badge = card.querySelector('.farmer-status-badge');
                if (badge) badge.innerHTML = '<span class="badge badge-rejected">✗ Rejected</span>';
                showToast('⛔ Farmer profile rejected');
            }
        })
        .catch(() => showToast('❌ Failed to reject farmer'));
    });
});

// ── REJECT PRODUCT SUBMISSION ──
document.querySelectorAll('.btn-reject-sm').forEach(btn => {
    btn.addEventListener('click', function () {
        const id = this.dataset.subId;
        if (!confirm('Reject this product submission?')) return;

        fetch(`/admin/submissions/${id}/reject`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ notes: 'Rejected by admin' })
        })
        .then(res => res.json())
        .then(data => {
            if (data.success) {
                this.closest('td').innerHTML = '<span class="muted" style="font-size:0.72rem;color:#5a7060;">Rejected</span>';
                showToast('⛔ Submission rejected');
            }
        })
        .catch(() => showToast('❌ Failed to reject submission'));
    });
});

// ── TOAST ──
function showToast(msg) {
    const toast = document.getElementById('toast');
    if (!toast) return;
    document.getElementById('toastMsg').textContent = msg;
    toast.classList.add('show');
    setTimeout(() => toast.classList.remove('show'), 3000);
}