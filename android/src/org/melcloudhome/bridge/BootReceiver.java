package org.melcloudhome.bridge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if ((Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) && BridgeService.wanted(context)
                && BridgeService.lanAllowed(context)) {
            context.startForegroundService(new Intent(context, BridgeService.class));
        }
    }
}
