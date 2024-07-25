package com.streamsets.datacollector.util;

import com.fasterxml.jackson.annotation.JsonValue;
import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

public class Configuration implements com.streamsets.pipeline.api.Configuration {
   private static File fileRefsBaseDir;
   private static File fileRefsResourcesDir;
   private static final String SENSITIVE_PROPERTIES = "sensitive.properties";
   private static final String SENSITIVE_PROPERTIES_DEFAULT = ".*password.*|.*key\\b.*";
   static final String SENSITIVE_MASK = "-- MASKED --";
   private static final int EXECUTABLE_MAX_OUTPUT_SIZE = 10000;
   private Map map;
   public static final String CONFIG_INCLUDES = "config.includes";

   public static void setFileRefsBaseDir(File dir) {
      fileRefsBaseDir = dir;
   }

   public static void setFileRefsResourcesDir(File dir) {
      fileRefsResourcesDir = dir;
   }

   public File getFilRefsBaseDir() {
      return fileRefsBaseDir;
   }

   public static Ref createRef(String value) {
      Object ref;
      if (Configuration.FileRef.isValueMyRef(value)) {
         ref = new FileRef(value);
      } else if (Configuration.EnvRef.isValueMyRef(value)) {
         ref = new EnvRef(value);
      } else if (Configuration.ExecRef.isValueMyRef(value)) {
         ref = new ExecRef(value);
      } else {
         ref = new StringRef(value);
      }

      return (Ref)ref;
   }

   public Configuration() {
      this(new LinkedHashMap());
   }

   private Configuration(Map map) {
      this.map = map;
   }

   public Configuration getUnresolvedConfiguration() {
      Map subSetMap = new LinkedHashMap();
      Iterator var2 = this.map.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         subSetMap.put((String)entry.getKey(), new StringRef(((Ref)entry.getValue()).getUnresolvedValue()));
      }

