package org.gowaport.android;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
public class NandoSavesTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);System.out.println("PASS "+what);}
    static void makeSlot(File profile,String dir,String content)throws Exception {
        File slot=new File(NandoSaves.root(profile),dir);slot.mkdirs();
        Files.write(new File(slot,"PARAM.SFO").toPath(),new byte[]{0,80,83,70,1,1,1});
        Files.write(new File(slot,"SAVE.DAT").toPath(),content.getBytes("UTF-8"));
    }
    static String read(File profile,String slot)throws Exception{return new String(Files.readAllBytes(new File(NandoSaves.root(profile),slot+"/SAVE.DAT").toPath()),"UTF-8");}
    static byte[] archive(String path,byte[] data)throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(out)){zip.putNextEntry(new ZipEntry(path));zip.write(data);zip.closeEntry();}
        return out.toByteArray();
    }
    public static void main(String[] a)throws Exception {
        File fixture=new File(a[0]);fixture.mkdirs();File p=new File(fixture,"profile"),q=new File(fixture,"source"),r=new File(fixture,"recoveryProfile");
        makeSlot(p,"BCUS98232-PROFDATA-0","ORIGINAL");makeSlot(p,"BCUS98232-PROFDATA-1","KEEP");
        makeSlot(q,"BCUS98232-PROFDATA-0","IMPORTED");
        ByteArrayOutputStream b=new ByteArrayOutputStream();check(NandoSaves.exportZip(q,b)==1,"export one slot");
        NandoSaves.Result result=NandoSaves.restore(p,new ByteArrayInputStream(b.toByteArray()));
        check(result.slots==1,"restore one slot");
        check(read(p,"BCUS98232-PROFDATA-0").equals("IMPORTED"),"imported slot");
        check(read(p,"BCUS98232-PROFDATA-1").equals("KEEP"),"untouched slot");
        check(result.backup!=null&&result.backup.isFile(),"automatic backup ZIP preserved");
        try(ZipFile z=new ZipFile(result.backup)){check(new String(java.nio.file.Files.readAllBytes(new File(NandoSaves.root(p).getParentFile(),NandoSaves.root(p).getParentFile().list((d,n)->n.startsWith("savedata-before-"))[0]+"/BCUS98232-PROFDATA-0/SAVE.DAT").toPath()),"UTF-8").equals("ORIGINAL"),"old save retained");check(z.getEntry("savedata/BCUS98232-PROFDATA-0/SAVE.DAT")!=null,"backup contains original slot");}
        try{NandoSaves.restore(p,new ByteArrayInputStream(archive("savedata/BCUS98232-PROFDATA-0/../escape",new byte[]{1})));throw new AssertionError("traversal accepted");}catch(IOException expected){check(read(p,"BCUS98232-PROFDATA-0").equals("IMPORTED"),"unsafe path rejected; live save preserved");}
        try{NandoSaves.restore(p,new ByteArrayInputStream(archive("savedata/BCUS98232-PROFDATA-0/SAVE.DAT",new byte[]{1})));throw new AssertionError("bad SFO accepted");}catch(IOException expected){check(read(p,"BCUS98232-PROFDATA-0").equals("IMPORTED"),"missing SFO rejected; live save preserved");}
        makeSlot(r,"BCES01741-PROFDATA-0","RECOVER");Files.move(NandoSaves.root(r).toPath(),NandoSaves.recovery(r).toPath());check(NandoSaves.recoverIfNeeded(r)&&read(r,"BCES01741-PROFDATA-0").equals("RECOVER"),"interrupted rename recovered");
    }
}