package com.droidspace.vm;
import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
public class MainActivity extends Activity { @Override protected void onCreate(Bundle b) { super.onCreate(b); TextView tv = new TextView(this); tv.setText("DroidSpaceVM"); setContentView(tv); } }
