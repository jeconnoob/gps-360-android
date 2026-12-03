package mx.edu.uth;

import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.dto.Coordenada;
import mx.edu.uth.dto.DetalleTrayectoResponse;
import mx.edu.uth.dto.EliminaTrayectoResponse;
import mx.edu.uth.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaTrayectoActivity extends AppCompatActivity {
    private MapView mapa;
    private TextView tvResumen, tvDistanciaInfo, tvDuracionInfo;
    private Button btnElimina;
    private FloatingActionButton fabCentrar;
    private String usuario;
    private String trayecto;
    private List<GeoPoint> puntosTrayecto = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(getCacheDir());
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_mapa_trayecto);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        usuario = getIntent().getStringExtra("usuario");
        trayecto = getIntent().getStringExtra("trayecto");

        if (usuario == null) usuario = "invitado";
        if (trayecto == null) trayecto = "Sin nombre";

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(trayecto);
        tvResumen = findViewById(R.id.tvResumen);
        tvDistanciaInfo = findViewById(R.id.tvDistanciaInfo);
        tvDuracionInfo = findViewById(R.id.tvDuracionInfo);
        btnElimina = findViewById(R.id.btnElimina);
        fabCentrar = findViewById(R.id.fabCentrar);

        btnElimina.setOnClickListener(v -> eliminarTrayecto());
        fabCentrar.setOnClickListener(v -> centrarRuta());

        mapa = findViewById(R.id.mapa);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(15.0);

        cargarCoordenadas();
    }

    private void centrarRuta() {
        if (!puntosTrayecto.isEmpty()) {
            BoundingBox boundingBox = BoundingBox.fromGeoPoints(puntosTrayecto);
            mapa.zoomToBoundingBox(boundingBox, true, 120);
        } else {
            Toast.makeText(this, "No hay ruta que centrar", Toast.LENGTH_SHORT).show();
        }
    }

    public void cargarCoordenadas() {
        WebApiAdapter.getApiService().getCoordenadas(usuario, trayecto)
                .enqueue(new Callback<DetalleTrayectoResponse>() {
                    @Override
                    public void onResponse(Call<DetalleTrayectoResponse> call,
                                           Response<DetalleTrayectoResponse> response) {
                        DetalleTrayectoResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isEncontrado()) {
                            tvResumen.setText("Puntos registrados: " + body.getCoordenadas().size());
                            dibujarTrayecto(body.getCoordenadas());
                        } else {
                            tvResumen.setText("No se encontraron coordenadas.");
                            tvDistanciaInfo.setText("Distancia: 0 m");
                            tvDuracionInfo.setText("Duración: 0 min");
                        }
                    }

                    @Override
                    public void onFailure(Call<DetalleTrayectoResponse> call, Throwable t) {
                        tvResumen.setText("Error: " + t.getMessage());
                    }
                });
    }

    private void eliminarTrayecto() {
        WebApiAdapter.getApiService().eliminarTrayecto(usuario, trayecto)
                .enqueue(new Callback<EliminaTrayectoResponse>() {
                    @Override
                    public void onResponse(Call<EliminaTrayectoResponse> call,
                                           Response<EliminaTrayectoResponse> response) {
                        EliminaTrayectoResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isEliminado()) {
                            Toast.makeText(MapaTrayectoActivity.this, "Trayecto eliminado", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            String msg = (body != null) ? body.getMensaje() : "Error al eliminar";
                            Toast.makeText(MapaTrayectoActivity.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<EliminaTrayectoResponse> call, Throwable t) {
                        Toast.makeText(MapaTrayectoActivity.this, "Sin conexión", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void dibujarTrayecto(List<Coordenada> coordenadas) {
        if (coordenadas == null || coordenadas.isEmpty()) return;

        puntosTrayecto.clear();
        float distanciaTotal = 0;
        Coordenada anterior = null;

        for (Coordenada c : coordenadas) {
            GeoPoint gp = new GeoPoint(c.getLatitud(), c.getLongitud());
            puntosTrayecto.add(gp);

            if (anterior != null) {
                float[] results = new float[1];
                Location.distanceBetween(anterior.getLatitud(), anterior.getLongitud(),
                        c.getLatitud(), c.getLongitud(), results);
                distanciaTotal += results[0];
            }
            anterior = c;
        }

        // Mostrar Distancia
        if (distanciaTotal < 1000) {
            tvDistanciaInfo.setText(String.format(Locale.getDefault(), "Distancia: %.1f m", distanciaTotal));
        } else {
            tvDistanciaInfo.setText(String.format(Locale.getDefault(), "Distancia: %.2f km", distanciaTotal / 1000f));
        }

        // Calcular y mostrar Duración
        calcularDuracion(coordenadas.get(0).getFecha_registro(), coordenadas.get(coordenadas.size() - 1).getFecha_registro());

        // Configurar Polilínea (Color personalizado)
        Polyline linea = new Polyline(mapa);
        linea.setPoints(puntosTrayecto);
        linea.getOutlinePaint().setColor(Color.parseColor("#3975D7")); // Azul personalizado
        linea.getOutlinePaint().setStrokeWidth(12f);
        linea.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        mapa.getOverlays().add(linea);

        // Marcador de INICIO (Personalizado)
        Marker startMarker = new Marker(mapa);
        startMarker.setPosition(puntosTrayecto.get(0));
        startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        startMarker.setTitle("Punto de Partida");
        startMarker.setSnippet("Hora: " + extraerHora(coordenadas.get(0).getFecha_registro()));
        Drawable startIcon = ContextCompat.getDrawable(this, android.R.drawable.ic_menu_myplaces);
        if (startIcon != null) {
            startIcon.setTint(Color.GREEN);
            startMarker.setIcon(startIcon);
        }
        mapa.getOverlays().add(startMarker);

        // Marcador de FIN (Personalizado)
        Marker endMarker = new Marker(mapa);
        endMarker.setPosition(puntosTrayecto.get(puntosTrayecto.size() - 1));
        endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        endMarker.setTitle("Destino Final");
        endMarker.setSnippet("Hora: " + extraerHora(coordenadas.get(coordenadas.size() - 1).getFecha_registro()));
        Drawable endIcon = ContextCompat.getDrawable(this, android.R.drawable.ic_menu_recent_history);
        if (endIcon != null) {
            endIcon.setTint(Color.RED);
            endMarker.setIcon(endIcon);
        }
        mapa.getOverlays().add(endMarker);

        centrarRuta();
        mapa.invalidate();
    }

    private void calcularDuracion(String inicio, String fin) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        try {
            Date d1 = sdf.parse(inicio);
            Date d2 = sdf.parse(fin);
            if (d1 != null && d2 != null) {
                long diffMs = d2.getTime() - d1.getTime();
                long diffMin = diffMs / (60 * 1000);
                long diffSec = (diffMs / 1000) % 60;
                tvDuracionInfo.setText(String.format(Locale.getDefault(), "Duración: %d min %d seg", diffMin, diffSec));
            }
        } catch (ParseException e) {
            tvDuracionInfo.setText("Duración: --");
        }
    }

    private String extraerHora(String fechaCompleta) {
        try {
            SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            SimpleDateFormat sdfOutput = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            Date date = sdfInput.parse(fechaCompleta);
            return (date != null) ? sdfOutput.format(date) : "";
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapa.onPause();
    }
}
