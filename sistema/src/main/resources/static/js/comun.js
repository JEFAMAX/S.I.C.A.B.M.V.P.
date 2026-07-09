(function() {
    // ── INYECTAR CSS PRINCIPAL INMEDIATAMENTE ──
    (function() {
        var link = document.createElement('link');
        link.rel = 'stylesheet';
        link.href = '/sicabmvp/css/estilo.css';
        var firstLink = document.querySelector('link');
        if (firstLink) {
            document.head.insertBefore(link, firstLink);
        } else {
            document.head.appendChild(link);
        }
    })();

    // ── INYECTAR FAVICON PERSONALIZADO ──
    (function() {
        const link = document.createElement('link');
        link.rel = 'icon';
        link.type = 'image/png';
        link.href = '/sicabmvp/img/sicab-icon.png';   // ← Nuevo icono del sistema
        document.head.appendChild(link);
    })();

    const usuario = JSON.parse(localStorage.getItem('usuario'));
    if (!usuario) {
        if (!window.location.pathname.includes('index.html') &&
            !window.location.pathname.includes('registro') &&
            !window.location.pathname.includes('recuperacion') &&
            !window.location.pathname.includes('cambiar-password')) {
            window.location.href = '/sicabmvp/paginas/publico/index.html';
            return;
        }
        return;
    }
    window.usuarioActual = usuario;

    // ── FUNCIONES DE NOTIFICACIONES ──
    window.marcarNotificacionesVistas = function() {
        const user = JSON.parse(localStorage.getItem('usuario'));
        if (!user) return;
        const key = 'notif_vistas_' + user.dni;
        const hoy = new Date().toISOString().split('T')[0];
        localStorage.setItem(key, hoy);
    };

    window.obtenerNotificacionesFiltradas = async function() {
        const user = JSON.parse(localStorage.getItem('usuario'));
        if (!user) return { notificaciones: [], pendientes: 0 };
        const key = 'notif_vistas_' + user.dni;
        const vista = localStorage.getItem(key);
        const res = await fetch('/sicabmvp/api/notificaciones');
        if (!res.ok) return { notificaciones: [], pendientes: 0 };
        const data = await res.json();
        if (!vista) return data;
        const fechaVista = new Date(vista);
        const ahora = new Date();
        const diffDias = Math.floor((ahora - fechaVista) / (1000 * 60 * 60 * 24));
        if (diffDias >= 2) {
            localStorage.removeItem(key);
            return data;
        }
        return { notificaciones: [], pendientes: 0 };
    };
    // ─────────────────────────────────

    // Función auxiliar para mostrar/ocultar carrera y universidad según el rol
    window.toggleCarreraUniversidad = function(rolSelectId) {
        const rolSelect = document.getElementById(rolSelectId || 'rol');
        const carreraField = document.getElementById('carrera')?.parentElement;
        const universidadField = document.getElementById('universidad')?.parentElement;
        if (!rolSelect) return;
        const esPracticante = rolSelect.value === 'PRACTICANTE';
        if (carreraField) carreraField.style.display = esPracticante ? 'block' : 'none';
        if (universidadField) universidadField.style.display = esPracticante ? 'block' : 'none';
    };

    // ── FUNCIONES DE MODALES Y TOASTS (FORMALES, SIN IP) ──
    window.mostrarToast = function(mensaje, titulo = 'Información') {
        const toast = document.createElement('div');
        toast.className = 'toast-muni';
        toast.innerHTML = `
            <span class="toast-icon"><i class="bi bi-info-circle"></i></span>
            <div class="toast-content">
                <div class="toast-title">${titulo}</div>
                <div class="toast-message">${mensaje}</div>
            </div>
            <button class="toast-close" onclick="this.parentElement.remove()">&times;</button>
        `;
        document.body.appendChild(toast);
        setTimeout(() => toast.remove(), 5000);
    };

    window.mostrarModal = function(titulo, mensaje) {
        const overlay = document.createElement('div');
        overlay.className = 'modal-overlay';
        overlay.innerHTML = `
            <div class="modal-card">
                <h3>${titulo}</h3>
                <p>${mensaje}</p>
                <button class="btn" onclick="this.closest('.modal-overlay').remove()">Cerrar</button>
            </div>
        `;
        document.body.appendChild(overlay);
    };

    function cargarSidebar(menuId, rol) {
        const menu = document.getElementById(menuId);
        if (!menu) return;

        const sidebarHeader = document.querySelector('.sidebar h5');
        if (sidebarHeader) {
            sidebarHeader.innerHTML = `<img src="/sicabmvp/img/logo.png" alt="Logo Muni" style="width:32px; height:auto; margin-right:8px;"> Asistencia`;
        }

        const items = [{ texto: 'Inicio', icono: 'bi-house', url: `/sicabmvp/paginas/${obtenerPanelUrl(rol)}` }];

        if (rol === 'PRACTICANTE') {
            items.push({ texto: 'Marcación', icono: 'bi-fingerprint', url: '/sicabmvp/paginas/practicante/marcacion.html' });
            items.push({ texto: 'Historial', icono: 'bi-clock-history', url: '/sicabmvp/paginas/practicante/historial.html' });
            items.push({ texto: 'Solicitudes', icono: 'bi-file-earmark-text', url: '/sicabmvp/paginas/practicante/solicitudes.html' });
        } else if (rol === 'OPERADOR') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sicabmvp/paginas/operador/dashboard.html' });
            items.push({ texto: 'Solicitudes', icono: 'bi-file-earmark-text', url: '/sicabmvp/paginas/operador/solicitudes.html' });
            items.push({ texto: 'Registrar Practicante', icono: 'bi-person-plus', url: '/sicabmvp/paginas/operador/crear-practicante.html' });
            items.push({ texto: 'Actualizar Datos Practicante', icono: 'bi-pencil-square', url: '/sicabmvp/paginas/operador/actualizar-datos-practicante.html' });
            items.push({ texto: 'Registro del Libro Físico', icono: 'bi-journal-text', url: '/sicabmvp/paginas/operador/registro-libro.html' });
            items.push({ texto: 'Registro por Justificación/Corrección', icono: 'bi-journal-check', url: '/sicabmvp/paginas/operador/registro-justificacion.html' });
            items.push({ texto: 'Asignar Horario Practicante', icono: 'bi-calendar3', url: '/sicabmvp/paginas/operador/asignar-horario.html' });
            items.push({ texto: 'Reducción de Horas por Fallos', icono: 'bi-dash-circle', url: '/sicabmvp/paginas/operador/reduccion-horas.html' });
        } else if (rol === 'JEFE') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sicabmvp/paginas/jefe-oficina/dashboard.html' });
            items.push({ texto: 'Validar Prácticas', icono: 'bi-check-circle', url: '/sicabmvp/paginas/jefe-oficina/validar-practicas.html' });
        } else if (rol === 'RRHH') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sicabmvp/paginas/rrhh/dashboard.html' });
            items.push({ texto: 'Asignar Horario Practicante', icono: 'bi-calendar3', url: '/sicabmvp/paginas/rrhh/asignar-horario.html' });
            items.push({ texto: 'Auditoría', icono: 'bi-journal-check', url: '/sicabmvp/paginas/rrhh/auditoria.html' });
            items.push({ texto: 'Certificados', icono: 'bi-award', url: '/sicabmvp/paginas/rrhh/certificados.html' });
            items.push({ texto: 'Crear Usuario', icono: 'bi-person-plus', url: '/sicabmvp/paginas/rrhh/crear-usuario.html' });
            items.push({ texto: 'Actualizar Datos Usuario', icono: 'bi-pencil-square', url: '/sicabmvp/paginas/rrhh/actualizar-datos-usuario.html' });
        } else if (rol === 'ADMIN') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sicabmvp/paginas/admin/dashboard.html' });
            items.push({ texto: 'Gestión Solicitudes', icono: 'bi-exclamation-triangle', url: '/sicabmvp/paginas/admin/gestion-solicitudes.html' });
            items.push({ texto: 'Auditoría', icono: 'bi-journal-check', url: '/sicabmvp/paginas/admin/auditoria.html' });
            items.push({ texto: 'Asignar Horario Practicante', icono: 'bi-calendar3', url: '/sicabmvp/paginas/admin/asignar-horario.html' });
            items.push({ texto: 'Crear Usuario', icono: 'bi-person-plus', url: '/sicabmvp/paginas/admin/crear-usuario.html' });
            items.push({ texto: 'Actualizar Datos Usuario', icono: 'bi-pencil-square', url: '/sicabmvp/paginas/admin/actualizar-datos-usuario.html' });
        }

        items.push({ texto: 'Encuesta', icono: 'bi-pencil-square', url: '/sicabmvp/paginas/encuesta.html' });
        items.push({ texto: 'Cerrar Sesión', icono: 'bi-box-arrow-right', url: '#', onclick: 'cerrarSesionGlobal()' });

        let html = '';
        items.forEach(item => {
            const activo = window.location.pathname.includes(item.url.split('/').pop()) ? 'active' : '';
            html += `<li class="nav-item"><a class="nav-link ${activo}" href="${item.url}" ${item.onclick ? `onclick="${item.onclick}"` : ''}><i class="bi ${item.icono}"></i> ${item.texto}</a></li>`;
        });
        menu.innerHTML = html;
    }

    function obtenerPanelUrl(rol) {
        switch(rol) {
            case 'ADMIN': return 'admin/panel.html';
            case 'RRHH': return 'rrhh/panel.html';
            case 'JEFE': return 'jefe-oficina/panel.html';
            case 'OPERADOR': return 'operador/panel.html';
            case 'PRACTICANTE': return 'practicante/panel.html';
            default: return 'admin/panel.html';
        }
    }

    window.cargarSidebar = cargarSidebar;
    window.cerrarSesionGlobal = function() {
        localStorage.clear();
        window.location.href = '/sicabmvp/paginas/publico/index.html';
    };
})();