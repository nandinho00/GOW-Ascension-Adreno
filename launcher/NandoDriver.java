package org.gowaport.android;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import org.json.JSONObject;

/** Import explicit local AdrenoTools packages into app-private storage. Never loads code here. */
final class NandoDriver {
    static final long MAX_TOTAL=192L*1024*1024, MAX_FILE=128L*1024*1024;
    static final class Info {
        final String id,name,library;
        Info(String id,String name,String library){this.id=id;this.name=name;this.library=library;}
    }
    static boolean safeName(String s){return s!=null&&s.length()<=120&&s.matches("[A-Za-z0-9_+.\\-]+");}
    static boolean elf64arm(File f){
        try(InputStream in=new FileInputStream(f)){
            byte[] h=new byte[20]; new DataInputStream(in).readFully(h);
            return f.length()>64 && h[0]==127&&h[1]=='E'&&h[2]=='L'&&h[3]=='F'&&h[4]==2&&h[5]==1&&h[16]==3&&h[17]==0&&(h[18]&255)==183&&h[19]==0;
        } catch(IOException e){return false;}
    }
    static File root(File dir){return new File(dir,"nando_drivers");}
    static File folder(File files,String id) throws IOException {
        if(id==null||!id.matches("[0-9a-f-]{36}"))throw new IOException("ID de driver invalido");
        File root=root(files).getCanonicalFile(), f=new File(root,id).getCanonicalFile();
        if(!root.equals(f.getParentFile()))throw new IOException("Pasta de driver invalida");
        return f;
    }
    static Info read(File files,String id) throws Exception {
        File dir=folder(files,id), meta=new File(dir,"meta.json");
        if(meta.length()<2||meta.length()>65536)throw new IOException("meta.json invalido");
        JSONObject j=new JSONObject(new String(Files.readAllBytes(meta.toPath()),java.nio.charset.StandardCharsets.UTF_8));
        String lib=j.getString("libraryName");
        if(!safeName(lib)||!lib.endsWith(".so")||!elf64arm(new File(dir,lib)))throw new IOException("Biblioteca Vulkan ARM64 invalida");
        return new Info(id,j.optString("name",lib).substring(0,Math.min(100,j.optString("name",lib).length())),lib);
    }
    static Info importZip(File files,InputStream source,int api) throws Exception {
        if(source==null)throw new IOException("Nao foi possivel abrir o ZIP");
        String id=UUID.randomUUID().toString();
        File parent=root(files);if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Nao foi possivel criar pasta privada");
        File tmp=new File(parent,id+".part"),dst=folder(files,id);
        if(!tmp.mkdir())throw new IOException("Pasta temporaria indisponivel");
        boolean ok=false;
        try{
            Set<String> extracted=new HashSet<>();String prefix=null;long total=0;int count=0;
            byte[] buf=new byte[65536];
            try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(source))){
                for(ZipEntry e;(e=z.getNextEntry())!=null;z.closeEntry()){
                    if(++count>128)throw new IOException("Muitos arquivos no ZIP");
                    String path=e.getName();
                    if(path.startsWith("/")||path.contains("\\")||path.contains(":"))throw new IOException("Caminho invalido no ZIP");
                    String[] parts=path.split("/");
                    for(String part:parts)if(part.equals("..")||part.equals("."))throw new IOException("Caminho invalido no ZIP");
                    if(e.isDirectory())continue;
                    String n=parts[parts.length-1];
                    boolean accepted=n.equals("meta.json")||n.endsWith(".so");
                    if(accepted){
                        if(parts.length>2||!safeName(n))throw new IOException("Formato de pacote invalido");
                        String here=parts.length==2?parts[0]:"";
                        if(prefix==null)prefix=here;
                        if(!prefix.equals(here)||!extracted.add(n))throw new IOException("Arquivo duplicado ou pastas inconsistentes");
                    }
                    long bytes=0;
                    try(OutputStream out=accepted?new BufferedOutputStream(new FileOutputStream(new File(tmp,n))):null){
                        for(int k;(k=z.read(buf))!=-1;){
                            total+=k;bytes+=k;
                            if(total>MAX_TOTAL||bytes>(n.equals("meta.json")?65536:MAX_FILE))throw new IOException("ZIP excede limite");
                            if(out!=null)out.write(buf,0,k);
                        }
                    }
                    if(accepted&&n.endsWith(".so")&&!elf64arm(new File(tmp,n)))throw new IOException("Biblioteca nao e ELF ARM64: "+n);
                }
            }
            File meta=new File(tmp,"meta.json");if(!meta.isFile())throw new IOException("Pacote sem meta.json");
            JSONObject j=new JSONObject(new String(Files.readAllBytes(meta.toPath()),java.nio.charset.StandardCharsets.UTF_8));
            if(j.optInt("minApi",0)>api)throw new IOException("Driver exige Android mais recente");
            String lib=j.getString("libraryName");
            if(!safeName(lib)||!lib.endsWith(".so")||!extracted.contains(lib)||!elf64arm(new File(tmp,lib)))throw new IOException("libraryName invalido ou ausente");
            Files.move(tmp.toPath(),dst.toPath(),StandardCopyOption.ATOMIC_MOVE);
            Info info=read(files,id);ok=true;return info;
        }finally{
            if(!ok){File[] fs=tmp.listFiles();if(fs!=null)for(File f:fs)f.delete();tmp.delete();}
        }
    }
}
