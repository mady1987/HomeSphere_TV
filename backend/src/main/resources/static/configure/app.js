(() => {
  const status = document.querySelector('#status');
  const form = document.querySelector('#keyForm');
  const input = document.querySelector('#apiKey');
  let sessionToken = '';
  const params = new URLSearchParams(location.hash.slice(1));
  const pairingId = params.get('pairingId');
  let qrToken = params.get('token');
  history.replaceState(null, '', location.pathname);
  const endpoint = `/api/v1/mobile/pairings/${encodeURIComponent(pairingId || '')}`;
  const auth = () => ({ Authorization: `Bearer ${sessionToken}` });
  async function request(url, options = {}) {
    const response = await fetch(url, { cache: 'no-store', credentials: 'omit', redirect: 'error', ...options });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.error || 'Request failed. Try again.');
    return data;
  }
  function show(data) {
    status.textContent = data.message || 'Pairing status updated.';
    if (data.state === 'WAITING_FOR_PHONE') form.hidden = false;
    else { form.hidden = true; input.value = ''; }
  }
  if (!pairingId || !qrToken) { status.textContent = 'This pairing link is incomplete. Start again from the TV.'; return; }
  let pollTimer;
  (async () => {
    try {
      const authResult = await request(`${endpoint}/redeem`, { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({token:qrToken}) });
      qrToken = '';
      sessionToken = authResult.sessionToken;
      show({state:'WAITING_FOR_PHONE', message:'Pairing authorized. Paste your Anthropic API key below.'});
      pollTimer=setInterval(async () => { if (!sessionToken) return; try { const current=await request(endpoint,{headers:auth()}); show(current); if(['CONNECTED','REJECTED','EXPIRED'].includes(current.state)){ clearInterval(pollTimer); sessionToken=''; } } catch (e) { status.textContent=e.message; sessionToken=''; form.hidden=true; clearInterval(pollTimer); } }, 2500);
    } catch (e) { qrToken = ''; status.textContent=e.message; }
  })();
  form.addEventListener('submit', async event => {
    event.preventDefault();
    const key = input.value.trim();
    if (!key || !sessionToken) return;
    const button = form.querySelector('button'); button.disabled = true; status.textContent='Checking the key with Claude…';
    try {
      show(await request(`${endpoint}/key`, {method:'POST',headers:{...auth(),'Content-Type':'application/json'},body:JSON.stringify({apiKey:key})}));
      input.value='';
    } catch (e) { status.textContent=e.message; }
    finally { button.disabled=false; }
  });
})();
