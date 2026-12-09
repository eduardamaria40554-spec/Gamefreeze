package br.com.gamefreeze;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import rikka.shizuku.Shizuku;
import java.util.*;
public class MainActivity extends Activity {
 private LinearLayout root;private TextView state;private final Handler handler=new Handler(Looper.getMainLooper());
 private int dp(int v){return (int)(getResources().getDisplayMetrics().density*v+.5f);}
 private void text(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(Color.WHITE);v.setPadding(0,dp(7),0,dp(7));root.addView(v);}
 private void button(String t,Runnable r){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->r.run());root.addView(b);}
 private final Runnable refresh=new Runnable(){public void run(){if(state!=null)state.setText(Monitor.status+"\nRestauração registrada: "+Store.journal(MainActivity.this).getAll().size()+" app(s)\nJogos cadastrados: "+Store.set(MainActivity.this,"games").size());handler.postDelayed(this,1200);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(20),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
 text("GameFreeze",30);text("Modo gamer automático • protótipo 0.1",16);state=new TextView(this);state.setTextColor(0xff54d9a4);state.setTextSize(17);root.addView(state);
 button("1. Autorizar Shizuku",()->{try{if(!Shizuku.pingBinder())toast("Abra e inicie o Shizuku primeiro.");else if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED)toast("Shizuku autorizado.");else Shizuku.requestPermission(100);}catch(Exception e){toast("Shizuku indisponível");}});
 button("2. Autorizar acesso ao uso",()->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
 button("3. Cadastrar jogos",()->choose("games","Jogos cadastrados"));
 button("4. Aplicativos protegidos",()->choose("protected","Nunca congelar estes aplicativos"));
 text("Ao jogar, os demais aplicativos de terceiros elegíveis ficam temporariamente desativados. Notificações podem parar. Dados não são apagados.",14);
 button("Ativar monitoramento",()->{if(Store.set(this,"games").isEmpty()){toast("Cadastre pelo menos um jogo.");return;}if(!ready())return;new AlertDialog.Builder(this).setTitle("Ativar modo gamer?").setMessage("Aplicativos de terceiros não protegidos poderão desaparecer temporariamente do launcher. Proteja apps de comunicação, autenticação e acessórios antes de continuar. Não desinstale GameFreeze durante a sessão.").setNegativeButton("Cancelar",null).setPositiveButton("Ativar",(d,w)->startForegroundService(new Intent(this,Monitor.class))).show();});
 button("Descongelar tudo e parar",()->{if(!ready())return;startForegroundService(new Intent(this,Monitor.class).setAction("RESTORE"));});
 button("Ver aplicativos com restauração pendente",()->{StringBuilder bld=new StringBuilder();for(Map.Entry<String,?> e:Store.journal(this).getAll().entrySet())bld.append(e.getKey()).append(" — estado anterior: ").append(e.getValue()).append("\n");new AlertDialog.Builder(this).setTitle("Diário de restauração").setMessage(bld.length()==0?"Nenhuma pendência.":bld.toString()).setPositiveButton("Fechar",null).show();});
 button("Configurações de bateria",()->startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
 text("A saída do jogo é detectada após aproximadamente 5 segundos. Em caso de falha, mantenha o Shizuku ativo e use Descongelar tudo e parar.",14);handler.post(refresh);
 if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},101);
 }
 private boolean ready(){if(android.os.Process.myUid()/100000!=0){toast("Somente o perfil principal (usuário 0) é compatível.");return false;}try{if(Shizuku.pingBinder()&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED)return true;}catch(Exception ignored){}toast("Inicie e autorize Shizuku antes.");return false;}
 private void choose(String key,String title){if(Monitor.running){toast("Restaure e pare antes de alterar a lista.");return;}List<ApplicationInfo> apps=Store.apps(this);Set<String> selected=Store.set(this,key);String[] names=new String[apps.size()];boolean[] checked=new boolean[apps.size()];for(int i=0;i<apps.size();i++){ApplicationInfo a=apps.get(i);names[i]=a.loadLabel(getPackageManager())+"\n"+a.packageName;checked[i]=selected.contains(a.packageName);}new AlertDialog.Builder(this).setTitle(title).setMultiChoiceItems(names,checked,(d,i,v)->{if(v)selected.add(apps.get(i).packageName);else selected.remove(apps.get(i).packageName);}).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->Store.put(this,key,selected)).show();}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 @Override protected void onDestroy(){handler.removeCallbacks(refresh);super.onDestroy();}
}