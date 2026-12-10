package mx.edu.uth.ws;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import mx.edu.uth.CoordenadaResponse;
import mx.edu.uth.TrayectoActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CapturaService extends Service {

    public static final String ACTION_ACTUALIZACION_CAPTURA = "mx.edu.uth.ACTUALIZACION_CAPTURA";

    private static final String CANAL_ID = "canal_captura";
    private static final int NOTIFICACION_ID = 1;
    private static final long INTERVALO_MS = 10000;

    private NotificationManager manager;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;

    private String usuario = "";
    private String trayecto = "";
    private int puntosEnviados = 0;

    private float distanciaTotalMetros = 0f;
    private Location ultimaUbicacion = null;

    @Override
    public void onCreate() {
        super.onCreate();
        manager = getSystemService(NotificationManager.class);
        crearCanal();

        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);
        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_MS)
                .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location ubicacion = locationResult.getLastLocation();
                if (ubicacion != null) {
                    actualizarDistancia(ubicacion);
                    guardarCoordenada(ubicacion.getLatitude(), ubicacion.getLongitude());
                }
            }
        };
    }

    @SuppressLint("MissingPermission")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (intent.hasExtra("usuario")) {
                usuario = intent.getStringExtra("usuario");
            }
            if (intent.hasExtra("trayecto")) {
                trayecto = intent.getStringExtra("trayecto");
            }
        }

        puntosEnviados = 0;
        distanciaTotalMetros = 0f;
        ultimaUbicacion = null;

        Notification notificacion = crearNotificacion();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICACION_ID, notificacion,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(NOTIFICACION_ID, notificacion);
        }

        clienteUbicacion.removeLocationUpdates(locationCallback);
        clienteUbicacion.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());

        return START_STICKY;
    }

    private void actualizarDistancia(Location nuevaUbicacion) {
        if (ultimaUbicacion != null) {
            float metros = ultimaUbicacion.distanceTo(nuevaUbicacion);
            if (metros >= 2.0f) {
                distanciaTotalMetros += metros;
            }
        }
        ultimaUbicacion = nuevaUbicacion;
    }

    private void guardarCoordenada(double latitud, double longitud) {
        WebApiAdapter.getApiService()
                .guardarCoordenada(usuario, trayecto, latitud, longitud)
                .enqueue(new Callback<CoordenadaResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CoordenadaResponse> call,
                                           @NonNull Response<CoordenadaResponse> response) {
                        CoordenadaResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isGuardado()) {
                            puntosEnviados++;
                            Log.d("CapturaService", "Coordenada guardada: " + puntosEnviados);
                            manager.notify(NOTIFICACION_ID, crearNotificacion());
                            notificarActivity(latitud, longitud, true);
                        } else {
                            Log.e("CapturaService", "Error al guardar coordenada (" + response.code() + ")");
                            notificarActivity(latitud, longitud, false);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<CoordenadaResponse> call, @NonNull Throwable t) {
                        Log.e("CapturaService", "Fallo de conexión al guardar coordenada: " + t.getMessage());
                        notificarActivity(latitud, longitud, false);
                    }
                });
    }

    private void notificarActivity(double latitud, double longitud, boolean exito) {
        Intent broadcastIntent = new Intent(ACTION_ACTUALIZACION_CAPTURA);
        broadcastIntent.setPackage(getPackageName());
        broadcastIntent.putExtra("latitud", latitud);
        broadcastIntent.putExtra("longitud", longitud);
        broadcastIntent.putExtra("puntosEnviados", puntosEnviados);
        broadcastIntent.putExtra("distanciaMetros", distanciaTotalMetros);
        broadcastIntent.putExtra("exito", exito);
        sendBroadcast(broadcastIntent);
    }

    @Override
    public void onDestroy() {
        if (clienteUbicacion != null && locationCallback != null) {
            clienteUbicacion.removeLocationUpdates(locationCallback);
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void crearCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(
                    CANAL_ID, "Captura de Ubicación", NotificationManager.IMPORTANCE_LOW);
            canal.setDescription("Muestra la captura de coordenadas en segundo plano");
            manager.createNotificationChannel(canal);
        }
    }

    private Notification crearNotificacion() {
        Intent abrir = new Intent(this, TrayectoActivity.class);
        abrir.putExtra("usuario", usuario);
        abrir.putExtra("trayecto", trayecto);
        abrir.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendiente = PendingIntent.getActivity(
                this, 0, abrir, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String nombreTrayecto = (trayecto != null && !trayecto.isEmpty()) ? trayecto : "Trayecto";
        String texto = nombreTrayecto + " · " + puntosEnviados + " puntos enviados";

        return new NotificationCompat.Builder(this, CANAL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("GPS 360 · Captura activa")
                .setContentText(texto)
                .setContentIntent(pendiente)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }
}
