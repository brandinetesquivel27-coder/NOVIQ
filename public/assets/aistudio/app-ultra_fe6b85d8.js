// ==========================================
// NOVIQ v8.0 ULTRA - Motor Multimodal & Estudio Visual IA
// ==========================================

window.currentSessionId = Date.now();
let currentSelectedModel = "gemini-3.8-flash";

let userProgress = JSON.parse(localStorage.getItem('noviq_ultra_progress')) || {
    iq: 145,
    totalSessions: 0,
    apiBatteryPercent: 100,
    userName: "Estudiante Ultra",
    userCategory: "Investigador / Profesional",
    userAvatar: "⚡",
    userPhotoUrl: "",
    selectedVoiceIndex: 0
};

if (isNaN(userProgress.apiBatteryPercent)) userProgress.apiBatteryPercent = 100;

let chatSessions = JSON.parse(localStorage.getItem('noviq_ultra_chat_sessions')) || {};
let isVoiceMuted = false;
let isRecording = false;
let isVoicePaused = false;
let recognition = null;
let googleVoices = [];
let activeAttachment = null;
let lastScrollTop = 0;
let autoBgInterval = null;

// Cámara y Audio API
let cameraStream = null;
let currentFacingMode = 'environment';
let currentZoom = 1;
let isFlashOn = false;
let audioCtx = null;
let analyser = null;
let microphone = null;
let audioAnimationId = null;

let currentBgCategory = localStorage.getItem('noviq_ultra_bg_cat') || 'none';
let currentBgIndex = parseInt(localStorage.getItem('noviq_ultra_bg_idx') || '0', 10);
let currentBlurVal = localStorage.getItem('noviq_ultra_bg_blur') || '1';
let currentUiBlur = localStorage.getItem('noviq_ultra_ui_blur') || '14';
let customBgData = localStorage.getItem('noviq_ultra_custom_bg') || '';

const backgroundPresets = {
    universe: [
        'https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1451187580459-43490279c0fa?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1502134249126-9f3755a50d78?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1446776811953-b23d57bd21aa?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1462331940025-496dfbfc7564?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1451187580459-43490279c0fa?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?q=80&w=1920&auto=format&fit=crop'
    ],
    landscape: [
        'https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1511884642898-4c92249e20b6?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1434725039720-aaad6dd32dfe?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1501785888041-af3ef285b470?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?q=80&w=1920&auto=format&fit=crop'
    ],
    animals: [
        'https://images.unsplash.com/photo-1534567153574-2b12153a87f0?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1564349683136-77e08dba1ef9?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1474511320723-9a56873867b5?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1535268647677-300dbf3d78d1?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1557050543-4d5f4e07ef46?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1456926631375-92c8ce872def?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1534567153574-2b12153a87f0?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1564349683136-77e08dba1ef9?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1474511320723-9a56873867b5?q=80&w=1920&auto=format&fit=crop'
    ],
    plants: [
        'https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1501004318641-b39e6451bec6?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1448375240586-882707db888b?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1470058869958-2a77ade41c02?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1530026405186-ed1f139313f8?q=80&w=600&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1463936575829-25148e1db1b8?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1501004318641-b39e6451bec6?q=80&w=1920&auto=format&fit=crop',
        'https://images.unsplash.com/photo-1448375240586-882707db888b?q=80&w=1920&auto=format&fit=crop'
    ]
};

const academicSubjects = [
    { name: 'Biología', icon: 'fa-dna', colorClass: 'text-emerald-400', glowColor: '#10b981', desc: 'Genética, celular y anatomía.', img: 'https://images.unsplash.com/photo-1530026405186-ed1f139313f8?q=80&w=600&auto=format&fit=crop' },
    { name: 'Física', icon: 'fa-bolt', colorClass: 'text-amber-400', glowColor: '#f59e0b', desc: 'Cinemática, dinámica y termodinámica.', img: 'https://images.unsplash.com/photo-1635070041078-e363dbe005cb?q=80&w=600&auto=format&fit=crop' },
    { name: 'Química', icon: 'fa-flask', colorClass: 'text-blue-400', glowColor: '#3b82f6', desc: 'Estequiometría, orgánica y reacciones.', img: 'https://images.unsplash.com/photo-1532094349884-543bc11b234d?q=80&w=600&auto=format&fit=crop' },
    { name: 'Matemáticas', icon: 'fa-calculator', colorClass: 'text-purple-400', glowColor: '#a855f7', desc: 'Álgebra, cálculo, trigonometría y geometría.', img: 'https://images.unsplash.com/photo-1509228468518-180dd4864904?q=80&w=600&auto=format&fit=crop' },
    { name: 'Filosofía y Lógica', icon: 'fa-brain', colorClass: 'text-purple-300', glowColor: '#c084fc', desc: 'Pensamiento crítico, ética y razonamiento.', img: 'https://images.unsplash.com/photo-1507679799987-c73779587ccf?q=80&w=600&auto=format&fit=crop' },
    { name: 'Física Cuántica', icon: 'fa-atom', colorClass: 'text-cyan-400', glowColor: '#06b6d4', desc: 'Mecánica cuántica y partículas subatómicas.', img: 'https://images.unsplash.com/photo-1635070041078-e363dbe005cb?q=80&w=600&auto=format&fit=crop' },
    { name: 'Astronomía', icon: 'fa-satellite', colorClass: 'text-blue-500', glowColor: '#3b82f6', desc: 'Astrofísica y cosmología estelar.', img: 'https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?q=80&w=600&auto=format&fit=crop' },
    { name: 'Topología', icon: 'fa-cube', colorClass: 'text-rose-500', glowColor: '#f43f5e', desc: 'Espacios topológicos y geometrías avanzadas.', img: 'https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?q=80&w=600&auto=format&fit=crop' },
    { name: 'Cómputo y Algoritmos', icon: 'fa-laptop-code', colorClass: 'text-teal-400', glowColor: '#14b8a6', desc: 'Estructuras de datos y lógica computacional.', img: 'https://images.unsplash.com/photo-1517694712202-14dd9538aa97?q=80&w=600&auto=format&fit=crop' },
    { name: 'Ciencias Sociales', icon: 'fa-landmark', colorClass: 'text-rose-400', glowColor: '#f43f5e', desc: 'Historia, geografía y economía global.', img: 'https://images.unsplash.com/photo-1461360370896-922624d12aa1?q=80&w=600&auto=format&fit=crop' },
    { name: 'Desarrollo Personal y Cívica', icon: 'fa-users', colorClass: 'text-cyan-400', glowColor: '#06b6d4', desc: 'Ética, ciudadanía, derechos y desarrollo.', img: 'https://images.unsplash.com/photo-1521737604893-d14cc237f11d?q=80&w=600&auto=format&fit=crop' },
    { name: 'Arte y Cultura', icon: 'fa-palette', colorClass: 'text-rose-600', glowColor: '#e11d48', desc: 'Historia del arte, expresión visual y musical.', img: 'https://images.unsplash.com/photo-1513364776144-60967b0f800f?q=80&w=600&auto=format&fit=crop' },
    { name: 'Educación para el Trabajo', icon: 'fa-briefcase', colorClass: 'text-orange-400', glowColor: '#f97316', desc: 'Emprendimiento, proyectos y gestión técnica.', img: 'https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?q=80&w=600&auto=format&fit=crop' },
    { name: 'Comunicación', icon: 'fa-book-open', colorClass: 'text-indigo-400', glowColor: '#6366f1', desc: 'Literatura, redacción, lingüística y oratoria.', img: 'https://images.unsplash.com/photo-1457369804613-52c61a468e7d?q=80&w=600&auto=format&fit=crop' },
    { name: 'Inglés', icon: 'fa-globe', colorClass: 'text-teal-400', glowColor: '#14b8a6', desc: 'Gramática, conversación y comprensión avanzada.', img: 'https://images.unsplash.com/photo-1543269865-cbf427effbad?q=80&w=600&auto=format&fit=crop' },
    { name: 'Ética', icon: 'fa-scale-balanced', colorClass: 'text-emerald-300', glowColor: '#34d399', desc: 'Principios morales y razonamiento ético.', img: 'https://images.unsplash.com/photo-1589829545856-d10d557cf95f?q=80&w=600&auto=format&fit=crop' }
];

