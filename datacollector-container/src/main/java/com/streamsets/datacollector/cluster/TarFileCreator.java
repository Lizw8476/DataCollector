package com.streamsets.datacollector.cluster;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;
import org.apache.commons.io.IOUtils;
import org.kamranzafar.jtar.TarEntry;
import org.kamranzafar.jtar.TarHeader;
import org.kamranzafar.jtar.TarOutputStream;

public class TarFileCreator {
   private TarFileCreator() {
   }

   public static void createLibsTarGz(List apiCl, List containerCL, Map streamsetsLibsCl, Map userLibsCL, File staticWebDir, File outputFile) throws IOException {
      long now = System.currentTimeMillis() / 1000L;
      FileOutputStream dest = new FileOutputStream(outputFile);
      TarOutputStream out = new TarOutputStream(new BufferedOutputStream(new GZIPOutputStream(dest), 65536));
      String prefix = "api-lib";
      out.putNextEntry(new TarEntry(TarHeader.createHeader(prefix, 0L, now, true)));
      addClasspath(prefix, out, apiCl);
      prefix = "container-lib";
      out.putNextEntry(new TarEntry(TarHeader.createHeader(prefix, 0L, now, true)));
      addClasspath(prefix, out, containerCL);
      addLibrary("streamsets-libs", now, out, streamsetsLibsCl);
      addLibrary("user-libs", now, out, userLibsCL);
      tarFolder(null, staticWebDir.getAbsolutePath(), out);
      out.putNextEntry(new TarEntry(TarHeader.createHeader("libs-common-lib", 0L, now, true)));
      out.flush();
      out.close();
   }

   public static void createTarGz(File dir, File outputFile) throws IOException {
      Utils.checkState(dir.isDirectory(), Utils.formatL("Path {} is not a directory", new Object[]{dir}));
      Utils.checkState(dir.canRead(), Utils.formatL("Directory {} cannot be read", new Object[]{dir}));
      FileOutputStream dest = new FileOutputStream(outputFile);
      TarOutputStream out = new TarOutputStream(new BufferedOutputStream(new GZIPOutputStream(dest), 65536));
      File[] files = dir.listFiles();
      Utils.checkState(files != null, Utils.formatL("Directory {} could not be read", new Object[]{dir}));
      if (files.length > 0) {
         tarFolder(null, dir.getAbsolutePath(), out);
      }

      out.close();
   }

   private static void addLibrary(String originalPrefix, long now, TarOutputStream out, Map lib) throws IOException {
      out.putNextEntry(new TarEntry(TarHeader.createHeader(originalPrefix, 0L, now, true)));
      Iterator var5 = lib.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         String prefix = originalPrefix + "/" + (String)entry.getKey();
         out.putNextEntry(new TarEntry(TarHeader.createHeader(prefix, 0L, now, true)));
         prefix = prefix + "/lib";
         out.putNextEntry(new TarEntry(TarHeader.createHeader(prefix, 0L, now, true)));
         addClasspath(prefix, out, (List)entry.getValue());
      }

   }

   private static void addClasspath(String prefix, TarOutputStream out, List urls) throws IOException {
      if (urls != null) {
         Iterator var3 = urls.iterator();

         while(var3.hasNext()) {
            URL url = (URL)var3.next();
            File file = new File(url.getPath());
            String name = file.getName();
            if (name.endsWith(".jar")) {
               out.putNextEntry(new TarEntry(file, prefix + "/" + file.getName()));
               BufferedInputStream src = new BufferedInputStream(new FileInputStream(file), 65536);
               IOUtils.copy(src, out);
               src.close();
               out.flush();
            }
         }
      }

   }

   private static void tarFolder(String parent, String path, TarOutputStream out) throws IOException {
      BufferedInputStream src = null;
      File f = new File(path);
      String[] files = f.list();
      if (files == null) {
         files = new String[]{f.getName()};
      }

      parent = parent == null ? (f.isFile() ? "" : f.getName() + "/") : parent + f.getName() + "/";

      for(int i = 0; i < files.length; ++i) {
         File fe = f;
         if (f.isDirectory()) {
            fe = new File(f, files[i]);
         }

         TarEntry entry;
         if (fe.isDirectory()) {
            String[] fl = fe.list();
            if (fl != null && fl.length != 0) {
               tarFolder(parent, fe.getPath(), out);
            } else {
               entry = new TarEntry(fe, parent + files[i] + "/");
               out.putNextEntry(entry);
            }
         } else {
            FileInputStream fi = new FileInputStream(fe);
            src = new BufferedInputStream(fi);
            entry = new TarEntry(fe, parent + files[i]);
            out.putNextEntry(entry);
            IOUtils.copy(src, out);
            src.close();
            out.flush();
         }
      }

   }
}
