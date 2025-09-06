package be.ppareit.swiftp.permissions;


import android.Manifest;
import android.os.Build;

public class MyPermissions {
    public static String[] MediaStoragePermissions = getMediaStoragePermissions();
    public static String NotificationPermission = Manifest.permission.POST_NOTIFICATIONS;

    private static String[] getMediaStoragePermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};
        } else {
            return new String[]{Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO};
        }
    }
}
