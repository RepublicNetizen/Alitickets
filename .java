// script.js — Ali Tickets (with database integration)

// ================= STATE =================
let adminCount = 0;
const MAX_ADMINS = 5;
const DISCOUNT_PERCENT = 20;
const DISCOUNT_CREDIT_NUMBER = '+254 717 656 627';
const MPESA_PROMPT_NUMBER = '+254 726 053 404';

// 🔁 Backend URL — change this to your Render URL when deployed
const API = "http://localhost:5000";

// ================= DOM ELEMENTS =================
const ticketForm = document.getElementById('ticketForm');
const eventSelect = document.getElementById('eventSelect');
const ticketCount = document.getElementById('ticketCount');
const totalPriceEl = document.getElementById('totalPrice');
const paymentMessage = document.getElementById('paymentMessage');
const adminListEl = document.getElementById('adminList');
const adminCountEl = document.getElementById('adminCount');
const addAdminBtn = document.getElementById('addAdminBtn');
const adminNameInput = document.getElementById('adminName');
const reviewGrid = document.getElementById('reviewGrid');
const submitReviewBtn = document.getElementById('submitReviewBtn');
const reviewText = document.getElementById('reviewText');
const reviewName = document.getElementById('reviewName');
const updateContactsBtn = document.getElementById('updateContactsBtn');
const newTill = document.getElementById('newTill');
const newPaybill = document.getElementById('newPaybill');

// ================= PRICE CALCULATION =================
function updateTotalPrice() {
  const selectedOption = eventSelect.options[eventSelect.selectedIndex];
  const price = parseFloat(selectedOption.getAttribute('data-price')) || 0;
  const count = parseInt(ticketCount.value) || 1;
  const total = price * count;
  totalPriceEl.textContent = total.toLocaleString();
}

eventSelect.addEventListener('change', updateTotalPrice);
ticketCount.addEventListener('input', updateTotalPrice);
updateTotalPrice();

// ================= M-PESA PROMPT (simulated) =================
function showMpesaPrompt() {
  const promptDiv = document.createElement('div');
  promptDiv.style.cssText = `
    position: fixed;
    top: 20px;
    right: 20px;
    background: #28a745;
    color: white;
    padding: 20px 25px;
    border-radius: 12px;
    box-shadow: 0 8px 30px rgba(0,0,0,0.2);
    z-index: 9999;
    max-width: 350px;
    animation: slideIn 0.5s ease;
  `;
  promptDiv.innerHTML = `
    <div style="display: flex; align-items: center; gap: 12px;">
      <i class="fas fa-mobile-alt" style="font-size: 1.5rem;"></i>
      <div>
        <strong>M-Pesa Prompt Sent!</strong>
        <p style="margin: 4px 0 0; font-size: 0.9rem; opacity: 0.9;">
          Enter your M-Pesa PIN to complete payment to ${MPESA_PROMPT_NUMBER}
        </p>
      </div>
    </div>
  `;
  document.body.appendChild(promptDiv);
  setTimeout(() => {
    promptDiv.style.transition = 'opacity 0.5s';
    promptDiv.style.opacity = '0';
    setTimeout(() => promptDiv.remove(), 500);
  }, 5000);
}

// ================= REVIEWS (DB) =================
async function loadReviews() {
  try {
    const res = await fetch(`${API}/api/reviews`);
    const reviews = await res.json();
    reviewGrid.innerHTML = "";
    reviews.forEach(r => {
      const card = document.createElement('div');
      card.className = 'review-card';
      const stars = '★'.repeat(r.rating || 5);
      card.innerHTML = `
        <div style="color:#ffc107; font-size:1.1rem;">${stars}</div>
        <p>"${r.text}"</p>
        <span>- ${r.name}</span>
      `;
      reviewGrid.appendChild(card);
    });
  } catch (e) {
    console.warn("Could not load reviews (backend offline?)", e);
  }
}

