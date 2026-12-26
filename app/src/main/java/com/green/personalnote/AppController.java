package com.green.personalnote;

import android.app.Application;

public class AppController extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        ThemeManager.applyTheme(this);
    }
}
