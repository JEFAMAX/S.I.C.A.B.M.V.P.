package com.asistencia.sistema.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "certificados_emitidos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CertificadosEmitidos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int anio;

    @Column(nullable = false)
    private int numero;

    @Column(nullable = false)
    private LocalDate fechaEmision;

    @ManyToOne
    @JoinColumn(name = "practicante_id", nullable = false)
    private Usuario practicante;

    @ManyToOne
    @JoinColumn(name = "rrhh_id", nullable = false)
    private Usuario rrhh;

    @Column(nullable = false, length = 100)
    private String numeroCertificado;

    @Column(nullable = false, length = 100)
    private String numeroInforme;

    @Column(length = 100)
    private String numeroInformeSecundario;

    // NUEVOS CAMPOS
    private String estadoFirma = "PENDIENTE_FIRMA"; // PENDIENTE_FIRMA, FIRMADO, ERROR_FIRMA
    private String hashSha256;
    private String rutaPdfFirmado;
    private Boolean correoEnviado; // null = aún no se intentó, true = enviado OK, false = falló el envío
}