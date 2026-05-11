package com.asistencia.sistema.service;
import com.asistencia.sistema.model.Pregunta;
import com.asistencia.sistema.model.RespuestaUsuario;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.PreguntaRepository;
import com.asistencia.sistema.repository.RespuestaUsuarioRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class EncuestaService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PreguntaRepository preguntaRepository;

    @Autowired
    private RespuestaUsuarioRepository respuestaUsuarioRepository;

    private static final int DIAS_ESPERA = 5;
    private static final int PREGUNTAS_POR_ENCUESTA = 4;

    public boolean debeRealizarEncuesta(Usuario usuario) {
        if (usuario.getFechaUltimaEncuesta() == null) return true;
        long dias = ChronoUnit.DAYS.between(usuario.getFechaUltimaEncuesta(), LocalDate.now());
        return dias >= DIAS_ESPERA;
    }

    public List<Pregunta> obtenerPreguntasParaUsuario(Usuario usuario) {
        LocalDate desde = LocalDate.now().minusDays(DIAS_ESPERA);
        List<Long> preguntasRespondidasIds = respuestaUsuarioRepository
                .findPreguntaIdsRespondidasDesde(usuario, desde);

        List<Pregunta> todas = preguntaRepository.findAll();
        List<Pregunta> disponibles = new ArrayList<>();
        for (Pregunta p : todas) {
            if (!preguntasRespondidasIds.contains(p.getId())) {
                disponibles.add(p);
            }
        }

        if (disponibles.size() < PREGUNTAS_POR_ENCUESTA) {
            disponibles = new ArrayList<>(todas);
        }

        Collections.shuffle(disponibles);
        Map<String, List<Pregunta>> porCategoria = new HashMap<>();
        for (Pregunta p : disponibles) {
            porCategoria.computeIfAbsent(p.getCategoria(), k -> new ArrayList<>()).add(p);
        }

        List<Pregunta> seleccionadas = new ArrayList<>();
        for (String cat : porCategoria.keySet()) {
            if (seleccionadas.size() < PREGUNTAS_POR_ENCUESTA && !porCategoria.get(cat).isEmpty()) {
                seleccionadas.add(porCategoria.get(cat).remove(0));
            }
        }
        for (List<Pregunta> lista : porCategoria.values()) {
            while (seleccionadas.size() < PREGUNTAS_POR_ENCUESTA && !lista.isEmpty()) {
                seleccionadas.add(lista.remove(0));
            }
        }

        return seleccionadas;
    }

    public void guardarRespuestas(Usuario usuario, Map<Long, String> respuestas) {
        for (Map.Entry<Long, String> entry : respuestas.entrySet()) {
            Long preguntaId = entry.getKey();
            String valor = entry.getValue();
            Pregunta pregunta = preguntaRepository.findById(preguntaId).orElse(null);
            if (pregunta != null) {
                RespuestaUsuario resp = new RespuestaUsuario();
                resp.setUsuario(usuario);
                resp.setPregunta(pregunta);
                resp.setFechaRespuesta(LocalDate.now());
                resp.setValor(valor);
                respuestaUsuarioRepository.save(resp);
            }
        }
        usuario.setFechaUltimaEncuesta(LocalDate.now());
        usuarioRepository.save(usuario);
    }
}