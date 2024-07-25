package com.streamsets.datacollector.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.UnmodifiableIterator;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.apache.commons.io.IOUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SysInfo {
   private static final Logger LOG = LoggerFactory.getLogger(SysInfo.class);
   private static final String VALID_ENV_VAR_VALUE_PATTERN = "[a-zA-Z_\\-]{3,255}";
   private static final Set KEYS_TO_REDACT = ImmutableSet.of("customdata", "tags", "tagslist");
   private static final String KEY_PATTERN_TO_REDACT = ".*(key|secret|password|credential).*";
   public static final String UNKNOWN = "UNKNOWN";
   public static final String REDACTED_TEXT = "**REDACTED**";
   public static final String ENV_CLD_PROVIDER = "CLD_PROVIDER";
   public static final String ENV_SDC_DISTRIBUTION_CHANNEL = "SDC_DISTRIBUTION_CHANNEL";
   private static final long SCRIPT_CUTOFF_PERIOD;
   @VisibleForTesting
   static final String CLOUD_METADATA_SCRIPT_ID = "cloudMetadata";
   @VisibleForTesting
   static final String SYS_V_CORES_SCRIPT_ID = "sysVCores";
   @VisibleForTesting
   static final String SYS_MEM_SCRIPT_ID = "sysMem";
   @VisibleForTesting
   static final String CLOUD_PROVIDER_SCRIPT_ID = "cloudProvider";
   private final Future cloudProvider;
   private final Future cloudMetadata;
   private final Future sysVCores;
   private final Future sysMem;
   private final String libExecDir;

   public SysInfo(RuntimeInfo runtimeInfo) {
      String envCldProvider = System.getenv("CLD_PROVIDER");
      this.libExecDir = runtimeInfo.getLibexecDir();
      if (envCldProvider != null) {
         this.cloudProvider = this.hardcodedFuture(envCldProvider);
      } else {
         this.cloudProvider = this.createScriptFuture("cloudProvider", (new File(this.libExecDir, "_sys_info_util")).getPath() + " get_cloud_provider", new StdOutConverter() {
            public String processStdOut(String stdout) {
               return stdout.matches("[a-zA-Z_\\-]{3,255}") ? stdout : "UNKNOWN";
            }
         });
      }

      this.cloudMetadata = this.createScriptFuture("cloudMetadata", (new File(this.libExecDir, "_sys_info_util")).getPath() + " get_cloud_metadata", new StdOutConverter() {
         public Map processStdOut(String stdout) {
            return SysInfo.parseAndRedactMetadata(stdout.trim());
         }
      });
      this.sysVCores = this.createScriptFuture("sysVCores", "sysctl -n hw.ncpu || lscpu -p 2>/dev/null | egrep -v '^#' | wc -l", new StdOutConverter() {
         public Long processStdOut(String stdout) {
            return Long.parseLong(stdout);
         }
      });
      this.sysMem = this.createScriptFuture("sysMem", "sysctl -n hw.memsize || awk '/^MemTotal:/{print $2}' /proc/meminfo", new StdOutConverter() {
         public Long processStdOut(String stdout) {
            return Long.parseLong(stdout);
         }
      });
   }

   @VisibleForTesting
   static Map parseAndRedactMetadata(String metadata) {
      if (Strings.isNullOrEmpty(metadata)) {
         return null;
      } else {
         try {
            Map<String, Object> ret = ObjectMapperFactory.get().readValue(metadata, new TypeReference<Map<String, Object>>() {
            });
            return redactMap(ret);
         } catch (IOException var2) {
            LOG.error("Unable to parse metadata", var2);
            return ImmutableMap.of();
         }
      }
   }

   private static Map redactMap(Map map) {
      UnmodifiableIterator var1 = ImmutableSet.copyOf(map.keySet()).iterator();

      while(true) {
         while(var1.hasNext()) {
            String key = (String)var1.next();
            String lowerKey = key.toLowerCase(Locale.US);
            if (!KEYS_TO_REDACT.contains(lowerKey) && !lowerKey.matches(".*(key|secret|password|credential).*")) {
               map.put(key, redactValue(map.get(key)));
            } else {
               map.put(key, "**REDACTED**");
            }
         }

         return map;
      }
   }

   private static List redactList(List list) {
      return (List)list.stream().map(SysInfo::redactValue).collect(Collectors.toList());
   }

   private static Object redactValue(Object value) {
      if (value instanceof Map) {
         return redactMap((Map)value);
      } else {
         return value instanceof List ? redactList((List)value) : value;
      }
   }

   public String getCloudProvider() {
      return (String)this.getOrNull(this.cloudProvider);
   }

   public Map getCloudMetadata() {
      return (Map)this.getOrNull(this.cloudMetadata);
   }

   public String getDistributionChannel() {
      String ret = System.getenv("SDC_DISTRIBUTION_CHANNEL");
      return ret != null ? ret : "UNKNOWN";
   }

   public String getJavaVersion() {
      return System.getProperty("java.version");
   }

   public boolean isUseCGroupMemorySet() {
      return ManagementFactory.getRuntimeMXBean().getInputArguments().contains("-XX:+UnlockExperimentalVMOptions");
   }

   public long getJvmCores() {
      return (long)Runtime.getRuntime().availableProcessors();
   }

   public long getJvmMaxHeap() {
      return Runtime.getRuntime().maxMemory();
   }

   public long getJvmPeakMetaspaceUsed() {
      return (Long)getMetaspaceMxBean().map(MemoryPoolMXBean::getPeakUsage).map(MemoryUsage::getUsed).orElse(-1L);
   }

   public Long getSysVCores() {
      return (Long)this.getOrNull(this.sysVCores);
   }

   public Long getSysMem() {
      return (Long)this.getOrNull(this.sysMem);
   }

   private static Optional<MemoryPoolMXBean> getMetaspaceMxBean() {
      Iterator var0 = ManagementFactory.getMemoryPoolMXBeans().iterator();

      MemoryPoolMXBean bean;
      do {
         if (!var0.hasNext()) {
            return Optional.empty();
         }

         bean = (MemoryPoolMXBean)var0.next();
      } while(!"Metaspace".equals(bean.getName()));

      return Optional.of(bean);
   }

   private Object getOrNull(Future f) {
      try {
         return f.get(1L, TimeUnit.SECONDS);
      } catch (ExecutionException | TimeoutException | InterruptedException var3) {
         LOG.warn("Exception getting future", var3);
         return null;
      }
   }

   private Future createScriptFuture(String name, String script, StdOutConverter converter) {
      return this.createScriptFuture(name, script, null, converter);
   }

   @VisibleForTesting
   protected Future createScriptFuture(String name, String script, Map additionalEnv, StdOutConverter converter) {
      try {
         return new ScriptProcessFuture(name, script, additionalEnv, converter);
      } catch (IOException var6) {
         LOG.warn("Unable to exec determineCloudProvider", var6);
         return this.hardcodedFuture(null);
      }
   }

   @VisibleForTesting
   protected Future hardcodedFuture(final Object value) {
      return new Future() {
         public boolean cancel(boolean mayInterruptIfRunning) {
            return false;
         }

         public boolean isCancelled() {
            return false;
         }

         public boolean isDone() {
            return false;
         }

         public Object get() throws InterruptedException, ExecutionException {
            return value;
         }

         public Object get(long timeout, @NotNull TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
            return value;
         }
      };
   }

   private static String getProcessStdOut(Process p) throws IOException {
      return IOUtils.toString(p.getInputStream()).trim();
   }

   public String toString() {
      return "SysInfo: " + this.toMap().toString();
   }

   public Map<String, Object> toMap() {
      try {
         ObjectMapper objectMapper = ObjectMapperFactory.get();
         String json = objectMapper.writeValueAsString(this);
         return (Map)objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
         });
      } catch (IOException var3) {
         LOG.error("Unable to serialize SysInfo", var3);
         return null;
      }
   }

   static {
      SCRIPT_CUTOFF_PERIOD = TimeUnit.SECONDS.toMillis(60L);
   }

   @VisibleForTesting
   protected interface StdOutConverter {
      Object processStdOut(String var1);
   }

   @VisibleForTesting
   class ScriptProcessFuture implements Future {
      private final Process p;
      private final String name;
      private final long cutoffTime;
      private final StdOutConverter converter;
      private boolean cancelled = false;
      private boolean isResultCached = false;
      private Object cachedResult = null;

      ScriptProcessFuture(String name, String script, Map additionalEnv, StdOutConverter converter) throws IOException {
         String[] args;
         if (!script.startsWith(SysInfo.this.libExecDir)) {
            args = new String[]{"/bin/bash", "-c", script};
         } else {
            List argsList = new ArrayList();
            argsList.add("/bin/bash");
            argsList.addAll(Arrays.asList(script.split(" ")));
            args = (String[])argsList.toArray(new String[argsList.size()]);
         }

         ProcessBuilder pb = new ProcessBuilder(args);
         if (additionalEnv != null) {
            pb.environment().putAll(additionalEnv);
         }

         this.p = pb.start();
         this.name = name;
         this.converter = converter;
         this.cutoffTime = System.currentTimeMillis() + SysInfo.SCRIPT_CUTOFF_PERIOD;
      }

      public boolean cancel(boolean mayInterruptIfRunning) {
         if (this.getP().isAlive()) {
            this.getP().destroyForcibly();
            this.cancelled = true;
            return true;
         } else {
            return false;
         }
      }

      @VisibleForTesting
      Process getP() {
         return this.p;
      }

      public boolean isCancelled() {
         return this.cancelled;
      }

      public boolean isDone() {
         return !this.getP().isAlive();
      }

      public Object get() throws InterruptedException, ExecutionException {
         return this.internalGet(Math.max(0L, this.getCutoffTime() - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
      }

      public Object get(long timeout, @NotNull TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
         return this.internalGet(timeout, unit);
      }

      private Object internalGet(long timeout, TimeUnit unit) throws InterruptedException {
         if (this.isResultCached) {
            return this.cachedResult;
         } else {
            try {
               synchronized(this.getP()) {
                  if (!this.getP().waitFor(timeout, unit)) {
                     SysInfo.LOG.info("Process {} did not finish before timeout, using null for now (will retry later)", this.name);
                     this.finalizeNullIfRunningTooLong();
                     return null;
                  }

                  if (this.getP().exitValue() != 0) {
                     SysInfo.LOG.warn("Subprocess {} exited with code {} and stderr: {}", new Object[]{this.name, this.getP().exitValue(), IOUtils.toString(this.getP().getErrorStream()).trim()});
                  }

                  this.cachedResult = this.converter.processStdOut(SysInfo.getProcessStdOut(this.getP()));
                  this.isResultCached = true;
               }

               return this.cachedResult;
            } catch (IOException var7) {
               SysInfo.LOG.warn("Unable to get stdout for process " + this.name, var7);
               this.finalizeNullIfRunningTooLong();
               return null;
            }
         }
      }

      private void finalizeNullIfRunningTooLong() {
         if (System.currentTimeMillis() > this.getCutoffTime()) {
            try {
               this.cancel(true);
            } catch (Exception var2) {
               SysInfo.LOG.error("Could not cancel process {}", this.name);
            }

            this.isResultCached = true;
            this.cachedResult = null;
         }

      }

      @VisibleForTesting
      long getCutoffTime() {
         return this.cutoffTime;
      }
   }
}