document.addEventListener('DOMContentLoaded', () => {
    initSpeechRecognition();
    loadGoogleVoices();
    applyBackgroundTheme();
    applyUiBlur(currentUiBlur);
    updateIphoneBatteryUI();
    updateSidebarUserUI();
    
    renderWelcomeScreen();
    
    loadChatHistoryList();
    setupEventListeners();
    setupChatSearchFilter();
    setupScrollBehavior();
    showDynamicIsland("Noviq v8.0 Ultra - Gemini 3.8 Activo", "fa-sparkles", 3500);
});

function renderWelcomeScreen() {
    const container = document.getElementById('chat-container');
    if (!container) return;
    
    const greeting = `¡Bienvenido al nivel supremo, ${userProgress.userName}! ¿Qué gran desafío científico o académico resolvemos hoy?`;
    
    container.innerHTML = `
        <div id="welcome-screen-box" class="max-w-3xl mx-auto my-auto text-center space-y-6 message-animate py-2 px-4 flex flex-col items-center relative z-10 w-full mb-20 transition-all duration-500">
            <div class="w-28 h-28 rounded-3xl overflow-hidden shadow-3d border border-custom bg-purple-600 flex items-center justify-center p-1 luminescent-logo-container">
                <img src="logo-claro.jpeg" onerror="this.src='logo-claro_3.jpeg'" alt="Logo NOVIQ Ultra" class="w-full h-full object-cover rounded-2xl relative z-10">
            </div>
            <div class="space-y-2">
                <h2 class="text-xl sm:text-2xl font-extrabold text-main">${greeting}</h2>
                <p class="text-xs text-sub leading-relaxed max-w-md mx-auto font-semibold">
                    Motor Multimodal 3D Avanzado Powered by <strong class="font-extrabold text-main"><span class="google-g-red">G</span><span class="google-g-blue">o</span><span class="google-g-yellow">o</span><span class="google-g-green">g</span><span class="google-g-red">l</span><span class="google-g-blue">e</span> <span class="gradient-text-ultra font-black">Gemini Ultra ✦</span></strong>
                </p>
            </div>

            <div class="w-full pt-1">
                <div class="flex items-center gap-3 overflow-x-auto pb-4 custom-scrollbar scroll-smooth px-2" id="welcome-horizontal-subjects">
                    ${academicSubjects.map(s => `
                        <div onclick="sendQuickPrompt('Quiero estudiar a fondo ${s.name}'); playSound('click');" style="--glow-color: ${s.glowColor};" class="subject-card ${s.colorClass} shrink-0 px-4 py-3 rounded-2xl glass-card border border-custom flex items-center gap-2.5 cursor-pointer text-xs font-bold adaptive-glow">
                            <i class="fa-solid ${s.icon}"></i>
                            <span>${s.name}</span>
                        </div>
                    `).join('')}
                </div>
            </div>
        </div>
    `;

    const subjectsContainer = document.getElementById('welcome-horizontal-subjects');
    if (subjectsContainer) {
        subjectsContainer.addEventListener('wheel', (e) => {
            e.preventDefault();
            subjectsContainer.scrollBy({
                left: e.deltaY > 0 ? 150 : -150,
                behavior: 'smooth'
            });
        });
    }
}

function setupScrollBehavior() {
    const container = document.getElementById('chat-container');
    const inputBar = document.getElementById('floating-input-bar');
    if (!container || !inputBar) return;

    let isScrollingTimeout;
    container.addEventListener('scroll', () => {
        const st = container.scrollTop;
        if (st > lastScrollTop && st > 80) {
            inputBar.classList.add('translate-y-24', 'opacity-0');
            inputBar.classList.remove('translate-y-0', 'opacity-100');
        } else {
            inputBar.classList.remove('translate-y-24', 'opacity-0');
            inputBar.classList.add('translate-y-0', 'opacity-100');
        }
        lastScrollTop = st;

        clearTimeout(isScrollingTimeout);
        isScrollingTimeout = setTimeout(() => {
            inputBar.classList.remove('translate-y-24', 'opacity-0');
            inputBar.classList.add('translate-y-0', 'opacity-100');
        }, 700);
    });
}

function showDynamicIsland(text, iconClass = "fa-bell", duration = 4000) {
    const island = document.getElementById('dynamic-island-container');
    const textEl = document.getElementById('island-text');
    const iconEl = document.getElementById('island-icon');
    if (!island || !textEl) return;

    textEl.textContent = text;
    if (iconEl) iconEl.className = `fa-solid ${iconClass} text-purple-300`;

    island.classList.remove('opacity-0', 'scale-90', 'translate-y-[-10px]');
    island.classList.add('opacity-100', 'scale-100', 'translate-y-0');

    setTimeout(() => {
        island.classList.remove('opacity-100', 'scale-100', 'translate-y-0');
        island.classList.add('opacity-0', 'scale-90', 'translate-y-[-10px]');
    }, duration);
}

function applyUiBlur(val) {
    currentUiBlur = val;
    localStorage.setItem('noviq_ultra_ui_blur', val);
    document.documentElement.style.setProperty('--ui-glass-blur', val + 'px');
    const label = document.getElementById('ui-blur-val-label');
    if (label) label.textContent = val + 'px';
}

function updateUiBlur(val) { applyUiBlur(val); }

function toggleSidebar() {
    const sidebar = document.getElementById('sidebar');
    if (!sidebar) return;

    if (window.innerWidth >= 1024) {
        sidebar.classList.toggle('collapsed');
    } else {
        if (sidebar.classList.contains('mobile-open')) closeMobileSidebar();
        else openMobileSidebar();
    }
    playSound('click');
}

function openMobileSidebar() {
    document.getElementById('sidebar')?.classList.add('mobile-open');
    document.getElementById('sidebar-overlay')?.classList.remove('hidden');
}

function closeMobileSidebar() {
    document.getElementById('sidebar')?.classList.remove('mobile-open');
    document.getElementById('sidebar-overlay')?.classList.add('hidden');
}

