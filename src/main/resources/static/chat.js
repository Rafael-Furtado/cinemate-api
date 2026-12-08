"use strict";

const storageKey = "cinemate.chats.v1";
const endpoint = new URL("./chat", document.baseURI);
const uuid = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const reducedMotion = matchMedia("(prefers-reduced-motion: reduce)");
const graphemes = typeof Intl.Segmenter === "function" ? new Intl.Segmenter("pt-BR") : null;

const main = document.querySelector(".main");
const sidebar = document.querySelector("#sidebar");
const sidebarToggle = document.querySelector("#sidebar-toggle");
const backdrop = document.querySelector("#backdrop");
const newChatButton = document.querySelector("#new-chat");
const chatList = document.querySelector("#chat-list");
const chatScroll = document.querySelector("#chat-scroll");
const messages = document.querySelector("#messages");
const welcome = document.querySelector("#welcome");
const suggestions = document.querySelector("#suggestions");
const composer = document.querySelector("#composer");
const input = document.querySelector("#message");
const sendButton = document.querySelector("#send");
const feedback = document.querySelector("#feedback");
const feedbackText = document.querySelector("#feedback-text");
const retryHistory = document.querySelector("#retry-history");

const brandLogo = document.querySelector(".brand-icon .cinemate-logo");

function readSavedChats() {
    try {
        const saved = JSON.parse(localStorage.getItem(storageKey));
        if (Array.isArray(saved?.chats)) {
            return {
                activeId: saved.activeId,
                chats: saved.chats.filter(chat => chat && uuid.test(chat.id) && typeof chat.title === "string")
            };
        }
    } catch {
        // Continue em memória se o navegador bloquear o armazenamento local.
    }
    return { chats: [], activeId: null };
}

function makeChat({ id = null, title = "Conversa sem título" } = {}) {
    return { id, title, turns: id ? null : [], draft: "", loading: false, pending: "", error: "" };
}

const saved = readSavedChats();
const chats = saved.chats.map(makeChat);
let activeChat = chats.find(chat => chat.id === saved.activeId);

function saveChats() {
    try {
        localStorage.setItem(storageKey, JSON.stringify({
            activeId: activeChat.id,
            chats: chats.filter(chat => chat.id).map(({ id, title }) => ({ id, title }))
        }));
    } catch {
        // A sessão atual continua disponível em memória.
    }
}

function setSidebar(open, restoreFocus = false) {
    sidebar.classList.toggle("is-open", open);
    sidebarToggle.setAttribute("aria-expanded", String(open));
    sidebarToggle.setAttribute("aria-label", open ? "Fechar conversas" : "Abrir conversas");
    backdrop.hidden = !open;
    if (open) {
        newChatButton.focus();
    } else if (restoreFocus) {
        sidebarToggle.focus();
    }
}

function renderChatList() {
    const focusedIndex = Array.from(chatList.querySelectorAll("button")).indexOf(document.activeElement);
    const items = chats.map(chat => {
        const item = document.createElement("li");
        const button = document.createElement("button");
        const icon = document.createElement("span");
        const title = document.createElement("span");
        button.type = "button";
        button.className = "chat-item";
        button.title = chat.title;
        button.setAttribute("aria-current", chat === activeChat ? "true" : "false");
        icon.className = "icon icon-chat";
        icon.setAttribute("aria-hidden", "true");
        title.className = "chat-title";
        title.textContent = chat.title;
        button.append(icon, title);
        button.addEventListener("click", () => selectChat(chat, true));
        item.append(button);
        return item;
    });
    chatList.replaceChildren(...items);
    if (focusedIndex >= 0) {
        items[focusedIndex]?.firstElementChild.focus();
    }
}

