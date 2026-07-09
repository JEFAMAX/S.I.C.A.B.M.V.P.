// Términos y Condiciones post-login
(function() {
    // No mostrar en la página de login
    if (window.location.pathname.includes('index.html') || window.location.pathname === '/' || window.location.pathname === '/sicabmvp/') return;

    // Si ya aceptó, no hacer nada
    if (localStorage.getItem('terminosAceptados') === 'true') return;

    // Esperar a que el DOM esté listo para inyectar el modal
    function initModal() {
        const modalHTML = `
            <div class="modal fade terminos-modal" id="modalTerminosPostLogin" data-bs-backdrop="static" tabindex="-1">
                <div class="modal-dialog modal-dialog-scrollable">
                    <div class="modal-content">
                        <div class="modal-header" style="background:linear-gradient(135deg,#1e3c72,#2a5298);color:white;">
                            <h5 class="modal-title"><i class="bi bi-file-earmark-text me-2"></i>Términos y Condiciones de Uso</h5>
                        </div>
                        <div class="modal-body terminos-contenido">
                            <h4>1. Aceptación de los Términos</h4>
                            <p>El acceso y uso del Sistema Integrado de Control de Asistencia Virtual y Prácticas Preprofesionales (SICAB) implica la aceptación plena y sin reservas de los presentes Términos y Condiciones. Si no está de acuerdo, absténgase de utilizar el sistema.</p>
                            <h4>2. Descripción del Sistema</h4>
                            <p>SICAB es una plataforma web de propiedad de la <strong>Municipalidad Distrital de La Victoria</strong>, destinada a la gestión virtual de asistencia y prácticas preprofesionales, incluyendo la emisión de certificados con firma digital.</p>
                            <h4>3. Responsabilidades del Usuario</h4>
                            <p>El usuario se compromete a proporcionar información veraz y actualizada. Es responsable de la confidencialidad de su contraseña y de todas las actividades que ocurran bajo su cuenta. El uso fraudulento del sistema (suplantación de identidad, manipulación de registros) será sancionado conforme a la legislación peruana vigente.</p>
                            <h4>4. Protección de Datos Personales</h4>
                            <p>Los datos personales recopilados (DNI, nombres, correo, fecha de nacimiento, sexo, área, horas de prácticas) serán tratados conforme a la <strong>Ley N° 29733 – Ley de Protección de Datos Personales</strong> del Perú. La Municipalidad adopta medidas de seguridad para proteger esta información y no la cederá a terceros sin consentimiento, salvo obligación legal.</p>
                            <h4>5. Horas de Práctica y Certificación</h4>
                            <p>El sistema registra automáticamente las horas de entrada y salida. El practicante es responsable de marcar correctamente. En caso de discrepancias, el Operador y RRHH tienen la facultad de ajustar los registros con la debida justificación. El certificado final solo se emitirá cuando se hayan completado las horas requeridas y se hayan cumplido todas las validaciones del flujo (Jefe de Oficina → Operador → RRHH).</p>
                            <h4>6. Firma Digital</h4>
                            <p>Los certificados emitidos a través del sistema son firmados digitalmente utilizando la plataforma <strong>Firma Perú v4.0</strong>. Esta firma tiene validez legal conforme al marco normativo peruano. Una vez firmado, el documento no puede ser alterado.</p>
                            <h4>7. Uso Aceptable</h4>
                            <p>Está prohibido utilizar el sistema para fines distintos a los previstos, así como intentar vulnerar su seguridad. Cualquier actividad maliciosa será registrada en la auditoría y puesta en conocimiento de las autoridades competentes.</p>
                            <h4>8. Propiedad Intelectual</h4>
                            <p>El software SICAB, su código fuente, diseño y documentación son propiedad de la Municipalidad Distrital de La Victoria y de sus desarrolladores. Queda prohibida su reproducción total o parcial sin autorización.</p>
                            <h4>9. Limitación de Responsabilidad</h4>
                            <p>La Municipalidad no se hace responsable por daños derivados de interrupciones del servicio, fallos técnicos ajenos a su voluntad, o del uso indebido del sistema por parte de los usuarios.</p>
                            <h4>10. Modificaciones</h4>
                            <p>La Municipalidad se reserva el derecho de modificar estos términos en cualquier momento. Los cambios serán notificados mediante el sistema o por correo electrónico.</p>
                            <h4>11. Contacto</h4>
                            <p>Para consultas sobre estos términos, diríjase a la <strong>Unidad de Recursos Humanos</strong> de la Municipalidad Distrital de La Victoria, Av. Unión N° 1696, Chiclayo.</p>
                            <hr>
                            <div class="form-check">
                                <input class="form-check-input" type="checkbox" id="cbNoMostrarTerminos">
                                <label class="form-check-label" for="cbNoMostrarTerminos">He leído y acepto los términos. No volver a mostrar este mensaje.</label>
                            </div>
                        </div>
                        <div class="modal-footer">
                            <button type="button" class="btn btn-primary" id="btnCerrarTerminos">Cerrar</button>
                        </div>
                    </div>
                </div>
            </div>
        `;
        document.body.insertAdjacentHTML('beforeend', modalHTML);

        const modalEl = document.getElementById('modalTerminosPostLogin');
        const modal = new bootstrap.Modal(modalEl);
        modal.show();

        document.getElementById('btnCerrarTerminos').addEventListener('click', () => {
            if (document.getElementById('cbNoMostrarTerminos').checked) {
                localStorage.setItem('terminosAceptados', 'true');
            }
            modal.hide();
        });
    }

    // Ejecutar cuando el DOM esté listo
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initModal);
    } else {
        initModal();
    }
})();