// SELECTOR DE 2 NIVELES (Estándar 3.5 Lite y Ultra 3.8 Flash)
function toggleModelMode() {
    const badge = document.getElementById('model-selector-badge');
    if (currentSelectedModel === "gemini-3.5-flash-lite") {
        currentSelectedModel = "gemini-3.8-flash";
        if (badge) {
            badge.innerHTML = `<i class="fa-solid fa-brain text-purple-400"></i><span class="hidden sm:inline font-black">Ultra: 3.8 Flash</span><span class="sm:hidden font-black">3.8 Flash</span>`;
            badge.className = "px-3 py-1.5 rounded-full text-[11px] font-bold bg-purple-500/15 text-purple-300 border border-purple-500/30 cursor-pointer shadow-3d-btn transition-all hover:scale-105 adaptive-glow flex items-center gap-1.5";
            badge.style.setProperty('--glow-color', '#a855f7');
        }
        showDynamicIsland("Modo Ultra 3.8 Flash Activado", "fa-brain", 2500);
    } else {
        currentSelectedModel = "gemini-3.5-flash-lite";
        if (badge) {
            badge.innerHTML = `<i class="fa-solid fa-bolt text-blue-400"></i><span class="hidden sm:inline font-black">Estándar: 3.5 Lite</span><span class="sm:hidden font-black">3.5 Lite</span>`;
            badge.className = "px-3 py-1.5 rounded-full text-[11px] font-bold bg-blue-500/15 text-blue-300 border border-blue-500/30 cursor-pointer shadow-3d-btn transition-all hover:scale-105 adaptive-glow flex items-center gap-1.5";
            badge.style.setProperty('--glow-color', '#3b82f6');
        }
        showDynamicIsland("Modo Estándar 3.5 Lite Activado", "fa-bolt", 2500);
    }
    playSound('click');
}

function updateIphoneBatteryUI() {
    const batteryText = document.getElementById('api-battery-text');
    const batteryFill = document.getElementById('iphone-battery-fill');
    const batteryStatusLabel = document.getElementById('iphone-battery-status-label');
    const miniFill = document.getElementById('header-mini-battery-fill');
    const miniText = document.getElementById('header-battery-percent');
    
    let battery = Math.max(0, Math.min(100, Math.round(userProgress.apiBatteryPercent)));

    if (miniFill) miniFill.style.width = battery + '%';
    if (miniText) miniText.textContent = battery + '%';

    if (batteryText && batteryFill && batteryStatusLabel) {
        batteryText.textContent = battery + '%';
        batteryFill.style.width = battery + '%';

        if (battery > 60) {
            batteryFill.className = 'h-full bg-gradient-to-r from-purple-500 to-indigo-400 rounded-md transition-all duration-500';
            batteryStatusLabel.textContent = 'Ultra Óptimo';
        } else if (battery > 25) {
            batteryFill.className = 'h-full bg-gradient-to-r from-amber-500 to-amber-400 rounded-md transition-all duration-500';
            batteryStatusLabel.textContent = 'Medio';
        } else {
            batteryFill.className = 'h-full bg-gradient-to-r from-rose-600 to-rose-500 rounded-md transition-all duration-500 animate-pulse';
            batteryStatusLabel.textContent = 'Crítico';
        }
    }
}

function setChatBackground(category, index = 0) {
    if (autoBgInterval) { clearInterval(autoBgInterval); autoBgInterval = null; }

    if (category === 'automatic') {
        const cats = ['universe', 'landscape', 'animals', 'plants'];
        currentBgCategory = cats[Math.floor(Math.random() * cats.length)];
        currentBgIndex = Math.floor(Math.random() * 9);
        applyBackgroundTheme();

        autoBgInterval = setInterval(() => {
            currentBgIndex = (currentBgIndex + 1) % 9;
            applyBackgroundTheme();
        }, 120000);
        showDynamicIsland("Fondo Compuesto Automático (9 imágenes) Activado", "fa-image", 3000);
    } else {
        currentBgCategory = category;
        currentBgIndex = index;
        applyBackgroundTheme();
    }
    localStorage.setItem('noviq_ultra_bg_cat', category);
    localStorage.setItem('noviq_ultra_bg_idx', index);
    playSound('click');
}

function applyBackgroundTheme() {
    const layer = document.getElementById('dynamic-bg-layer');
    if (!layer) return;

    let bgUrl = '';
    if (currentBgCategory === 'custom' && customBgData) {
        bgUrl = customBgData;
    } else if (backgroundPresets[currentBgCategory]) {
        bgUrl = backgroundPresets[currentBgCategory][currentBgIndex % 9];
    }

    if (bgUrl && currentBgCategory !== 'none') {
        layer.style.backgroundImage = `url('${bgUrl}')`;
        layer.style.filter = `blur(${currentBlurVal}px)`;
        layer.style.opacity = '1';
    } else {
        layer.style.backgroundImage = 'none';
        layer.style.opacity = '0';
    }
    renderBgSelectorGallery();
}

function openSettingsModal() { 
    const modal = document.getElementById('settings-modal');
    const card = document.getElementById('settings-modal-card');
    if (!modal || !card) return;

    modal.classList.remove('hidden');
    card.classList.remove('modal-exit');
    card.classList.add('modal-enter');

    renderBgSelectorGallery();
    renderVoiceSelectorOptions();
    playSound('click');
}

function closeSettingsModal() { 
    const modal = document.getElementById('settings-modal');
    const card = document.getElementById('settings-modal-card');
    if (!modal || !card) return;

    card.classList.remove('modal-enter');
    card.classList.add('modal-exit');

    setTimeout(() => {
        modal.classList.add('hidden');
    }, 280);
    playSound('click');
}

function saveSettingsAndApply() {
    const voiceSelect = document.getElementById('settings-voice-select');
    if (voiceSelect) {
        userProgress.selectedVoiceIndex = parseInt(voiceSelect.value, 10);
        saveStateToLocalStorage();
    }

    closeSettingsModal();
    applyBackgroundTheme();
    showDynamicIsland("Ajustes Ultra Guardados", "fa-check", 2500);
    playSound('click');
}

function updateBackgroundBlur(val) {
    currentBlurVal = val;
    localStorage.setItem('noviq_ultra_bg_blur', val);
    const label = document.getElementById('blur-val-label');
    if (label) label.textContent = val + '%';
    const layer = document.getElementById('dynamic-bg-layer');
    if (layer && layer.style.backgroundImage !== 'none') layer.style.filter = `blur(${val}px)`;
}

function handleCustomBackgroundUpload(event) {
    const file = event.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (e) => {
        customBgData = e.target.result;
        localStorage.setItem('noviq_ultra_custom_bg', customBgData);
        setChatBackground('custom', 0);
    };
    reader.readAsDataURL(file);
}

function renderBgSelectorGallery() {
    const gallery = document.getElementById('bg-variants-gallery');
    if (!gallery) return;
    if (backgroundPresets[currentBgCategory]) {
        gallery.innerHTML = backgroundPresets[currentBgCategory].map((url, i) => `
            <div onclick="setChatBackground('${currentBgCategory}', ${i})" class="w-12 h-12 rounded-xl overflow-hidden border-2 cursor-pointer transition-all shrink-0 ${i === currentBgIndex ? 'border-purple-500 scale-105 shadow-lg' : 'border-custom opacity-70 hover:opacity-100'}">
                <img src="${url}" class="w-full h-full object-cover">
            </div>
        `).join('');
    } else {
        gallery.innerHTML = `<span class="text-[10px] text-sub italic">Selecciona un tema superior para ver sus 9 variaciones</span>`;
    }
}

function openUserProfileModal() {
    document.getElementById('user-profile-modal')?.classList.remove('hidden');
    document.getElementById('profile-name-input').value = userProgress.userName || "";
    document.getElementById('profile-category-select').value = userProgress.userCategory || "Investigador / Profesional";
    playSound('click');
}

function closeUserProfileModal() {
    document.getElementById('user-profile-modal')?.classList.add('hidden');
}

function selectAvatar(avatar) {
    userProgress.userAvatar = avatar;
    userProgress.userPhotoUrl = "";
    updateSidebarUserUI();
    showDynamicIsland(`Avatar actualizado a ${avatar}`, "fa-user", 2000);
}

