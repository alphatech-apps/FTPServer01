package be.ppareit.swiftp.ui;


import static be.ppareit.swiftp.FsService.updateNotification;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.text.util.Linkify;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.lang.reflect.Method;
import java.net.InetAddress;
import java.util.List;

import be.ppareit.swiftp.App;
import be.ppareit.swiftp.FsService;
import be.ppareit.swiftp.FsService2;
import be.ppareit.swiftp.FsSettings;
import be.ppareit.swiftp.R;
import be.ppareit.swiftp.permissions.MyPermissionsCheckRequest;
import be.ppareit.swiftp.server.FtpUser;

public class MainActivityFTPServer extends AppCompatActivity {
    TextView text_status, text_user, text_server_status, text_server_address, text_inst_label, text_pass, text_anon;
    Switch switcher;
    private Handler mHandler = new Handler();

    /**
     * This receiver will check FTPServer.ACTION* messages and will update the button,
     * running_state, if the server is running and will also display at what url the
     * server is running.
     */


    BroadcastReceiver mFsActionsReceiver = new BroadcastReceiver() {
        InetAddress previousAddress = null;
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction() == null) {
                return;
            }
            mHandler.removeCallbacksAndMessages(null);
            // action will be ACTION_STARTED or ACTION_STOPPED
            updateRunningState();
            // or it might be ACTION_FAILEDTOSTART
            if (intent.getAction().equals(FsService.ACTION_FAILEDTOSTART)) {
                switcher.setChecked(false);
                mHandler.postDelayed(() -> text_inst_label.setText(R.string.running_summary_failed), 100);
                mHandler.postDelayed(() -> text_inst_label.setText(R.string.running_summary_stopped), 5000);
            } else if (intent.getAction().equals(ConnectivityManager.CONNECTIVITY_ACTION)) {
                InetAddress currentAddress = FsService.getLocalInetAddress();
                if (FsService.isRunning() && (!currentAddress.equals(previousAddress))) {
                    previousAddress = currentAddress;
                    updateNotification();
                    updateRunningState(); // optional: UI update
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(FsSettings.getTheme());
        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main_ftpserver);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        text_status = findViewById(R.id.text_status);
        text_user = findViewById(R.id.text_user);
        text_pass = findViewById(R.id.text_pass);
        text_anon = findViewById(R.id.text_anon);
        text_server_status = findViewById(R.id.text_server_status);
        text_server_address = findViewById(R.id.text_server_address);
        text_server_status.setTextIsSelectable(true);
        text_inst_label = findViewById(R.id.text_inst_label);
        switcher = findViewById(R.id.switcher);

        switcher.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Context context = App.getAppContext();
            Intent serviceIntent = new Intent(context, FsService.class);

            if (isChecked) {
//                FsService.start();
                if (!FsService.isRunning()) {
                    startService(serviceIntent);
                }
            } else {
//                FsService.stop();
                if (FsService.isRunning()) {
                    stopService(serviceIntent);
                }
            }
            updateRunningState();
        });

        if (!MyPermissionsCheckRequest.checkNotificationPermission(this)) {
            MyPermissionsCheckRequest.requestNotificationPermission(this);
        }
        if (!MyPermissionsCheckRequest.checkFileStoragePermission(this)) {
            MyPermissionsCheckRequest.requestFileStoragePermission(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(mFsActionsReceiver);
    }

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    @Override
    protected void onStart() {
        super.onStart();
        updateRunningState();

        IntentFilter filter = new IntentFilter();
        filter.addAction(FsService.ACTION_STARTED);
        filter.addAction(FsService.ACTION_STOPPED);
        filter.addAction(FsService.ACTION_FAILEDTOSTART);
        filter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);

        registerReceiver(mFsActionsReceiver, filter, Context.RECEIVER_EXPORTED);
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            unregisterReceiver(mFsActionsReceiver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Display helpful message in the summary about the state of the ftp server. When the
     * server is running, display the ip address to reach it. When there was
     * a failure starting the server, let this know.
     */
    private void updateRunningState() {
        String status = getNetworkStatus();
        text_status.setText(status);

        // Fill in the FTP server address
        InetAddress address = FsService.getLocalInetAddress();
        String ipText;
        if (address == null) ipText = "No address found (Wifi disabled)";
        else ipText = "ftp://" + address.getHostAddress() + ":" + FsSettings.getPortNumber();
        text_server_address.setText(ipText);

        if (FsService.isRunning()) {
            text_server_status.setText("RUNNING");
            text_server_status.setTextColor(getColor(R.color.deepgreen));
            switcher.setChecked(true);
            text_inst_label.setText("");

            if (address == null) {
//                Cat.v("Unable to retrieve wifi ip address");
                text_inst_label.setText(R.string.running_summary_failed_to_get_ip_address);
                return;
            }
        } else {
            text_server_status.setText("STOPPED");
            text_server_status.setTextColor(getColor(R.color.deepyellow));
            switcher.setChecked(false);
            text_inst_label.setText(R.string.running_summary_stopped);
        }

        List<FtpUser> users = FsSettings.getUsers();
        switch (users.size()) {
            case 0:
                text_user.setText(R.string.manage_users_no_users);
                text_pass.setText("");
                break;
            case 1:
                FtpUser user = users.get(0);
                text_user.setText(user.getUsername());
                text_pass.setText(user.getPassword());
                break;
            default:
                text_user.setText(R.string.manage_users_multiple_users);
                text_pass.setText(R.string.manage_users_multiple_password);
        }

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        boolean anon = sp.getBoolean("allow_anonymous", false);

        if (anon) {
            text_anon.setBackground(getDrawable(R.drawable.round_check_24)); // getDrawable() safe in Activity
        } else {
            text_anon.setBackground(getDrawable(R.drawable.round_close_24));
        }

    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        if (item.getItemId() == R.id.action_change_port) {
            portChangeDialog();
        } else if (item.getItemId() == R.id.action_anonymous_access) {
            startActivity(new Intent(this, ManageAnonActivity.class));
        } else if (item.getItemId() == R.id.action_manage_users) {
            startActivity(new Intent(this, ManageUsersActivity.class));
        } else if (item.getItemId() == R.id.action_advance_settings) {
            startActivity(new Intent(this, MainActivity.class));
        } else if (item.getItemId() == R.id.action_change_themes) {
//            startActivity(new Intent(this,. class));
        } else if (item.getItemId() == R.id.action_help) {
            AlertDialog ad = new AlertDialog.Builder(this).setTitle(R.string.help_dlg_title).setMessage(R.string.help_dlg_message).setPositiveButton(android.R.string.ok, null).create();
            ad.show();
            Linkify.addLinks((TextView) ad.findViewById(android.R.id.message), Linkify.ALL);
//            startActivity(new Intent(this,. class));
        } else if (item.getItemId() == R.id.action_feedback) {
//            startActivity(new Intent(this,. class));
        } else if (item.getItemId() == R.id.action_about) {
//            startActivity(new Intent(this,. class));
        }
        return true;
    }

    private void portChangeDialog() {
        // Create an EditText for number input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(FsSettings.getPortNumber()));

        // Create an AlertDialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Set Port Number");
        builder.setView(input);
        // Set up the buttons
        builder.setPositiveButton("Save", (dialog, which) -> {
            String newport = input.getText().toString();
            if (newport.equals(String.valueOf(FsSettings.getPortNumber()))) dialog.cancel();
            int portNumber = 0;
            try {
                portNumber = Integer.parseInt(newport);
            } catch (Exception e) {
            }
            if (portNumber <= 0 || 65535 < portNumber) {
                Toast.makeText(getApplicationContext(), R.string.port_validation_error, Toast.LENGTH_LONG).show();
            } else {
                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(App.getAppContext());
                sp.edit().putString("portNum", newport).apply();
                FsService.restart();
                updateRunningState();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    // Enhanced getNetworkStatus method
    public String getNetworkStatus() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return "No Connectivity Manager Available";
        }

        String networkType = "No Active Network";
        Network activeNetwork = cm.getActiveNetwork();
        if (activeNetwork != null) {
            NetworkCapabilities nc = cm.getNetworkCapabilities(activeNetwork);
            if (nc != null) {
                if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    networkType = "Wi-Fi";
                } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    networkType = "Mobile Data";
                } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_USB)) {
                    networkType = "USB Internet";
                } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) {
                    networkType = "Bluetooth Internet";
                } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                    networkType = "Ethernet";
                } else {
                    networkType = "Other Network Type";
                }
            }
        }
        // Check if device is acting as a Wi-Fi hotspot
        if (isWifiApEnabled()) {
            if (networkType.equals("No Active Network")) networkType = "Wi-Fi hotspot";
            else networkType += " and Wi-Fi hotspot";
        }
        return networkType;
    }

    // Helper method to check if Wi-Fi AP (Hotspot) is enabled
    private boolean isWifiApEnabled() {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Method method = wifiManager.getClass().getDeclaredMethod("isWifiApEnabled");
                method.setAccessible(true);
                return (Boolean) method.invoke(wifiManager);
            } else {
                Method method = wifiManager.getClass().getDeclaredMethod("isWifiApEnabled");
                method.setAccessible(true);
                return (Boolean) method.invoke(wifiManager);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}