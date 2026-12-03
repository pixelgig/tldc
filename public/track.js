const statusLine = document.getElementById('tracking-status');
const refresh = document.getElementById('tracking-refresh');
const language = document.getElementById('tracking-language');
const token = location.hash.slice(1);
const valid = /^[a-f0-9]{64}$/.test(token);
const labels = {
  booked: ['Booked', 'बुक किया'],
  picked_up: ['Picked up', 'कपड़े ले लिए गए'],
  in_process: ['Cleaning in progress', 'सफ़ाई जारी है'],
  ready: ['Ready', 'तैयार'],
  delivered: ['Delivered', 'डिलीवर किया गया'],
  cancelled: ['Cancelled', 'रद्द']
};
let lang = 0;
try { lang = Number(localStorage.getItem('tldc-storefront-lang') === 'hi'); } catch {}
let message = ['Open the private tracking link shared by the shop.', 'दुकान से मिला निजी ट्रैकिंग लिंक खोलें।'];

function render() {
  document.documentElement.lang = lang ? 'hi' : 'en';
  document.title = lang ? 'ऑर्डर की स्थिति | The Loyal Dryclean' : 'Order status | The Loyal Dryclean';
  document.getElementById('tracking-title').textContent = lang ? 'ऑर्डर की स्थिति' : 'Order status';
  document.getElementById('tracking-call').textContent = lang ? 'दुकान पर कॉल करें' : 'Call the shop';
  language.textContent = lang ? 'English' : 'हिन्दी';
  refresh.textContent = lang ? 'स्थिति फिर देखें' : 'Refresh status';
  statusLine.textContent = message[lang];
}

async function checkStatus() {
  refresh.disabled = true;
  message = ['Checking the latest status…', 'नई स्थिति देख रहे हैं…'];
  render();
  try {
    const response = await fetch('/tracking/status', {
      method: 'POST', headers: {'Content-Type': 'application/json'},
      credentials: 'omit', cache: 'no-store', body: JSON.stringify({token})
    });
    if (response.status === 404) {
      message = ['This link has expired or been replaced. Ask the shop for a new link.', 'यह लिंक अब काम नहीं करता। नया लिंक दुकान से माँगें।'];
    } else {
      if (!response.ok) throw new Error();
      const data = await response.json();
      if (!Object.hasOwn(labels, data.status)) throw new Error();
      message = labels[data.status];
    }
  } catch {
    message = ['Could not check the status. Try again or call the shop.', 'स्थिति नहीं देख पाए। फिर कोशिश करें या दुकान पर कॉल करें।'];
  } finally {
    refresh.disabled = false;
    render();
  }
}

language.hidden = false;
language.addEventListener('click', () => { lang = 1 - lang; render(); });
if (valid) {
  refresh.hidden = false;
  refresh.addEventListener('click', checkStatus);
  checkStatus();
} else {
  render();
}
