package br.com.gamefreeze;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import rikka.shizuku.Shizuku;
import java.util.*;
import java.util.concurrent.*;
public class Monitor extends Service {
 public static volatile String status="Monitoramento desligado";
 public static volatile boolean running=false;
 private volatile IFreezer remote; private volatile boolean binding=false,stop=false;
 private ScheduledExecutorService worker; private long cursor,lastGame; private String foreground="",active="";
 private final ServiceConnection conn=new ServiceConnection(){public void onServiceConnected(ComponentName n,IBinder b){remote=IFreezer.Stub.asInterface(b);binding=false;}public void onServiceDisconnected(ComponentName n){remote=null;binding=false;}};
 private Shizuku.UserServiceArgs args(){return new Shizuku.UserServiceArgs(new ComponentName(getPackageName(),Freezer.class.getName())).daemon(true).processNameSuffix("freezer").version(1);}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onCreate(){super.onCreate();NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("monitor","Modo gamer",NotificationManager.IMPORTANCE_LOW));startForeground(42,notification("Preparando monitoramento"));running=true;cursor=System.currentTimeMillis()-3000;worker=Executors.newSingleThreadScheduledExecutor();worker.scheduleWithFixedDelay(this::tickSafe,500,1500,TimeUnit.MILLISECONDS);}
 @Override public int onStartCommand(Intent i,int flags,int id){if(i!=null&&"RESTORE".equals(i.getAction()))stop=true;return START_NOT_STICKY;}
 private Notification notification(String msg){PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);PendingIntent restore=PendingIntent.getService(this,1,new Intent(this,Monitor.class).setAction("RESTORE"),PendingIntent.FLAG_IMMUTABLE);return new Notification.Builder(this,"monitor").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("GameFreeze").setContentText(msg).setOngoing(true).setContentIntent(open).addAction(new Notification.Action.Builder(null,"Restaurar e parar",restore).build()).build();}
 private void report(String s){if(!s.equals(status)){status=s;getSystemService(NotificationManager.class).notify(42,notification(s));}}
 private boolean connect(){try{if(!Shizuku.pingBinder()||Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){remote=null;binding=false;active="";return false;}if(remote!=null&&remote.asBinder().isBinderAlive())return true;if(!binding){binding=true;Shizuku.bindUserService(args(),conn);new Handler(Looper.getMainLooper()).postDelayed(()->binding=false,10000);}return false;}catch(Exception e){binding=false;remote=null;return false;}}
 private boolean restoreAll(IFreezer r){boolean ok=true;for(Map.Entry<String,?> e:Store.journal(this).getAll().entrySet()){try{if(r.restore(e.getKey(),(Integer)e.getValue())){Store.journal(this).edit().remove(e.getKey()).commit();}else ok=false;}catch(Exception x){ok=false;}}return ok;}
 private boolean usageAllowed(){AppOpsManager a=getSystemService(AppOpsManager.class);return a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),getPackageName())==AppOpsManager.MODE_ALLOWED;}
 private void updateForeground(){long now=System.currentTimeMillis();if(now<cursor)cursor=now-3000;UsageEvents ev=getSystemService(UsageStatsManager.class).queryEvents(cursor,now);cursor=now; if(ev==null)return;UsageEvents.Event e=new UsageEvents.Event();while(ev.hasNextEvent()){ev.getNextEvent(e);if(e.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED)foreground=e.getPackageName();else if(e.getEventType()==UsageEvents.Event.ACTIVITY_PAUSED&&foreground.equals(e.getPackageName()))foreground="";}}
 private void tickSafe(){try{tick();}catch(Exception e){active="";stop=true;report("Erro; tentando restaurar os apps");}}
 private void tick() throws Exception {
  if(android.os.Process.myUid()/100000!=0){report("Perfil secundário não suportado");stopSelf();return;}
  if(!connect()){report("Shizuku indisponível; reconecte para restaurar");return;}
  IFreezer r=remote;r.heartbeat();updateForeground();
  boolean allowed=usageAllowed();boolean screen=getSystemService(PowerManager.class).isInteractive()&&!getSystemService(KeyguardManager.class).isKeyguardLocked();
  Set<String> games=Store.set(this,"games");long now=SystemClock.elapsedRealtime();boolean inGame=games.contains(foreground)&&screen&&allowed&&!stop;
  if(inGame)lastGame=now;
  if(!inGame&&(stop||!allowed||!screen||now-lastGame>5000)){
   active="";boolean ok=restoreAll(r);report(ok?(stop?"Aplicativos restaurados":"Aguardando jogo"):"Restauração pendente; tentando novamente");if(stop&&ok)stopSelf();return;
  }
  if(!inGame)return;
  if(active.isEmpty()&&!restoreAll(r)){report("Restauração anterior pendente");return;}
  if(active.equals(foreground))return;
  active=foreground; Set<String> safe=Store.protectedApps(this);PackageManager pm=getPackageManager();int count=0,errors=0;
  for(android.content.pm.ApplicationInfo i:Store.apps(this)){
   String p=i.packageName;if(stop||!getSystemService(PowerManager.class).isInteractive()||getSystemService(KeyguardManager.class).isKeyguardLocked())break;if(safe.contains(p)||p.startsWith("com.android.")||p.startsWith("android.")||p.startsWith("moe.shizuku."))continue;
   int state=pm.getApplicationEnabledSetting(p);if(!i.enabled||(state!=0&&state!=1))continue;
   if(!Store.journal(this).edit().putInt(p,state).commit()){errors++;continue;}
   r.heartbeat();if(r.freeze(p,state))count++;else errors++;
   updateForeground();if(!games.contains(foreground))break;
  }
  report("Modo gamer: "+count+" desativados, "+errors+" falhas");
 }
 @Override public void onDestroy(){running=false;status="Monitoramento desligado; confira a restauração";if(worker!=null){worker.execute(()->{IFreezer r=remote;if(r!=null)restoreAll(r);});worker.shutdown();}super.onDestroy();}
}