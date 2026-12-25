package com.mr.musaed;

import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;

/** الكشاف عبر CameraManager.setTorchMode — بدون فتح كاميرا كاملة. */
public final class Flashlight {
    private static Boolean on = null;
    private static String cameraId = null;

    private Flashlight() {}

    public static boolean hasPermission(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static String id(Context c) throws CameraAccessException {
        if (cameraId != null) return cameraId;
        CameraManager cm = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        if (cm == null) return null;
        for (String id : cm.getCameraIdList()) {
            CameraCharacteristics ch = cm.getCameraCharacteristics(id);
            Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
            if (flash != null && flash && facing != null
                    && facing == CameraCharacteristics.LENS_FACING_BACK) {
                cameraId = id;
                return id;
            }
        }
        return null;
    }

    public static boolean supported(Context c) {
        try {
            return id(c) != null;
        } catch (Exception e) {
            return false;
        }
    }

    /** @return الحالة الجديدة، أو null لو فشل. */
    public static Boolean set(Context c, boolean want) {
        try {
            String id = id(c);
            if (id == null) return null;
            CameraManager cm = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return null;
            cm.setTorchMode(id, want);
            on = want;
            return on;
        } catch (Exception e) {
            return null;
        }
    }

    public static Boolean toggle(Context c) {
        boolean want = !(on != null && on);
        return set(c, want);
    }

    public static boolean isOn() {
        return on != null && on;
    }

    public static String stateText() {
        return isOn() ? "شغال" : "مقفول";
    }

    static {
        // Build.VERSION check غير لازم لكن بنسيبها واضحة
        if (Build.VERSION.SDK_INT < 23) {
            cameraId = null;
        }
    }
}