function appendFormattedText(element, text) {
    // Respostas são dados. Crie apenas texto e os elementos de formatação permitidos.
    const tokens = /\[([^\]\n]+)\]\((https?:\/\/[^\s()]*(?:\([^\s()]*\)[^\s()]*)*)\)|(https?:\/\/[^\s<>"'\x60]+)|\*\*([^*\n]+)\*\*|\*([^*\n]+)\*/gi;
    let start = 0;

    for (const match of text.matchAll(tokens)) {
        element.append(text.slice(start, match.index));
        const [, label, markdownUrl, plainUrl, bold, italic] = match;
        if (markdownUrl || plainUrl) {
            let url = markdownUrl || plainUrl.replace(/[.,!?;:]+$/, "");
            if (plainUrl) {
                const balance = (url.match(/\(/g) || []).length - (url.match(/\)/g) || []).length;
                for (let excess = -balance; excess > 0 && url.endsWith(")"); excess--) {
                    url = url.slice(0, -1);
                }
            }
            const link = document.createElement("a");
            link.href = url;
            link.textContent = label || url;
            link.target = "_blank";
            link.rel = "noopener noreferrer";
            element.append(link);
            if (plainUrl) element.append(plainUrl.slice(url.length));
        } else {
            const emphasis = document.createElement(bold ? "strong" : "em");
            emphasis.textContent = bold || italic;
            element.append(emphasis);
        }
        start = match.index + match[0].length;
    }

    element.append(text.slice(start));
}

function makeMessage(text, assistant = false, pending = false) {
    const message = document.createElement("div");
    const content = document.createElement("div");
    message.className = assistant ? "message assistant" : "message user";
    content.className = "message-text";

    if (!assistant) {
        content.textContent = text;
        message.setAttribute("aria-label", "Você");
        message.append(content);
        return message;
    }

    const avatar = document.createElement("span");
    const body = document.createElement("div");
    const name = document.createElement("div");
    avatar.className = "assistant-avatar";
    avatar.append(brandLogo.cloneNode());
    body.className = "assistant-body";
    name.className = "assistant-name";
    name.textContent = "CineMate";
    if (pending) {
        const status = document.createElement("span");
        const dots = document.createElement("span");
        content.setAttribute("role", "status");
        status.className = "screen-reader-text";
        status.textContent = "Pensando na sua recomendação…";
        dots.className = "typing-dots";
        dots.setAttribute("aria-hidden", "true");
        dots.append(document.createElement("span"), document.createElement("span"), document.createElement("span"));
        content.append(status, dots);
    } else {
        appendFormattedText(content, text);
    }
    body.append(name, content);
    message.append(avatar, body);
    return message;
}

function revealReply(content) {
    if (reducedMotion.matches) return;

    const parts = [];
    let total = 0;
    const walker = document.createTreeWalker(content, NodeFilter.SHOW_TEXT);
    while (walker.nextNode()) {
        const node = walker.currentNode;
        if (!node.data) continue;
        const characters = graphemes
            ? Array.from(graphemes.segment(node.data), item => item.segment)
            : Array.from(node.data);
        parts.push({ node, characters });
        total += characters.length;
        node.data = "";
    }
    if (!total) return;

    const duration = Math.min(4800, Math.max(480, total * 9));
    const startedAt = performance.now();
    let revealed = 0;
    let partIndex = 0;
    let offset = 0;
    content.setAttribute("aria-busy", "true");

    function frame(now) {
        if (!content.isConnected) return;
        const goal = reducedMotion.matches ? total : Math.min(total, Math.ceil((now - startedAt) * total / duration));
        const followScroll = chatScroll.scrollHeight - chatScroll.clientHeight - chatScroll.scrollTop < 64;

        while (revealed < goal) {
            const { node, characters } = parts[partIndex];
            const count = Math.min(goal - revealed, characters.length - offset);
            node.appendData(characters.slice(offset, offset + count).join(""));
            revealed += count;
            offset += count;
            if (offset === characters.length) {
                partIndex++;
                offset = 0;
            }
        }
        if (followScroll) chatScroll.scrollTop = chatScroll.scrollHeight;
        if (revealed < total) {
            requestAnimationFrame(frame);
        } else {
            content.removeAttribute("aria-busy");
        }
    }

    requestAnimationFrame(frame);
}

function updateComposer() {
    input.style.height = "auto";
    input.style.height = `${input.scrollHeight}px`;
    sendButton.disabled = activeChat.loading || activeChat.turns === null ||
        Boolean(activeChat.pending) || !input.value.trim();
}

function renderChat(newTurn = null) {
    const chat = activeChat;
    const isWelcome = !chat.id && !chat.pending;
    main.classList.toggle("is-welcome", isWelcome);
    welcome.hidden = !isWelcome;
    suggestions.hidden = !isWelcome;

    const rendered = document.createDocumentFragment();
    let newReply;
    for (const turn of chat.turns ?? []) {
        const reply = makeMessage(turn.reply, true);
        rendered.append(makeMessage(turn.message), reply);
        if (turn === newTurn) newReply = reply.querySelector(".message-text");
    }
    if (chat.pending) {
        rendered.append(makeMessage(chat.pending), makeMessage("", true, true));
    }
    messages.replaceChildren(rendered);
    if (newReply) revealReply(newReply);
    chatScroll.scrollTop = chatScroll.scrollHeight;

    input.value = chat.draft;
    input.readOnly = Boolean(chat.pending);
    feedbackText.textContent = chat.loading ? "Carregando conversa…" : chat.error;
    feedback.hidden = !chat.loading && !chat.error;
    retryHistory.hidden = !chat.error || chat.turns !== null;
    updateComposer();
}

function selectChat(chat, focus = false) {
    activeChat = chat;
    setSidebar(false);
    renderChatList();
    renderChat();
    saveChats();

    if (chat.turns === null && !chat.loading) void loadHistory(chat);
    if (focus) input.focus();
}

function startChat(focus = false) {
    const chat = makeChat();
    chats.unshift(chat);
    selectChat(chat, focus);
}

function errorMessage(status) {
    const messagesByStatus = {
        400: "Envie uma mensagem de até 1500 caracteres.",
        404: "Esta conversa não foi encontrada.",
        429: "O Gemini atingiu o limite de solicitações. Tente novamente mais tarde.",
        502: "O Gemini não conseguiu responder. Tente novamente.",
        503: "O serviço de recomendação está indisponível. Confira se a chave do Gemini foi configurada no servidor."
    };
    return messagesByStatus[status] || "O servidor não conseguiu concluir a solicitação. Tente novamente.";
}

async function request(url, options) {
    let response;
    try {
        response = await fetch(url, options);
    } catch {
        throw new Error("Não foi possível conectar ao CineMate. Verifique se a API está rodando.");
    }

    if (!response.ok) {
        const fetchingHistory = options.method !== "POST";
        const message = fetchingHistory && response.status !== 404
            ? "Não foi possível carregar o histórico desta conversa."
            : errorMessage(response.status);
        throw new Error(message);
    }
    try {
        return await response.json();
    } catch {
        throw new Error("O CineMate retornou uma resposta inesperada.");
    }
}

async function loadHistory(chat) {
    chat.loading = true;
    chat.error = "";
    renderChat();

    try {
        const url = new URL(`${endpoint.pathname}/${encodeURIComponent(chat.id)}`, endpoint);
        const turns = await request(url, { cache: "no-store" });
        if (!Array.isArray(turns) || !turns.every(turn => turn &&
                typeof turn.message === "string" && typeof turn.reply === "string")) {
            throw new Error("O CineMate retornou um histórico inesperado.");
        }
        chat.turns = turns;
    } catch (error) {
        chat.error = error.message;
    } finally {
        chat.loading = false;
        if (activeChat === chat) renderChat();
    }
}

async function sendMessage(event) {
    event.preventDefault();
    const chat = activeChat;
    const message = input.value.trim();
    if (!message || chat.pending || chat.loading || chat.turns === null) return;
    if (message.length > 1500) {
        chat.error = errorMessage(400);
        renderChat();
        return;
    }

    chat.pending = message;
    chat.draft = "";
    chat.error = "";
    renderChat();

    let newTurn = null;
    try {
        const payload = { message };
        if (chat.id) payload.conversationId = chat.id;
        const result = await request(endpoint, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        if (!result || !uuid.test(result.conversationId) ||
                (chat.id && chat.id !== result.conversationId) || typeof result.reply !== "string") {
            throw new Error("O CineMate retornou uma resposta inesperada.");
        }

        if (!chat.id) {
            chat.id = result.conversationId;
            chat.title = message.replace(/\s+/g, " ");
            renderChatList();
        }
        newTurn = { message, reply: result.reply };
        chat.turns.push(newTurn);
        saveChats();
    } catch (error) {
        chat.error = error.message;
        chat.draft = message;
    } finally {
        chat.pending = "";
        if (activeChat === chat) renderChat(newTurn);
    }
}

newChatButton.addEventListener("click", () => startChat(true));
sidebarToggle.addEventListener("click", () => setSidebar(backdrop.hidden, !backdrop.hidden));
backdrop.addEventListener("click", () => setSidebar(false, true));
document.addEventListener("keydown", event => {
    if (event.key === "Escape" && !backdrop.hidden) setSidebar(false, true);
});
matchMedia("(max-width: 710px)").addEventListener("change", () => setSidebar(false));

composer.addEventListener("submit", sendMessage);
retryHistory.addEventListener("click", () => void loadHistory(activeChat));
input.addEventListener("input", () => {
    activeChat.draft = input.value;
    updateComposer();
});
input.addEventListener("keydown", event => {
    if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
        event.preventDefault();
        if (!sendButton.disabled) composer.requestSubmit();
    }
});
suggestions.addEventListener("click", event => {
    const button = event.target.closest("button[data-prompt]");
    if (!button) return;
    activeChat.draft = input.value = button.dataset.prompt;
    updateComposer();
    input.focus();
});

if (activeChat) {
    selectChat(activeChat);
} else {
    startChat();
}