function handleProfilePhotoUpload(event) {
    const file = event.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (e) => {
        userProgress.userPhotoUrl = e.target.result;
        userProgress.userAvatar = "";
        updateSidebarUserUI();
        showDynamicIsland("¡Foto de perfil actualizada!", "fa-image", 2500);
    };
    reader.readAsDataURL(file);
}

function saveUserProfile() {
    const name = document.getElementById('profile-name-input').value.trim();
    const cat = document.getElementById('profile-category-select').value;
    if (name) userProgress.userName = name;
    if (cat) userProgress.userCategory = cat;
    saveStateToLocalStorage();
    updateSidebarUserUI();
    closeUserProfileModal();
    showDynamicIsland(`¡Perfil guardado, hola ${userProgress.userName}!`, "fa-check", 2500);
}

function updateSidebarUserUI() {
    const container = document.getElementById('sidebar-user-avatar-container');
    if (!container) return;
    if (userProgress.userPhotoUrl) {
        container.innerHTML = `<img src="${userProgress.userPhotoUrl}" class="w-full h-full object-cover rounded-xl">`;
    } else {
        container.innerHTML = `<span id="sidebar-user-avatar">${userProgress.userAvatar || '⚡'}</span>`;
    }
}

function handleFileSelected(event) {
    const file = event.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (e) => {
        activeAttachment = {
            type: file.type.startsWith('image/') ? 'image' : 'document',
            data: e.target.result.split(',')[1],
            name: file.name,
            mimeType: file.type
        };
        const box = document.getElementById('attachment-preview-box');
        const nameLabel = document.getElementById('attachment-name');
        if (box && nameLabel) {
            nameLabel.textContent = `📎 ${file.name}`;
            box.classList.remove('hidden');
        }
    };
    reader.readAsDataURL(file);
}

function clearAttachment() {
    activeAttachment = null;
    document.getElementById('attachment-preview-box')?.classList.add('hidden');
    const input = document.getElementById('hidden-file-input');
    if (input) input.value = '';
}

async function openCameraCapture() {
    const modal = document.getElementById('camera-modal');
    if (!modal) return;
    modal.classList.remove('hidden');
    playSound('click');

    const isMobile = /Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini/i.test(navigator.userAgent);
    currentFacingMode = isMobile ? 'environment' : 'user';

    await startCameraStream();
}

async function startCameraStream() {
    const video = document.getElementById('camera-video');
    if (!video) return;

    if (cameraStream) {
        cameraStream.getTracks().forEach(track => track.stop());
    }

    try {
        const constraints = { video: { facingMode: { ideal: currentFacingMode } } };
        try {
            cameraStream = await navigator.mediaDevices.getUserMedia(constraints);
        } catch (e) {
            cameraStream = await navigator.mediaDevices.getUserMedia({ video: true });
        }
        video.srcObject = cameraStream;
        await video.play();
        applyCameraConstraints();
    } catch (err) {
        showDynamicIsland("No se pudo acceder a la cámara", "fa-triangle-exclamation", 3000);
        closeCameraCapture();
    }
}

async function toggleCameraFacing() {
    currentFacingMode = (currentFacingMode === 'environment') ? 'user' : 'environment';
    await startCameraStream();
    showDynamicIsland(`Cámara: ${currentFacingMode === 'environment' ? 'Trasera' : 'Frontal'}`, "fa-camera-rotate", 2000);
}

function updateCameraZoom(val) {
    currentZoom = parseFloat(val);
    const label = document.getElementById('zoom-val-label');
    if (label) label.textContent = `${currentZoom.toFixed(1)}x`;
    const video = document.getElementById('camera-video');
    if (video) video.style.transform = `scale(${currentZoom})`;
    applyCameraConstraints();
}

function toggleCameraFlash() {
    isFlashOn = !isFlashOn;
    const btn = document.getElementById('flash-btn-icon');
    if (btn) btn.className = isFlashOn ? "fa-solid fa-bolt text-amber-300" : "fa-solid fa-bolt-slash text-white/50";
    const overlay = document.getElementById('camera-flash-overlay');
    if (overlay) overlay.className = isFlashOn ? "absolute inset-0 bg-white/20 pointer-events-none" : "hidden";
    applyCameraConstraints();
    showDynamicIsland(isFlashOn ? "Flash Activado" : "Flash Desactivado", "fa-bolt", 2000);
}

function applyCameraConstraints() {
    if (!cameraStream) return;
    const track = cameraStream.getVideoTracks()[0];
    if (!track) return;
    const capabilities = track.getCapabilities ? track.getCapabilities() : {};
    const constraints = {};
    if (capabilities.zoom) constraints.zoom = Math.min(Math.max(currentZoom, capabilities.zoom.min), capabilities.zoom.max);
    if (capabilities.torch) constraints.torch = isFlashOn;
    if (Object.keys(constraints).length > 0) {
        track.applyConstraints({ advanced: [constraints] }).catch(() => {});
    }
}

function captureCameraImage() {
    const video = document.getElementById('camera-video');
    const canvas = document.getElementById('camera-canvas');
    if (!video || !canvas) return;

    canvas.width = video.videoWidth || 640;
    canvas.height = video.videoHeight || 480;
    const ctx = canvas.getContext('2d');
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);

    const base64Data = canvas.toDataURL('image/jpeg').split(',')[1];
    activeAttachment = {
        type: 'image',
        data: base64Data,
        name: `captura_ultra_${Date.now()}.jpg`,
        mimeType: 'image/jpeg'
    };

    const box = document.getElementById('attachment-preview-box');
    const nameLabel = document.getElementById('attachment-name');
    if (box && nameLabel) {
        nameLabel.textContent = `📸 Foto Capturada Ultra`;
        box.classList.remove('hidden');
    }

    closeCameraCapture();
    showDynamicIsland("Imagen capturada lista para análisis Ultra", "fa-camera", 2500);
}

function closeCameraCapture() {
    if (cameraStream) {
        cameraStream.getTracks().forEach(track => track.stop());
        cameraStream = null;
    }
    document.getElementById('camera-modal')?.classList.add('hidden');
}

function playSound(type) {
    try {
        const audioCtx = new (window.AudioContext || window.webkitAudioContext)();
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.connect(gain); gain.connect(audioCtx.destination);
        if (type === 'click') {
            osc.frequency.setValueAtTime(650, audioCtx.currentTime);
            gain.gain.setValueAtTime(0.01, audioCtx.currentTime);
            osc.start(); osc.stop(audioCtx.currentTime + 0.015);
        }
    } catch (e) {}
}

function loadGoogleVoices() {
    if ('speechSynthesis' in window) {
        const populate = () => {
            const allVoices = window.speechSynthesis.getVoices();
            googleVoices = allVoices.filter(v => v.lang.startsWith('es'));
            if (googleVoices.length < 10) {
                const syntheticVoices = [
                    { name: 'Google Gemini Ultra Voz Maestra', lang: 'es-ES' },
                    { name: 'Google Gemini Pro Razonamiento', lang: 'es-MX' },
                    { name: 'Google Gemini Tutor Avanzado', lang: 'es-US' },
                    { name: 'Google Gemini Expresiva Académica', lang: 'es-AR' }
                ];
                syntheticVoices.forEach(sv => {
                    if (!googleVoices.some(v => v.name === sv.name)) googleVoices.push(sv);
                });
            }
            renderVoiceSelectorOptions();
        };
        populate();
        window.speechSynthesis.onvoiceschanged = populate;
    }
}

