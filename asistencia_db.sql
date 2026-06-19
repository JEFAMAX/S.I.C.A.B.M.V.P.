CREATE DATABASE  IF NOT EXISTS `asistencia_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `asistencia_db`;
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: asistencia_db
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `areas`
--

DROP TABLE IF EXISTS `areas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `areas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `nombre` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `areas`
--

LOCK TABLES `areas` WRITE;
/*!40000 ALTER TABLE `areas` DISABLE KEYS */;
INSERT INTO `areas` VALUES (4,'Administración y Finanzas'),(1,'Alcaldía'),(9,'Asesoría Jurídica'),(7,'Contabilidad'),(14,'Defensa Civil'),(12,'Desarrollo Social y Participación Vecinal'),(10,'Desarrollo Urbano y Rural'),(2,'Gerencia Municipal'),(15,'Imagen Institucional y Comunicaciones'),(8,'Logística y Control Patrimonial'),(5,'Recursos Humanos'),(13,'Registro Civil'),(3,'Secretaría General'),(11,'Servicios Públicos y Gestión Ambiental'),(16,'Tecnologías de la Información'),(6,'Tesorería');
/*!40000 ALTER TABLE `areas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `auditoria_logs`
--

DROP TABLE IF EXISTS `auditoria_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auditoria_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_dni` varchar(255) DEFAULT NULL,
  `accion` varchar(255) NOT NULL,
  `detalle` varchar(255) DEFAULT NULL,
  `fecha_hora` datetime NOT NULL,
  `ip_origen` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `auditoria_logs`
--

