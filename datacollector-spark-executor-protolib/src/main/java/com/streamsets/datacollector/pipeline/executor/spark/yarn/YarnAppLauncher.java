package com.streamsets.datacollector.pipeline.executor.spark.yarn;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.pipeline.executor.spark.AppLauncher;
import com.streamsets.datacollector.pipeline.executor.spark.ApplicationLaunchFailureException;
import com.streamsets.datacollector.pipeline.executor.spark.DeployMode;
import com.streamsets.datacollector.pipeline.executor.spark.Errors;
import com.streamsets.datacollector.pipeline.executor.spark.SparkExecutorConfigBean;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.el.ELEvalException;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;
import org.apache.spark.launcher.SparkAppHandle;
import org.apache.spark.launcher.SparkLauncher;
import org.apache.spark.launcher.SparkAppHandle.State;

public class YarnAppLauncher implements AppLauncher {
   private static final String YARN = "yarn";
   private static final String PREFIX = "conf.yarnConfigBean.";
   private static final String JAVA_HOME_CONF = "conf.javaHome";
   private static final String SPARK_HOME_CONF = "conf.sparkHome";
   private static final String MEMORY_STRING_REGEX = "[0-9]+[gGmMkK]$";
   private static final String SPARK_GROUP = "SPARK";
   private static final String APPLICATION_GROUP = "APPLICATION";
   private CountDownLatch latch = new CountDownLatch(1);
   private long timeout;
   private SparkExecutorConfigBean configs;
   private YarnConfigBean yarnConfigs;

   public List init(Stage.Context context, SparkExecutorConfigBean configs) {
      List issues = new ArrayList();
      this.configs = configs;
      this.yarnConfigs = configs.yarnConfigBean;
      Optional var10000 = Optional.ofNullable(this.yarnConfigs.init(context, "conf.yarnConfigBean."));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      this.verifyKeyValueArgs(context, this.yarnConfigs.env, "conf.yarnConfigBean.env", issues);
      this.verifyKeyValueArgs(context, this.yarnConfigs.args, "conf.yarnConfigBean.args", issues);
      this.verifyJavaAndSparkHome(context, issues);
      this.verifyMemoryStrings(context, issues);
      this.verifyAllFileProperties(context, issues);
      if (!StringUtils.isEmpty(configs.credentialsConfigBean.principal)) {
         if (!StringUtils.isEmpty(configs.credentialsConfigBean.keytab)) {
            this.verifyFileIsAccessible(configs.credentialsConfigBean.keytab, context, issues, "SPARK", "conf.yarnConfigBean.keytab");
         } else {
            issues.add(context.createConfigIssue("SPARK", "conf.yarnConfigBean.keytab", Errors.SPARK_EXEC_05, new Object[0]));
         }
      }

      return issues;
   }

   private void verifyKeyValueArgs(Stage.Context context, Map params, String config, List issues) {
      params.forEach((k, v) -> {
         if (!StringUtils.isEmpty(k) && StringUtils.isEmpty(v)) {
            issues.add(context.createConfigIssue("SPARK", config, Errors.SPARK_EXEC_09, new Object[]{k}));
         }

         if (StringUtils.isEmpty(k) && !StringUtils.isEmpty(v)) {
            issues.add(context.createConfigIssue("SPARK", config, Errors.SPARK_EXEC_10, new Object[]{v}));
         }

      });
   }

   private void verifyAllFileProperties(Stage.Context context, List issues) {
      this.verifyFileIsAccessible(this.yarnConfigs.appResource, context, issues, "APPLICATION", "conf.yarnConfigBean.appResource");
      this.verifyFilesAreAccessible(this.yarnConfigs.additionalJars, context, issues, "APPLICATION", "conf.yarnConfigBean.additionalJars");
      this.verifyFilesAreAccessible(this.yarnConfigs.additionalFiles, context, issues, "APPLICATION", "conf.yarnConfigBean.additionalFiles");
      this.verifyFilesAreAccessible(this.yarnConfigs.pyFiles, context, issues, "APPLICATION", "conf.yarnConfigBean.pyFiles");
   }

