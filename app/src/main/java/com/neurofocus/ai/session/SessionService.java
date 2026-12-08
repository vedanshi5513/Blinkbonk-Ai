package com.neurofocus.ai.session;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.camera2.CaptureRequest;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Range;
import android.util.Size;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.camera.camera2.interop.Camera2Interop;
import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleService;

import com.google.common.util.concurrent.ListenableFuture;
import com.neurofocus.ai.MainActivity;
import com.neurofocus.ai.R;
import com.neurofocus.ai.camera.FaceAnalyzer;
import com.neurofocus.ai.data.AppDatabase;
import com.neurofocus.ai.data.SampleEntity;
import com.neurofocus.ai.data.SessionEntity;
import com.neurofocus.ai.engine.FocusScoreEngine;
import com.neurofocus.ai.ml.FaceLandmarkerHelper;
import com.neurofocus.ai.nativebridge.NativeEngine;
import com.neurofocus.ai.overlay.FocusPillService;
import com.neurofocus.ai.ui.EyeYogaActivity;
import com.neurofocus.ai.ui.SessionReportActivity;
import com.neurofocus.ai.util.SettingsStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Foreground service (foregroundServiceType="camera", START_NOT_STICKY) running CameraX front camera
 * at 640x480 <=30fps, MediaPipe LIVE_STREAM FaceLandmarker, C++ NativeEngine, and Room sample downsampling.
 * Never saves images or faces to disk.
 */
public class SessionService extends LifecycleService {

    public static final String ACTION_START_SESSION = "com.neurofocus.ai.START_SESSION";
    public static final String ACTION_STOP_SESSION = "com.neurofocus.ai.STOP_SESSION";
    public static final String ACTION_SNOOZE_5M = "com.neurofocus.ai.SNOOZE_5M";
    public static final String ACTION_RECORD_BREAK = "com.neurofocus.ai.RECORD_BREAK";
    public static final String EXTRA_SUBJECT = "subject";
    public static final String EXTRA_TARGET_MINUTES = "target_minutes";
    public static final String EXTRA_CALIBRATE_ONLY = "calibrate_only";

    public static final String BROADCAST_LIVE_STATUS = "com.neurofocus.ai.LIVE_STATUS";
    public static final String EXTRA_ERROR_MSG = "error_msg";

    private static final String CHANNEL_SESSION = "nf_session_channel";
    private static final String CHANNEL_ALERTS = "nf_alerts_channel";
    private static final int NOTIF_ID_SESSION = 1001;
    private static final int NOTIF_ID_ALERT = 1002;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService cameraExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    private ProcessCameraProvider cameraProvider;
    private FaceLandmarkerHelper landmarkerHelper;
    private long nativeHandle = 0L;
    private FocusScoreEngine scoreEngine;

    private String currentSubject = "Study";
    private int currentTargetMinutes = 50;
    private long sessionStartedAtMs = 0L;
    private int breakCount = 0;
    private boolean calibrateOnlyMode = false;
    private int calibrationSamples = 0;