submitReviewBtn.addEventListener('click', async function () {
  const text = reviewText.value.trim();
  const name = reviewName.value.trim();
  if (!text || !name) {
    alert("Please fill in both review and name.");
    return;
  }
  try {
    const res = await fetch(`${API}/api/reviews`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name, text, rating: 5 })
    });
    if (res.ok) {
      reviewText.value = "";
      reviewName.value = "";
      alert("Thanks for your review! 🎉");
      loadReviews();
    } else {
      alert("Failed to save review");
    }
  } catch (e) {
    alert("Backend unreachable — is your server running?");
  }
});

// ================= ADMINS (DB, max 5) =================
async function loadAdmins() {
  try {
    const res = await fetch(`${API}/api/admins`);
    const admins = await res.json();
    adminListEl.innerHTML = "";
    admins.forEach((a, i) => {
      const li = document.createElement('li');
      li.innerHTML = `<span><i class="fas fa-user"></i> ${a.name}</span><span>Admin ${i + 1}</span>`;
      adminListEl.appendChild(li);
    });
    adminCount = admins.length;
    adminCountEl.textContent = adminCount;
  } catch (e) {
    console.warn("Could not load admins", e);
  }
}

addAdminBtn.addEventListener('click', async function () {
  const name = adminNameInput.value.trim();
  if (!name) {
    alert("Please enter an admin name.");
    return;
  }
  try {
    const res = await fetch(`${API}/api/admins`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name })
    });
    const data = await res.json();
    if (!res.ok) {
      alert(data.message || "Failed to add admin");
      return;
    }
    adminNameInput.value = "";
    loadAdmins();
  } catch (e) {
    alert("Backend unreachable — is your server running?");
  }
});

// ================= BOOKING (DB) =================
ticketForm.addEventListener('submit', async function (e) {
  e.preventDefault();

  const fullName = document.getElementById('fullName').value.trim();
  const email = document.getElementById('email').value.trim();
  const event = eventSelect.value;
  const count = parseInt(ticketCount.value);
  const phone = document.getElementById('mpesaPhone').value.trim();

  if (!fullName || !email || !event || !count || !phone) {
    paymentMessage.className = 'payment-message error';
    paymentMessage.textContent = 'Please fill in all fields.';
    return;
  }

  const selectedOption = eventSelect.options[eventSelect.selectedIndex];
  const price = parseFloat(selectedOption.getAttribute('data-price'));
  const total = price * count;

  try {
    const res = await fetch(`${API}/api/bookings`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        full_name: fullName,
        email: email,
        event_name: event,
        ticket_count: count,
        phone: phone,
        total_amount: total
      })
    });

    const data = await res.json();
    if (!res.ok) {
      paymentMessage.className = 'payment-message error';
      paymentMessage.textContent = data.error || 'Booking failed';
      return;
    }

    paymentMessage.className = 'payment-message success';
    paymentMessage.innerHTML = `
      <i class="fas fa-check-circle"></i>
      Booking #${data.booking_id} saved. M-Pesa prompt sent to ${phone}.<br>
      <small>20% discount (KES ${data.discount.toLocaleString()}) credited to ${data.discount_credit_number} per ticket.</small>
    `;

    // Simulated M-Pesa modal
    showBookingModal(phone, data.final_amount, data.discount_credit_number);

    ticketForm.reset();
    updateTotalPrice();
  } catch (e) {
    paymentMessage.className = 'payment-message error';
    paymentMessage.textContent = 'Backend unreachable — is your server running?';
    console.error(e);
  }
});

