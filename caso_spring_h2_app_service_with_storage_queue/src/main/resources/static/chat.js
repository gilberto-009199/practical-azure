const form = document.getElementById('chat-form');
const list = document.getElementById('messages');
const connection = document.getElementById('connection');
const error = document.getElementById('error');
const shown = new Set();

form.elements.username.value = localStorage.getItem('chat-username') || '';

function show(item) {
    if (shown.has(item.id)) return;
    shown.add(item.id);
    const line = document.createElement('li');
    const author = document.createElement('strong');
    author.textContent = item.username;
    const time = document.createElement('time');
    time.textContent = new Date(item.createdAt).toLocaleTimeString('pt-BR');
    const text = document.createElement('p');
    text.textContent = item.message;
    line.append(author, time, text);
    list.append(line);
    list.scrollTop = list.scrollHeight;
}

async function loadHistory() {
    const response = await fetch('/api/messages');
    if (!response.ok) throw new Error('Não foi possível carregar o histórico.');
    (await response.json()).forEach(show);
}

function connect() {
    const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
    const socket = new WebSocket(`${protocol}//${location.host}/ws/chat`);
    socket.addEventListener('open', () => {
        connection.textContent = 'Conectado';
        // recupera o que chegou enquanto estava desconectado
        loadHistory().catch(failure => { error.textContent = failure.message; });
    });
    socket.addEventListener('message', event => show(JSON.parse(event.data)));
    socket.addEventListener('close', () => {
        connection.textContent = 'Desconectado. Reconectando...';
        setTimeout(connect, 3000);
    });
}

form.addEventListener('submit', async event => {
    event.preventDefault();
    const button = form.querySelector('button');
    button.disabled = true;
    error.textContent = '';
    try {
        const username = form.elements.username.value;
        const response = await fetch('/api/messages', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, message: form.elements.message.value })
        });
        if (!response.ok) {
            const body = await response.json().catch(() => ({}));
            throw new Error(body.message || 'Não foi possível enviar a mensagem.');
        }
        localStorage.setItem('chat-username', username);
        form.elements.message.value = '';
        form.elements.message.focus();
    } catch (failure) {
        error.textContent = failure.message;
    } finally {
        button.disabled = false;
    }
});

connect();