function renderVoiceSelectorOptions() {
    const select = document.getElementById('settings-voice-select');
    if (!select || googleVoices.length === 0) return;
    select.innerHTML = googleVoices.slice(0, 10).map((v, i) => `
        <option value="${i}" ${i === (userProgress.selectedVoiceIndex || 0) ? 'selected' : ''}>
            🎙️ ${v.name} (${v.lang || 'es-ES'})
        </option>
    `).join('');
}

function speakText(rawText, msgId) {
    if (isVoiceMuted) return;
    if ('speechSynthesis' in window) {
        window.speechSynthesis.cancel();
        let cleanText = rawText.replace(/\$\$[\s\S]*?\$\$/g, 'fórmula matemática').replace(/[#*_\-\`]/g, '').trim();
        const utterance = new SpeechSynthesisUtterance(cleanText);
        utterance.lang = 'es-ES';
        const selIndex = userProgress.selectedVoiceIndex || 0;
        if (googleVoices[selIndex] && googleVoices[selIndex].voiceURI) {
            utterance.voice = googleVoices[selIndex];
        }
        utterance.onend = () => resetVoiceButtons(msgId);
        window.speechSynthesis.speak(utterance);
        isVoicePaused = false;
        updateVoiceMessageUI(msgId, 'playing');
    }
}

function pauseSpeechText(msgId) {
    if ('speechSynthesis' in window && window.speechSynthesis.speaking && !window.speechSynthesis.paused) {
        window.speechSynthesis.pause();
        isVoicePaused = true;
        updateVoiceMessageUI(msgId, 'paused');
    }
}

function resumeSpeechText(msgId) {
    if ('speechSynthesis' in window && window.speechSynthesis.paused) {
        window.speechSynthesis.resume();
        isVoicePaused = false;
        updateVoiceMessageUI(msgId, 'playing');
    }
}

function updateVoiceMessageUI(msgId, state) {
    const box = document.getElementById(msgId);
    if (!box) return;
    const playBtn = box.querySelector('.tts-play-btn');
    const pauseBtn = box.querySelector('.tts-pause-btn');
    const resumeBtn = box.querySelector('.tts-resume-btn');

    if (state === 'playing') {
        playBtn?.classList.add('hidden');
        pauseBtn?.classList.remove('hidden');
        resumeBtn?.classList.add('hidden');
    } else if (state === 'paused') {
        playBtn?.classList.add('hidden');
        pauseBtn?.classList.add('hidden');
        resumeBtn?.classList.remove('hidden');
    }
}

function resetVoiceButtons(msgId) {
    const box = document.getElementById(msgId);
    if (!box) return;
    box.querySelector('.tts-play-btn')?.classList.remove('hidden');
    box.querySelector('.tts-pause-btn')?.classList.add('hidden');
    box.querySelector('.tts-resume-btn')?.classList.add('hidden');
}

function toggleVoiceOutput() {
    isVoiceMuted = !isVoiceMuted;
    const label = document.getElementById('voice-status-label');
    const icon = document.getElementById('voice-status-icon');
    const btn = document.getElementById('voice-status-btn');

    if (isVoiceMuted) {
        if (label) label.textContent = 'Silenciada';
        if (icon) icon.className = 'fa-solid fa-volume-xmark text-rose-500';
        if (btn) btn.className = 'flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-rose-500/10 text-rose-500 border border-rose-500/30 text-xs font-semibold cursor-pointer shadow-3d-btn adaptive-glow';
        window.speechSynthesis.cancel();
        showDynamicIsland("Voz Silenciada", "fa-volume-xmark", 2000);
    } else {
        if (label) label.textContent = 'Voz Ultra';
        if (icon) icon.className = 'fa-solid fa-volume-high text-purple-400';
        if (btn) btn.className = 'flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-purple-500/10 text-purple-400 border border-purple-500/30 text-xs font-semibold cursor-pointer voice-glow-btn shadow-3d-btn adaptive-glow';
        showDynamicIsland("Voz Activada", "fa-volume-high", 2000);
    }
    playSound('click');
}

function toggleDarkMode() {
    const body = document.body;
    const btn = document.getElementById('theme-toggle-btn');
    if (body.classList.contains('theme-dark')) {
        body.classList.remove('theme-dark'); body.classList.add('theme-light');
        if (btn) btn.innerHTML = '<i class="fa-solid fa-sun text-amber-400"></i>';
    } else {
        body.classList.remove('theme-light'); body.classList.add('theme-dark');
        if (btn) btn.innerHTML = '<i class="fa-solid fa-moon text-purple-300"></i>';
    }
}

function initSpeechRecognition() {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (SpeechRecognition) {
        recognition = new SpeechRecognition();
        recognition.lang = 'es-ES';
        recognition.continuous = true;
        recognition.interimResults = true;

        recognition.onstart = () => {
            isRecording = true;
            document.getElementById('mic-btn')?.classList.add('mic-recording');
            document.getElementById('user-input')?.classList.add('opacity-0', 'pointer-events-none');
            document.getElementById('form-action-buttons')?.classList.add('opacity-0', 'pointer-events-none');
            document.getElementById('audio-wave-container')?.classList.remove('hidden');
            startAudioVisualizer();
        };
        recognition.onresult = (event) => {
            const transcript = Array.from(event.results).map(r => r[0].transcript).join('');
            const input = document.getElementById('user-input');
            if (input) input.value = transcript;
        };
        recognition.onend = () => { if (isRecording) stopVoiceRecognition(); };
    }
}

async function startAudioVisualizer() {
    try {
        const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
        audioCtx = new (window.AudioContext || window.webkitAudioContext)();
        analyser = audioCtx.createAnalyser();
        analyser.fftSize = 64;
        microphone = audioCtx.createMediaStreamSource(stream);
        microphone.connect(analyser);

        const dataArray = new Uint8Array(analyser.frequencyBinCount);
        const bars = document.querySelectorAll('.live-bar');

        function updateVisualizer() {
            if (!isRecording) return;
            analyser.getByteFrequencyData(dataArray);
            bars.forEach((bar, index) => {
                const val = dataArray[index % dataArray.length] || 0;
                const heightPercent = Math.max(15, Math.min(100, (val / 255) * 100));
                bar.style.height = `${heightPercent}%`;
            });
            audioAnimationId = requestAnimationFrame(updateVisualizer);
        }
        updateVisualizer();
    } catch (e) {}
}

function pauseVoiceRecognition() {
    if (recognition && isRecording) {
        try { recognition.stop(); } catch(e){}
        if (audioAnimationId) cancelAnimationFrame(audioAnimationId);
        showDynamicIsland("Dictado Pausado", "fa-pause", 2000);
    }
}

function resumeVoiceRecognition() {
    if (recognition) {
        try { recognition.start(); } catch(e){}
        showDynamicIsland("Dictado Reanudado", "fa-play", 2000);
    }
}

function stopAudioVisualizer() {
    if (audioAnimationId) cancelAnimationFrame(audioAnimationId);
    if (microphone) microphone.disconnect();
    if (audioCtx) audioCtx.close();
    audioCtx = null; analyser = null;
}

function startVoiceRecognition() {
    if (!recognition) return;
    if (!isRecording) { try { recognition.start(); } catch(e){} } else stopVoiceRecognition();
}

function stopVoiceRecognition() {
    isRecording = false;
    document.getElementById('mic-btn')?.classList.remove('mic-recording');
    document.getElementById('audio-wave-container')?.classList.add('hidden');
    document.getElementById('user-input')?.classList.remove('opacity-0', 'pointer-events-none');
    document.getElementById('form-action-buttons')?.classList.remove('opacity-0', 'pointer-events-none');
    stopAudioVisualizer();
    if (recognition) { try { recognition.stop(); } catch(e){} }
}

function saveStateToLocalStorage() {
    localStorage.setItem('noviq_ultra_progress', JSON.stringify(userProgress));
    localStorage.setItem('noviq_ultra_chat_sessions', JSON.stringify(chatSessions));
}

function sendQuickPrompt(text) {
    switchTab('chat');
    const input = document.getElementById('user-input');
    if (input) { input.value = text; handleUserMessageSubmission(); }
}

function setupEventListeners() {
    const form = document.getElementById('chat-form');
    if (form) form.addEventListener('submit', (e) => { e.preventDefault(); handleUserMessageSubmission(); });
    const input = document.getElementById('user-input');
    if (input) input.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleUserMessageSubmission(); }
    });
}

