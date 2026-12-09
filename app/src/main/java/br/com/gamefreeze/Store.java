package br.com.gamefreeze;
import android.content.*;
import android.content.pm.*;
import android.app.admin.DevicePolicyManager;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import java.util.*;
final class Store {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("config",0);}
 static SharedPreferences journal(Context c){return c.getSharedPreferences("restore",0);}
 static Set<String> set(Context c,String k){return new HashSet<>(prefs(c).getStringSet(k,Collections.emptySet()));}
 static void put(Context c,String k,Set<String> s){prefs(c).edit().putStringSet(k,new HashSet<>(s)).commit();}
 static List<ApplicationInfo> apps(Context c){
  PackageManager pm=c.getPackageManager(); List<ApplicationInfo> a=new ArrayList<>();
  for(ApplicationInfo i:pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)){
   if((i.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))==0&&!i.packageName.equals(c.getPackageName())&&pm.getLaunchIntentForPackage(i.packageName)!=null)a.add(i);
  }
  a.sort(Comparator.comparing(i->i.loadLabel(pm).toString(),String.CASE_INSENSITIVE_ORDER));return a;
 }
 static Set<String> protectedApps(Context c){
  Set<String> s=set(c,"protected");s.addAll(set(c,"games"));s.add(c.getPackageName());s.add("moe.shizuku.privileged.api");
  PackageManager pm=c.getPackageManager();
  for(String action:new String[]{Intent.ACTION_MAIN,Intent.ACTION_DIAL,Intent.ACTION_SENDTO}){
   Intent i=new Intent(action); if(action.equals(Intent.ACTION_MAIN))i.addCategory(Intent.CATEGORY_HOME);if(action.equals(Intent.ACTION_DIAL))i.setData(android.net.Uri.parse("tel:123"));if(action.equals(Intent.ACTION_SENDTO))i.setData(android.net.Uri.parse("smsto:123"));
   ResolveInfo r=pm.resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY);if(r!=null&&r.activityInfo!=null)s.add(r.activityInfo.packageName);
  }
  String ime=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD); if(ime!=null)s.add(ime.split("/")[0]);
  AccessibilityManager am=c.getSystemService(AccessibilityManager.class);for(AccessibilityServiceInfo i:am.getEnabledAccessibilityServiceList(-1))s.add(i.getResolveInfo().serviceInfo.packageName);
  DevicePolicyManager dpm=c.getSystemService(DevicePolicyManager.class);List<ComponentName> admins=dpm.getActiveAdmins();if(admins!=null)for(ComponentName n:admins)s.add(n.getPackageName());
  for(ResolveInfo r:pm.queryIntentServices(new Intent("android.net.VpnService"),0))if(r.serviceInfo!=null)s.add(r.serviceInfo.packageName);
  return s;
 }
}