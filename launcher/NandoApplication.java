package org.gowaport.android;
import android.app.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;

/** Static, non-interactive attribution only; no timers, rendering hooks or native calls. */
public final class NandoApplication extends Application implements Application.ActivityLifecycleCallbacks {
    private static final String TAG="nando_static_attribution_v1";
    @Override public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);}
    @Override public void onActivityResumed(Activity a){
        if(!"org.gowaport.android.GameActivity".equals(a.getClass().getName()))return;
        try {
            View content=a.findViewById(android.R.id.content);
            if(!(content instanceof FrameLayout))return;
            FrameLayout root=(FrameLayout)content;
            if(root.findViewWithTag(TAG)!=null)return;
            TextView t=new TextView(a);t.setTag(TAG);
            t.setText("ASCENSION ADRENO  |  NANDO GAMING TEST v1.0");
            t.setTextColor(0xbbeeeeee);t.setTextSize(9);
            t.setTypeface(Typeface.DEFAULT,Typeface.NORMAL);
            t.setShadowLayer(2f,1f,1f,Color.BLACK);
            t.setClickable(false);t.setFocusable(false);t.setLongClickable(false);
            t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
            float d=a.getResources().getDisplayMetrics().density;
            lp.topMargin=(int)(4*d+.5f);lp.rightMargin=(int)(8*d+.5f);
            root.addView(t,lp);
        }catch(RuntimeException ignored){ /* attribution must never stop game */ }
    }
    @Override public void onActivityCreated(Activity a,Bundle b){}
    @Override public void onActivityStarted(Activity a){}
    @Override public void onActivityPaused(Activity a){}
    @Override public void onActivityStopped(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
    @Override public void onActivityDestroyed(Activity a){}
}
