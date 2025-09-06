package be.ppareit.swiftp.ui;


import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
 import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.preference.TwoStatePreference;
import android.preference.CheckBoxPreference;
import android.preference.PreferenceManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.net.InetAddress;

import be.ppareit.swiftp.App;
import be.ppareit.swiftp.FsService;
import be.ppareit.swiftp.FsSettings;
import be.ppareit.swiftp.R;

public class PreferenceFragment extends android.preference.PreferenceFragment {
    private static final String TAG = FsService.class.getSimpleName();

    private static final SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(App.getAppContext());
    private Handler mHandler = new Handler();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.preferences);

        TwoStatePreference runningPref = findPref("running_switch");
        runningPref.setOnPreferenceChangeListener((preference, newValue) -> {
            if ((Boolean) newValue) {
                FsService.start();
            } else {
                FsService.stop();
            }
            return true;
        });

    }

    @Override
    public void onResume() {
        super.onResume();
        updateRunningState();

        IntentFilter filter = new IntentFilter();
        filter.addAction(FsService.ACTION_STARTED);
        filter.addAction(FsService.ACTION_STOPPED);
        filter.addAction(FsService.ACTION_FAILEDTOSTART);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                getActivity().registerReceiver(mFsActionsReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                ContextCompat.registerReceiver(getActivity(), mFsActionsReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    @Override
    public void onPause() {
        super.onPause();
        getActivity().unregisterReceiver(mFsActionsReceiver);
    }

    private void updateRunningState() {
        TwoStatePreference runningPref = findPref("running_switch");
        Resources res = getResources();

        if (FsService.isRunning()) {
            runningPref.setChecked(true);
            InetAddress address = FsService.getLocalInetAddress();
            if (address == null) {
                runningPref.setSummary(R.string.running_summary_failed_to_get_ip_address);
                return;
            }
            String ipText = "ftp://" + address.getHostAddress() + ":" + FsSettings.getPortNumber();
            if (FsSettings.isImplicitUsed()) ipText += ", " + FsSettings.getPortNumberImplicit();
            ipText += "/";
            String summary = res.getString(R.string.running_summary_started, ipText);
            runningPref.setSummary(summary);
        } else {
            runningPref.setChecked(false);
            runningPref.setSummary(R.string.running_summary_stopped);
        }
    }

    private final BroadcastReceiver mFsActionsReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d(TAG, "onReceive: "+intent.getAction());
            if (intent.getAction() == null) return;

            mHandler.removeCallbacksAndMessages(null);
            updateRunningState();

            final TwoStatePreference runningPref = findPref("running_switch");
            if (intent.getAction().equals(FsService.ACTION_FAILEDTOSTART)) {
                runningPref.setChecked(false);
                mHandler.postDelayed(() -> runningPref.setSummary(R.string.running_summary_failed), 100);
                mHandler.postDelayed(() -> runningPref.setSummary(R.string.running_summary_stopped), 5000);
            }
        }
    };

    @SuppressWarnings("unchecked")
    protected <T extends android.preference.Preference> T findPref(CharSequence key) {
        return (T) findPreference(key);
    }
}