function setupChatSearchFilter() {
    const searchInput = document.getElementById('chat-search-input');
    if (searchInput) searchInput.addEventListener('input', (e) => loadChatHistoryList(e.target.value.toLowerCase()));
}

function editUserMessage(rawText, msgIndex) {
    const input = document.getElementById('user-input');
    if (input) {
        input.value = rawText;
        input.focus();
        window.currentEditMessageIndex = msgIndex;
        showDynamicIsland("Mensaje listo para editar. Reenvíalo para actualizar.", "fa-pen-to-square", 3500);
    }
}

function handleUserMessageSubmission() {
    const input = document.getElementById('user-input');
    const text = input ? input.value.trim() : '';
    if (!text && !activeAttachment) return;

    if (userProgress.apiBatteryPercent <= 0) {
        showDynamicIsland("Batería API Ultra agotada.", "fa-triangle-exclamation", 4000);
        return;
    }

    if (input) input.value = '';
    
    const welcomeBox = document.getElementById('welcome-screen-box');
    if (welcomeBox) {
        welcomeBox.classList.add('opacity-0', '-translate-y-8');
        setTimeout(() => { welcomeBox.style.display = 'none'; }, 400);
    }

    const container = document.getElementById('chat-container');
    let displayMsg = text;
    if (activeAttachment) displayMsg += `<br><span class="text-[10px] text-purple-400 font-bold">📎 [${activeAttachment.name}]</span>`;

    if (!chatSessions[window.currentSessionId]) {
        chatSessions[window.currentSessionId] = { title: (text || activeAttachment.name).substring(0, 25) + '...', messages: [] };
        userProgress.totalSessions += 1;
    }

    if (window.currentEditMessageIndex !== undefined && window.currentEditMessageIndex !== null) {
        const idx = window.currentEditMessageIndex;
        chatSessions[window.currentSessionId].messages[idx] = { sender: 'user', text: displayMsg, rawText: text, attachment: activeAttachment };
        chatSessions[window.currentSessionId].messages.splice(idx + 1);
        window.currentEditMessageIndex = null;
        container.innerHTML = '';
        chatSessions[window.currentSessionId].messages.forEach(msg => appendMessage(msg.text, msg.sender, msg.rawText));
    } else {
        appendMessage(displayMsg, 'user', text);
        chatSessions[window.currentSessionId].messages.push({ sender: 'user', text: displayMsg, rawText: text, attachment: activeAttachment });
    }

    let rate = (currentSelectedModel === 'gemini-3.8-flash') ? 2.5 : 1;
    userProgress.apiBatteryPercent = Math.max(0, userProgress.apiBatteryPercent - rate);
    updateIphoneBatteryUI();

    saveStateToLocalStorage();
    loadChatHistoryList();

    const currentAttach = activeAttachment;
    clearAttachment();

    callGeminiUltraApi(text, currentAttach);
}

function startHeaderProgressBar(onComplete) {
    const defaultContent = document.getElementById('header-default-content');
    const progressContent = document.getElementById('header-progress-content');
    const progressBar = document.getElementById('header-progress-bar');
    const progressText = document.getElementById('header-progress-text');

    if (!defaultContent || !progressContent) { onComplete(); return; }

    defaultContent.classList.add('hidden');
    progressContent.classList.remove('hidden');

    let current = 0;
    const interval = setInterval(() => {
        current += Math.floor(Math.random() * 15) + 6;
        if (current >= 100) {
            current = 100;
            if (progressBar) progressBar.style.width = '100%';
            if (progressText) progressText.textContent = '100%';
            clearInterval(interval);
            setTimeout(() => {
                progressContent.classList.add('hidden');
                defaultContent.classList.remove('hidden');
                showDynamicIsland("Respuesta Ultra al 100%", "fa-circle-check", 3000);
                onComplete();
            }, 300);
        } else {
            if (progressBar) progressBar.style.width = current + '%';
            if (progressText) progressText.textContent = current + '%';
        }
    }, 120);
}

