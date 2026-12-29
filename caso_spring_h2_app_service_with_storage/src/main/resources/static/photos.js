const form = document.getElementById('photo-form');
const grid = document.getElementById('photos');
const message = document.getElementById('message');
const empty = document.getElementById('empty');
const uploadTitle = document.getElementById('upload-title');
const modeButtons = document.querySelectorAll('.upload-mode');
let uploadMode = 'api';

modeButtons.forEach(button => button.addEventListener('click', () => {
    uploadMode = button.dataset.mode;
    modeButtons.forEach(item => item.setAttribute('aria-pressed', String(item === button)));
    uploadTitle.textContent = button.textContent;
    message.textContent = '';
}));

async function request(url, options) {
    const response = await fetch(url, options);
    if (!response.ok) {
        const body = await response.json().catch(() => ({}));
        throw new Error(body.message || 'Não foi possível concluir a operação.');
    }
    return response;
}

async function loadPhotos() {
    const photos = await (await request('/api/photos')).json();
    grid.replaceChildren();
    empty.hidden = photos.length !== 0;
    for (const photo of photos) {
        const card = document.createElement('article');
        card.className = 'photo';
        const image = document.createElement('img');
        image.src = `/api/photos/${photo.id}/content`;
        image.alt = photo.description;
        const description = document.createElement('p');
        description.textContent = photo.description;
        const date = document.createElement('p');
        date.textContent = new Date(photo.createdAt).toLocaleString('pt-BR');
        const actions = document.createElement('div');
        actions.className = 'actions';
        const view = document.createElement('a');
        view.href = image.src;
        view.target = '_blank';
        view.rel = 'noopener noreferrer';
        view.textContent = 'Visualizar';
        const remove = document.createElement('button');
        remove.type = 'button';
        remove.textContent = 'Excluir';
        remove.setAttribute('aria-label', `Excluir ${photo.description}`);
        remove.addEventListener('click', async () => {
            if (!confirm('Excluir esta foto?')) return;
            remove.disabled = true;
            try {
                await request(`/api/photos/${photo.id}`, { method: 'DELETE' });
                message.textContent = 'Foto excluída.';
                await loadPhotos();
            } catch (error) {
                message.textContent = error.message;
                remove.disabled = false;
            }
        });
        actions.append(view, remove);
        card.append(image, description, date, actions);
        grid.append(card);
    }
}

form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const button = form.querySelector('button');
    button.disabled = true;
    message.textContent = 'Enviando foto...';
    try {
        if (uploadMode === 'direct') {
            await uploadDirectly();
        } else {
            await request('/api/photos', { method: 'POST', body: new FormData(form) });
        }
        form.reset();
        message.textContent = 'Foto cadastrada.';
        await loadPhotos();
    } catch (error) {
        message.textContent = error.message;
    } finally {
        button.disabled = false;
    }
});

async function uploadDirectly() {
    const file = form.elements.file.files[0];
    if (file.size === 0 || file.size > 10 * 1024 * 1024) {
        throw new Error('A foto deve ter entre 1 byte e 10 MB.');
    }
    const response = await request('/api/photos/direct-uploads', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            description: form.elements.description.value,
            filename: file.name,
            size: file.size
        })
    });
    const ticket = await response.json();
    let upload;
    try {
        upload = await fetch(ticket.uploadUrl, {
            method: 'PUT',
            headers: {
                'x-ms-blob-type': 'BlockBlob',
                'x-ms-version': '2023-11-03',
                'Content-Type': file.name.toLowerCase().endsWith('.png') ? 'image/png' : 'image/jpeg',
                'If-None-Match': '*'
            },
            body: file
        });
    } catch {
        throw new Error('Falha ao enviar ao Azure. Verifique a conexão e o CORS do armazenamento.');
    }
    if (!upload.ok) {
        throw new Error(`O Azure recusou o upload (HTTP ${upload.status}).`);
    }
    await request(`/api/photos/direct-uploads/${ticket.uploadId}/complete`, { method: 'POST' });
}

loadPhotos().catch(error => { message.textContent = error.message; });
