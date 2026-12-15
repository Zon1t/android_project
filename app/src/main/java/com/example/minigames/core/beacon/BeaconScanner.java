package com.example.minigames.core.beacon;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import java.util.Collections;

/**
 * 주변 iBeacon을 스캔해 비콘별 신호 상태를 알려준다.
 *
 * <p>사용법: {@code onResume}에서 {@link #start}, {@code onPause}에서 {@link #stop}을 부른다.
 * 30초에 5번 넘게 시작하면 안드로이드가 오류 없이 결과를 막으므로, 라운드마다 껐다 켜지 않는다.
 *
 * <p>모든 메서드는 메인 스레드에서 부르고, 리스너도 메인 스레드에서 불린다.
 */
@MainThread
public final class BeaconScanner {

    public interface Listener {
        /** 신호를 받을 때마다, 그리고 신호가 끊겼을 때 한 번 불린다. */
        void onBeaconChanged(@NonNull BeaconSignal signal);

        /** 스캔할 수 없을 때 불린다. 원인을 해결한 뒤 {@link #start}를 다시 부른다. */
        void onScanError(@NonNull BeaconError error);
    }

    private static final String TAG = "BeaconScanner";
    private static final long LOST_CHECK_INTERVAL_MS = 500;

    private final Context context;
    private final Listener listener;
    private final BeaconTracker tracker = new BeaconTracker();
    private final Handler handler = new Handler(Looper.getMainLooper());

    /** 스캔 중이 아니면 null. */
    private ScanCallback activeCallback;

    public BeaconScanner(@NonNull Context context, @NonNull Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    /** 스캔 전에 사용자에게 허용받아야 하는 권한 목록. */
    @NonNull
    public static String[] requiredPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new String[]{
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            };
        }
        return new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };
    }

    public static boolean hasPermissions(@NonNull Context context) {
        for (String permission : requiredPermissions()) {
            if (ContextCompat.checkSelfPermission(context, permission)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    public boolean isScanning() {
        return activeCallback != null;
    }

    /** 스캔을 시작한다. 이미 스캔 중이면 아무 일도 하지 않는다. */
    @SuppressLint("MissingPermission") // findProblem()에서 확인한다.
    public void start() {
        if (isScanning()) {
            return;
        }
        BeaconError problem = findProblem();
        if (problem != null) {
            listener.onScanError(problem);
            return;
        }
        BluetoothLeScanner leScanner = getAdapter().getBluetoothLeScanner();
        if (leScanner == null) {
            listener.onScanError(BeaconError.BLUETOOTH_OFF);
            return;
        }

        tracker.clear();
        activeCallback = new IBeaconCallback();
        leScanner.startScan(
                Collections.singletonList(iBeaconFilter()),
                new ScanSettings.Builder()
                        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                        .build(),
                activeCallback);
        handler.postDelayed(lostCheck, LOST_CHECK_INTERVAL_MS);
    }

    /** 스캔을 멈춘다. 여러 번 불러도 된다. */
    @SuppressLint("MissingPermission") // hasPermissions()로 확인한다.
    public void stop() {
        if (!isScanning()) {
            return;
        }
        ScanCallback callback = activeCallback;
        activeCallback = null;
        handler.removeCallbacks(lostCheck);

        // 스캔 중에 권한이나 블루투스가 꺼졌다면 시스템이 이미 스캔을 끝낸 상태다.
        BluetoothAdapter adapter = getAdapter();
        if (hasPermissions(context) && adapter != null && adapter.isEnabled()) {
            BluetoothLeScanner leScanner = adapter.getBluetoothLeScanner();
            if (leScanner != null) {
                leScanner.stopScan(callback);
            }
        }
    }

    private BluetoothAdapter getAdapter() {
        BluetoothManager manager = ContextCompat.getSystemService(context, BluetoothManager.class);
        return manager == null ? null : manager.getAdapter();
    }

    /** 스캔을 막는 문제를 찾는다. 없으면 null. */
    private BeaconError findProblem() {
        BluetoothAdapter adapter = getAdapter();
        if (adapter == null || !context.getPackageManager()
                .hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) {
            return BeaconError.UNSUPPORTED;
        }
        if (!hasPermissions(context)) {
            return BeaconError.PERMISSION_DENIED;
        }
        if (!adapter.isEnabled()) {
            return BeaconError.BLUETOOTH_OFF;
        }
        LocationManager location = ContextCompat.getSystemService(context, LocationManager.class);
        if (location == null || !LocationManagerCompat.isLocationEnabled(location)) {
            return BeaconError.LOCATION_OFF;
        }
        return null;
    }

    /** iBeacon 광고만 받는다. 앞의 두 바이트(종류, 길이)만 비교한다. */
    private static ScanFilter iBeaconFilter() {
        return new ScanFilter.Builder()
                .setManufacturerData(
                        IBeaconParser.APPLE_COMPANY_ID,
                        new byte[]{IBeaconParser.TYPE, IBeaconParser.LENGTH},
                        new byte[]{(byte) 0xFF, (byte) 0xFF})
                .build();
    }

    private final Runnable lostCheck = new Runnable() {
        @Override
        public void run() {
            for (BeaconSignal signal : tracker.collectLost(SystemClock.elapsedRealtime())) {
                // 리스너가 stop()을 불렀으면 남은 알림을 보내지 않는다.
                if (!isScanning()) {
                    return;
                }
                listener.onBeaconChanged(signal);
            }
            if (isScanning()) {
                handler.removeCallbacks(this);
                handler.postDelayed(this, LOST_CHECK_INTERVAL_MS);
            }
        }
    };

    private final class IBeaconCallback extends ScanCallback {

        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            // stop() 뒤에 늦게 도착한 결과는 버린다.
            if (activeCallback != this) {
                return;
            }
            ScanRecord record = result.getScanRecord();
            if (record == null) {
                return;
            }
            BeaconId id = IBeaconParser.parse(
                    record.getManufacturerSpecificData(IBeaconParser.APPLE_COMPANY_ID));
            if (id == null) {
                return;
            }
            BeaconSignal signal = tracker.onReceived(result.getDevice().getAddress(), id,
                    result.getRssi(), SystemClock.elapsedRealtime());
            if (signal != null) {
                listener.onBeaconChanged(signal);
            }
        }

        @Override
        public void onScanFailed(int errorCode) {
            if (activeCallback != this) {
                return;
            }
            Log.w(TAG, "스캔 시작 실패, 오류 코드 " + errorCode);
            activeCallback = null;
            handler.removeCallbacks(lostCheck);
            listener.onScanError(BeaconError.SCAN_FAILED);
        }
    }
}