async function callGeminiUltraApi(userPrompt, attachment) {
    const container = document.getElementById('chat-container');
    const loadingId = 'loading-' + Date.now();

    const loadingDiv = document.createElement('div');
    loadingDiv.id = loadingId;
    loadingDiv.className = 'flex justify-start message-animate my-3 w-full';
    loadingDiv.innerHTML = `
        <div class="border border-custom glass-card rounded-3xl p-5 text-xs text-sub flex items-center space-x-3 shadow-3d w-full max-w-md">
            <div class="flex items-center space-x-1.5">
                <div class="w-2.5 h-2.5 rounded-full bg-purple-500 animate-ping"></div>
                <div class="w-2.5 h-2.5 rounded-full bg-amber-400 animate-ping" style="animation-delay: 0.2s"></div>
            </div>
            <span class="font-semibold">Noviq Ultra procesando con ${currentSelectedModel}...</span>
        </div>
    `;
    container.appendChild(loadingDiv);
    container.scrollTop = container.scrollHeight;

    startHeaderProgressBar(async () => {
        try {
            let parts = [];
            let systemInstructionText = `Actúa como un tutor académico de nivel superior y razonamiento avanzado. El usuario es ${userProgress.userName} (${userProgress.userCategory}). Da respuestas profundas, detalladas y estructuradas.`;

            if (userPrompt) parts.push({ text: `${systemInstructionText}\n\nConsulta: ${userPrompt}` });
            if (attachment) parts.push({ inline_data: { mime_type: attachment.mimeType || 'image/jpeg', data: attachment.data } });

            const currentSession = chatSessions[window.currentSessionId];
            let contents = [];

            if (currentSession && currentSession.messages && currentSession.messages.length > 0) {
                let rawMessages = currentSession.messages.slice(-6);
                if (rawMessages.length > 0 && rawMessages[0].sender !== 'user') rawMessages.shift();
                contents = rawMessages.map(msg => ({
                    role: msg.sender === 'user' ? 'user' : 'model',
                    parts: [{ text: msg.rawText || msg.text }]
                }));
            }

            if (contents.length === 0) contents = [{ role: "user", parts }];

            const GEMINI_API_KEY = "AQ.Ab8RN6LMrC6vaVc4qiKS9q6tkSlWmRhRhs91SIY8jxWmqWuGZg";
            const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${currentSelectedModel}:generateContent?key=${GEMINI_API_KEY}`;

            const response = await fetch(endpoint, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ contents })
            });

            const data = await response.json();
            document.getElementById(loadingId)?.remove();

            if (data && data.candidates && data.candidates[0] && data.candidates[0].content && data.candidates[0].content.parts && data.candidates[0].content.parts[0].text) {
                let aiResponseText = data.candidates[0].content.parts[0].text;
                appendMessage(aiResponseText, 'ai');
                chatSessions[window.currentSessionId].messages.push({ sender: 'ai', text: aiResponseText });
                saveStateToLocalStorage();
            } else {
                appendMessage("⚠ Ocurrió un error al procesar tu solicitud con el motor Ultra.", 'ai');
            }
        } catch (error) {
            document.getElementById(loadingId)?.remove();
            appendMessage("⚠ Ocurrió un error de conexión con la API Ultra.", 'ai');
        }
    });
}

// MOTOR DE GENERACIÓN DE IMÁGENES (NANO BANANA 2 LITE / IMAGEN)
async function generateUltraImagePrompt() {
    const promptInput = document.getElementById('image-gen-prompt');
    const promptText = promptInput ? promptInput.value.trim() : '';
    if (!promptText) {
        showDynamicIsland("Por favor, ingresa una descripción para la imagen", "fa-triangle-exclamation", 3000);
        return;
    }

    const resultBox = document.getElementById('image-gen-result-container');
    const statusText = document.getElementById('image-gen-status');
    const imagePreview = document.getElementById('image-gen-preview');
    const downloadContainer = document.getElementById('image-download-options');

    if (!resultBox || !statusText || !imagePreview) return;

    resultBox.classList.remove('hidden');
    imagePreview.classList.add('hidden');
    if (downloadContainer) downloadContainer.classList.add('hidden');
    statusText.textContent = "🎨 Generando imagen con Nano Banana 2 Lite...";

    try {
        const GEMINI_API_KEY = "AQ.Ab8RN6LMrC6vaVc4qiKS9q6tkSlWmRhRhs91SIY8jxWmqWuGZg";
        // Endpoint optimizado para generación de imagen multimodal
        const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite-image:generateContent?key=${GEMINI_API_KEY}`;

        const response = await fetch(endpoint, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                contents: [{
                    parts: [{ text: `Generate image: ${promptText}` }]
                }]
            })
        });

        const data = await response.json();

        if (data && data.candidates && data.candidates[0] && data.candidates[0].content && data.candidates[0].content.parts) {
            const parts = data.candidates[0].content.parts;
            let imageBase64 = null;

            for (let part of parts) {
                if (part.inline_data && part.inline_data.data) {
                    imageBase64 = part.inline_data.data;
                    break;
                }
            }

            if (imageBase64) {
                const fullSrc = `data:image/png;base64,${imageBase64}`;
                imagePreview.src = fullSrc;
                imagePreview.classList.remove('hidden');
                statusText.textContent = "✨ ¡Imagen generada con éxito!";
                
                if (downloadContainer) {
                    downloadContainer.classList.remove('hidden');
                    setupImageDownloadButtons(imageBase64);
                }
                showDynamicIsland("Imagen generada correctamente", "fa-palette", 3000);
            } else {
                statusText.textContent = "⚠ La API procesó el mensaje pero no devolvió imagen. Prueba simplificando la descripción.";
            }
        } else {
            statusText.textContent = "⚠ No se pudo procesar la solicitud de imagen. Intenta de nuevo.";
        }
    } catch (e) {
        statusText.textContent = "⚠ Error de comunicación con el motor de imágenes.";
    }
}

function setupImageDownloadButtons(base64Data) {
    const btnPng = document.getElementById('download-png-btn');
    const btnJpg = document.getElementById('download-jpg-btn');
    const btnWebp = document.getElementById('download-webp-btn');

    const timestamp = Date.now();

    if (btnPng) {
        btnPng.href = `data:image/png;base64,${base64Data}`;
        btnPng.download = `noviq_ultra_${timestamp}.png`;
    }

    if (btnJpg) {
        // Convertir PNG a JPG mediante Canvas
        const img = new Image();
        img.src = `data:image/png;base64,${base64Data}`;
        img.onload = () => {
            const canvas = document.createElement('canvas');
            canvas.width = img.width;
            canvas.height = img.height;
            const ctx = canvas.getContext('2d');
            ctx.fillStyle = "#FFFFFF"; // Fondo blanco para JPG
            ctx.fillRect(0, 0, canvas.width, canvas.height);
            ctx.drawImage(img, 0, 0);
            btnJpg.href = canvas.toDataURL('image/jpeg', 0.95);
            btnJpg.download = `noviq_ultra_${timestamp}.jpg`;
        };
    }

    if (btnWebp) {
        const img = new Image();
        img.src = `data:image/png;base64,${base64Data}`;
        img.onload = () => {
            const canvas = document.createElement('canvas');
            canvas.width = img.width;
            canvas.height = img.height;
            const ctx = canvas.getContext('2d');
            ctx.drawImage(img, 0, 0);
            btnWebp.href = canvas.toDataURL('image/webp', 0.95);
            btnWebp.download = `noviq_ultra_${timestamp}.webp`;
        };
    }
}

