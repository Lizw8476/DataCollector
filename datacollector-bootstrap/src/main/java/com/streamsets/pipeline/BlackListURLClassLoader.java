package com.streamsets.pipeline;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;

public class BlackListURLClassLoader extends URLClassLoader {
   private final String type;
   private final String name;
   private final String[] blacklistedPackages;
   private final String[] blacklistedDirs;
   protected final List urls;

   public BlackListURLClassLoader(String type, String name, List urls, ClassLoader parent, String[] blacklistedPackages) {
      super((URL[])urls.toArray(new URL[urls.size()]), parent);
      this.urls = urls;
      this.type = type;
      this.name = name;
      this.blacklistedPackages = blacklistedPackages != null ? blacklistedPackages : new String[0];
      this.blacklistedDirs = new String[this.blacklistedPackages.length];

      for(int i = 0; i < this.blacklistedDirs.length; ++i) {
         this.blacklistedDirs[i] = this.blacklistedPackages[i].replace(".", "/");
      }

   }

   void validateClass(String name) {
      if (!name.endsWith("__")) {
         String[] var2 = this.blacklistedPackages;
         int var3 = var2.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            String blacklistedPackage = var2[var4];
            if (name.startsWith(blacklistedPackage)) {
               throw new IllegalArgumentException(String.format("Class '%s' cannot be present in %s", name, this.toString()));
            }
         }
      }

   }

   void validateResource(String name) {
      String[] var2 = this.blacklistedDirs;
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String blacklistedPackage = var2[var4];
         if (name.startsWith(blacklistedPackage)) {
            throw new IllegalArgumentException(String.format("Resource '%s' cannot be present in %s", name, this.toString()));
         }
      }

   }

   protected Class findClass(String name) throws ClassNotFoundException {
      this.validateClass(name);
      return super.findClass(name);
   }

   public URL findResource(String name) {
      this.validateResource(name);
      return super.findResource(name);
   }

   public Enumeration findResources(String name) throws IOException {
      this.validateResource(name);
      return super.findResources(name);
   }

   public String toString() {
      return String.format("BlackListURLClassLoader[type=%s name=%s]", this.type, this.name);
   }

   public String getName() {
      return this.name;
   }

   public String getType() {
      return this.type;
   }

   public String dumpClasspath(String linePrefix) {
      List entries = new ArrayList();
      this.dumpClasspath(this, entries);
      StringBuilder sb = new StringBuilder();
      sb.append(linePrefix).append("ClassLoader name=").append(this.getName()).append(" type=").append(this.getType()).append("\n");
      Iterator var4 = entries.iterator();

      while(var4.hasNext()) {
         String entry = (String)var4.next();
         sb.append(linePrefix).append("  ").append(entry).append("\n");
      }

      return sb.toString();
   }

   private String dumpClasspath(ClassLoader classLoader, List entries) {
      String prefix = "";
      if (classLoader.getParent() != null && classLoader.getParent() instanceof URLClassLoader) {
         prefix = prefix + "  " + this.dumpClasspath(classLoader.getParent(), entries);
      }

      if (classLoader instanceof URLClassLoader) {
         URL[] var4 = ((URLClassLoader)classLoader).getURLs();
         int var5 = var4.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            URL url = var4[var6];
            entries.add(prefix + url.toString());
         }
      }

      return prefix;
   }
}
