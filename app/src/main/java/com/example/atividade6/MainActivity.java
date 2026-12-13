package com.example.atividade6;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.button.MaterialButton;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity
        implements OnMapReadyCallback, SensorEventListener {

    private static final int REQUEST_LOCATION = 100;
    private GoogleMap mMap;
    private MaterialButton btnTodos;
    private MaterialButton btnRampa;
    private MaterialButton btnElevador;
    private MaterialButton btnObstaculo;
    private MaterialButton btnMinhaLocalizacao;
    private TextView txtAngulo;
    private ImageView imgBussola;
    private TextView txtDirecao;
    private TextView txtStatusBussola;
    private final ArrayList<Ponto> pontos = new ArrayList<>();
    private final Map<Marker, Ponto> marcadores = new HashMap<>();
    private String filtroAtual = "Todos";
    private SensorManager sensorManager;
    private Sensor acelerometro;
    private Sensor magnetometro;
    private final float[] valoresAcelerometro = new float[3];
    private final float[] valoresMagnetometro = new float[3];
    private boolean acelerometroAtualizado = false;
    private boolean magnetometroAtualizado = false;
    private float anguloSuavizado = 0;
    private boolean primeiraLeitura = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inicializarComponentes();
        configurarFiltros();
        configurarSensores();

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void inicializarComponentes() {

        btnTodos = findViewById(R.id.btnTodos);
        btnRampa = findViewById(R.id.btnRampa);
        btnElevador = findViewById(R.id.btnElevador);
        btnObstaculo = findViewById(R.id.btnObstaculo);
        btnMinhaLocalizacao = findViewById(R.id.btnMinhaLocalizacao);
        txtAngulo = findViewById(R.id.txtAngulo);
        imgBussola = findViewById(R.id.imgBussola);
        txtDirecao = findViewById(R.id.txtDirecao);
        txtStatusBussola = findViewById(R.id.txtStatusBussola);
        //Toast.makeText(this, "Teste", Toast.LENGTH_SHORT).show();
        //txtAngulo.setText("0°");
        btnMinhaLocalizacao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                minhaLocalizacao();
            }
        });
    }

    private void configurarFiltros() {

        btnTodos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                aplicarFiltro("Todos");
            }
        });

        btnRampa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                aplicarFiltro("Rampa");
            }
        });

        btnElevador.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                aplicarFiltro("Elevador");
            }
        });

        btnObstaculo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                aplicarFiltro("Obstáculo");
            }
        });
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        LatLng unir = new LatLng(-8.834792238247644, -63.93886202588228);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(unir, 16));
        carregarPontos();
        mMap.setOnMapClickListener(new GoogleMap.OnMapClickListener() {
            @Override
            public void onMapClick(LatLng coordenadas) {
                abrirCadastroPonto(coordenadas);
            }
        });

        mMap.setOnMarkerClickListener(new GoogleMap.OnMarkerClickListener() {
            @Override
            public boolean onMarkerClick(Marker marker) {

                Ponto ponto = marcadores.get(marker);
                if (ponto != null) {
                    mostrarDetalhes(ponto);
                }

                return true;
            }
        });

        verificarPermissaoLocalizacao();
    }

    private void abrirCadastroPonto(LatLng coordenadas) {

        EditText campoTitulo = new EditText(this);
        campoTitulo.setHint("Nome do local");
        EditText campoDescricao = new EditText(this);
        campoDescricao.setHint("Descrição do ponto");
        campoDescricao.setMinLines(2);
        campoDescricao.setGravity(Gravity.TOP);
        Spinner campoCategoria = new Spinner(this);
        String[] categorias = {"Rampa", "Elevador", "Obstáculo"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categorias);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campoCategoria.setAdapter(adapter);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 10, 40, 10);
        layout.addView(campoTitulo);
        layout.addView(campoCategoria);
        layout.addView(campoDescricao);

        new AlertDialog.Builder(this)
                .setTitle("Cadastrar ponto de acessibilidade")
                .setView(layout)
                .setPositiveButton("Salvar", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String titulo = campoTitulo.getText().toString().trim();
                        String descricao = campoDescricao.getText().toString().trim();
                        String categoria = campoCategoria.getSelectedItem().toString();
                        if (titulo.isEmpty()) {

                            Toast.makeText(MainActivity.this, "Informe o nome do local.", Toast.LENGTH_SHORT).show();

                            return;
                        }
                        Ponto ponto = new Ponto(titulo, categoria, descricao, coordenadas.latitude, coordenadas.longitude);
                        pontos.add(ponto);
                        salvarPontos();
                        atualizarMarcadores();

                        Toast.makeText(MainActivity.this, "Ponto cadastrado com sucesso!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
    private void atualizarMarcadores() {
        if (mMap == null) {
            return;
        }
        mMap.clear();
        marcadores.clear();

        for (Ponto ponto : pontos) {
            if (!filtroAtual.equals("Todos") && !ponto.categoria.equals(filtroAtual)) {
                continue;
            }

            LatLng posicao = new LatLng(ponto.latitude, ponto.longitude);

            Marker marker = mMap.addMarker(new MarkerOptions().position(posicao).title(ponto.titulo).icon(BitmapDescriptorFactory.defaultMarker(obterCorMarcador(ponto.categoria))));

            if (marker != null) {
                marcadores.put(marker, ponto);
            }
        }
    }

    private float obterCorMarcador(String categoria) {

        switch (categoria) {

            case "Rampa":
                return BitmapDescriptorFactory.HUE_GREEN;

            case "Elevador":
                return BitmapDescriptorFactory.HUE_AZURE;

            case "Obstáculo":
                return BitmapDescriptorFactory.HUE_RED;

            default:
                return BitmapDescriptorFactory.HUE_ORANGE;
        }
    }

    private void aplicarFiltro(String categoria) {

        filtroAtual = categoria;

        atualizarMarcadores();

        atualizarBotao(btnTodos, categoria.equals("Todos"));
        atualizarBotao(btnRampa, categoria.equals("Rampa"));
        atualizarBotao(btnElevador, categoria.equals("Elevador"));
        atualizarBotao(btnObstaculo, categoria.equals("Obstáculo"));
    }

    private void atualizarBotao(MaterialButton botao, boolean ativo) {

        int corFundo = ativo
                ? R.color.verde_principal
                : R.color.verde_claro;

        int corTexto = ativo
                ? R.color.white
                : R.color.verde_principal;

        botao.setBackgroundTintList(ContextCompat.getColorStateList(this, corFundo));

        botao.setTextColor(ContextCompat.getColor(this, corTexto));
    }

    private void mostrarDetalhes(Ponto ponto) {

        String coordenadas = String.format(Locale.getDefault(), "%.6f, %.6f", ponto.latitude, ponto.longitude);

        String mensagem =
                "Categoria: " + ponto.categoria +
                        "\n\nDescrição: " + ponto.descricao +
                        "\n\nCoordenadas: " + coordenadas +
                        "\n\nEndereço: Consultando...";

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(ponto.titulo)
                .setMessage(mensagem)
                .setPositiveButton("Fechar", null)
                .create();

        dialog.show();

        consultarEndereco(ponto, dialog);
    }

    private void consultarEndereco(Ponto ponto, AlertDialog dialog) {

        if (!Geocoder.isPresent()) {

            dialog.setMessage("Categoria: " + ponto.categoria + "\n\nDescrição: " + ponto.descricao + "\n\nCoordenadas: " + ponto.latitude + ", " + ponto.longitude + "\n\nEndereço não disponível.");

            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                String endereco = "Endereço não disponível.";
                try {
                    Geocoder geocoder = new Geocoder(MainActivity.this, Locale.getDefault());

                    List<Address> resultados = geocoder.getFromLocation(ponto.latitude, ponto.longitude, 1);
                    if (resultados != null && !resultados.isEmpty()) {
                        String linha = resultados.get(0).getAddressLine(0);

                        if (linha != null) {
                            endereco = linha;
                        }
                    }
                } catch (IOException | IllegalArgumentException e) {
                    endereco = "Não foi possível consultar o endereço.";
                }
                final String enderecoFinal = endereco;

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing() && dialog.isShowing()) {
                            dialog.setMessage("Categoria: " + ponto.categoria + "\n\nDescrição: " + ponto.descricao + "\n\nCoordenadas: " + String.format( Locale.getDefault(), "%.6f, %.6f", ponto.latitude, ponto.longitude ) + "\n\nEndereço: " + enderecoFinal);
                        }
                    }
                });
            }
        }).start();
    }

    private void salvarPontos() {

        JSONArray jsonArray = new JSONArray();

        try {

            for (Ponto ponto : pontos) {

                JSONObject objeto = new JSONObject();

                objeto.put("titulo", ponto.titulo);
                objeto.put("categoria", ponto.categoria);
                objeto.put("descricao", ponto.descricao);
                objeto.put("latitude", ponto.latitude);
                objeto.put("longitude", ponto.longitude);

                jsonArray.put(objeto);
            }

            getSharedPreferences("AcessUnir", MODE_PRIVATE)
                    .edit()
                    .putString("pontos", jsonArray.toString())
                    .apply();

        } catch (JSONException e) {

            Toast.makeText(this, "Erro ao salvar os pontos.", Toast.LENGTH_SHORT).show();
        }
    }

    private void carregarPontos() {

        pontos.clear();

        String dados = getSharedPreferences("AcessUnir", MODE_PRIVATE).getString("pontos", "[]");

        try {

            JSONArray jsonArray = new JSONArray(dados);

            for (int i = 0; i < jsonArray.length(); i++) {

                JSONObject objeto = jsonArray.getJSONObject(i);

                Ponto ponto = new Ponto(objeto.getString("titulo"), objeto.getString("categoria"), objeto.getString("descricao"), objeto.getDouble("latitude"), objeto.getDouble("longitude"));

                pontos.add(ponto);
            }

        } catch (JSONException e) {

            Toast.makeText(this, "Erro ao carregar os pontos salvos.", Toast.LENGTH_SHORT).show();
        }

        atualizarMarcadores();
    }

    private void verificarPermissaoLocalizacao() {

        if (ContextCompat.checkSelfPermission( this, Manifest.permission.ACCESS_FINE_LOCATION ) != PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission( this, Manifest.permission.ACCESS_COARSE_LOCATION ) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST_LOCATION);

        } else {

            ativarLocalizacaoNoMapa();
        }
    }

    private void ativarLocalizacaoNoMapa() {

        if (mMap == null) {
            return;
        }
        try {
            mMap.setMyLocationEnabled(true);
        } catch (SecurityException e) {
            Toast.makeText(this, "Permissão de localização não concedida.", Toast.LENGTH_SHORT).show();
        }
    }

    private void minhaLocalizacao() {

        if (ContextCompat.checkSelfPermission( this, Manifest.permission.ACCESS_FINE_LOCATION ) != PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission( this, Manifest.permission.ACCESS_COARSE_LOCATION ) != PackageManager.PERMISSION_GRANTED) {

            verificarPermissaoLocalizacao();
            return;
        }

        try {

            LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            Location localizacao = null;
            if (locationManager != null) {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    localizacao = locationManager.getLastKnownLocation(
                            LocationManager.GPS_PROVIDER
                    );
                }
                if (localizacao == null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    localizacao = locationManager.getLastKnownLocation(
                            LocationManager.NETWORK_PROVIDER
                    );
                }
            }
            if (localizacao != null && mMap != null) {

                LatLng posicao = new LatLng(localizacao.getLatitude(), localizacao.getLongitude());

                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(posicao, 18));

            } else {
                Toast.makeText(this, "Localização ainda não disponível. Tente novamente em instantes.", Toast.LENGTH_LONG).show();
            }
        } catch (SecurityException e) {

            Toast.makeText(this, "Não foi possível acessar sua localização.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION) {

            boolean permitido = false;

            for (int resultado : grantResults) {

                if (resultado == PackageManager.PERMISSION_GRANTED) {
                    permitido = true;
                    break;
                }
            }

            if (permitido) {
                ativarLocalizacaoNoMapa();

            } else {
                Toast.makeText(this, "Você pode continuar usando o mapa sem compartilhar sua localização.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void configurarSensores() {

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        if (sensorManager == null) {

            txtStatusBussola.setText("Sensores não disponíveis.");
            imgBussola.setVisibility(ImageView.GONE);

            return;
        }
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometro = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

        if (acelerometro == null || magnetometro == null) {
            txtStatusBussola.setText(
                    "Este dispositivo não possui os sensores necessários para a bússola."
            );

            imgBussola.setVisibility(ImageView.GONE);

        } else {
            txtStatusBussola.setText("Bússola ativa");
            imgBussola.setVisibility(ImageView.VISIBLE);
        }
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (sensorManager != null) {
            if (acelerometro != null) {
                sensorManager.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_UI);
            }

            if (magnetometro != null) {
                sensorManager.registerListener(this, magnetometro, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onPause() {

        super.onPause();

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, valoresAcelerometro, 0, event.values.length);
            acelerometroAtualizado = true;

        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, valoresMagnetometro, 0, event.values.length);
            magnetometroAtualizado = true;
        }

        if (acelerometroAtualizado && magnetometroAtualizado) {
            atualizarBussola();
        }
    }

    private void atualizarBussola() {

        if (!acelerometroAtualizado || !magnetometroAtualizado) {
            return;
        }

        float[] matrizRotacao = new float[9];
        float[] orientacao = new float[3];

        boolean sucesso = SensorManager.getRotationMatrix(matrizRotacao, null, valoresAcelerometro, valoresMagnetometro);

        if (!sucesso) {
            return;
        }
        SensorManager.getOrientation(matrizRotacao, orientacao);
        float angulo = (float) Math.toDegrees(orientacao[0]);

        if (angulo < 0) {
            angulo += 360;
        }

        if (primeiraLeitura) {
            anguloSuavizado = angulo;
            primeiraLeitura = false;

        } else {

            float diferenca = angulo - anguloSuavizado;

            if (diferenca > 180) {
                diferenca -= 360;

            } else if (diferenca < -180) {
                diferenca += 360;
            }

            if (Math.abs(diferenca) < 2f) {
                diferenca = 0;
            }

            anguloSuavizado += diferenca * 0.05f;
            if (anguloSuavizado < 0) {
                anguloSuavizado += 360;

            } else if (anguloSuavizado >= 360) {
                anguloSuavizado -= 360;
            }
        }

        imgBussola.setRotation(-anguloSuavizado);
        txtAngulo.setText(Math.round(anguloSuavizado) + "°");
        txtDirecao.setText(obterDirecao(anguloSuavizado));
    }

    private String obterDirecao(float angulo) {

        String[] direcoes = {"Norte", "Nordeste", "Leste", "Sudeste", "Sul", "Sudoeste", "Oeste", "Noroeste"};

        int indice = Math.round(angulo / 45f) % 8;

        return direcoes[indice];
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private static class Ponto {

        String titulo;
        String categoria;
        String descricao;
        double latitude;
        double longitude;

        Ponto(String titulo, String categoria, String descricao, double latitude, double longitude) {

            this.titulo = titulo;
            this.categoria = categoria;
            this.descricao = descricao;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}
