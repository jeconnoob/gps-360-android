package mx.edu.uth;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.ws.CapturaService;

public class TrayectoActivity extends AppCompatActivity {

    private EditText etTrayecto;
    private Button btnCaptura;
    private Button btnPausar;

    private Chronometer chronometerTiempo;
    private TextView tvDistancia;
    private TextView tvUltimaCoordenada;
    private TextView tvEstado;

    private boolean capturando = false;
    private boolean pausado = false;
    private long tiempoPausado = 0;

    private String usuario;
    private String trayecto;

    private final BroadcastReceiver capturaReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && CapturaService.ACTION_ACTUALIZACION_CAPTURA.equals(intent.getAction())) {
                double latitud = intent.getDoubleExtra("latitud", 0);
                double longitud = intent.getDoubleExtra("longitud", 0);
                int puntos = intent.getIntExtra("puntosEnviados", 0);
                float distancia = intent.getFloatExtra("distanciaMetros", 0f);
                boolean exito = intent.getBooleanExtra("exito", true);

                tvUltimaCoordenada.setText(String.format(Locale.US, "Última: %.7f, %.7f", latitud, longitud));

                if (distancia < 1000) {
                    tvDistancia.setText(String.format(Locale.US, "Distancia: %.0f m", distancia));
                } else {
                    tvDistancia.setText(String.format(Locale.US, "Distancia: %.2f km", distancia / 1000f));
                }

                if (exito) {
                    tvEstado.setText("Capturando... puntos enviados: " + puntos);
                } else {
                    tvEstado.setText("Sin conexión o error al guardar (" + puntos + " puntos)");
                }
            }
        }
    };

    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> {
                        Boolean fineAccess = resultado.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        Boolean postNotifications = true;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            postNotifications = resultado.get(Manifest.permission.POST_NOTIFICATIONS);
                        }

                        if (Boolean.TRUE.equals(fineAccess) && Boolean.TRUE.equals(postNotifications)) {
                            iniciarCaptura();
                        } else {
                            Toast.makeText(this,
                                    "Se requieren los permisos de ubicación y notificaciones",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trayecto);

        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        btnPausar = findViewById(R.id.btnPausar);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        chronometerTiempo = findViewById(R.id.chronometerTiempo);
        tvDistancia = findViewById(R.id.tvDistancia);

        usuario = getIntent().getStringExtra("usuario");
        if (usuario == null) {
            usuario = "Invitado";
        }

        btnCaptura.setOnClickListener(v -> {
            if (capturando) {
                detenerCaptura();
            } else {
                validarYComenzar();
            }
        });

        btnPausar.setOnClickListener(v -> alternarPausa());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (capturando) {
                    Toast.makeText(TrayectoActivity.this,
                            "Detén la captura antes de salir", Toast.LENGTH_SHORT).show();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(CapturaService.ACTION_ACTUALIZACION_CAPTURA);
        ContextCompat.registerReceiver(this, capturaReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            unregisterReceiver(capturaReceiver);
        } catch (Exception ignored) {}
    }

    private void validarYComenzar() {
        trayecto = etTrayecto.getText().toString().trim();
        if (trayecto.isEmpty()) {
            etTrayecto.setError("Escribe el nombre del trayecto");
            return;
        }

        List<String> permisosFaltantes = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            permisosFaltantes.add(Manifest.permission.ACCESS_FINE_LOCATION);
            permisosFaltantes.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permisosFaltantes.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (permisosFaltantes.isEmpty()) {
            iniciarCaptura();
        } else {
            permisosLauncher.launch(permisosFaltantes.toArray(new String[0]));
        }
    }

    private void iniciarCaptura() {
        Intent serviceIntent = new Intent(this, CapturaService.class);
        serviceIntent.putExtra("usuario", usuario);
        serviceIntent.putExtra("trayecto", trayecto);
        ContextCompat.startForegroundService(this, serviceIntent);

        capturando = true;
        pausado = false;
        tiempoPausado = 0;

        tvDistancia.setText("Distancia: 0 m");
        tvUltimaCoordenada.setText("Última: Esperando...");
        tvEstado.setText("Capturando en segundo plano...");

        chronometerTiempo.setBase(SystemClock.elapsedRealtime());
        chronometerTiempo.start();

        etTrayecto.setEnabled(false);
        btnCaptura.setText("Detener Captura");
        btnPausar.setEnabled(true);
        btnPausar.setText("Pausar");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void alternarPausa() {
        if (!capturando) return;

        if (!pausado) {
            tiempoPausado = SystemClock.elapsedRealtime() - chronometerTiempo.getBase();
            chronometerTiempo.stop();
            pausado = true;
            btnPausar.setText("Reanudar");
            tvEstado.setText("Captura en pausa");
        } else {
            chronometerTiempo.setBase(SystemClock.elapsedRealtime() - tiempoPausado);
            chronometerTiempo.start();
            pausado = false;
            btnPausar.setText("Pausar");
            tvEstado.setText("Capturando en segundo plano...");
        }
    }

    private void detenerCaptura() {
        Intent serviceIntent = new Intent(this, CapturaService.class);
        stopService(serviceIntent);

        capturando = false;
        pausado = false;

        chronometerTiempo.stop();

        etTrayecto.setEnabled(true);
        btnCaptura.setText("Iniciar Captura");
        btnPausar.setEnabled(false);
        btnPausar.setText("Pausar");
        tvEstado.setText("Captura detenida");
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
}
