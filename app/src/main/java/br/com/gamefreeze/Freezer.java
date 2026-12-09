package br.com.gamefreeze;
import android.os.SystemClock;
import java.util.*;
import java.util.concurrent.*;
public class Freezer extends IFreezer.Stub {
 private final Map<String,Integer> pending = new LinkedHashMap<>();
 private long lastBeat = SystemClock.elapsedRealtime();
 private final ScheduledExecutorService watchdog = Executors.newSingleThreadScheduledExecutor();
 public Freezer() { watchdog.scheduleWithFixedDelay(() -> { synchronized(this) { if(SystemClock.elapsedRealtime()-lastBeat>30000) restoreAll(); } },5,5,TimeUnit.SECONDS); }
 private boolean valid(String pkg,int state) { return pkg!=null && pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+") && !pkg.equals("br.com.gamefreeze") && !pkg.startsWith("moe.shizuku.") && !pkg.startsWith("android.") && !pkg.startsWith("com.android.") && (state==0||state==1); }
 private boolean pm(String op,String pkg) {
  try { Process p=new ProcessBuilder("/system/bin/pm",op,"--user","0",pkg).redirectErrorStream(true).start();
   if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroyForcibly(); return false;}
   return p.exitValue()==0;
  } catch(Exception ex){return false;}
 }
 @Override public synchronized boolean freeze(String pkg,int state){
  if(!valid(pkg,state)||SystemClock.elapsedRealtime()-lastBeat>30000)return false;
  pending.put(pkg,state); return pm("disable-user",pkg);
 }
 @Override public synchronized boolean restore(String pkg,int state){
  if(!valid(pkg,state))return false;
  boolean ok=pm(state==0?"default-state":"enable",pkg); if(ok)pending.remove(pkg); return ok;
 }
 @Override public synchronized void heartbeat(){lastBeat=SystemClock.elapsedRealtime();}
 private void restoreAll(){for(Map.Entry<String,Integer> e:new ArrayList<>(pending.entrySet()))restore(e.getKey(),e.getValue());}
 @Override public synchronized void destroy(){restoreAll();watchdog.shutdownNow();System.exit(0);}
}