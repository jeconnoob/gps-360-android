# GPS 360

## El problema que resuelve

Registrar un recorrido a mano no permite saber con precisión por dónde se pasó, cuánto duró ni qué distancia se recorrió, y consultarlo después es difícil sin una representación visual. GPS 360 resuelve eso: es una aplicación Android en Java, desarrollada en equipo, que captura trayectos con GPS en tiempo real, permite pausarlos y reanudarlos, muestra el cronómetro y la distancia durante la captura, guarda los trayectos para consultarlos en una lista, dibuja la ruta recorrida en un mapa e incorpora buscador de rutas y notificaciones.

---

Enlace al repositorio GPS_360 en GitHub.
https://github.com/jeconnoob/GPS-360-Versi-n-2.0-de-la-app-de-trayectos.git
 - Nombre de la app y descripción de la versión 2.0
GPS_360 Versión 2.0 - Aplicación de captura y consulta de trayectos GPS
    - Integrantes del equipo y el módulo de cada uno

Jessica Arely Aparicio García (jeconnoob)

Katherine Juarez Ramirez (kathjuarez01)

Maria Leticia Perez Coraza (Maria100225)

Betsabeth Ramirez Juarez (3525130774-wq)

Cristopher Paredes Solis (Hichigo36100-stars)

Modulo en el que trabajó cada integrante:
Jessica: Módulo de inicio de sesión, cambios de icono y manejo de versiones.
Katherine: Módulo de captura de trayectos: pausa, reanudación, cronómetro y distancia en tiempo real.
Maria: Módulo de lista de trayectos: buscador, ordenamiento y tarjetas de trayectos.
Betsabeth: Módulo de diseño y tema visual: paleta de colores, tema general, dimensiones y menú.
Cristopher: Módulo de versiones y ajustes (con jeconnoob).
- Lista de mejoras de la versión 2.0 (con commits)

1. Captura de trayectos (kathjuarez01)
Pausa y reanudación: Se implementó la funcionalidad para pausar y reanudar la captura de trayectos (Implementa funcionalidad de pausa y reanudacion en la captura de trayectos).
Cronómetro y distancia en tiempo real: Se agregaron un cronómetro y el cálculo de distancia recorrida en tiempo real (Agrega cronometro y calculo de distancia recorrida en tiempo real), junto con su botón de pausa en el diseño de captura (Agrega cronometro, distancia y boton de pausa en el diseño de captura).

3. Búsqueda, ordenamiento y tarjetas (Maria100225)
Búsqueda y ordenamiento: Se implementó un buscador y opciones de ordenamiento para los trayectos (Implementa el buscador y el ordenamiento de los trayectos), incluyendo búsqueda y ordenamiento por nombre y fecha (Busca y ordena por nombre y fecha los trayectos), además de opciones para ordenar por más recientes o más antiguos (agregue las opciones para el ordenamiento, mas recientes o mas antiguos).
Tarjetas de trayectos: Se mejoró el diseño de las tarjetas de trayectos (mejora del diseño de las tarjetas de trayectos).

3. Estilo visual y tema GPS 360 (3525130774-wq)
Paleta de colores y tema: Se incorporó la paleta de colores GPS 360 en colors.xml (Agrega paleta de colores GPS 360 en colors.xml) y se aplicó el tema general en themes.xml (Aplica tema general GPS 360 en themes.xml).
Dimensiones y menú: Se agregaron medidas generales en dimens.xml (Agrega medidas generales GPS 360 en dimens.xml) y se unificó el fondo del menú con la paleta GPS 360 (Unifica fondo del Menú con la paleta GPS 360).

4. Ajustes de ícono y versiones (jeconnoob y Hichigo36100-stars)
Cambio de ícono: Se actualizó el ícono en el commit cambié el icono --jessica.

Versiones: Se registró un commit de versiones el 3 de diciembre de 2026 (427e839).
 - Capturas de pantalla de la app
<img width="272" height="612" alt="image" src="https://github.com/user-attachments/assets/12312518-b18d-441b-a585-62eb3fc28b17" />
<img width="293" height="638" alt="image" src="https://github.com/user-attachments/assets/a62b2cab-2083-4253-8838-695e7bad37ed" />
<img width="286" height="633" alt="image" src="https://github.com/user-attachments/assets/dd2cccec-8531-4c5e-b727-dae54dc6d357" />
<img width="291" height="633" alt="image" src="https://github.com/user-attachments/assets/237baf85-d395-408f-89fe-b487e73dae6b" />
<img width="287" height="635" alt="image" src="https://github.com/user-attachments/assets/4277ab11-d424-4582-8c07-c40f698f4f7c" />

---

## Requisitos e instalación

### Requisitos

- Android Studio en una versión reciente, con el SDK de Android instalado (el proyecto compila con SDK 36 y funciona desde Android 7.0, API 24).
- Un emulador o un dispositivo Android con GPS y conexión a internet, para la captura de ubicación, el mapa y la comunicación con el servicio web.
- Una clave de Google Maps: el proyecto la lee desde `local.properties` con la variable `MAPS_API_KEY` (ese archivo no se sube al repositorio).

### Instalación y ejecución

1. Clona el repositorio:

   ```bash
   git clone https://github.com/jeconnoob/gps-360-android.git
   ```

2. Abre la carpeta del proyecto en Android Studio.
3. Espera a que se sincronice Gradle y se descarguen las dependencias.
4. Si hace falta, agrega tu clave en `local.properties`: `MAPS_API_KEY=tu_clave`.
5. Ejecuta la app en un emulador o en un dispositivo Android y acepta el permiso de ubicación cuando lo solicite.
