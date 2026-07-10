// ── FORM TOGGLE ──
function toggleForm() {
    const body = document.getElementById('formBody');
    const btn  = document.getElementById('formToggleBtn');
    body.classList.toggle('hidden');
    btn.textContent = body.classList.contains('hidden') ? 'Show ▼' : 'Hide ▲';
}

function resetForm() {
    document.getElementById('addForm').reset();
}

// ── DELETE ──
let pendingDeleteId = null;

document.querySelectorAll('.action-btn-delete').forEach(btn => {
    btn.addEventListener('click', function () {
        pendingDeleteId = this.dataset.productId;
        document.getElementById('deleteProductName').textContent = this.dataset.productName;
        document.getElementById('deleteModal').classList.add('open');
    });
});

document.getElementById('confirmDeleteBtn').addEventListener('click', function () {
    if (!pendingDeleteId) return;
    fetch(`/admin/products/${pendingDeleteId}`, { method: 'DELETE' })
    .then(res => res.json())
    .then(data => {
        if (data.success) {
            document.querySelector(`tr[data-product-id="${pendingDeleteId}"]`)?.remove();
            closeModal();
            showToast('🗑️ Product deleted');
            const rows = document.querySelectorAll('tbody tr').length;
            const countEl = document.querySelector('.table-count');
            if (countEl) countEl.textContent = rows + ' products';
        }
    })
    .catch(() => showToast('❌ Failed to delete'));
});

function closeModal() {
    document.getElementById('deleteModal').classList.remove('open');
    pendingDeleteId = null;
}

document.getElementById('deleteModal').addEventListener('click', function (e) {
    if (e.target === this) closeModal();
});

// ── TOAST ──
function showToast(msg) {
    const toast = document.getElementById('toast');
    document.getElementById('toastMsg').textContent = msg;
    toast.classList.add('show');
    setTimeout(() => toast.classList.remove('show'), 3000);
}