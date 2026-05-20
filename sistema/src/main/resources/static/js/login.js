document.getElementById('loginForm').addEventListener('submit', async function(e) {
    e.preventDefault();
    const dni = document.getElementById('dni').value;
    const password = document.getElementById('password').value;
    const errorDiv = document.getElementById('mensajeError');
    errorDiv.textContent = '';

    try {
        const respuesta = await fetch('/sistema/api/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ dni, password })
        });

        if (respuesta.ok) {
            const data = await respuesta.json();

            if (data.status === 'CAMBIO_REQUERIDO') {
                window.location.href = '/sistema/paginas/publico/cambiar-password.html';
                return;
            }

            localStorage.setItem('usuario', JSON.stringify(data.usuario));
            const rol = data.usuario.rol;
            let panelUrl = 'admin/panel.html';
            if (rol === 'PRACTICANTE') panelUrl = 'practicante/panel.html';
            else if (rol === 'OPERADOR') panelUrl = 'operador/panel.html';
            else if (rol === 'JEFE') panelUrl = 'jefe-oficina/panel.html';
            else if (rol === 'RRHH') panelUrl = 'rrhh/panel.html';
            window.location.href = '/sistema/paginas/' + panelUrl;
        } else if (respuesta.status === 401) {
            errorDiv.textContent = 'Credenciales incorrectas';
        } else if (respuesta.status === 403) {
            errorDiv.textContent = 'Usuario bloqueado';
        } else {
            errorDiv.textContent = 'Error del servidor';
        }
    } catch (error) {
        errorDiv.textContent = 'Error de conexión';
    }
});