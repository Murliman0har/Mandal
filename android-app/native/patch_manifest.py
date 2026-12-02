f = 'android/app/src/main/AndroidManifest.xml'
s = open(f).read()
add = ('<receiver android:name=".TourWidget" android:exported="true"><intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE"/></intent-filter>'
       '<meta-data android:name="android.appwidget.provider" android:resource="@xml/tour_widget_info"/></receiver>'
       '<receiver android:name=".NotifyReceiver" android:exported="false"/>'
       '<service android:name=".TourListService" android:permission="android.permission.BIND_REMOTEVIEWS" android:exported="false"/>'
       '<activity android:name=".ActionActivity" android:theme="@android:style/Theme.Translucent.NoTitleBar" android:exported="false" android:excludeFromRecents="true" android:noHistory="true" android:taskAffinity=""/>')
s = s.replace('</application>', add + '</application>', 1)
s = s.replace('<application', '<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/><uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"/><queries><intent><action android:name="android.intent.action.TTS_SERVICE"/></intent></queries><application', 1)
open(f, 'w').write(s)
