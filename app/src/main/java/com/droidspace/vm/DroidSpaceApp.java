package com.droidspace.vm;

import android.app.Application;
import android.content.Context;
import com.droidspace.core.VirtualCore;

public class DroidSpaceApp extends Application {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        VirtualCore.get().attach(base);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        VirtualCore.get().initialize();
    }
}
