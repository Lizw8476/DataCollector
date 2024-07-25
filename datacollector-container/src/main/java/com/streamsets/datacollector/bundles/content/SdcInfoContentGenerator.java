package com.streamsets.datacollector.bundles.content;

import com.fasterxml.jackson.core.JsonGenerator;
import com.streamsets.datacollector.bundles.BundleContentGenerator;
import com.streamsets.datacollector.bundles.BundleContentGeneratorDef;
import com.streamsets.datacollector.bundles.BundleContext;
import com.streamsets.datacollector.bundles.BundleWriter;
import com.streamsets.datacollector.http.GaugeValue;
import com.streamsets.datacollector.inspector.HealthInspectorManager;
import com.streamsets.datacollector.inspector.model.HealthReport;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.reflect.Array;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.management.AttributeNotFoundException;
import javax.management.InstanceNotFoundException;
import javax.management.IntrospectionException;
import javax.management.MBeanAttributeInfo;
import javax.management.MBeanException;
import javax.management.MBeanInfo;
import javax.management.MBeanServer;
import javax.management.ObjectName;
import javax.management.QueryExp;
import javax.management.ReflectionException;
import javax.management.RuntimeMBeanException;
import javax.management.openmbean.CompositeData;
import javax.management.openmbean.CompositeType;
import javax.management.openmbean.TabularData;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@BundleContentGeneratorDef(
   name = "SDC Info",
   description = "Information about Data Collector itself (precise build information, configuration and thread dump, ...).",
   version = 1,
   enabledByDefault = true,
   order = Integer.MIN_VALUE
)
public class SdcInfoContentGenerator implements BundleContentGenerator, Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(BundleContentGenerator.class);
   private static final String FILE = "F";
   private int threadDumpMaxCount = 0;
   private ScheduledExecutorService executorService;
   private ScheduledFuture future;
   private final LinkedList historicalThreadInfos = new LinkedList();
   private static final String DIR = "D";

   public void init(BundleContext context) {
      this.threadDumpMaxCount = context.getConfiguration().get("bundle.info.thread_dump.historical.count", 5);
      if (this.threadDumpMaxCount > 0) {
         long period = context.getConfiguration().get("bundle.info.thread_dump.historical.period.seconds", 300L);
         this.executorService = Executors.newSingleThreadScheduledExecutor();
         this.future = this.executorService.scheduleAtFixedRate(this, period, period, TimeUnit.SECONDS);
      }

   }

   public void destroy(BundleContext context) {
      if (this.future != null) {
         this.future.cancel(true);
      }

      if (this.executorService != null) {
         this.executorService.shutdownNow();
      }

   }

   public void generateContent(BundleContext context, BundleWriter writer) throws IOException {
      writer.write("properties/build.properties", context.getBuildInfo().getInfo());
      writer.write("properties/system.properties", System.getProperties());
      this.listDirectory(context.getRuntimeInfo().getConfigDir(), "conf.txt", writer);
      this.listDirectory(context.getRuntimeInfo().getResourcesDir(), "resource.txt", writer);
      this.listDirectory(context.getRuntimeInfo().getDataDir(), "data.txt", writer);
      this.listDirectory(context.getRuntimeInfo().getLogDir(), "log.txt", writer);
      this.listDirectory(context.getRuntimeInfo().getLibsExtraDir(), "lib_extra.txt", writer);
      this.listDirectory(context.getRuntimeInfo().getRuntimeDir() + "/streamsets-libs/", "stagelibs.txt", writer);
      String confDir = context.getRuntimeInfo().getConfigDir();
      writer.write("conf", Paths.get(confDir, "sdc.properties"));
      writer.write("conf", Paths.get(confDir, "sdc-log4j2.properties"));
      writer.write("conf", Paths.get(confDir, "log4j2.component.properties"));
      writer.write("conf", Paths.get(confDir, "dpm.properties"));
      writer.write("conf", Paths.get(confDir, "ldap-login.conf"));
      writer.write("conf", Paths.get(confDir, "sdc-security.policy"));
      String libExecDir = context.getRuntimeInfo().getLibexecDir();
      writer.write("libexec", Paths.get(libExecDir, "sdc-env.sh"));
      writer.write("libexec", Paths.get(libExecDir, "sdcd-env.sh"));
      this.writeJmx(writer);
      this.threadDump(context, writer);
      HealthInspectorManager healthInspector = new HealthInspectorManager(context.getConfiguration(), context.getRuntimeInfo());
      HealthReport healthReport = healthInspector.inspectHealth(Collections.emptyList());
      writer.writeJson("health_inspector/report.json", healthReport);
      this.classHistogram(writer);
   }

   public void threadDump(BundleContext context, BundleWriter writer) throws IOException {
      int liveThreadMaxCount = context.getConfiguration().get("bundle.info.thread_dump.live.count", 3);
      long waitTime = context.getConfiguration().get("bundle.info.thread_dump.live.period", 1000L);
      int current = 0;

      do {
         if (current != 0) {
            try {
               Thread.sleep(waitTime);
            } catch (InterruptedException var11) {
               LOG.debug("Ignoring InterruptedException", var11);
               Thread.currentThread().interrupt();
            }
         }

         writer.markStartOfFile("runtime/threads_" + LocalDateTime.now() + ".txt");
         ThreadInfo[] threads = BundleGeneratorUtils.getThreadInfos();
         writer.write(BundleGeneratorUtils.threadInfosToString(threads));
         writer.markEndOfFile();
         ++current;
      } while(current < liveThreadMaxCount);

      synchronized(this.historicalThreadInfos) {
         Iterator var8 = this.historicalThreadInfos.iterator();

         while(var8.hasNext()) {
            HistoricalThreadInfo history = (HistoricalThreadInfo)var8.next();
            writer.markStartOfFile("runtime/threads_" + history.timestamp + ".txt");
            writer.write(BundleGeneratorUtils.threadInfosToString(history.threadInfo));
            writer.markEndOfFile();
         }

      }
   }

   public void classHistogram(BundleWriter writer) throws IOException {
      writer.markStartOfFile("runtime/classHistogram.txt");
      String histogram = BundleGeneratorUtils.getClassHistogram();
      writer.write(histogram);
      writer.markEndOfFile();
   }

   public void run() {
      ThreadInfo[] threads = BundleGeneratorUtils.getThreadInfos();
      synchronized(this.historicalThreadInfos) {
         this.historicalThreadInfos.add(new HistoricalThreadInfo(threads));
         if (this.historicalThreadInfos.size() > this.threadDumpMaxCount) {
            this.historicalThreadInfos.removeLast();
         }

      }
   }

   private void listDirectory(String configDir, String name, final BundleWriter writer) throws IOException {
      writer.markStartOfFile("dir_listing/" + name);
      final Path prefix = Paths.get(configDir);

      try {
         Files.walkFileTree(Paths.get(configDir), new FileVisitor<Path>() {
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
               SdcInfoContentGenerator.this.printFile(dir, prefix, "D", writer);
               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
               SdcInfoContentGenerator.this.printFile(file, prefix, "F", writer);
               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
               return FileVisitResult.CONTINUE;
            }
         });
      } catch (Exception var6) {
         LOG.error("Can't generate listing of {} directory: {}", new Object[]{configDir, var6.toString(), var6});
      }

      writer.markEndOfFile();
   }

   private void printFile(Path path, Path prefix, String type, BundleWriter writer) throws IOException {
      writer.write(type);
      writer.write(";");
      writer.write(this.getOrWriteError(() -> {
         return prefix.relativize(path).toString();
      }));
      writer.write(";");
      writer.write(this.getOrWriteError(() -> {
         return Files.getOwner(path).getName();
      }));
      writer.write(";");
      if ("F".equals(type)) {
         writer.write(this.getOrWriteError(() -> {
            return String.valueOf(Files.size(path));
         }));
      }

      writer.write(";");
      writer.write(this.getOrWriteError(() -> {
         return StringUtils.join(Files.getPosixFilePermissions(path), ",");
      }));
      writer.write("\n");
   }

   private String getOrWriteError(GetOrWriteError getMethod) {
      try {
         return getMethod.call();
      } catch (IOException var3) {
         LOG.error("Error while getting metadata: ", var3);
         return "ERROR";
      }
   }

   private void writeJmx(BundleWriter writer) throws IOException {
      MBeanServer mBeanServer = ManagementFactory.getPlatformMBeanServer();

      try {
         JsonGenerator generator = writer.createGenerator("runtime/jmx.json");

         try {
            generator.useDefaultPrettyPrinter();
            generator.writeStartObject();
            generator.writeArrayFieldStart("beans");
            Iterator var4 = mBeanServer.queryNames(null, null).iterator();

            while(var4.hasNext()) {
               ObjectName objectName = (ObjectName)var4.next();

               MBeanInfo info;
               try {
                  info = mBeanServer.getMBeanInfo(objectName);
               } catch (IntrospectionException | ReflectionException | InstanceNotFoundException var20) {
                  LOG.warn("Exception accessing MBeanInfo ", var20);
                  continue;
               }

               generator.writeStartObject();
               generator.writeStringField("name", objectName.toString());
               generator.writeObjectFieldStart("attributes");
               MBeanAttributeInfo[] var7 = info.getAttributes();
               int var8 = var7.length;

               for(int var9 = 0; var9 < var8; ++var9) {
                  MBeanAttributeInfo attr = var7[var9];

                  try {
                     this.writeAttribute(generator, attr.getName(), mBeanServer.getAttribute(objectName, attr.getName()));
                  } catch (AttributeNotFoundException | InstanceNotFoundException | ReflectionException | RuntimeMBeanException | MBeanException var19) {
                     generator.writeStringField(attr.getName(), "Exception: " + var19.toString());
                  }
               }

               generator.writeEndObject();
               generator.writeEndObject();
               writer.writeLn("");
            }

            generator.writeEndArray();
            generator.writeEndObject();
         } catch (Throwable var21) {
            if (generator != null) {
               try {
                  generator.close();
               } catch (Throwable var18) {
                  var21.addSuppressed(var18);
               }
            }

            throw var21;
         }

         if (generator != null) {
            generator.close();
         }
      } finally {
         writer.markEndOfFile();
      }

   }

   private void writeAttribute(JsonGenerator jg, String attName, Object value) throws IOException {
      jg.writeFieldName(attName);
      this.writeObject(jg, value);
   }

   private void writeObject(JsonGenerator jg, Object value) throws IOException {
      if (value == null) {
         jg.writeNull();
      } else {
         Class c = value.getClass();
         Object entry;
         if (c.isArray()) {
            jg.writeStartArray();
            int len = Array.getLength(value);

            for(int j = 0; j < len; ++j) {
               entry = Array.get(value, j);
               this.writeObject(jg, entry);
            }

            jg.writeEndArray();
         } else if (value instanceof Number) {
            Number n = (Number)value;
            if (!(value instanceof Double) || !((Double)value).isInfinite() && !((Double)value).isNaN()) {
               jg.writeNumber(n.toString());
            } else {
               jg.writeString(n.toString());
            }
         } else if (value instanceof Boolean) {
            Boolean b = (Boolean)value;
            jg.writeBoolean(b);
         } else if (value instanceof CompositeData) {
            CompositeData cds = (CompositeData)value;
            CompositeType comp = cds.getCompositeType();
            Set keys = comp.keySet();
            jg.writeStartObject();
            Iterator var7 = keys.iterator();

            while(var7.hasNext()) {
               String key = (String)var7.next();
               this.writeAttribute(jg, key, cds.get(key));
            }

            jg.writeEndObject();
         } else if (value instanceof TabularData) {
            TabularData tds = (TabularData)value;
            jg.writeStartArray();
            Iterator var14 = tds.values().iterator();

            while(var14.hasNext()) {
               entry = var14.next();
               this.writeObject(jg, entry);
            }

            jg.writeEndArray();
         } else if (value instanceof GaugeValue) {
            ((GaugeValue)value).serialize(jg);
         } else {
            jg.writeString(value.toString());
         }
      }

   }

   private static class HistoricalThreadInfo {
      public final LocalDateTime timestamp;
      public final ThreadInfo[] threadInfo;

      HistoricalThreadInfo(ThreadInfo[] info) {
         this.threadInfo = info;
         this.timestamp = LocalDateTime.now();
      }
   }

   private interface GetOrWriteError {
      String call() throws IOException;
   }
}
