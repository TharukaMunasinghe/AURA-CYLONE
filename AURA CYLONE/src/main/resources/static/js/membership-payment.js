// ── CARD NUMBER FORMATTING ──
const cardInput = document.getElementById('cardNumber');
if (cardInput) {
    cardInput.addEventListener('input', function () {
        let val = this.value.replace(/\D/g, '').substring(0, 16);
        this.value = val.replace(/(.{4})/g, '$1 ').trim();
    });
}

// ── PAY BUTTON LOADING STATE ──
const payBtn = document.getElementById('payBtn');
const paymentForm = document.getElementById('paymentForm');
if (paymentForm && payBtn) {
    paymentForm.addEventListener('submit', function () {
        payBtn.textContent = '⏳ Processing...';
        payBtn.disabled = true;
    });
}