function showBookingModal(phone, amount, creditNumber) {
  setTimeout(() => {
    const promptDiv = document.createElement('div');
    promptDiv.style.cssText = `
      position: fixed;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      background: white;
      padding: 30px;
      border-radius: 16px;
      box-shadow: 0 20px 60px rgba(0,0,0,0.3);
      z-index: 10000;
      text-align: center;
      max-width: 400px;
      border-top: 5px solid #28a745;
    `;
    promptDiv.innerHTML = `
      <i class="fas fa-mobile-alt" style="font-size: 3rem; color: #28a745;"></i>
      <h3 style="margin: 15px 0 10px; color: #1e3c72;">M-Pesa Payment</h3>
      <p style="color: #555; margin-bottom: 5px;">Amount: <strong>KES ${amount.toLocaleString()}</strong></p>
      <p style="color: #555; margin-bottom: 15px;">Pay to: <strong>${MPESA_PROMPT_NUMBER}</strong></p>
      <p style="color: #28a745; font-size: 0.9rem; margin-bottom: 20px;">Discount credited to ${creditNumber}</p>
      <button onclick="this.parentElement.remove()" style="
        background: #28a745;
        color: white;
        border: none;
        padding: 12px 30px;
        border-radius: 8px;
        font-size: 1rem;
        cursor: pointer;
        font-weight: 600;
      ">Enter M-Pesa PIN</button>
    `;
    document.body.appendChild(promptDiv);
  }, 1000);
}

// ================= SETTINGS / CONTACTS (DB) =================
async function loadSettings() {
  try {
    const res = await fetch(`${API}/api/settings`);
    const s = await res.json();

    const cards = document.querySelectorAll('.info-card');
    if (cards[0]) {
      cards[0].innerHTML = `
        <p><strong>Till Number:</strong> ${s.till_number}</p>
        <p><strong>Paybill:</strong> ${s.paybill}</p>
        <p><strong>Account Number:</strong> ${s.account_number}</p>
        <p><strong>Account Name:</strong> ${s.account_name}</p>
      `;
    }
    if (cards[1]) {
      cards[1].innerHTML = `
        <p><strong>M-Pesa Prompt:</strong> ${s.mpesa_prompt_number}</p>
        <p><strong>Discount Credit:</strong> ${s.discount_credit_number}</p>
      `;
    }

    // Update footer too
    const footerPayment = document.querySelector('.footer-content div:last-child');
    if (footerPayment) {
      footerPayment.innerHTML = `
        <h4>Payment</h4>
        <p>Till: ${s.till_number}</p>
        <p>Paybill: ${s.paybill}</p>
        <p>Acc: ${s.account_number}</p>
      `;
    }
  } catch (e) {
    console.warn("Settings load failed", e);
  }
}

updateContactsBtn.addEventListener('click', async function () {
  const till = newTill.value.trim();
  const paybill = newPaybill.value.trim();
  if (!till && !paybill) {
    alert("Please enter at least one value to update.");
    return;
  }

  const payload = {};
  if (till) payload.till_number = till;
  if (paybill) payload.paybill = paybill;

  try {
    const res = await fetch(`${API}/api/settings`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    if (res.ok) {
      newTill.value = "";
      newPaybill.value = "";
      alert("Contact details updated successfully!");
      loadSettings();
    } else {
      alert("Update failed");
    }
  } catch (e) {
    alert("Backend unreachable — is your server running?");
  }
});

// ================= SMOOTH SCROLL =================
document.querySelectorAll('a[href^="#"]').forEach(anchor => {
  anchor.addEventListener('click', function (e) {
    e.preventDefault();
    const target = document.querySelector(this.getAttribute('href'));
    if (target) target.scrollIntoView({ behavior: 'smooth' });
  });
});

// ================= ANIMATION CSS =================
const style = document.createElement('style');
style.textContent = `
  @keyframes slideIn {
    from { transform: translateX(100%); opacity: 0; }
    to { transform: translateX(0); opacity: 1; }
  }
`;
document.head.appendChild(style);

// ================= INIT ON LOAD =================
window.addEventListener('load', function () {
  loadReviews();
  loadAdmins();
  loadSettings();
  setTimeout(showMpesaPrompt, 1500);
});