package org.gowaport.android;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Only Ascension save slots in the selected runtime profile, never ROMs or configs. */
final class NandoSaves {
    static final long MAX_BYTES=128L*1024*1024;
    static final int MAX_ENTRIES=2048;
    static final String RELATIVE="gamedata/dev_hdd0/home/00000001/savedata";
    static final class Result {
        final int slots; final File backup;
        Result(int n,File b){slots=n;backup=b;}
    }
    static File root(File profile){return new File(profile,RELATIVE);}
    static File recovery(File profile){File dir=root(profile);return new File(dir.getParentFile(),"savedata-nando-recovery");}
    static boolean safe(String s){return s!=null&&s.length()>0&&s.length()<=128&&s.matches("[A-Za-z0-9_.+\\-]+")&&!s.equals(".")&&!s.equals("..");}
    static boolean slotName(String s){
        return safe(s)&&(s.startsWith("BCUS98232-")||s.startsWith("BCES01741-"));
    }
    static boolean isSfo(File f){
        if(!f.isFile()||f.length()<4)return false;
        try(InputStream in=new FileInputStream(f)){return in.read()==0&&in.read()==80&&in.read()==83&&in.read()==70;}catch(IOException e){return false;}
    }
    static File[] slots(File dir){
        File[] entries=dir.listFiles(f->f.isDirectory()&&slotName(f.getName())&&isSfo(new File(f,"PARAM.SFO")));
        return entries!=null?entries:new File[0];
    }
    static int count(File profile){return slots(root(profile)).length;}
    static File lastBackup(File profile){
        File[] files=new File(profile,"nando_save_backups").listFiles(f->f.isFile()&&f.getName().startsWith("Ascension-before-")&&f.getName().endsWith(".zip"));
        if(files==null||files.length==0)return null;
        Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));return files[0];
    }
    static void ensureDir(File dir) throws IOException{if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cannot create save directory");}
    static boolean inside(File base,File f) throws IOException{return f.getCanonicalPath().startsWith(base.getCanonicalPath()+File.separator)&&!Files.isSymbolicLink(f.toPath());}
    static final class Budget {
        long bytes;int entries;
        void count() throws IOException{if(++entries>MAX_ENTRIES)throw new IOException("Save archive has too many entries");}
        void add(int n) throws IOException{bytes+=n;if(bytes>MAX_BYTES)throw new IOException("Save archive exceeds 128 MB");}
    }
    static void copy(InputStream in,OutputStream out,Budget b) throws IOException{
        byte[] buf=new byte[65536];for(int n;(n=in.read(buf))!=-1;){b.add(n);out.write(buf,0,n);}
    }
    static void zipTree(File base,File file,String path,ZipOutputStream z,Budget b) throws IOException {
        if(!inside(base,file)||!safe(file.getName()))throw new IOException("Unsafe save path");
        b.count();
        if(file.isDirectory()){
            File[] children=file.listFiles();if(children==null)throw new IOException("Cannot read save folder");
            for(File child:children)zipTree(base,child,path+"/"+child.getName(),z,b);
        }else if(file.isFile()){
            z.putNextEntry(new ZipEntry(path));try(InputStream in=new FileInputStream(file)){copy(in,z,b);}z.closeEntry();
        }else throw new IOException("Invalid save file");
    }
    static int exportZip(File profile,OutputStream target) throws IOException{
        File dir=root(profile);File[] saves=slots(dir);if(saves.length==0)throw new IOException("No Ascension saves found");
        try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(target))){Budget b=new Budget();for(File slot:saves)zipTree(dir,slot,"savedata/"+slot.getName(),z,b);}
        return saves.length;
    }
    static void safelyRemoveStage(File root,File f) throws IOException {
        if(!inside(root,f))throw new IOException("Unsafe staging path");
        if(f.isDirectory()){File[] all=f.listFiles();if(all==null)throw new IOException("Cannot read staging area");for(File ch:all)safelyRemoveStage(root,ch);}
        if(!f.delete()&&f.exists())throw new IOException("Cannot remove temporary file");
    }
    static void copyTree(File base,File from,File to,Budget b) throws IOException{
        if(!inside(base,from)||!safe(from.getName()))throw new IOException("Unsafe existing save path");
        b.count();
        if(from.isDirectory()){ensureDir(to);File[] ch=from.listFiles();if(ch==null)throw new IOException("Cannot read existing save");for(File f:ch)copyTree(base,f,new File(to,f.getName()),b);}
        else if(from.isFile()){try(InputStream in=new FileInputStream(from);OutputStream out=new FileOutputStream(to)){copy(in,out,b);}}
        else throw new IOException("Invalid existing save file");
    }
    static Set<String> extract(InputStream source,File stage) throws IOException {
        if(source==null)throw new IOException("Could not open ZIP");
        Set<String> seen=new HashSet<>(),roots=new HashSet<>();Budget b=new Budget();
        try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(source))){
            for(ZipEntry e;(e=z.getNextEntry())!=null;z.closeEntry()){
                b.count();String raw=e.getName();if(raw.startsWith("/")||raw.contains("\\")||raw.contains(":"))throw new IOException("Unsafe ZIP path");
                String[] parts=raw.split("/");
                if(parts.length==1&&parts[0].equals("savedata")&&e.isDirectory())continue;
                if(parts.length<2||parts.length>8||!parts[0].equals("savedata")||!slotName(parts[1]))throw new IOException("Expected Ascension backup ZIP");
                for(String part:parts)if(!safe(part))throw new IOException("Unsafe ZIP path");
                if(!seen.add(String.join("/",parts)))throw new IOException("Duplicate ZIP entry");
                roots.add(parts[1]);File f=stage;for(int i=1;i<parts.length;i++)f=new File(f,parts[i]);if(!inside(stage,f))throw new IOException("Unsafe ZIP path");
                if(e.isDirectory()){ensureDir(f);continue;}
                if(parts.length<3)throw new IOException("Invalid save folder");
                ensureDir(f.getParentFile());if(f.exists())throw new IOException("Duplicate ZIP entry");
                try(OutputStream out=new FileOutputStream(f)){copy(z,out,b);}
            }
        }
        if(roots.isEmpty())throw new IOException("No Ascension saves found");
        for(String name:roots)if(!isSfo(new File(stage,name+"/PARAM.SFO")))throw new IOException("Save missing valid PARAM.SFO");
        return roots;
    }
    static File automaticBackup(File profile) throws IOException {
        if(count(profile)==0)return null;
        File dir=new File(profile,"nando_save_backups");ensureDir(dir);
        String id=UUID.randomUUID().toString();File part=new File(dir,"Ascension-before-"+id+".part"),valid=new File(dir,"Ascension-before-"+id+".zip");
        try{
            try(OutputStream out=new FileOutputStream(part)){exportZip(profile,out);}
            Files.move(part.toPath(),valid.toPath());
            return valid;
        }catch(IOException e){part.delete();throw e;}
    }
    static Result restore(File profile,InputStream input) throws IOException {
        File dir=root(profile),parent=dir.getParentFile();ensureDir(parent);
        File original=recovery(profile);if(original.exists())throw new IOException("Previous recovery folder still exists");
        File stage=new File(parent,"savedata-import-"+UUID.randomUUID());
        if(!stage.mkdir())throw new IOException("Cannot create staging area");
        boolean originalMoved=false,completed=false;
        File backup=null;
        try{
            Set<String> replacing=extract(input,stage);
            if(dir.exists()){
                File[] files=dir.listFiles();if(files==null)throw new IOException("Cannot read existing save folder");
                Budget b=new Budget();for(File f:files)if(!replacing.contains(f.getName()))copyTree(dir,f,new File(stage,f.getName()),b);
                backup=automaticBackup(profile);
                Files.move(dir.toPath(),original.toPath());originalMoved=true;
            }
            Files.move(stage.toPath(),dir.toPath());completed=true;
            // Preserve the complete old directory permanently; backup ZIP also kept.
            if(originalMoved){File retained=new File(parent,"savedata-before-"+UUID.randomUUID());try{Files.move(original.toPath(),retained.toPath());}catch(IOException ignored){/* stable recovery folder remains; never delete existing saves */}}
            return new Result(replacing.size(),backup);
        }catch(IOException e){
            if(originalMoved&&!dir.exists()&&original.exists())try{Files.move(original.toPath(),dir.toPath());}catch(IOException restoreError){e.addSuppressed(restoreError);}
            throw e;
        }finally{
            if(!completed&&stage.exists())try{safelyRemoveStage(parent,stage);}catch(IOException ignored){}
        }
    }
    /** A crash between the two renames must not let the game start with an empty save root. */
    static boolean recoverIfNeeded(File profile){
        File dir=root(profile),old=recovery(profile);
        if(!old.exists()||dir.exists())return true;
        try{Files.move(old.toPath(),dir.toPath());return true;}catch(IOException e){return false;}
    }
}