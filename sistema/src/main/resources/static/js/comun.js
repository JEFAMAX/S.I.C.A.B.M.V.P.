(function() {
    // ── INYECTAR CSS PRINCIPAL INMEDIATAMENTE ──
    (function() {
        var link = document.createElement('link');
        link.rel = 'stylesheet';
        link.href = '/sistema/css/estilo.css';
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
        link.href = '/sistema/img/logo.png';
        document.head.appendChild(link);
    })();

    const usuario = JSON.parse(localStorage.getItem('usuario'));
    if (!usuario) {
        if (!window.location.pathname.includes('index.html') &&
            !window.location.pathname.includes('registro') &&
            !window.location.pathname.includes('recuperacion') &&
            !window.location.pathname.includes('cambiar-password')) {
            window.location.href = '/sistema/paginas/publico/index.html';
            return;
        }
        return;
    }
    window.usuarioActual = usuario;

    function cargarSidebar(menuId, rol) {
        const menu = document.getElementById(menuId);
        if (!menu) return;

        const sidebarHeader = document.querySelector('.sidebar h5');
        if (sidebarHeader) {
            sidebarHeader.innerHTML = `<img src="/sistema/img/logo.png" alt="Logo Muni" style="width:32px; height:auto; margin-right:8px;"> Asistencia`;
        }

        const items = [{ texto: 'Inicio', icono: 'bi-house', url: `/sistema/paginas/${obtenerPanelUrl(rol)}` }];

        if (rol === 'PRACTICANTE') {
            items.push({ texto: 'Marcación', icono: 'bi-fingerprint', url: '/sistema/paginas/practicante/marcacion.html' });
            items.push({ texto: 'Historial', icono: 'bi-clock-history', url: '/sistema/paginas/practicante/historial.html' });
            items.push({ texto: 'Solicitudes', icono: 'bi-file-earmark-text', url: '/sistema/paginas/practicante/solicitudes.html' });
        } else if (rol === 'OPERADOR') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sistema/paginas/operador/dashboard.html' });
            items.push({ texto: 'Solicitudes', icono: 'bi-file-earmark-text', url: '/sistema/paginas/operador/solicitudes.html' });
            items.push({ texto: 'Registrar Practicante', icono: 'bi-person-plus', url: '/sistema/paginas/operador/crear-practicante.html' });
            items.push({ texto: 'Actualizar Datos Practicante', icono: 'bi-pencil-square', url: '/sistema/paginas/operador/actualizar-datos-practicante.html' });
            items.push({ texto: 'Registro del Libro Físico', icono: 'bi-journal-text', url: '/sistema/paginas/operador/registro-libro.html' });
            items.push({ texto: 'Registro por Justificación/Corrección', icono: 'bi-journal-check', url: '/sistema/paginas/operador/registro-justificacion.html' });
            items.push({ texto: 'Reducción de Horas por Fallos', icono: 'bi-dash-circle', url: '/sistema/paginas/operador/reduccion-horas.html' });
        } else if (rol === 'JEFE') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sistema/paginas/jefe-oficina/dashboard.html' });
        } else if (rol === 'RRHH') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sistema/paginas/rrhh/dashboard.html' });
            items.push({ texto: 'Asignar Horario Practicante', icono: 'bi-calendar3', url: '/sistema/paginas/rrhh/asignar-horario.html' });
            items.push({ texto: 'Auditoría', icono: 'bi-journal-check', url: '/sistema/paginas/rrhh/auditoria.html' });
        } else if (rol === 'ADMIN') {
            items.push({ texto: 'Dashboard', icono: 'bi-speedometer2', url: '/sistema/paginas/admin/dashboard.html' });
            items.push({ texto: 'Gestión Solicitudes', icono: 'bi-exclamation-triangle', url: '/sistema/paginas/admin/gestion-solicitudes.html' });
            items.push({ texto: 'Auditoría', icono: 'bi-journal-check', url: '/sistema/paginas/admin/auditoria.html' });
            items.push({ texto: 'Asignar Horario Practicante', icono: 'bi-calendar3', url: '/sistema/paginas/admin/asignar-horario.html' });
            items.push({ texto: 'Crear Usuario', icono: 'bi-person-plus', url: '/sistema/paginas/admin/crear-usuario.html' });
            items.push({ texto: 'Actualizar Datos Usuario', icono: 'bi-pencil-square', url: '/sistema/paginas/admin/actualizar-datos-usuario.html' });
        }

        items.push({ texto: 'Encuesta', icono: 'bi-pencil-square', url: '/sistema/paginas/encuesta.html' });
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
        window.location.href = '/sistema/paginas/publico/index.html';
    };
})();