   private void verifyMemoryStrings(Stage.Context context, List issues) {
      if (!this.isValidMemoryString(this.yarnConfigs.driverMemory)) {
         issues.add(context.createConfigIssue("SPARK", "conf.yarnConfigBean.driverMemory", Errors.SPARK_EXEC_03, new Object[]{this.yarnConfigs.driverMemory}));
      }

      if (!this.isValidMemoryString(this.yarnConfigs.executorMemory)) {
         issues.add(context.createConfigIssue("SPARK", "conf.yarnConfigBean.executorMemory", Errors.SPARK_EXEC_03, new Object[]{this.yarnConfigs.executorMemory}));
      }

   }

   private void verifyJavaAndSparkHome(Stage.Context context, List issues) {
      String javaHomeEnv;
      if (StringUtils.isEmpty(this.configs.sparkHome)) {
         javaHomeEnv = System.getenv("SPARK_HOME");
         if (StringUtils.isEmpty(javaHomeEnv)) {
            issues.add(context.createConfigIssue("SPARK", "conf.sparkHome", Errors.SPARK_EXEC_01, new Object[0]));
         } else {
            this.verifyFileIsAccessible(javaHomeEnv, context, issues, "SPARK", "conf.sparkHome", Errors.SPARK_EXEC_08);
         }
      } else {
         this.verifyFileIsAccessible(this.configs.sparkHome, context, issues, "SPARK", "conf.sparkHome");
      }

      if (StringUtils.isEmpty(this.configs.javaHome)) {
         javaHomeEnv = System.getenv("JAVA_HOME");
         if (StringUtils.isEmpty(javaHomeEnv)) {
            issues.add(context.createConfigIssue("SPARK", "conf.javaHome", Errors.SPARK_EXEC_02, new Object[0]));
         } else {
            this.verifyFileIsAccessible(javaHomeEnv, context, issues, "SPARK", "conf.javaHome", Errors.SPARK_EXEC_07);
         }
      } else {
         this.verifyFileIsAccessible(this.configs.javaHome, context, issues, "SPARK", "conf.javaHome");
      }

   }

   private boolean isValidMemoryString(String memoryString) {
      Optional valid = Optional.ofNullable(memoryString).map((x) -> {
         return x.matches("[0-9]+[gGmMkK]$");
      });
      return valid.isPresent() && (Boolean)valid.get();
   }

   private void verifyFilesAreAccessible(List files, Stage.Context context, List issues, String configGroup, String config) {
      files.forEach((file) -> {
         this.verifyFileIsAccessible(file, context, issues, configGroup, config);
      });
   }

   private void verifyFileIsAccessible(String file, Stage.Context context, List issues, String configGroup, String config) {
      this.verifyFileIsAccessible(file, context, issues, configGroup, config, Errors.SPARK_EXEC_04);
   }

   private void verifyFileIsAccessible(String file, Stage.Context context, List issues, String configGroup, String config, Errors error) {
      File f = new File(file);
      if (!f.exists() || !f.canRead()) {
         issues.add(context.createConfigIssue(configGroup, config, error, new Object[]{file}));
      }

   }