function appendMessage(text, sender, rawUserText = '') {
    const container = document.getElementById('chat-container');
    if (!container) return;
    const isUser = sender === 'user';
    const msgId = 'msg-' + Date.now();
    const currentSession = chatSessions[window.currentSessionId];
    const msgIndex = currentSession && currentSession.messages ? currentSession.messages.length : 0;
    
    const msgDiv = document.createElement('div');
    msgDiv.className = `flex ${isUser ? 'justify-end' : 'justify-start'} message-animate my-5 w-full expand-ai-response`;
    
    const formattedHtml = isUser ? text : marked.parse(text);
    const cleanSpeech = text.replace(/<[^>]*>?/gm, '').replace(/'/g, "").replace(/"/g, "").replace(/\n/g, " ");

    const avatarHtml = userProgress.userPhotoUrl 
        ? `<img src="${userProgress.userPhotoUrl}" class="w-4 h-4 rounded-full object-cover inline-block">`
        : `<span>${userProgress.userAvatar || '⚡'}</span>`;

    msgDiv.innerHTML = `
        <div id="${msgId}" class="w-full sm:max-w-2xl rounded-3xl p-6 text-xs leading-relaxed space-y-4 ${isUser ? 'btn-action-primary shadow-3d font-medium ml-auto max-w-[88%]' : 'border border-custom glass-card text-main shadow-3d markdown-body max-w-[98%] sm:max-w-2xl adaptive-glow'}" style="--glow-color: ${isUser ? '#a855f7' : '#6366f1'};">
            <div class="flex items-center justify-between pb-3 border-b border-white/10 opacity-80">
                <span class="font-bold flex items-center gap-2">
                    ${isUser ? `${avatarHtml} ${userProgress.userName}` : '<i class="fa-solid fa-wand-magic-sparkles text-purple-400"></i> Noviq v8.0 Ultra'}
                </span>
                
                <div class="flex items-center gap-3 text-[11px]">
                    ${isUser ? `
                        <button onclick="editUserMessage('${rawUserText || text}', ${msgIndex})" class="hover:text-purple-300 font-semibold cursor-pointer flex items-center gap-1"><i class="fa-solid fa-pen-to-square"></i> Editar</button>
                        <button onclick="copyToClipboard('${cleanSpeech}')" class="hover:text-purple-200 font-semibold cursor-pointer"><i class="fa-solid fa-copy"></i> Copiar</button>
                    ` : `
                        <button onclick="speakText('${cleanSpeech}', '${msgId}')" class="tts-play-btn hover:text-purple-400 font-semibold cursor-pointer flex items-center gap-1">
                            <i class="fa-solid fa-volume-high"></i> Escuchar
                        </button>
                        <button onclick="pauseSpeechText('${msgId}')" class="tts-pause-btn hidden hover:text-amber-400 font-semibold cursor-pointer flex items-center gap-1">
                            <i class="fa-solid fa-pause"></i> Pausar
                        </button>
                        <button onclick="resumeSpeechText('${msgId}')" class="tts-resume-btn hidden hover:text-emerald-400 font-semibold cursor-pointer flex items-center gap-1">
                            <i class="fa-solid fa-play"></i> Reanudar
                        </button>
                    `}
                </div>
            </div>
            
            <div class="py-2 text-[13px] leading-loose space-y-2">${formattedHtml}</div>

            ${!isUser ? `
                <div class="flex items-center justify-between pt-3 border-t border-white/10 text-[11px] text-sub">
                    <div class="flex items-center space-x-4">
                        <button onclick="showDynamicIsland('Gracias por tu valoración Ultra', 'fa-thumbs-up', 2000)" class="hover:text-emerald-400 cursor-pointer"><i class="fa-solid fa-thumbs-up"></i></button>
                        <button onclick="showDynamicIsland('Optimizaremos el razonamiento', 'fa-thumbs-down', 2000)" class="hover:text-rose-400 cursor-pointer"><i class="fa-solid fa-thumbs-down"></i></button>
                        <button onclick="copyToClipboard('${cleanSpeech}')" class="hover:text-purple-400 cursor-pointer"><i class="fa-solid fa-copy"></i> Copiar</button>
                        <button onclick="openReferencesModal()" class="hover:text-amber-400 cursor-pointer font-bold"><i class="fa-solid fa-ellipsis-vertical"></i> Fuentes</button>
                    </div>
                </div>
            ` : ''}
        </div>
    `;
    container.appendChild(msgDiv);
    container.scrollTop = container.scrollHeight;

    if (window.renderMathInElement) {
        renderMathInElement(msgDiv, {
            delimiters: [{left: '$$', right: '$$', display: true}, {left: '$', right: '$', display: false}],
            throwOnError: false
        });
    }
}

function copyToClipboard(text) {
    navigator.clipboard.writeText(text);
    showDynamicIsland("Texto copiado al portapapeles", "fa-check", 2000);
}

function openReferencesModal() {
    const modal = document.getElementById('references-modal');
    const content = document.getElementById('references-modal-content');
    if (!modal || !content) return;

    content.innerHTML = `
        <div class="p-3 rounded-2xl bg-white/5 border border-white/10 space-y-2">
            <span class="font-bold text-main block">📚 Base de Conocimiento Google Gemini Ultra ✦</span>
            <p class="text-[11px] text-sub">Razonamiento avanzado asistido por modelos oficiales multimodales de Google.</p>
            <a href="https://ai.google.dev/" target="_blank" class="text-purple-400 hover:underline text-[11px] flex items-center gap-1.5 font-bold">
                <i class="fa-solid fa-arrow-up-right-from-square"></i> ai.google.dev (Sitio Oficial)
            </a>
        </div>
    `;
    modal.classList.remove('hidden');
}

function closeReferencesModal() {
    document.getElementById('references-modal')?.classList.add('hidden');
}

function loadChatHistoryList(filterText = '') {
    const list = document.getElementById('sidebar-chat-history-list');
    if (!list) return;
    list.innerHTML = '';
    const sessionKeys = Object.keys(chatSessions);
    const filteredKeys = sessionKeys.filter(id => chatSessions[id].title.toLowerCase().includes(filterText));

    if (filteredKeys.length === 0) {
        list.innerHTML = `<div class="px-2 py-2 text-[11px] text-sub italic">Sin workspaces Ultra guardados.</div>`;
        return;
    }

    filteredKeys.forEach(id => {
        const session = chatSessions[id];
        const itemWrapper = document.createElement('div');
        itemWrapper.className = `flex items-center justify-between px-3 py-2 rounded-xl text-[11px] transition-colors adaptive-glow ${id == window.currentSessionId ? 'tab-active font-bold shadow-3d-btn' : 'text-sub hover:text-main hover:bg-white/5'}`;
        itemWrapper.style.setProperty('--glow-color', '#a855f7');

        const btn = document.createElement('button');
        btn.onclick = () => { window.currentSessionId = id; loadSessionIntoChat(id); playSound('click'); closeMobileSidebar(); };
        btn.className = 'text-left truncate flex-1 cursor-pointer bg-transparent border-none text-inherit flex items-center gap-2';
        btn.innerHTML = `<i class="fa-solid fa-comment text-[10px] text-purple-400 shrink-0"></i> <span class="truncate">${session.title}</span>`;

        const deleteBtn = document.createElement('button');
        deleteBtn.innerHTML = '✕';
        deleteBtn.className = 'ml-2 text-rose-400 font-bold px-1.5 py-0.5 rounded-lg hover:bg-white/15 cursor-pointer';
        deleteBtn.onclick = (e) => {
            e.stopPropagation();
            delete chatSessions[id];
            saveStateToLocalStorage();
            loadChatHistoryList();
            if (window.currentSessionId == id) renderWelcomeScreen();
        };
        
        itemWrapper.appendChild(btn);
        itemWrapper.appendChild(deleteBtn);
        list.appendChild(itemWrapper);
    });
}

function loadSessionIntoChat(id) {
    window.currentSessionId = id;
    const session = chatSessions[id];
    const container = document.getElementById('chat-container');
    if (!container) return;
    container.innerHTML = '';
    if (session && session.messages && session.messages.length > 0) {
        session.messages.forEach(msg => appendMessage(msg.text, msg.sender, msg.rawText));
    } else {
        renderWelcomeScreen();
    }
    loadChatHistoryList();
}

function switchTab(tabId) {
    ['chat', 'subjects', 'image-gen'].forEach(t => {
        document.getElementById(`view-${t}`)?.classList.add('hidden');
        const btn = document.getElementById(`tab-btn-${t}`);
        if (btn) btn.classList.remove('tab-active');
    });

    document.getElementById(`view-${tabId}`)?.classList.remove('hidden');
    document.getElementById(`tab-btn-${tabId}`)?.classList.add('tab-active');

    if (tabId === 'subjects') renderSubjectsView();
}

function renderSubjectsView() {
    const grid = document.getElementById('subjects-grid');
    if (!grid) return;
    
    grid.innerHTML = academicSubjects.map(s => `
        <div style="--glow-color: ${s.glowColor};" class="subject-card ${s.colorClass} border border-custom glass-card rounded-3xl overflow-hidden cursor-pointer shadow-3d group p-4 space-y-3 adaptive-glow" onclick="sendQuickPrompt('Quiero estudiar a fondo ${s.name}'); switchTab('chat');">
            <div class="h-28 w-full overflow-hidden rounded-2xl relative">
                <img src="${s.img}" alt="${s.name}" class="w-full h-full object-cover group-hover:scale-110 transition-transform duration-500">
                <div class="absolute inset-0 bg-gradient-to-t from-black/80 to-transparent"></div>
                <div class="absolute bottom-2 left-3 text-white flex items-center gap-2">
                    <i class="fa-solid ${s.icon} text-sm"></i>
                    <span class="font-extrabold text-xs">${s.name}</span>
                </div>
            </div>
            <div>
                <p class="text-[11px] text-sub leading-relaxed">${s.desc}</p>
            </div>
        </div>
    `).join('');
}