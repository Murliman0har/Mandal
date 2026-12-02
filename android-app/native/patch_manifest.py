f = 'android/app/src/main/AndroidManifest.xml'
s = open(f).read()
add = ('<receiver android:name=".TourWidget" android:exported="true"><intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE"/></intent-filter>'
       '<meta-data android:name="android.appwidget.provider" android:resource="@xml/tour_widget_info"/></receiver>'
       '<receiver android:name=".NotifyReceiver" android:exported="false"/>')
s = s.replace('</application>', add + '</application>', 1)
s = s.replace('<application', '<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/><application', 1)
open(f, 'w').write(s)