   public SparkAppHandle launchApp(Record record) throws ApplicationLaunchFailureException, ELEvalException {
      SparkLauncher launcher = this.getLauncher();
      if (this.yarnConfigs.language == Language.JVM) {
         launcher.setMainClass(this.yarnConfigs.mainClass);
      }

      launcher.setAppResource(this.yarnConfigs.appResource).setAppName(this.yarnConfigs.appName).setMaster("yarn").setDeployMode(this.yarnConfigs.deployMode.getLabel().toLowerCase()).setVerbose(this.yarnConfigs.verbose);
      if (this.yarnConfigs.dynamicAllocation) {
         launcher.setConf("spark.dynamicAllocation.enabled", "true");
         launcher.setConf("spark.shuffle.service.enabled", "true");
         launcher.setConf("spark.dynamicAllocation.minExecutors", String.valueOf(this.yarnConfigs.minExecutors));
         launcher.setConf("spark.dynamicAllocation.maxExecutors", String.valueOf(this.yarnConfigs.maxExecutors));
      } else {
         launcher.setConf("spark.dynamicAllocation.enabled", "false");
         launcher.addSparkArg("--num-executors", String.valueOf(this.yarnConfigs.numExecutors));
      }

      launcher.addSparkArg("--executor-memory", this.yarnConfigs.executorMemory);
      launcher.addSparkArg("--driver-memory", this.yarnConfigs.driverMemory);
      if (this.yarnConfigs.deployMode == DeployMode.CLUSTER && this.yarnConfigs.waitForCompletion) {
         launcher.setConf("spark.yarn.submit.waitAppCompletion", "true");
      }

      this.yarnConfigs.noValueArgs.forEach((arg) -> {
         Objects.requireNonNull(launcher);
         applyConfIfPresent(arg, launcher::addSparkArg);
      });
      this.yarnConfigs.args.forEach((k, v) -> {
         Objects.requireNonNull(launcher);
         applyConfIfPresent(k, v, launcher::addSparkArg);
      });
      List var10000 = this.yarnConfigs.additionalFiles;
      Objects.requireNonNull(launcher);
      var10000.forEach(launcher::addFile);
      var10000 = this.yarnConfigs.additionalJars;
      Objects.requireNonNull(launcher);
      var10000.forEach(launcher::addJar);
      var10000 = this.yarnConfigs.pyFiles;
      Objects.requireNonNull(launcher);
      var10000.forEach(launcher::addPyFile);
      launcher.addAppArgs(this.getNonEmptyArgs(this.yarnConfigs.evaluateArgsELs(record)));
      String var6 = this.configs.javaHome;
      Objects.requireNonNull(launcher);
      applyConfIfPresent(var6, launcher::setJavaHome);
      String var10001 = this.configs.credentialsConfigBean.principal;
      Objects.requireNonNull(launcher);
      applyConfIfPresent("spark.yarn.principal", var10001, launcher::setConf);
      var10001 = this.configs.credentialsConfigBean.keytab;
      Objects.requireNonNull(launcher);
      applyConfIfPresent("spark.yarn.keytab", var10001, launcher::setConf);
      var10001 = this.yarnConfigs.proxyUser;
      Objects.requireNonNull(launcher);
      applyConfIfPresent("--proxy-user", var10001, launcher::addSparkArg);
      var6 = this.configs.sparkHome;
      Objects.requireNonNull(launcher);
      applyConfIfPresent(var6, launcher::setSparkHome);
      this.timeout = this.yarnConfigs.waitTimeout;

      try {
         SparkAppHandle handle = launcher.startApplication(new SparkAppHandle.Listener[]{new AppListener()});
         return handle;
      } catch (IOException var4) {
         this.latch.countDown();
         throw new ApplicationLaunchFailureException(var4);
      } catch (Throwable var5) {
         this.latch.countDown();
         throw var5;
      }
   }

   private String[] getNonEmptyArgs(List appArgs) {
      List nonEmpty = new ArrayList();
      appArgs.forEach((val) -> {
         if (!StringUtils.isEmpty(val)) {
            nonEmpty.add(val);
         }

      });
      return (String[])nonEmpty.toArray(new String[nonEmpty.size()]);
   }

   @VisibleForTesting
   protected SparkLauncher getLauncher() {
      return new SparkLauncher(this.yarnConfigs.env);
   }

   private static void applyConfIfPresent(String config, Consumer configFn) {
      if (!StringUtils.isEmpty(config)) {
         configFn.accept(config);
      }

   }

   private static void applyConfIfPresent(String configName, String configValue, BiFunction configFn) {
      if (!StringUtils.isEmpty(configName) && !StringUtils.isEmpty(configValue)) {
         configFn.apply(configName, configValue);
      }

   }

   public boolean waitForCompletion() throws InterruptedException {
      if (this.yarnConfigs.waitForCompletion) {
         if (this.timeout > 0L) {
            return this.latch.await(this.timeout, TimeUnit.MILLISECONDS);
         } else {
            this.latch.await();
            return true;
         }
      } else {
         return true;
      }
   }

   public void close() {
   }

   private class AppListener implements SparkAppHandle.Listener {
      private AppListener() {
      }

      public void stateChanged(SparkAppHandle handle) {
         if (this.appCompleted(handle)) {
            YarnAppLauncher.this.latch.countDown();
         }

      }

      public void infoChanged(SparkAppHandle handle) {
      }

      private boolean appCompleted(SparkAppHandle handle) {
         return handle.getState() == State.FAILED || handle.getState() == State.FINISHED || handle.getState() == State.KILLED;
      }

      // $FF: synthetic method
      AppListener(Object x1) {
         this();
      }
   }
}