      return new Configuration(subSetMap);
   }

   public Configuration maskSensitiveConfigs() {
      Pattern sensitiveProperties = Pattern.compile(this.get("sensitive.properties", ".*password.*|.*key\\b.*"), 2);
      Map subSetMap = new LinkedHashMap();
      Iterator var3 = this.map.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         String key = (String)entry.getKey();
         Ref value = new StringRef(sensitiveProperties.matcher(key).matches() ? "-- MASKED --" : ((Ref)entry.getValue()).getUnresolvedValue());
         subSetMap.put(key, value);
      }

      return new Configuration(subSetMap);
   }

   public Configuration getSubSetConfiguration(String namePrefix) {
      return this.getSubSetConfiguration(namePrefix, false);
   }

   public Configuration getSubSetConfiguration(String namePrefix, boolean dropPrefix) {
      Preconditions.checkNotNull(namePrefix, "namePrefix cannot be null");
      Map subSetMap = new LinkedHashMap();
      Iterator var4 = this.map.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         if (((String)entry.getKey()).startsWith(namePrefix)) {
            String key = (String)entry.getKey();
            if (dropPrefix) {
               key = key.substring(namePrefix.length());
            }

            subSetMap.put(key, (Ref)entry.getValue());
         }
      }

      return new Configuration(subSetMap);
   }

   @JsonValue
   public Map getValues() {
      Map values = new LinkedHashMap();
      Iterator var2 = this.map.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         values.put((String)entry.getKey(), ((Ref)entry.getValue()).getValue());
      }

      return values;
   }

   public Set getNames() {
      return new HashSet(this.map.keySet());
   }

   public boolean hasName(String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      return this.map.containsKey(name);
   }

   public void set(String name, String value) {
      Preconditions.checkNotNull(name, "name cannot be null");
      Preconditions.checkNotNull(value, Utils.format("value cannot be null for key {}, use unset", new Object[]{name}));
      this.map.put(name, createRef(value));
   }

   public void unset(String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      this.map.remove(name);
   }

   public void set(String name, int value) {
      this.set(name, Integer.toString(value));
   }

   public void set(String name, long value) {
      this.set(name, Long.toString(value));
   }

   public void set(String name, boolean value) {
      this.set(name, Boolean.toString(value));
   }

   private String get(String name) {
      Preconditions.checkNotNull(name, name + " cannot be null");
      return this.map.containsKey(name) ? ((Ref)this.map.get(name)).getValue() : null;
   }

   public String get(String name, String defaultValue) {
      String value = this.get(name);
      return value != null ? value : defaultValue;
   }

   public long get(String name, long defaultValue) {
      String value = this.get(name);
      return value != null ? Long.parseLong(value) : defaultValue;
   }

   public int get(String name, int defaultValue) {
      String value = this.get(name);
      return value != null ? Integer.parseInt(value) : defaultValue;
   }

   public boolean get(String name, boolean defaultValue) {
      String value = this.get(name);
      return value != null ? Boolean.parseBoolean(value) : defaultValue;
   }

   public void load(Reader reader, boolean loadIncludes) throws IOException {
      Preconditions.checkNotNull(reader, "reader cannot be null");
      Properties props = new Properties();
      props.load(reader);
      Iterator var4 = props.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         this.map.put((String)entry.getKey(), createRef((String)entry.getValue()));
      }

      if (loadIncludes) {
         this.loadConfigIncludes();
      }

      reader.close();
   }

   public void load(Reader reader) throws IOException {
      this.load(reader, true);
   }

   void loadConfigIncludes() {
      String includes = this.get("config.includes", null);
      if (includes != null) {
         this.map.remove("config.includes");
         Iterator var2 = Splitter.on(",").trimResults().omitEmptyStrings().split(includes).iterator();

         while(var2.hasNext()) {
            String include = (String)var2.next();
            File file = getConfigFile(include);

            try {
               Reader reader = new FileReader(file);

               try {
                  Configuration conf = new Configuration();
                  conf.load(reader);
                  conf.map.remove("config.includes");
                  Iterator var7 = conf.map.entrySet().iterator();

                  while(var7.hasNext()) {
                     Map.Entry entry = (Map.Entry)var7.next();
                     this.map.put((String)entry.getKey(), (Ref)entry.getValue());
                  }
               } catch (Throwable var10) {
                  try {
                     reader.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }

                  throw var10;
               }

               reader.close();
            } catch (IOException var11) {
               throw new IllegalArgumentException(Utils.format("Include config file '{}' could not be read: {}", new Object[]{file.getAbsolutePath(), var11.toString()}));
            }
         }
      }

   }

   public void save(Writer writer) throws IOException {
      Preconditions.checkNotNull(writer, "writer cannot be null");
      Properties props = new Properties();
      Iterator var3 = this.map.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         props.setProperty((String)entry.getKey(), ((Ref)entry.getValue()).getUnresolvedValue());
      }

      props.store(writer, "");
      writer.close();
   }

   public String toString() {
      return Utils.format("Configuration['{}']", new Object[]{this.map});
   }

   public void set(Map newConfiguration) {
      Iterator var2 = newConfiguration.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         if (entry.getValue() == null) {
            this.unset((String)entry.getKey());
         } else {
            this.set((String)entry.getKey(), (String)entry.getValue());
         }
      }

   }

   static File getConfigFile(String configFileName) {
      if (Paths.get(configFileName).isAbsolute()) {
         return new File(configFileName);
      } else {
         File configFile = new File(fileRefsBaseDir, configFileName);
         if (!configFile.exists() && fileRefsResourcesDir != null) {
            configFile = new File(fileRefsResourcesDir, configFileName);
         }

         return configFile;
      }
   }

   public static class FileRef extends Ref {
      /** @deprecated */
      @Deprecated
      public static final String DELIMITER = "@";
      public static final String PREFIX = "${file(";
      public static final String SUFFIX = ")}";

      public FileRef(String unresolvedValue) {
         super(unresolvedValue);
         Preconditions.checkState(Configuration.fileRefsBaseDir != null, "fileRefsBaseDir has not been set");
      }

      public static boolean isValueMyRef(String value) {
         return isValueMyRef("${file(", ")}", value) || isValueMyRef("@", value);
      }

      public String getPrefix() {
         return "${file(";
      }

      public String getSuffix() {
         return ")}";
      }

      public String getDelimiter() {
         return "@";
      }

      public String getValue() {
         StringBuilder sb = new StringBuilder();
         String configFileName = this.getUnresolvedValueWithoutDelimiter();
         File configFile = Configuration.getConfigFile(configFileName);

         try {
            Reader reader = new FileReader(configFile);

            String var6;
            try {
               int c = reader.read();

               while(true) {
                  if (c <= -1) {
                     var6 = sb.toString();
                     break;
                  }

                  sb.append((char)c);
                  c = reader.read();
               }
            } catch (Throwable var8) {
               try {
                  reader.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }

               throw var8;
            }

            reader.close();
            return var6;
         } catch (IOException var9) {
            throw new ConfigurationException(var9);
         }
      }
   }

   private static class EnvRef extends Ref {
      /** @deprecated */
      @Deprecated
      private static final String DELIMITER = "$";
      private static final String PREFIX = "${env(";
      private static final String SUFFIX = ")}";

      protected EnvRef(String unresolvedValue) {
         super(unresolvedValue);
      }

      public static boolean isValueMyRef(String value) {
         return isValueMyRef("${env(", ")}", value) || isValueMyRef("$", value);
      }

      public String getPrefix() {
         return "${env(";
      }

      public String getSuffix() {
         return ")}";
      }

      public String getDelimiter() {
         return "$";
      }

      public String getValue() {
         return System.getenv(this.getUnresolvedValueWithoutDelimiter());
      }
   }

   public static class ExecRef extends Ref {
      /** @deprecated */
      @Deprecated
      public static final String DELIMITER = null;
      public static final String PREFIX = "${exec(";
      public static final String SUFFIX = ")}";

      public ExecRef(String unresolvedValue) {
         super(unresolvedValue);
         Preconditions.checkState(Configuration.fileRefsBaseDir != null, "fileRefsBaseDir has not been set");
      }

      public static boolean isValueMyRef(String value) {
         return isValueMyRef("${exec(", ")}", value);
      }

      public String getPrefix() {
         return "${exec(";
      }

      public String getSuffix() {
         return ")}";
      }

      public String getDelimiter() {
         return DELIMITER;
      }

      public String getValue() {
         String configFileName = this.getUnresolvedValueWithoutDelimiter();
         File script = Configuration.getConfigFile(configFileName);
         if (!script.exists()) {
            throw new ConfigurationException(Utils.format("Executable '{}' not found", new Object[]{script}));
         } else if (script.canExecute()) {
            StringBuilder sb = new StringBuilder();

            try {
               Process p = (new ProcessBuilder(new String[]{script.getAbsolutePath()})).start();
               BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));

               try {
                  int counter = 0;

                  for(int ch = reader.read(); ch > -1; ch = reader.read()) {
                     sb.append((char)ch);
                     ++counter;
                     if (counter > 10000) {
                        throw new ConfigurationException(Utils.format("Executable '{}' output exceeded limit '{}' characters", new Object[]{script, 10000}));
                     }
                  }
               } catch (Throwable var10) {
                  try {
                     reader.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }

                  throw var10;
               }

               reader.close();
               InputStream is = p.getErrorStream();

               try {
                  while(is.read() > -1) {
                  }
               } catch (Throwable var11) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var8) {
                        var11.addSuppressed(var8);
                     }
                  }

                  throw var11;
               }

               if (is != null) {
                  is.close();
               }

               int exit = p.waitFor();
               if (exit != 0) {
                  throw new ConfigurationException(Utils.format("Executable '{}' exit code '{}'", new Object[]{script, exit}));
               }
            } catch (InterruptedException var12) {
               throw new ConfigurationException(Utils.format("Executable '{}' interrupted: {}", new Object[]{script, var12}), var12);
            } catch (IOException var13) {
               throw new ConfigurationException(Utils.format("Executable '{}' error reading script output: {}", new Object[]{script, var13}), var13);
            }

            return sb.toString();
         } else {
            throw new ConfigurationException(Utils.format("Executable '{}' is not an executable", new Object[]{script}));
         }
      }
   }

   private static class StringRef extends Ref {
      protected StringRef(String unresolvedValue) {
         super(unresolvedValue);
      }

      public String getPrefix() {
         return "";
      }

      public String getSuffix() {
         return "";
      }

      public String getDelimiter() {
         return "";
      }

      public String getValue() {
         return this.getUnresolvedValue();
      }
   }

   public abstract static class Ref {
      private String unresolvedValue;

      protected Ref(String unresolvedValue) {
         if (unresolvedValue != null) {
            this.unresolvedValue = unresolvedValue.trim();
         }

      }

      public abstract String getPrefix();

      public abstract String getSuffix();

      /** @deprecated */
      @Deprecated
      public abstract String getDelimiter();

      protected static boolean isValueMyRef(String prefix, String suffix, String value) {
         String trimmed = value.trim();
         return trimmed.startsWith(prefix) && trimmed.endsWith(suffix);
      }

      /** @deprecated */
      @Deprecated
      protected static boolean isValueMyRef(String tokenDelimiter, String value) {
         String trimmed = value.trim();
         return trimmed.startsWith(tokenDelimiter) && trimmed.endsWith(tokenDelimiter);
      }

      public String getUnresolvedValue() {
         return this.unresolvedValue;
      }

      public static String getUnresolvedValueWithoutDelimiter(String unresolvedValue, String prefix, String suffix, String delimiter) {
         String unquoted = unresolvedValue.replace("\"", "").replace("'", "");
         return isValueMyRef(prefix, suffix, unresolvedValue) ? unquoted.substring(prefix.length(), unquoted.length() - suffix.length()) : unquoted.substring(delimiter.length(), unquoted.length() - delimiter.length());
      }

      protected String getUnresolvedValueWithoutDelimiter() {
         return getUnresolvedValueWithoutDelimiter(this.unresolvedValue, this.getPrefix(), this.getSuffix(), this.getDelimiter());
      }

      public abstract String getValue();

      public String toString() {
         return Utils.format("{}='{}'", new Object[]{this.getClass().getSimpleName(), this.unresolvedValue});
      }
   }

   static class ConfigurationException extends RuntimeException {
      public ConfigurationException(String message) {
         super(message);
      }

      public ConfigurationException(Throwable cause) {
         super(cause);
      }

      public ConfigurationException(String message, Throwable cause) {
         super(message, cause);
      }
   }
}
