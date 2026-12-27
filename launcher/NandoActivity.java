package org.gowaport.android;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.*;

/** Nando's local front end; the original renderer, runtime and game code are untouched. */
public final class NandoActivity extends Activity {
    static final int PICK_FOLDER=40, PICK_ELF=41, PICK_DRIVER=42, PICK_SAVE_EXPORT=43, PICK_SAVE_IMPORT=44, PICK_SAVE_PREVIOUS=45;
    private static final int GOLD=0xffe5c38e, PAPER=0xffeee7df, DARK=0xff121112, CARD=0xff2b2423;
    private SharedPreferences prefs;
    private LinearLayout root;
    private TextView folderText, elfText, status, driverText, saveStatus;
    private Button play, selectCustom, saveExport, saveImport, savePrevious;private File pendingSaveProfile;private static volatile boolean saving=false;
    private Spinner resolution;
    private Switch skip, noShadows, noMlaa, noBlur, noDof;
        private boolean busy=false,english=false;
    private String tr(String pt,String en){return english?en:pt;}
    private void chooseLanguage(){
        if(busy)return;
        new android.app.AlertDialog.Builder(this).setTitle("Idioma / Language")
          .setSingleChoiceItems(new String[]{"Português (Brasil)","English"},english?1:0,(d,which)->{
              d.dismiss();boolean newEnglish=which==1;
              if(english!=newEnglish){prefs.edit().putString("launcher_language",newEnglish?"en":"pt").apply();recreate();}
          }).setNegativeButton(tr("Cancelar","Cancel"),null).show();
    }
    private File base(){File f=getExternalFilesDir(null);return f!=null?f:getFilesDir();}
    private File defaultDisc(){return new File(base(),"disc");}
    private File disc(){return new File(prefs.getString("disc_path",defaultDisc().getAbsolutePath()));}
    private File elf(){File f=new File(base(),"launcher_EBOOT.ELF");if(f.isFile())return f;f=new File(base(),"EBOOT.ELF");return f.isFile()?f:new File(disc(),"PS3_GAME/USRDIR/EBOOT.ELF");}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(dp(4),dp(4),dp(4),dp(4));return t;}
    private GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));return d;}
    private Button button(String s,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(PAPER);b.setBackground(bg(CARD));b.setMinHeight(dp(50));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(6),0,dp(6));root.addView(b,lp);b.setOnClickListener(v->action.run());return b;}
    private void line(String s){root.addView(text(s,15,GOLD,true));}
    private Switch mod(String title,String key){Switch v=new Switch(this);v.setText(title);v.setTextColor(PAPER);v.setChecked(prefs.getBoolean(key,false));v.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(key,on).apply());root.addView(v);return v;}
    private void preset(int scale,boolean reduce){resolution.setSelection(scale);noShadows.setChecked(reduce);noMlaa.setChecked(reduce);noBlur.setChecked(reduce);noDof.setChecked(reduce);}
    private void graphicsOpts(List<String> env){env.add("PS3_NO_SHADOWS="+(noShadows.isChecked()?"1":"0"));List<String> patches=new ArrayList<>();if(noMlaa.isChecked())patches.add("Disable MLAA");if(noBlur.isChecked())patches.add("Disable Motion Blur");if(noDof.isChecked())patches.add("Disable Depth of Field");env.add("PS3_PATCHES="+(patches.isEmpty()?"none":String.join("|",patches)));}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);prefs=getSharedPreferences("nando_launcher",MODE_PRIVATE);english="en".equals(prefs.getString("launcher_language",Locale.getDefault().getLanguage().equals("pt")?"pt":"en"));getWindow().setStatusBarColor(DARK);getWindow().setNavigationBarColor(DARK);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(DARK);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(24),dp(20),dp(20));scroll.addView(root);TextView title=text("GOD OF WAR\nASCENSION\nADRENO",32,GOLD,true);title.setGravity(Gravity.CENTER);root.addView(title);TextView by=text("Fork by Nando Gaming Test",19,PAPER,true);by.setGravity(Gravity.CENTER);root.addView(by);TextView gpu=text("TURNIP • Mesa 27.0.0 dbfb907",13,0xffb2dc9e,false);gpu.setGravity(Gravity.CENTER);root.addView(gpu);button("Idioma / Language: "+tr("Português (Brasil)","English"),()->chooseLanguage());
        line(tr("DRIVER VULKAN","VULKAN DRIVER"));driverText=text("",13,0xffb2dc9e,false);root.addView(driverText);button(tr("Turnip integrado (recomendado)","Bundled Turnip (recommended)"),()->{prefs.edit().putBoolean("use_imported_driver",false).apply();refreshDriver();});button(tr("Importar driver AdrenoTools (.zip)","Import AdrenoTools driver (.zip)"),()->chooseDriver());selectCustom=button(tr("Usar driver importado","Use imported driver"),()->selectImported());line(tr("ARQUIVOS DO JOGO","GAME FILES"));root.addView(text(tr("Escolha a pasta que contém PS3_GAME (ex.: BCUS98232). Testado: dados Lite americanos BCUS98232 com EBOOT europeu BCES01741. Para ISO, use o launcher original / diagnóstico. Compatibilidade de outras edições não confirmada.","Choose the folder containing PS3_GAME (e.g. BCUS98232). Tested: US Lite data BCUS98232 with European EBOOT BCES01741. For ISO, use the original launcher / diagnostics. Other editions are not confirmed."),12,PAPER,false));folderText=text("",13,PAPER,false);root.addView(folderText);button(tr("Selecionar pasta do jogo (Lite ou completa)","Select game folder (Lite or full)"),()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK_FOLDER);});button(tr("Usar a pasta interna já existente","Use existing internal folder"),()->{prefs.edit().remove("disc_path").apply();refresh();});elfText=text("",13,PAPER,false);root.addView(elfText);button(tr("Selecionar EBOOT.ELF","Select EBOOT.ELF"),()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_ELF);});
        line(tr("GRÁFICOS","GRAPHICS"));resolution=new Spinner(this);String[] choices={"360p (50%)","540p (75%)","720p (100%)"};ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);resolution.setAdapter(a);resolution.setSelection(prefs.getInt("scale_index",1));root.addView(resolution);resolution.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){prefs.edit().putInt("scale_index",i).apply();}public void onNothingSelected(AdapterView<?> p){}});skip=new Switch(this);skip.setText(tr("Pular vídeos de abertura","Skip intro movies"));skip.setTextColor(PAPER);skip.setChecked(prefs.getBoolean("skip_movies",true));skip.setOnCheckedChangeListener((v,c)->prefs.edit().putBoolean("skip_movies",c).apply());root.addView(skip);
        line(tr("MODS GRÁFICOS OPCIONAIS","OPTIONAL GRAPHICS PATCHES"));root.addView(text(tr("Independentes, aplicados na próxima inicialização. Desativar efeitos reduz a qualidade; o desempenho varia.","Independent options applied on next boot. Disabling effects reduces quality; performance varies."),12,PAPER,false));noShadows=mod(tr("Desativar sombras dinâmicas","Disable dynamic shadows"),"no_shadows");noMlaa=mod(tr("Desativar MLAA (suavização)","Disable MLAA (antialiasing)"),"no_mlaa");noBlur=mod(tr("Desativar motion blur","Disable motion blur"),"no_blur");noDof=mod(tr("Desativar profundidade de campo","Disable depth of field"),"no_dof");button(tr("Fluidez: 540p / efeitos reduzidos","Performance: 540p / reduced effects"),()->preset(1,true));button(tr("Qualidade: 720p / efeitos originais","Quality: 720p / original effects"),()->preset(2,false));button(tr("Referência A/B: 540p / efeitos originais","A/B reference: 540p / original effects"),()->preset(1,false));
        line(tr("SAVES","SAVE DATA"));saveStatus=text("",13,PAPER,false);root.addView(saveStatus);saveExport=button(tr("Exportar backup de saves (.zip)","Export save backup (.zip)"),()->savePicker(PICK_SAVE_EXPORT));saveImport=button(tr("Importar backup de saves (.zip)","Import save backup (.zip)"),()->savePicker(PICK_SAVE_IMPORT));savePrevious=button(tr("Exportar backup automático anterior","Export previous automatic backup"),()->savePicker(PICK_SAVE_PREVIOUS));status=text("",13,0xffe9bb77,false);root.addView(status);play=button(tr("INICIAR JOGO","START GAME"),()->boot());play.setTextColor(DARK);play.setBackground(bg(GOLD));button(tr("Launcher original / diagnóstico","Original launcher / diagnostics"),()->{if(busy||saving)return;Intent i=new Intent();i.setClassName(getPackageName(),"org.gowaport.android.MainActivity");startActivity(i);});TextView credit=text(tr("Build original: spartansprm / GOW-Ascension-Android\nAdaptação Vulkan e interface: Nando Gaming Test","Original build: spartansprm / GOW-Ascension-Android\nVulkan adaptation and interface: Nando Gaming Test"),11,0xffc0b4a7,false);credit.setGravity(Gravity.CENTER);root.addView(credit);setContentView(scroll);refresh();}
    @Override protected void onResume(){super.onResume();if(status!=null)refresh();}
    private boolean validDisc(File f){return new File(f,"PS3_GAME/PARAM.SFO").isFile()&&new File(f,"PS3_GAME/USRDIR").isDirectory();}
    private boolean validElf(File f){try(InputStream in=new FileInputStream(f)){byte[] h=new byte[20];int n=0;while(n<h.length){int r=in.read(h,n,h.length-n);if(r<0)return false;n+=r;}return f.length()>64&&h[0]==127&&h[1]=='E'&&h[2]=='L'&&h[3]=='F'&&h[4]==2&&h[5]==2&&h[18]==0&&h[19]==21;}catch(IOException e){return false;}}
    private void requestAccess(){if(Build.VERSION.SDK_INT>=30&&!Environment.isExternalStorageManager()){try{Intent i=new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName()));startActivity(i);}catch(Exception e){startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}}}
    private void refresh(){File d=disc(), e=elf();folderText.setText(d.getAbsolutePath());elfText.setText(e.getAbsolutePath());boolean ok=validDisc(d), ek=validElf(e), lib=new File(getApplicationInfo().nativeLibraryDir,"libgowa.so").isFile();String msg=busy?tr("Importando arquivo...","Importing file..."):!ok?tr("Pasta inválida ou sem acesso. Selecione a pasta que contém PS3_GAME.","Invalid or inaccessible folder. Select the folder containing PS3_GAME."):!ek?tr("Selecione um ELF PPC64 válido, correspondente à sua versão do jogo.","Select a valid PPC64 ELF matching your game version."):!lib?tr("Motor libgowa.so ausente.","Missing libgowa.so engine."):tr("Arquivos localizados. A compatibilidade da edição deve ser confirmada no jogo.","Files found. Edition compatibility must be confirmed in-game.");status.setText(msg);play.setEnabled(!busy&&!saving&&ok&&ek&&lib);refreshDriver();refreshSaves();}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null||data.getData()==null)return; Uri u=data.getData();if(req==PICK_SAVE_EXPORT||req==PICK_SAVE_IMPORT||req==PICK_SAVE_PREVIOUS){saveResult(req,u);return;}if(req==PICK_DRIVER){importDriver(u);return;}if(req==PICK_FOLDER){try{if(!"com.android.externalstorage.documents".equals(u.getAuthority()))throw new IOException(tr("Escolha uma pasta do armazenamento local, não da nuvem.","Choose a folder from local storage, not the cloud."));String id=DocumentsContract.getTreeDocumentId(u);int i=id.indexOf(':');if(i<0)throw new IOException(tr("Local de armazenamento desconhecido.","Unknown storage location."));String volume=id.substring(0,i),relative=id.substring(i+1);File anchor="primary".equals(volume)?Environment.getExternalStorageDirectory():new File("/storage",volume);File f=new File(anchor,relative).getCanonicalFile();if(!f.getPath().startsWith(anchor.getCanonicalPath()+"/")&&!f.equals(anchor.getCanonicalFile()))throw new IOException(tr("Caminho inválido.","Invalid path."));if(f.getName().equals("PS3_GAME"))f=f.getParentFile();prefs.edit().putString("disc_path",f.getPath()).apply();refresh();if(!validDisc(f)&&Build.VERSION.SDK_INT>=30&&!Environment.isExternalStorageManager()){new android.app.AlertDialog.Builder(this).setTitle(tr("Ler a pasta sem copiar o jogo","Read folder without copying game")).setMessage(tr("O motor usa caminhos locais. Para ler a pasta sem duplicar dezenas de GB, autorize manualmente o acesso aos arquivos compartilhados. A pasta interna não exige isso.","The engine uses local paths. To read the selected folder without duplicating dozens of GB, manually allow shared file access. The internal folder does not require this.")).setPositiveButton(tr("Abrir permissão","Open permission settings"),(d,w)->requestAccess()).setNegativeButton(tr("Cancelar","Cancel"),null).show();}}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}}else if(req==PICK_ELF){busy=true;refresh();new Thread(()->{String result;File tmp=new File(base(),"launcher_EBOOT.part");try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException(tr("Não foi possível abrir arquivo","Unable to open file"));byte[] buf=new byte[65536];long total=0;for(int n;(n=in.read(buf))!=-1;){total+=n;if(total>128L*1024*1024)throw new IOException(tr("ELF muito grande","ELF is too large"));out.write(buf,0,n);}out.flush();if(!validElf(tmp))throw new IOException(tr("ELF inválido: esperado PPC64 big endian.","Invalid ELF: expected big-endian PPC64."));Files.move(tmp.toPath(),new File(base(),"launcher_EBOOT.ELF").toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);result=tr("ELF importado","ELF imported");}catch(Exception e){tmp.delete();result=tr("Falha: ","Error: ")+e.getMessage();}final String msg=result;runOnUiThread(()->{busy=false;refresh();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});},"elf-import").start();}}
        private NandoDriver.Info importedDriver(){try{return NandoDriver.read(getFilesDir(),prefs.getString("imported_driver",""));}catch(Exception e){return null;}}
    private boolean customDriver(){return prefs.getBoolean("use_imported_driver",false)&&importedDriver()!=null;}
    private void refreshDriver(){if(driverText==null)return;NandoDriver.Info info=importedDriver();driverText.setText(customDriver()?tr("Ativo: ","Active: ")+info.name:tr("Ativo: Turnip integrado (Mesa 27.0.0 dbfb907)","Active: bundled Turnip (Mesa 27.0.0 dbfb907)"));if(info!=null&&!customDriver())driverText.append(tr("\nImportado: ","\nImported: ")+info.name);if(selectCustom!=null)selectCustom.setEnabled(!busy&&info!=null);}
    private void chooseDriver(){new android.app.AlertDialog.Builder(this).setTitle(tr("Importar driver Vulkan","Import Vulkan driver")).setMessage(tr("Drivers Vulkan são bibliotecas executáveis. Use apenas pacotes ZIP AdrenoTools de origem confiável. O driver integrado permanece selecionado após importar.","Vulkan drivers are executable libraries. Use only trusted AdrenoTools ZIP packages. The bundled driver remains active after import.")).setPositiveButton(tr("Selecionar ZIP","Select ZIP"),(d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_DRIVER);}).setNegativeButton(tr("Cancelar","Cancel"),null).show();}
        private String driverError(Exception e){
        String m=e.getMessage();if(m==null)return e.getClass().getSimpleName();if(!english)return m;
        if(m.startsWith("Biblioteca nao e ELF ARM64: "))return "Library is not ARM64 ELF: "+m.substring("Biblioteca nao e ELF ARM64: ".length());
        switch(m){
            case "ID de driver invalido":return "Invalid driver ID";
            case "Pasta de driver invalida":return "Invalid driver folder";
            case "meta.json invalido":return "Invalid meta.json";
            case "Biblioteca Vulkan ARM64 invalida":return "Invalid ARM64 Vulkan library";
            case "Nao foi possivel abrir o ZIP":return "Could not open ZIP";
            case "Nao foi possivel criar pasta privada":return "Could not create private folder";
            case "Pasta temporaria indisponivel":return "Temporary folder unavailable";
            case "Muitos arquivos no ZIP":return "Too many files in ZIP";
            case "Caminho invalido no ZIP":return "Invalid ZIP path";
            case "Formato de pacote invalido":return "Invalid package format";
            case "Arquivo duplicado ou pastas inconsistentes":return "Duplicate file or inconsistent folders";
            case "ZIP excede limite":return "ZIP exceeds size limit";
            case "Pacote sem meta.json":return "Package missing meta.json";
            case "Driver exige Android mais recente":return "Driver requires a newer Android version";
            case "libraryName invalido ou ausente":return "Invalid or missing libraryName";
            default:return m;
        }
    }
    private void importDriver(Uri u){if(busy)return;busy=true;refresh();new Thread(()->{String result;try(InputStream in=getContentResolver().openInputStream(u)){NandoDriver.Info info=NandoDriver.importZip(getFilesDir(),in,Build.VERSION.SDK_INT);prefs.edit().putString("imported_driver",info.id).putBoolean("use_imported_driver",false).apply();result=tr("Importado: ","Imported: ")+info.name+tr(". Selecione-o para testar.",". Select it to test.");}catch(Exception e){result=tr("Falha na importação: ","Import failed: ")+driverError(e);}final String msg=result;runOnUiThread(()->{busy=false;refresh();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});},"driver-import").start();}
    private void selectImported(){final NandoDriver.Info info=importedDriver();if(info==null){refreshDriver();return;}new android.app.AlertDialog.Builder(this).setTitle(tr("Testar driver importado","Test imported driver")).setMessage(info.name+tr("\nCompatibilidade não garantida. Se falhar, volte ao Turnip integrado no launcher.","\nCompatibility is not guaranteed. If it fails, switch back to bundled Turnip in the launcher.")).setPositiveButton(tr("Usar este driver","Use this driver"),(d,w)->{prefs.edit().putBoolean("use_imported_driver",true).apply();refreshDriver();}).setNegativeButton(tr("Cancelar","Cancel"),null).show();}

        private File profileDir() throws IOException {
        File d=disc().getCanonicalFile();return d.equals(defaultDisc().getCanonicalFile())?base():new File(base(),"nando_profiles/"+Integer.toHexString(d.getPath().hashCode()));
    }
    private boolean runtimeActive(){
        try{
            android.app.ActivityManager manager=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);
            List<android.app.ActivityManager.RunningAppProcessInfo> list=manager.getRunningAppProcesses();
            if(list==null)return true;
            for(android.app.ActivityManager.RunningAppProcessInfo p:list)if(p.processName.equals(getPackageName()+":runtime"))return true;
            return false;
        }catch(RuntimeException e){return true;}
    }
    private void refreshSaves(){
        if(saveStatus==null)return;
        try{
            File profile=profileDir();int n=NandoSaves.count(profile);
            saveStatus.setText(tr("Slots de save encontrados: ","Save slots found: ")+n);
            boolean available=!busy&&!saving&&!runtimeActive()&&validDisc(disc());
            saveExport.setEnabled(available&&n>0);saveImport.setEnabled(available);
            savePrevious.setEnabled(available&&NandoSaves.lastBackup(profile)!=null);
            if(runtimeActive())saveStatus.append(tr("\nFeche o jogo para gerenciar saves.","\nClose the game to manage saves."));
        }catch(Exception e){saveStatus.setText(tr("Perfil de save indisponível.","Save profile unavailable."));saveExport.setEnabled(false);saveImport.setEnabled(false);savePrevious.setEnabled(false);}
    }
    private void savePicker(int req){
        if(busy||saving||runtimeActive()){Toast.makeText(this,tr("Feche o jogo primeiro.","Close the game first."),Toast.LENGTH_LONG).show();return;}
        try{
            pendingSaveProfile=profileDir();
            Intent i=new Intent(req==PICK_SAVE_IMPORT?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");
            if(req!=PICK_SAVE_IMPORT)i.putExtra(Intent.EXTRA_TITLE,(req==PICK_SAVE_PREVIOUS?"Ascension-previous-":"Ascension-saves-")+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+".zip");
            startActivityForResult(i,req);
        }catch(Exception e){Toast.makeText(this,tr("Não foi possível abrir o seletor.","Could not open file picker."),Toast.LENGTH_LONG).show();}
    }
    private void saveResult(int req,Uri u){
        File profile=pendingSaveProfile;pendingSaveProfile=null;
        if(profile==null||busy||saving||runtimeActive()){Toast.makeText(this,tr("Feche o jogo e tente novamente.","Close the game and try again."),Toast.LENGTH_LONG).show();return;}
        if(req==PICK_SAVE_IMPORT){
            new android.app.AlertDialog.Builder(this).setTitle(tr("Importar saves","Import saves")).setMessage(tr("O ZIP deve conter saves compatíveis do Ascension. Os slots importados serão substituídos; antes disso, uma cópia recuperável dos saves atuais será mantida. Nunca importe ZIP de origem desconhecida.","ZIP must contain compatible Ascension saves. Imported slots will replace matching slots; a recoverable copy of current saves is kept first. Never import ZIP files from an unknown source.")).setPositiveButton(tr("Importar com backup","Import with backup"),(d,w)->saveWork(req,u,profile)).setNegativeButton(tr("Cancelar","Cancel"),null).show();
        }else saveWork(req,u,profile);
    }
    private void saveWork(int req,Uri u,File profile){
        if(busy||saving||runtimeActive())return;busy=true;saving=true;refresh();
        new Thread(()->{
            String message;
            try{
                if(runtimeActive())throw new IOException("Game still running");
                if(req==PICK_SAVE_IMPORT){
                    try(InputStream in=getContentResolver().openInputStream(u)){
                        NandoSaves.Result r=NandoSaves.restore(profile,in);
                        message=tr("Slots importados: ","Imported slots: ")+r.slots+(r.backup!=null?tr(". Backup anterior disponível para exportação.",". Previous backup available to export."):"");
                    }
                }else if(req==PICK_SAVE_PREVIOUS){
                    File b=NandoSaves.lastBackup(profile);if(b==null)throw new IOException("No previous backup");
                    try(InputStream in=new FileInputStream(b);OutputStream out=getContentResolver().openOutputStream(u)){
                        if(out==null)throw new IOException("Could not open destination");
                        byte[] buf=new byte[65536];for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);
                    }
                    message=tr("Backup anterior exportado.","Previous backup exported.");
                }else{
                    try(OutputStream out=getContentResolver().openOutputStream(u)){
                        if(out==null)throw new IOException("Could not open destination");
                        int n=NandoSaves.exportZip(profile,out);message=tr("Slots exportados: ","Exported slots: ")+n;
                    }
                }
            }catch(Exception e){message=tr("Falha nos saves: ","Save operation failed: ")+e.getMessage();}
            final String msg=message;saving=false;runOnUiThread(()->{busy=false;refresh();Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});
        },"nando-save-worker").start();
    }

    private void boot(){if(busy||saving)return;if(!validDisc(disc())||!validElf(elf())){refresh();return;}try{File d=disc().getCanonicalFile();boolean original=d.equals(defaultDisc().getCanonicalFile());File profile=original?base():new File(base(),"nando_profiles/"+Integer.toHexString(d.getPath().hashCode()));if(!profile.isDirectory()&&!profile.mkdirs())throw new IOException(tr("Não foi possível criar a pasta de perfil","Could not create profile folder"));if(!NandoSaves.recoverIfNeeded(profile))throw new IOException(tr("Recuperação de save necessária. Não inicie o jogo.","Save recovery required. Do not launch the game."));File logs=new File(profile,"logs");logs.mkdirs();List<String> env=new ArrayList<>();env.add("PS3_VFS_ROOT="+d.getPath());if(!original){File h0=new File(profile,"dev_hdd0"),h1=new File(profile,"dev_hdd1");h0.mkdirs();h1.mkdirs();env.add("PS3_HDD0_ROOT="+h0.getPath());env.add("PS3_HDD1_ROOT="+h1.getPath());}NandoDriver.Info drv=customDriver()?importedDriver():null;if(drv!=null){File ddir=NandoDriver.folder(getFilesDir(),drv.id);env.add("NANDO_VK_DRIVER_DIR="+ddir.getPath());env.add("NANDO_VK_DRIVER_NAME="+drv.library);}env.add("PS3RECOMP_VK_PIPELINE_CACHE="+new File(profile,drv==null?"vk_pipeline_cache.bin":"vk_pipeline_cache_"+drv.id+".bin").getPath());env.add("PS3RECOMP_VK_GUEST_PROGRAMS=1");env.add("PS3RECOMP_VK_STATS=5");env.add("PS3RECOMP_VK_RES_SCALE="+new int[]{50,75,100}[resolution.getSelectedItemPosition()]);if(skip.isChecked())env.add("PS3_SKIP_MOVIES=1");graphicsOpts(env);String stamp=new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date());Intent i=new Intent();i.setClassName(getPackageName(),"org.gowaport.android.GameActivity");i.putExtra("library","libgowa.so");i.putExtra("args",new String[]{"gowa",elf().getAbsolutePath()});i.putExtra("env",env.toArray(new String[0]));i.putExtra("log",new File(logs,"game-nando-"+stamp+".log").getPath());i.putExtra("workdir",profile.getPath());startActivity(i);}catch(Exception e){status.setText(tr("Falha ao iniciar: ","Launch failed: ")+e.getMessage());}}
}

