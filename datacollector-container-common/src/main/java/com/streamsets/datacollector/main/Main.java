package com.streamsets.datacollector.main;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.security.SdcSecurityManager;
import com.streamsets.datacollector.security.SecurityContext;
import com.streamsets.datacollector.security.SecurityUtil;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.task.TaskWrapper;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.JvmOptionRedactor;
import com.streamsets.datacollector.util.ProxyFromStandardEnvSupplier;
import com.streamsets.pipeline.api.impl.Utils;
import com.sun.management.OperatingSystemMXBean;
import dagger.ObjectGraph;
import java.lang.management.ManagementFactory;
import java.net.Authenticator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivilegedExceptionAction;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javax.crypto.Cipher;
import org.apache.commons.configuration2.PropertiesConfiguration;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {
   private final String PROPERTY_USE_SDC_SECURITY_MANAGER = "security_manager.sdc_manager.enable";
   private final boolean DEFAULT_USE_SDC_SECURITY_MANAGER = false;
   private final ObjectGraph dagger;
   private final Task task;
   private final Callable taskStopCondition;

   @VisibleForTesting
   protected Main(Object module, Callable taskStopCondition) {
      this.dagger = ObjectGraph.create(new Object[]{module});
      this.task = (Task)this.dagger.get(TaskWrapper.class);
      this.taskStopCondition = taskStopCondition;
   }

   @VisibleForTesting
   Runtime getRuntime() {
      return Runtime.getRuntime();
   }

   public int doMain() {
      Logger log = null;

      try {
         Task task = this.task;
         ((LogConfigurator)this.dagger.get(LogConfigurator.class)).configure();
         log = LoggerFactory.getLogger(Main.class);
         log.info("-----------------------------------------------------------------");
         ((BuildInfo)this.dagger.get(BuildInfo.class)).log(log);
         log.info("-----------------------------------------------------------------");
         RuntimeInfo runtimeInfo = (RuntimeInfo)this.dagger.get(RuntimeInfo.class);
         runtimeInfo.log(log);
         log.info("-----------------------------------------------------------------");
         log.info("Process and Machine Info");
         log.info("  Available Cores: {}", Runtime.getRuntime().availableProcessors());
         log.info("  Total RAM: {}", FileUtils.byteCountToDisplaySize(((OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean()).getTotalPhysicalMemorySize()));
         log.info("  Non-SDC JVM Args: {}", String.join(" ", (Iterable)ManagementFactory.getRuntimeMXBean().getInputArguments().stream().filter((i) -> {
            return !i.startsWith("-Dsdc");
         }).map(JvmOptionRedactor::redactPassword).collect(Collectors.toList())));
         log.debug("  Full JVM Args: {}", String.join(" ", (Iterable)ManagementFactory.getRuntimeMXBean().getInputArguments().stream().map(JvmOptionRedactor::redactPassword).collect(Collectors.toList())));
         log.info("-----------------------------------------------------------------");
         Configuration configuration = (Configuration)this.dagger.get(Configuration.class);
         if (System.getSecurityManager() != null) {
            if (configuration.get("security_manager.sdc_manager.enable", false)) {
               System.setSecurityManager(new SdcSecurityManager(runtimeInfo, configuration));
            }

            log.info("  Security Manager : ENABLED, policy file: {}, implementation: {}", System.getProperty("java.security.policy"), System.getSecurityManager().getClass().getName());
         } else {
            log.warn("  Security Manager : DISABLED");
         }

         log.info("-----------------------------------------------------------------");
         log.info("Starting ...");
         PropertiesConfiguration envProperties = (new ProxyFromStandardEnvSupplier()).get();
         envProperties.getKeys().forEachRemaining((key) -> {
            if (System.getProperty(key) == null) {
               System.setProperty(key, envProperties.getString(key));
            }

         });
         Authenticator.setDefault(new UserPasswordAuthenticator());
         SecurityContext securityContext = new SecurityContext((RuntimeInfo)this.dagger.get(RuntimeInfo.class), configuration);
         securityContext.login();
         log.info("-----------------------------------------------------------------");
         log.info("  Kerberos enabled: {}", securityContext.getSecurityConfiguration().isKerberosEnabled());
         if (securityContext.getSecurityConfiguration().isKerberosEnabled()) {
            log.info("  Kerberos principal: {}", securityContext.getSecurityConfiguration().getKerberosPrincipal());
            log.info("  Kerberos keytab: {}", securityContext.getSecurityConfiguration().getKerberosKeytab());
         }

         try {
            boolean unlimited = Cipher.getMaxAllowedKeyLength("RC5") >= 256;
            log.info("  Unlimited cryptography enabled: {}", unlimited);
         } catch (NoSuchAlgorithmException var11) {
            log.info("  Unlimited cryptography check: algorithm RC5 not found.");
         }

         log.info("-----------------------------------------------------------------");
         if (configuration.get("monitor.memory", false)) {
            log.warn("Memory monitoring (monitor.memory=true) is no longer supported.");
         }

         log.info("Starting ...");
         final Logger finalLog = log;
         ShutdownHandler.ShutdownStatus shutdownStatus = new ShutdownHandler.ShutdownStatus();
         ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(1);
         PrivilegedExceptionAction action = () -> {
            task.init();
            Thread shutdownHookThread = new Thread("Main.shutdownHook") {
               public void run() {
                  finalLog.debug("Stopping, reason: SIGTERM (kill)");
                  task.stop();
               }
            };
            this.getRuntime().addShutdownHook(shutdownHookThread);
            ((RuntimeInfo)this.dagger.get(RuntimeInfo.class)).setShutdownHandler(new ShutdownHandler(finalLog, task, shutdownStatus));
            if (this.taskStopCondition != null) {
               scheduledExecutorService.scheduleAtFixedRate(() -> {
                  try {
                     if ((Boolean)this.taskStopCondition.call()) {
                        task.stop();
                     }

                  } catch (Exception var4) {
                     finalLog.error("Error evaluating task stop condition: ", var4);
                     throw new RuntimeException(var4);
                  }
               }, 1L, 1L, TimeUnit.SECONDS);
            }

            task.run();
            task.waitWhileRunning();
            scheduledExecutorService.shutdown();

            try {
               this.getRuntime().removeShutdownHook(shutdownHookThread);
            } catch (IllegalStateException var7) {
            }

            finalLog.debug("Stopping, reason: programmatic stop()");
            return null;
         };
         SecurityUtil.doAs(securityContext.getSubject(), action);
         return shutdownStatus.getExitStatus();
      } catch (Throwable var12) {
         if (log != null) {
            log.error("Abnormal exit: {}", var12.toString(), var12);
         }

         System.out.println();
         System.out.printf(Utils.format("Abnormal exit: {}", new Object[]{var12.toString()}));
         System.out.printf("Check STDERR for more details");
         System.out.println();
         System.err.println();
         var12.printStackTrace(System.err);
         System.err.println();
         return 1;
      }
   }
}
