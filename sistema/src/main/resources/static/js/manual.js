/**
 * Muestra un modal tipo libro con el manual de usuario.
 * @param {string} rol - ADMIN, RRHH, JEFE, OPERADOR, PRACTICANTE
 * @param {string} contenidoHTML - HTML completo del manual (índice + contenido)
 */
function mostrarManual(rol, contenidoHTML) {
    // Eliminar modal previo si existe
    const existente = document.getElementById('modalManual');
    if (existente) existente.remove();

    const modal = document.createElement('div');
    modal.id = 'modalManual';
    modal.className = 'modal fade modal-libro';
    modal.innerHTML = `
        <div class="modal-dialog modal-dialog-scrollable">
            <div class="modal-content">
                <div class="modal-header">
                    <h5 class="modal-title"><i class="bi bi-book me-2"></i>Manual de Usuario — ${rol}</h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body">
                    ${contenidoHTML}
                </div>
            </div>
        </div>
    `;
    document.body.appendChild(modal);
    const bsModal = new bootstrap.Modal(modal);
    bsModal.show();

    // Evento para navegación por índice
    modal.querySelectorAll('.manual-indice li').forEach(item => {
        item.addEventListener('click', function() {
            const targetId = this.getAttribute('data-target');
            const destino = modal.querySelector('#' + targetId);
            if (destino) {
                const contenedor = modal.querySelector('.manual-contenido');
                contenedor.scrollTo({ top: destino.offsetTop - contenedor.offsetTop - 20, behavior: 'smooth' });
            }
            modal.querySelectorAll('.manual-indice li').forEach(li => li.classList.remove('activo'));
            this.classList.add('activo');
        });
    });
}

/**
 * Inyecta el botón flotante de manual en la página actual.
 * Debe llamarse al cargar la página con el rol y el contenido HTML.
 */
function cargarManual(rol, contenidoHTML) {
    // Crear botón flotante si no existe
    if (!document.getElementById('btnManualFlotante')) {
        const btn = document.createElement('button');
        btn.id = 'btnManualFlotante';
        btn.className = 'btn-manual-flotante';
        btn.title = 'Manual de usuario';
        btn.innerHTML = '<i class="bi bi-question-lg"></i>';
        btn.addEventListener('click', () => mostrarManual(rol, contenidoHTML));
        document.body.appendChild(btn);
    }
}