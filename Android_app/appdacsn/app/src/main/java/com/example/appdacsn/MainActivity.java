package com.example.appdacsn;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity implements BluetoothService.BluetoothStatusListener {

    private static final int PERMISSION_REQUEST_CODE = 101;
    
    private TextView tvStatus, tvSoil, tvTemp, tvHum;
    private Button btnSelectDevice, btnOn, btnOff, btnAuto;
    
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothService bluetoothService;
    private List<BluetoothDevice> pairedDevicesList = new ArrayList<>();
    
    private StringBuilder dataBuffer = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Khởi tạo các View
        tvStatus = findViewById(R.id.tvStatus);
        tvSoil = findViewById(R.id.tvSoil);
        tvTemp = findViewById(R.id.tvTemp);
        tvHum = findViewById(R.id.tvHum);
        
        btnSelectDevice = findViewById(R.id.btnSelectDevice);
        btnOn = findViewById(R.id.btnOn);
        btnOff = findViewById(R.id.btnOff);
        btnAuto = findViewById(R.id.btnAuto);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        bluetoothService = new BluetoothService(this);

        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth không khả dụng trên thiết bị này", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnSelectDevice.setOnClickListener(v -> {
            if (checkPermissions()) {
                showPairedDevicesDialog();
            } else {
                requestPermissions();
            }
        });

        btnOn.setOnClickListener(v -> bluetoothService.write("ON\n"));
        btnOff.setOnClickListener(v -> bluetoothService.write("OFF\n"));
        btnAuto.setOnClickListener(v -> bluetoothService.write("AUTO\n"));
    }

    // Xử lý nhận dữ liệu từ Bluetooth
    @Override
    public void onDataReceived(String data) {
        dataBuffer.append(data);
        int newlineIndex = dataBuffer.indexOf("\n");
        if (newlineIndex != -1) {
            String fullLine = dataBuffer.substring(0, newlineIndex).trim();
            dataBuffer.delete(0, newlineIndex + 1);
            runOnUiThread(() -> parseAndDisplayData(fullLine));
        }
    }

    private void parseAndDisplayData(String line) {
        try {
            // Định dạng Arduino gửi: "Soil:45% Temp:28.5 Hum:60.0"
            if (line.contains("Soil:") && line.contains("Temp:") && line.contains("Hum:")) {
                String soil = line.substring(line.indexOf("Soil:") + 5, line.indexOf("%"));
                String temp = line.substring(line.indexOf("Temp:") + 5, line.indexOf(" Hum:"));
                String hum = line.substring(line.indexOf("Hum:") + 4);

                tvSoil.setText("Độ ẩm đất: " + soil.trim() + "%");
                tvTemp.setText("Nhiệt độ: " + temp.trim() + "°C");
                tvHum.setText("Độ ẩm không khí: " + hum.trim() + "%");
            }
        } catch (Exception e) {
            // Tránh lỗi khi dữ liệu bị nhiễu
        }
    }

    private boolean checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                   ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
            }, PERMISSION_REQUEST_CODE);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION
            }, PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showPairedDevicesDialog();
            } else {
                Toast.makeText(this, "Quyền Bluetooth bị từ chối", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showPairedDevicesDialog() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return;
        }
        
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        pairedDevicesList.clear();
        List<String> deviceNames = new ArrayList<>();

        if (pairedDevices.size() > 0) {
            for (BluetoothDevice device : pairedDevices) {
                pairedDevicesList.add(device);
                deviceNames.add(device.getName() + "\n" + device.getAddress());
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Chọn thiết bị đã ghép đôi");
            builder.setItems(deviceNames.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    BluetoothDevice device = pairedDevicesList.get(which);
                    if (ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        return;
                    }
                    tvStatus.setText("Đang kết nối tới: " + device.getName());
                    bluetoothService.connect(device);
                }
            });
            builder.show();
        } else {
            Toast.makeText(this, "Không có thiết bị đã ghép đôi", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onConnectionSuccess() {
        runOnUiThread(() -> {
            tvStatus.setText("Trạng thái: Đã kết nối");
            tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
            Toast.makeText(MainActivity.this, "Kết nối thành công!", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onConnectionFailed() {
        runOnUiThread(() -> {
            tvStatus.setText("Trạng thái: Kết nối thất bại");
            tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
            Toast.makeText(MainActivity.this, "Kết nối thất bại!", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDataSentSuccess() {
        runOnUiThread(() -> {
            Toast.makeText(MainActivity.this, "Gửi dữ liệu thành công", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bluetoothService != null) {
            bluetoothService.stop();
        }
    }
}