LOCK TABLES `auditoria_logs` WRITE;
/*!40000 ALTER TABLE `auditoria_logs` DISABLE KEYS */;
INSERT INTO `auditoria_logs` VALUES (1,'16593352','LOGIN','Inicio de sesión exitoso','2026-05-12 10:53:47',NULL),(2,'88888888','LOGIN','Inicio de sesión exitoso','2026-05-12 11:26:33',NULL),(3,'88888888','LOGIN','Inicio de sesión exitoso','2026-05-12 11:29:08',NULL),(4,'16593352','LOGIN','Inicio de sesión exitoso','2026-05-12 11:29:59',NULL),(5,'88888888','LOGIN','Inicio de sesión exitoso','2026-05-12 11:41:59',NULL),(6,'16593352','LOGIN','Inicio de sesión exitoso','2026-05-12 11:42:28',NULL),(7,'66666666','LOGIN','Inicio de sesión exitoso','2026-05-12 11:44:52',NULL),(8,'16593352','LOGIN','Inicio de sesión exitoso','2026-05-12 12:13:41',NULL),(9,'88888888','LOGIN','Inicio de sesión exitoso','2026-05-12 12:14:56',NULL),(10,'88888888','LOGIN','Inicio de sesión exitoso','2026-05-12 12:19:36',NULL),(11,'72320641','LOGIN','Inicio de sesión exitoso','2026-05-12 12:32:07',NULL),(12,'72320641','LOGIN','Inicio de sesión exitoso','2026-05-12 12:38:15',NULL),(13,'66666666','LOGIN','Inicio de sesión exitoso','2026-05-12 12:38:36',NULL);
/*!40000 ALTER TABLE `auditoria_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `feriados`
--

DROP TABLE IF EXISTS `feriados`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `feriados` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha` date NOT NULL,
  `descripcion` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `fecha` (`fecha`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `feriados`
--

LOCK TABLES `feriados` WRITE;
/*!40000 ALTER TABLE `feriados` DISABLE KEYS */;
/*!40000 ALTER TABLE `feriados` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `horarios_especiales`
--

DROP TABLE IF EXISTS `horarios_especiales`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `horarios_especiales` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha` date NOT NULL,
  `descripcion` varchar(255) NOT NULL,
  `hora_entrada` time DEFAULT NULL,
  `hora_salida` time DEFAULT NULL,
  `laborable` bit(1) NOT NULL DEFAULT b'1',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `horarios_especiales`
--

LOCK TABLES `horarios_especiales` WRITE;
/*!40000 ALTER TABLE `horarios_especiales` DISABLE KEYS */;
/*!40000 ALTER TABLE `horarios_especiales` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `horarios_usuarios`
--

DROP TABLE IF EXISTS `horarios_usuarios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `horarios_usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `hora_entrada` time NOT NULL,
  `hora_salida` time NOT NULL,
  `horas_maximas` int NOT NULL,
  `horas_contrato` double DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `usuario_id` (`usuario_id`),
  CONSTRAINT `horarios_usuarios_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `horarios_usuarios`
--

LOCK TABLES `horarios_usuarios` WRITE;
/*!40000 ALTER TABLE `horarios_usuarios` DISABLE KEYS */;
/*!40000 ALTER TABLE `horarios_usuarios` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `preguntas`
--

DROP TABLE IF EXISTS `preguntas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `preguntas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `texto` varchar(500) NOT NULL,
  `categoria` varchar(255) NOT NULL,
  `tipo_respuesta` varchar(255) NOT NULL,
  `opciones` varchar(300) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=35 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `preguntas`
--

LOCK TABLES `preguntas` WRITE;
/*!40000 ALTER TABLE `preguntas` DISABLE KEYS */;
INSERT INTO `preguntas` VALUES (1,'¿Cómo te sentiste hoy en general?','EMOCIONAL','LIKERT','[\"Muy mal\",\"Mal\",\"Normal\",\"Bien\",\"Muy bien\"]'),(2,'¿Has sentido ansiedad en los últimos días?','EMOCIONAL','LIKERT','[\"Nada\",\"Poco\",\"Moderado\",\"Bastante\",\"Mucho\"]'),(3,'¿Qué emoción predominó hoy?','EMOCIONAL','SELECCION_MULTIPLE','[\"Alegría\",\"Tristeza\",\"Enojo\",\"Calma\",\"Ansiedad\"]'),(4,'¿Cuántas horas dormiste anoche?','HABITOS','LIKERT','[\"Menos de 5\",\"5-6\",\"7-8\",\"Más de 8\"]'),(5,'¿Hiciste actividad física hoy?','HABITOS','SI_NO',NULL),(6,'¿Cuánto tiempo pasaste en redes sociales?','HABITOS','TEXTO_CORTO',NULL),(7,'¿Te sentiste apoyado por alguien hoy?','SOCIAL','LIKERT','[\"Nada\",\"Poco\",\"Normal\",\"Bastante\",\"Mucho\"]'),(8,'¿Tuviste algún conflicto reciente?','SOCIAL','SI_NO',NULL),(9,'¿Qué tan estresado te sentiste hoy?','ESTRES','LIKERT','[\"Nada\",\"Poco\",\"Moderado\",\"Bastante\",\"Extremo\"]'),(10,'¿Cómo manejaste ese estrés?','ESTRES','TEXTO_CORTO',NULL),(11,'¿Has tenido pensamientos negativos recurrentes?','PENSAMIENTOS','SI_NO',NULL),(12,'¿Te cuesta concentrarte?','PENSAMIENTOS','LIKERT','[\"Nunca\",\"Rara vez\",\"A veces\",\"Frecuentemente\",\"Siempre\"]'),(13,'¿Te sentiste motivado hoy?','MOTIVACION','LIKERT','[\"Nada\",\"Poco\",\"Normal\",\"Bastante\",\"Mucho\"]'),(14,'¿Tienes metas claras actualmente?','MOTIVACION','SI_NO',NULL),(15,'¿Te sientes satisfecho contigo mismo?','AUTOPERCEPCION','LIKERT','[\"Nada\",\"Poco\",\"Normal\",\"Bastante\",\"Mucho\"]'),(16,'¿Cambiarías algo de tu vida actual?','AUTOPERCEPCION','TEXTO_CORTO',NULL),(17,'¿Ocurrió algo importante hoy?','EVENTOS','SI_NO',NULL),(18,'¿Algo te hizo feliz hoy?','EVENTOS','TEXTO_CORTO',NULL),(19,'Poco interés o placer en hacer las cosas','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(20,'Sentirse desanimado/a, deprimido/a o sin esperanza','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(21,'Dificultad para conciliar el sueño, mantenerse dormido/a o dormir demasiado','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(22,'Sentirse cansado/a o con poca energía','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(23,'Poco apetito o comer en exceso','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(24,'Sentirse mal consigo mismo/a, fracasado/a o haber defraudado a su familia','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(25,'Dificultad para concentrarse en cosas (leer el periódico, ver TV)','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(26,'Moverse o hablar tan despacio que otros lo notan, o al contrario, estar tan inquieto/a que se mueve más de lo normal','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(27,'Pensamientos de hacerse daño a sí mismo/a o estar mejor muerto/a','PHQ9','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(28,'Sentirse nervioso/a, ansioso/a o con los nervios de punta','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(29,'No poder dejar de preocuparse o controlar la preocupación','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(30,'Preocuparse demasiado por diferentes cosas','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(31,'Dificultad para relajarse','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(32,'Estar tan inquieto/a que cuesta estarse quieto','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(33,'Irritarse o enfadarse fácilmente','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]'),(34,'Sentir miedo como si algo terrible fuera a pasar','GAD7','LIKERT','[\"Ningún día\",\"Varios días\",\"Más de la mitad de los días\",\"Casi todos los días\"]');
/*!40000 ALTER TABLE `preguntas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `registros_asistencia`
--

DROP TABLE IF EXISTS `registros_asistencia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `registros_asistencia` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `fecha_hora` datetime NOT NULL,
  `tipo` varchar(255) NOT NULL,
  `estado` varchar(255) NOT NULL,
  `horas_trabajadas` double DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `usuario_id` (`usuario_id`),
  CONSTRAINT `registros_asistencia_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `registros_asistencia`
--

LOCK TABLES `registros_asistencia` WRITE;
/*!40000 ALTER TABLE `registros_asistencia` DISABLE KEYS */;
/*!40000 ALTER TABLE `registros_asistencia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `respuestas_usuario`
--

DROP TABLE IF EXISTS `respuestas_usuario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `respuestas_usuario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `pregunta_id` bigint NOT NULL,
  `fecha_respuesta` date NOT NULL,
  `valor` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `pregunta_id` (`pregunta_id`),
  KEY `idx_resp_usuario_pregunta` (`usuario_id`,`pregunta_id`,`fecha_respuesta`),
  CONSTRAINT `respuestas_usuario_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `respuestas_usuario_ibfk_2` FOREIGN KEY (`pregunta_id`) REFERENCES `preguntas` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `respuestas_usuario`
--

LOCK TABLES `respuestas_usuario` WRITE;
/*!40000 ALTER TABLE `respuestas_usuario` DISABLE KEYS */;
/*!40000 ALTER TABLE `respuestas_usuario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `solicitudes`
--

DROP TABLE IF EXISTS `solicitudes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `solicitudes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `tipo` varchar(255) NOT NULL,
  `motivo` varchar(255) DEFAULT NULL,
  `fecha_solicitada` date NOT NULL,
  `estado` varchar(255) NOT NULL,
  `fecha_creacion` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `usuario_id` (`usuario_id`),
  CONSTRAINT `solicitudes_ibfk_1` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `solicitudes`
--

LOCK TABLES `solicitudes` WRITE;
/*!40000 ALTER TABLE `solicitudes` DISABLE KEYS */;
/*!40000 ALTER TABLE `solicitudes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `solicitudes_correccion`
--

DROP TABLE IF EXISTS `solicitudes_correccion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `solicitudes_correccion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tipo` varchar(50) NOT NULL,
  `motivo` varchar(500) NOT NULL,
  `fecha` date DEFAULT NULL,
  `hora_entrada` time DEFAULT NULL,
  `hora_salida` time DEFAULT NULL,
  `estado` varchar(20) NOT NULL DEFAULT 'PENDIENTE',
  `solicitante_id` bigint NOT NULL,
  `validador_id` bigint DEFAULT NULL,
  `fecha_creacion` datetime DEFAULT NULL,
  `fecha_validacion` datetime DEFAULT NULL,
  `comentario_validacion` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `solicitante_id` (`solicitante_id`),
  KEY `validador_id` (`validador_id`),
  CONSTRAINT `solicitudes_correccion_ibfk_1` FOREIGN KEY (`solicitante_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `solicitudes_correccion_ibfk_2` FOREIGN KEY (`validador_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `solicitudes_correccion`
--

LOCK TABLES `solicitudes_correccion` WRITE;
/*!40000 ALTER TABLE `solicitudes_correccion` DISABLE KEYS */;
/*!40000 ALTER TABLE `solicitudes_correccion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `solicitudes_recuperacion`
--

DROP TABLE IF EXISTS `solicitudes_recuperacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `solicitudes_recuperacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `dni` varchar(255) DEFAULT NULL,
  `contacto` varchar(255) DEFAULT NULL,
  `estado` varchar(255) DEFAULT NULL,
  `fecha_creacion` datetime DEFAULT NULL,
  `password_temporal_plano` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `solicitudes_recuperacion`
--

LOCK TABLES `solicitudes_recuperacion` WRITE;
/*!40000 ALTER TABLE `solicitudes_recuperacion` DISABLE KEYS */;
/*!40000 ALTER TABLE `solicitudes_recuperacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuarios`
--

DROP TABLE IF EXISTS `usuarios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `bloqueado` bit(1) NOT NULL,
  `correo` varchar(255) DEFAULT NULL,
  `dni` varchar(255) NOT NULL,
  `nombre` varchar(255) DEFAULT NULL,
  `apellido` varchar(255) DEFAULT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `estado` bit(1) NOT NULL,
  `intentos_fallidos` int NOT NULL,
  `password` varchar(255) DEFAULT NULL,
  `rol` enum('ADMIN','JEFE','OPERADOR','PRACTICANTE','RRHH') DEFAULT NULL,
  `password_temporal` varchar(255) DEFAULT NULL,
  `expiracion_temporal` datetime DEFAULT NULL,
  `CAMBIO PASSWORD_requerido` tinyint(1) DEFAULT '0',
  `personalidad` varchar(255) DEFAULT NULL,
  `fecha_ultima_encuesta` date DEFAULT NULL,
  `area_id` bigint DEFAULT NULL,
  `fecha_ultimo_cambio_area` date DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKggd9d47p8x7m0ajavk1ayuyqs` (`dni`),
  KEY `area_id` (`area_id`),
  CONSTRAINT `usuarios_ibfk_1` FOREIGN KEY (`area_id`) REFERENCES `areas` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuarios`
--

LOCK TABLES `usuarios` WRITE;
/*!40000 ALTER TABLE `usuarios` DISABLE KEYS */;
INSERT INTO `usuarios` VALUES (1,_binary '\0','admin@munilavictoria.gob.pe','16593352','Administrador','Principal','1990-01-01',_binary '',0,'$2a$10$hAsbhPs9dXmKV3KluDuTKeE2KU2AuBtdvZPqcFT3hJefKHTG/v95K','ADMIN',NULL,NULL,0,NULL,NULL,16,NULL),(14,_binary '\0','operador1@munilavictoria.gob.pe','66666666','Operador Uno','Principal','1994-11-12',_binary '',0,'$2a$10$MkZRiJ7aDGGOg7o3R95pp.hQxzBfZZ.AKfNk6Y832wrle7atWCDaS','OPERADOR',NULL,NULL,0,NULL,NULL,5,NULL),(15,_binary '\0','operador2@munilavictoria.gob.pe','77777777','Operador Dos','Principal','1994-11-17',_binary '',0,'$2a$10$kN45hY/Qhadi.b2d78m0ZeDBphj0crlU6MTRoz1ZJJ8xzwTDUw4uq','OPERADOR',NULL,NULL,0,NULL,NULL,5,NULL),(16,_binary '\0','rrhh@munilavictoria.gob.pe','88888888','María Recursos','Humanos','1990-05-12',_binary '',0,'$2a$10$14YOaO5dytmZOWqyCvKx..J8GzMTmiYVcKI323J6QPJPHwajqEl9e','RRHH',NULL,NULL,0,NULL,NULL,5,NULL),(17,_binary '\0','jefesistemas@muni.gob.pe','11111111','Jefe Sistemas','Principal','1991-02-16',_binary '',0,'$2a$10$SdGNniSNb4hH98Vf4nMfZe5o7TG.V0XxbNu7cuFFtxViKdpffpd9O','JEFE',NULL,NULL,0,NULL,NULL,16,NULL),(18,_binary '\0','jefeadmin@muni.gob.pe','22222222','Jefa Administración','Principal','1988-08-16',_binary '',0,'$2a$10$9Tw/Rpg/G9DJpB07RBZrUuMj1MUTkBH3yS5FIcmdDbzyK/efCQ2pK','JEFE',NULL,NULL,0,NULL,NULL,4,NULL),(19,_binary '\0','jefelogistica@muni.gob.pe','33333333','Jefe Logística','Principal','1988-09-17',_binary '',0,'$2a$10$BLPv/E9ZBbXcpNbEWVVdAuMaH4bjTepa8.QXFhDEumkVNK6v1QV2i','JEFE',NULL,NULL,0,NULL,NULL,8,NULL),(20,_binary '\0','jefeservicios@muni.gob.pe','44444444','Jefa Servicios','Principal','1990-05-16',_binary '',0,'$2a$10$OIjlHY3QjIL5CWXK/8CgfuypsQFDTZHUosaopuCaBrTZIpR6zMhQ6','JEFE',NULL,NULL,0,NULL,NULL,11,NULL),(21,_binary '\0','jefesocial@muni.gob.pe','55555555','Jefe Social','Principal','1997-06-19',_binary '',0,'$2a$10$i21Hk6CiF2.Q7bzFWMgI5OdMrY8ktusJSRpSpN.5/R/OKQKPAblTq','JEFE',NULL,NULL,0,NULL,NULL,12,NULL),(22,_binary '\0','ana.prac1@muni.gob.pe','60000001','Ana Practicante','Uno','2000-05-17',_binary '',0,'$2a$10$Vg.CuF2c4qv1aYRLAznY3eqPp/wy8IHf/YLVuUmGs5gIw8pdtFr9i','PRACTICANTE',NULL,NULL,0,NULL,NULL,16,NULL),(23,_binary '\0','luis.prac2@muni.gob.pe','60000002','Luis Practicante','Dos','2000-05-16',_binary '',0,'$2a$10$3TGHMl.t.MSL6XdMWdM1nuap7k7ry.boaOfHnndHRlpVIKhYyGLyq','PRACTICANTE',NULL,NULL,0,NULL,NULL,16,NULL),(24,_binary '\0','correaxd.05@gmail.com','72320641','Stephano Uriel Valentino','Correa Fernández','2005-05-05',_binary '',0,'$2a$10$QKwSihuRtgreQsm5mZGD.OkZ/lJEtLCpt8/WDV4OP/6GaOhy0KB3O','PRACTICANTE',NULL,NULL,0,NULL,NULL,16,NULL),(25,_binary '\0','carlos.prac3@muni.gob.pe','60000003','Carlos Practicante','Tres','2000-05-15',_binary '',0,'$2a$10$KlxU6wg53I6/c1FhZgeQqOAywBFEb7IJpLic2WHSBkgAlQ87loPsm','PRACTICANTE',NULL,NULL,0,NULL,NULL,4,NULL),(26,_binary '\0','diana.prac4@muni.gob.pe','60000004','Diana Practicante','Cuatro','2000-05-13',_binary '',0,'$2a$10$XtLDZxrKDEGGfxAN6nNZ5OMbzqsI9CVfzgXvvyPidX46BEclLaTu.','PRACTICANTE',NULL,NULL,0,NULL,NULL,4,NULL);
/*!40000 ALTER TABLE `usuarios` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-05-12 13:01:20
