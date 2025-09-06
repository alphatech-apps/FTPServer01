package be.ppareit.swiftp.permissions;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import be.ppareit.swiftp.permissions.dialogs.File_Permission_Dialog;


public class MyPermissionsCheckRequest {
    public static final int filestorage_allow_code = 8008, notification_allow_code = 9999;

    public static boolean checkFileStoragePermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        } else {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public static void requestFileStoragePermission(Activity activity) { //if call it from Activity = "this" , Fragment = "getActivity"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            new File_Permission_Dialog(activity).show();
        } else {
            ActivityCompat.requestPermissions(activity, MyPermissions.MediaStoragePermissions, filestorage_allow_code);
        }
    }


    public static boolean checkNotificationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, MyPermissions.NotificationPermission) == PackageManager.PERMISSION_GRANTED;
    }

    public static void requestNotificationPermission(Activity activity) { //if call it from Activity = "this" , Fragment = "getActivity"
        ActivityCompat.requestPermissions(activity, new String[]{MyPermissions.NotificationPermission}, notification_allow_code);
    }
}
