package com.streamsets.datacollector;

import com.google.common.base.Splitter;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineInfo;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.StartPipelineContextBuilder;
import com.streamsets.datacollector.http.ServerNotYetRunningException;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.LogConfigurator;
import com.streamsets.datacollector.main.MainSlavePipelineManagerModule;
import com.streamsets.datacollector.main.PipelineTask;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.ShutdownHandler;
import com.streamsets.datacollector.main.SlaveRuntimeInfo;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.datacollector.security.SecurityContext;
import com.streamsets.datacollector.security.SecurityUtil;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.task.TaskWrapper;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.impl.DataCollector;
import dagger.ObjectGraph;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.security.PrivilegedExceptionAction;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmbeddedDataCollector implements DataCollector {
   private static final Logger LOG = LoggerFactory.getLogger(EmbeddedDataCollector.class);
   private String pipelineName;
   private Manager pipelineManager;
   private ObjectGraph dagger;
   private Thread waitingThread;
   private Task task;
   private SlaveRuntimeInfo runtimeInfo;
   private Runner runner;
   private PipelineTask pipelineTask;
   private SecurityContext securityContext;

   public void startPipeline() throws Exception {
      PrivilegedExceptionAction action = () -> {
         File sdcProperties = new File(this.runtimeInfo.getConfigDir(), "sdc.properties");
         Utils.checkState(sdcProperties.exists(), Utils.format("sdc property file doesn't exist at '{}'", new Object[]{sdcProperties.getAbsolutePath()}));
         Properties properties = new Properties();
         InputStream is = null;

         try {
            is = new FileInputStream(sdcProperties);
            properties.load(is);
         } finally {
            if (is != null) {
               is.close();
            }

         }

         String pipelineName = (String)Utils.checkNotNull(properties.getProperty("cluster.pipeline.name"), "Pipeline name");
         String pipelineUser = (String)Utils.checkNotNull(properties.getProperty("cluster.pipeline.user"), "Pipeline user");
         String pipelineRev = (String)Utils.checkNotNull(properties.getProperty("cluster.pipeline.rev"), "Pipeline revision");
         GroupsInScope.executeIgnoreGroups(() -> {
            this.runner = this.pipelineManager.getRunner(pipelineName, pipelineRev);
            this.runner.start((new StartPipelineContextBuilder(pipelineUser)).build());
            return null;
         });
         return null;
      };
      SecurityUtil.doAs(this.securityContext.getSubject(), action);
   }

   public void createPipeline(String pipelineJson) throws Exception {
      throw new UnsupportedOperationException("This method is not supported. Use \"startPipeline\" method");
   }

   public void stopPipeline() throws Exception {
      throw new UnsupportedOperationException("This method is not supported. Use \"startPipeline\" method");
   }

   public List validatePipeline(String name, String pipelineJson) throws IOException {
      throw new UnsupportedOperationException("This method is not supported.");
   }

   public void init() throws Exception {
      ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
      LOG.info("Entering SDC with ClassLoader: " + Thread.currentThread().getContextClassLoader());
      LOG.info("Java classpath");
      Iterator var2 = Splitter.on(File.pathSeparator).omitEmptyStrings().split(System.getProperty("java.class.path")).iterator();

      while(var2.hasNext()) {
         String entry = (String)var2.next();
         LOG.info(entry);
      }

      this.dagger = ObjectGraph.create(new Object[]{MainSlavePipelineManagerModule.class});
      this.task = (Task)this.dagger.get(TaskWrapper.class);
      this.pipelineTask = (PipelineTask)((TaskWrapper)this.task).getTask();
      this.pipelineName = this.pipelineTask.getName();
      this.pipelineManager = this.pipelineTask.getManager();
      this.runtimeInfo = (SlaveRuntimeInfo)this.dagger.get(RuntimeInfo.class);
      ((LogConfigurator)this.dagger.get(LogConfigurator.class)).configure();
      LOG.info("-----------------------------------------------------------------");
      ((BuildInfo)this.dagger.get(BuildInfo.class)).log(LOG);
      LOG.info("-----------------------------------------------------------------");
      if (System.getSecurityManager() != null) {
         LOG.info("  Security Manager : ENABLED, policy file: {}", System.getProperty("java.security.policy"));
      } else {
         LOG.warn("  Security Manager : DISABLED");
      }

      LOG.info("-----------------------------------------------------------------");
      LOG.info("Starting ...");
      this.securityContext = new SecurityContext((RuntimeInfo)this.dagger.get(RuntimeInfo.class), (Configuration)this.dagger.get(Configuration.class));
      this.securityContext.login();
      LOG.info("-----------------------------------------------------------------");
      LOG.info("  Kerberos enabled: {}", this.securityContext.getSecurityConfiguration().isKerberosEnabled());
      if (this.securityContext.getSecurityConfiguration().isKerberosEnabled()) {
         LOG.info("  Kerberos principal: {}", this.securityContext.getSecurityConfiguration().getKerberosPrincipal());
         LOG.info("  Kerberos keytab: {}", this.securityContext.getSecurityConfiguration().getKerberosKeytab());
      }

      LOG.info("-----------------------------------------------------------------");
      LOG.info("Starting ...");
      PrivilegedExceptionAction action = () -> {
         String uniqueId = Utils.getSdcId();
         String slaveId = this.runtimeInfo.getMasterSDCId() + ":" + uniqueId;
         this.runtimeInfo.setId(slaveId);
         LOG.info("Slave SDC Id is: '{}'", slaveId);
         this.task.init();
         final Thread shutdownHookThread = new Thread("Main.shutdownHook") {
            public void run() {
               EmbeddedDataCollector.LOG.debug("Stopping, reason: SIGTERM (kill)");
               EmbeddedDataCollector.this.task.stop();
            }
         };
         shutdownHookThread.setContextClassLoader(classLoader);
         Runtime.getRuntime().addShutdownHook(shutdownHookThread);
         this.runtimeInfo.setShutdownHandler(new ShutdownHandler(LOG, this.task, new ShutdownHandler.ShutdownStatus()));
         this.task.run();
         this.waitingThread = new Thread() {
            public void run() {
               try {
                  EmbeddedDataCollector.this.task.waitWhileRunning();

                  try {
                     Runtime.getRuntime().removeShutdownHook(shutdownHookThread);
                  } catch (IllegalStateException var3) {
                  }

                  EmbeddedDataCollector.LOG.debug("Stopping, reason: programmatic stop()");
               } catch (Throwable var4) {
                  String msg = "Error running pipeline: " + var4;
                  EmbeddedDataCollector.LOG.error(msg, var4);
               }

            }
         };
         this.waitingThread.setContextClassLoader(classLoader);
         this.waitingThread.setName("Pipeline-" + this.pipelineName);
         this.waitingThread.setDaemon(true);
         this.waitingThread.start();
         return null;
      };
      SecurityUtil.doAs(this.securityContext.getSubject(), action);
   }

   public URI getServerURI() {
      try {
         URI serverURI = this.pipelineTask.getWebServerTask().getServerURI();
         return serverURI;
      } catch (ServerNotYetRunningException var3) {
         throw new RuntimeException("Cannot retrieve URI of server" + var3.toString(), var3);
      }
   }

   public void destroy() {
      this.task.stop();
   }

   public Pipeline getPipeline() {
      return ((PipelineInfo)this.runner).getPipeline();
   }

   public List getWorkerList() throws URISyntaxException {
      List sdcURLList = new ArrayList();
      Iterator var2 = this.runner.getSlaveCallbackList(CallbackObjectType.METRICS).iterator();

      while(var2.hasNext()) {
         CallbackInfo callBackInfo = (CallbackInfo)var2.next();
         sdcURLList.add(new URI(callBackInfo.getSdcURL()));
      }

      return sdcURLList;
   }

   public void startPipeline(String pipelineJson) throws Exception {
      throw new UnsupportedOperationException("This method is not supported. Use \"startPipeline()\" method");
   }

   public String storeRules(String name, String tag, String ruleDefinitionsJsonString) throws Exception {
      throw new UnsupportedOperationException("This method is not supported.");
   }
}
