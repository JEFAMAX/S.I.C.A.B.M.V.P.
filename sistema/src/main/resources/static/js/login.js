// Inyectar favicon en la página de login
(function() {
    if (!document.querySelector("link[rel='icon']")) {
        const link = document.createElement('link');
        link.rel = 'icon';
        link.type = 'image/png';
        link.href = '/sicabmvp/img/sicab-icon.png';
        document.head.appendChild(link);
    }
})();

document.getElementById('loginForm').addEventListener('submit', async function(e) {
    e.preventDefault();
    const dni = document.getElementById('dni').value;
    const password = document.getElementById('password').value;
    const errorDiv = document.getElementById('mensajeError');
    errorDiv.textContent = '';

    try {
        const respuesta = await fetch('/sicabmvp/api/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ dni, password })
        });

        const data = await respuesta.json();

        if (respuesta.ok) {
            // CASO 1: Login exitoso normal (usuario sin 2FA, o situación por defecto)
            if (data.status === 'SUCCESS') {
                localStorage.setItem('usuario', JSON.stringify(data.usuario));
                const rol = data.usuario.rol;
                let panelUrl = 'admin/panel.html';
                if (rol === 'PRACTICANTE') panelUrl = 'practicante/panel.html';
                else if (rol === 'OPERADOR') panelUrl = 'operador/panel.html';
                else if (rol === 'JEFE') panelUrl = 'jefe-oficina/panel.html';
                else if (rol === 'RRHH') panelUrl = 'rrhh/panel.html';
                window.location.href = '/sicabmvp/paginas/' + panelUrl;
            }
            // CASO 2: Cambio de contraseña requerido
            else if (data.status === 'CAMBIO_REQUERIDO') {
                window.location.href = '/sicabmvp/paginas/publico/cambiar-password.html';
            }
            // CASO 3: Requiere configurar 2FA (primer inicio de sesión)
            else if (data.status === '2FA_SETUP_REQUIRED') {
                window.location.href = '/sicabmvp/paginas/publico/configuracion-2fa.html?token=' + data.setupToken;
            }
            // CASO 4: Requiere código 2FA (inicios de sesión posteriores)
            else if (data.status === '2FA_REQUIRED') {
                window.location.href = '/sicabmvp/paginas/publico/verificacion-2fa.html?token=' + data.preToken;
            }
            // Fallback por si el backend envía un status desconocido
            else {
                errorDiv.textContent = data.mensaje || 'Error inesperado del servidor';
            }
        } else if (respuesta.status === 401) {
            errorDiv.textContent = 'Credenciales incorrectas';
        } else if (respuesta.status === 403) {
            errorDiv.textContent = 'Usuario bloqueado';
        } else {
            errorDiv.textContent = data.mensaje || 'Error del servidor';
        }
    } catch (error) {
        errorDiv.textContent = 'Error de conexión';
    }
});