    private final List<SampleEntity> rawSamples = Collections.synchronizedList(new ArrayList<>());
    private double focusSum = 0.0;
    private double fatigueSum = 0.0;
    private long sampleCount = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
        scoreEngine = new FocusScoreEngine();
        scoreEngine.setSensitivity(SettingsStore.getInstance(this).getAlertSensitivity());
        nativeHandle = NativeEngine.create();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_START_SESSION.equals(action)) {
            currentSubject = intent.getStringExtra(EXTRA_SUBJECT);
            if (currentSubject == null || currentSubject.isEmpty()) currentSubject = "Study";
            currentTargetMinutes = intent.getIntExtra(EXTRA_TARGET_MINUTES, 50);
            calibrateOnlyMode = intent.getBooleanExtra(EXTRA_CALIBRATE_ONLY, false);
            calibrationSamples = 0;

            startForegroundNotification("Focus: 88% · " + currentSubject);
            startPipeline();
        } else if (ACTION_STOP_SESSION.equals(action)) {
            finishAndStop();
        } else if (ACTION_SNOOZE_5M.equals(action)) {
            if (scoreEngine != null) {
                scoreEngine.setAlertCardActive(false);
            }
        } else if (ACTION_RECORD_BREAK.equals(action)) {
            breakCount++;
        }

        return START_NOT_STICKY;
    }

    private void startForegroundNotification(String contentText) {
        Notification notification = buildSessionNotification(contentText);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID_SESSION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
        } else {
            startForeground(NOTIF_ID_SESSION, notification);
        }
    }

    private Notification buildSessionNotification(String contentText) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, SessionService.class);
        stopIntent.setAction(ACTION_STOP_SESSION);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_SESSION)
                .setContentTitle("NeuroFocus AI")
                .setContentText(contentText)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pi)
                .addAction(0, "End Session", stopPi)
                .build();
    }

    private void startPipeline() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            emitError("Camera permission missing. Please grant camera access.");
            stopSelf();
            return;
        }

        if (!FaceLandmarkerHelper.isModelAssetPresent(this)) {
            emitError("face_landmarker.task missing in app/src/main/assets/. Offline model required.");
            stopSelf();
            return;
        }

        sessionStartedAtMs = System.currentTimeMillis();
        rawSamples.clear();
        focusSum = 0.0;
        fatigueSum = 0.0;
        sampleCount = 0;
        breakCount = 0;
        scoreEngine.reset();

        if (!calibrateOnlyMode) {
            Intent pillIntent = new Intent(this, FocusPillService.class);
            startService(pillIntent);
        }

        landmarkerHelper = new FaceLandmarkerHelper(this, new FaceLandmarkerHelper.Listener() {
            @Override
            public void onLandmarksReady(float[] packedLandmarks, float[] blendshapes, long timestampMs) {
                handleLandmarks(packedLandmarks, blendshapes, timestampMs);
            }

            @Override
            public void onError(String message) {
                emitError(message);
            }
        });

        if (!landmarkerHelper.isReady()) {
            stopSelf();
            return;
        }

        bindFrontCamera();
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    private void bindFrontCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    emitError("No front camera detected on this device.");
                    stopSelf();
                    return;
                }

                ResolutionSelector resSelector = new ResolutionSelector.Builder()
                        .setResolutionStrategy(new ResolutionStrategy(
                                new Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
                        .build();

                ImageAnalysis.Builder analysisBuilder = new ImageAnalysis.Builder()
                        .setResolutionSelector(resSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888);

                Camera2Interop.Extender<ImageAnalysis> ext = new Camera2Interop.Extender<>(analysisBuilder);
                ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new Range<>(15, 30));

                ImageAnalysis imageAnalysis = analysisBuilder.build();
                imageAnalysis.setAnalyzer(cameraExecutor, new FaceAnalyzer(landmarkerHelper));

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, imageAnalysis);
            } catch (Exception e) {
                emitError("Camera initialization failed: " + e.getMessage());
                stopSelf();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void handleLandmarks(float[] packedLandmarks, float[] blendshapes, long timestampMs) {
        if (nativeHandle == 0L) return;

        if (calibrateOnlyMode) {
            if (packedLandmarks.length >= FaceLandmarkerHelper.LANDMARKS_PER_FACE * 3) {
                NativeEngine.calibrate(nativeHandle, packedLandmarks);
                calibrationSamples++;
                if (calibrationSamples >= 90) { // ~3-5 sec calibration
                    SettingsStore.getInstance(this).setCalibrated(true);
                    mainHandler.post(this::stopSelf);
                }
            }
            return;
        }

        float[] metrics = NativeEngine.update(nativeHandle, packedLandmarks, blendshapes, timestampMs);
        long wallNowMs = System.currentTimeMillis();
        FocusScoreEngine.Decision decision = scoreEngine.evaluate(metrics, wallNowMs);

        focusSum += decision.focusPercent;
        fatigueSum += decision.fatiguePercent;
        sampleCount++;

        rawSamples.add(new SampleEntity(
                0L,
                wallNowMs,
                metrics[0],
                metrics[1],
                metrics[3],
                metrics[4],
                metrics[5],
                Math.round(metrics[6]),
                decision.focusPercent
        ));

        // Update persistent notification & floating pill
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_ID_SESSION, buildSessionNotification(
                    "Focus: " + decision.focusPercent + "% · " + currentSubject + " (" + decision.blockMinutes + "m block)"));
        }

        Intent pillUpdate = new Intent(this, FocusPillService.class);
        pillUpdate.setAction(FocusPillService.ACTION_UPDATE_METRICS);
        pillUpdate.putExtra(FocusPillService.EXTRA_FOCUS, decision.focusPercent);
        pillUpdate.putExtra(FocusPillService.EXTRA_FATIGUE, decision.fatiguePercent);
        pillUpdate.putExtra(FocusPillService.EXTRA_PAUSED, false);
        startService(pillUpdate);

        if (decision.alertType != FocusScoreEngine.AlertType.NONE) {
            Intent alertIntent = new Intent(this, FocusPillService.class);
            alertIntent.setAction(FocusPillService.ACTION_SHOW_ALERT);
            alertIntent.putExtra(FocusPillService.EXTRA_ALERT_TYPE, decision.alertType.name());
            alertIntent.putExtra(FocusPillService.EXTRA_ALERT_MSG, decision.alertMessage);
            startService(alertIntent);
            postAlertNotification(decision.alertMessage);
        }

        if (decision.gestureAction == FocusScoreEngine.GestureAction.START_EYE_YOGA_BREAK) {
            breakCount++;
            Intent hideAlert = new Intent(this, FocusPillService.class);
            hideAlert.setAction(FocusPillService.ACTION_HIDE_ALERT);
            startService(hideAlert);

            Intent yoga = new Intent(this, EyeYogaActivity.class);
            yoga.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(yoga);
        } else if (decision.gestureAction == FocusScoreEngine.GestureAction.SNOOZE_5_MIN) {
            Intent hideAlert = new Intent(this, FocusPillService.class);
            hideAlert.setAction(FocusPillService.ACTION_HIDE_ALERT);
            startService(hideAlert);
        }

        SettingsStore.getInstance(this).savePlannerState(
                currentSubject,
                currentTargetMinutes,
                (int) ((wallNowMs - sessionStartedAtMs) / 60000L),
                decision.blockMinutes,
                decision.breakMinutes
        );
    }

    private void postAlertNotification(String message) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification n = new NotificationCompat.Builder(this, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("NeuroFocus Check-In")
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build();
        nm.notify(NOTIF_ID_ALERT, n);
    }

    private void finishAndStop() {
        // Put floating pill into explicit Paused state before stopping
        Intent pillPause = new Intent(this, FocusPillService.class);
        pillPause.setAction(FocusPillService.ACTION_UPDATE_METRICS);
        pillPause.putExtra(FocusPillService.EXTRA_PAUSED, true);
        startService(pillPause);

        final long endedAtMs = System.currentTimeMillis();
        final float avgFocus = sampleCount > 0 ? (float) (focusSum / sampleCount) : 80f;
        final float avgFatigue = sampleCount > 0 ? (float) (fatigueSum / sampleCount) : 20f;
        final List<SampleEntity> snapshot = new ArrayList<>(rawSamples);

        dbExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            SessionEntity session = new SessionEntity(
                    currentSubject,
                    currentTargetMinutes,
                    sessionStartedAtMs > 0 ? sessionStartedAtMs : endedAtMs,
                    endedAtMs,
                    avgFocus,
                    avgFatigue,
                    breakCount,
                    true
            );
            long sessionId = db.sessionDao().insert(session);
            List<SampleEntity> downsampled = AppDatabase.downsampleFiveSeconds(snapshot);
            for (SampleEntity s : downsampled) {
                s.sessionId = sessionId;
            }
            if (!downsampled.isEmpty()) {
                db.sampleDao().insertAll(downsampled);
            }

            mainHandler.post(() -> {
                Intent report = new Intent(this, SessionReportActivity.class);
                report.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                report.putExtra(SessionReportActivity.EXTRA_SESSION_ID, sessionId);
                startActivity(report);
                stopSelf();
            });
        });
    }

    private void emitError(String msg) {
        Intent b = new Intent(BROADCAST_LIVE_STATUS);
        b.setPackage(getPackageName());
        b.putExtra(EXTRA_ERROR_MSG, msg);
        sendBroadcast(b);
    }

    private void createNotificationChannels() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel sessionChannel = new NotificationChannel(
                CHANNEL_SESSION,
                getString(R.string.notification_channel_session),
                NotificationManager.IMPORTANCE_LOW
        );
        NotificationChannel alertChannel = new NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.notification_channel_alerts),
                NotificationManager.IMPORTANCE_HIGH
        );
        nm.createNotificationChannel(sessionChannel);
        nm.createNotificationChannel(alertChannel);
    }

    @Override
    public void onDestroy() {
        stopService(new Intent(this, FocusPillService.class));
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
            cameraProvider = null;
        }
        if (landmarkerHelper != null) {
            landmarkerHelper.close();
            landmarkerHelper = null;
        }
        if (nativeHandle != 0L) {
            NativeEngine.destroy(nativeHandle);
            nativeHandle = 0L;
        }
        cameraExecutor.shutdown();
        dbExecutor.shutdown();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(@NonNull Intent intent) {
        return super.onBind(intent);
    }
}
