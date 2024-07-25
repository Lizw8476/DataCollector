package com.streamsets.datacollector.pipeline.executor.spark.yarn;

import com.streamsets.datacollector.pipeline.executor.spark.DeployMode;
import com.streamsets.datacollector.pipeline.executor.spark.DeployModeChooserValues;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.VaultEL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class YarnConfigBean {
   @ConfigDef(
      type = Type.MODEL,
      required = true,
      label = "Deploy Mode",
      group = "SPARK",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(DeployModeChooserValues.class)
   public DeployMode deployMode;
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Driver Memory",
      group = "SPARK",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String driverMemory = "";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Executor Memory",
      group = "SPARK",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public String executorMemory = "";
   @ConfigDef(
      type = Type.BOOLEAN,
      required = true,
      defaultValue = "true",
      label = "Dynamic Allocation",
      description = "Enable the dynamic allocation of Spark worker nodes",
      group = "SPARK",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   public boolean dynamicAllocation = true;
   @ConfigDef(
      type = Type.NUMBER,
      required = true,
      min = 0L,
      label = "Minimum Number of Worker Nodes",
      dependsOn = "dynamicAllocation",
      triggeredByValue = {"true"},
      group = "SPARK",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC
   )
   public int minExecutors;
   @ConfigDef(
      type = Type.NUMBER,
      required = true,
      min = 0L,
      label = "Maximum Number of Worker Nodes",
      dependsOn = "dynamicAllocation",
      triggeredByValue = {"true"},
      group = "SPARK",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC
   )
   public int maxExecutors;
   @ConfigDef(
      type = Type.NUMBER,
      required = true,
      min = 1L,
      label = "Number of Worker Nodes",
      dependsOn = "dynamicAllocation",
      triggeredByValue = {"false"},
      group = "SPARK",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC
   )
   public int numExecutors;
   @ConfigDef(
      type = Type.STRING,
      required = false,
      label = "Proxy User",
      group = "SPARK",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC
   )
   public String proxyUser = "";
   @ConfigDef(
      type = Type.LIST,
      required = false,
      label = "Additional Spark Arguments",
      description = "Use this to pass any additional arguments to Spark Launcher/Spark Submit. Overrides other parameters",
      group = "SPARK",
      displayPosition = 140,
      displayMode = DisplayMode.BASIC
   )
   public List noValueArgs = new ArrayList();
   @ConfigDef(
      type = Type.MAP,
      required = false,
      label = "Additional Spark Arguments and Values",
      description = "Use this to pass any additional arguments to Spark Launcher/Spark Submit. Overrides other parameters",
      group = "SPARK",
      displayPosition = 150,
      displayMode = DisplayMode.BASIC
   )
   public Map args = new HashMap();
   @ConfigDef(
      type = Type.MAP,
      required = false,
      label = "Environment Variables",
      group = "SPARK",
      displayPosition = 160,
      displayMode = DisplayMode.BASIC
   )
   public Map env = new HashMap();
   @ConfigDef(
      type = Type.MODEL,
      required = true,
      label = "Language",
      group = "APPLICATION",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(LanguageChooserValues.class)
   public Language language;
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Application Name",
      group = "APPLICATION",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String appName = "";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Application Resource",
      group = "APPLICATION",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String appResource = "";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Main Class",
      group = "APPLICATION",
      dependsOn = "language",
      triggeredByValue = {"JVM"},
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public String mainClass = "";
   @ConfigDef(
      type = Type.LIST,
      required = false,
      label = "Application Arguments",
      elDefs = {RecordEL.class, VaultEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "APPLICATION",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   public List appArgs = new ArrayList();
   @ConfigDef(
      type = Type.LIST,
      required = false,
      label = "Additional JARs",
      group = "APPLICATION",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC
   )
   public List additionalJars = new ArrayList();
   @ConfigDef(
      type = Type.LIST,
      required = false,
      label = "Dependencies",
      description = "Full path to additional Python files required by the application resource",
      group = "APPLICATION",
      dependsOn = "language",
      triggeredByValue = {"PYTHON"},
      displayPosition = 70,
      displayMode = DisplayMode.BASIC
   )
   public List pyFiles = new ArrayList();
   @ConfigDef(
      type = Type.LIST,
      required = false,
      label = "Additional Files",
      group = "APPLICATION",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED
   )
   public List additionalFiles = new ArrayList();
   @ConfigDef(
      type = Type.BOOLEAN,
      required = true,
      defaultValue = "false",
      label = "Wait for Completion",
      dependsOn = "deployMode",
      triggeredByValue = {"CLUSTER"},
      group = "APPLICATION",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean waitForCompletion;
   @ConfigDef(
      type = Type.NUMBER,
      required = true,
      defaultValue = "0",
      min = 0L,
      label = "Maximum Time to Wait (ms)",
      description = "Time to wait for the app to complete. 0 to wait forever.",
      elDefs = {TimeEL.class},
      dependsOn = "waitForCompletion",
      triggeredByValue = {"true"},
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED
   )
   public long waitTimeout;
   @ConfigDef(
      type = Type.NUMBER,
      required = true,
      defaultValue = "0",
      min = 0L,
      max = 20L,
      label = "Spark App Submission Time (s)",
      description = "Time to wait for the Spark app to be submitted successfully. Note that this cause batch delayEnter 0 to not wait for app submission. May cause appId to not be updated",
      group = "APPLICATION",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED
   )
   public long submitTimeout;
   @ConfigDef(
      type = Type.BOOLEAN,
      required = true,
      defaultValue = "false",
      label = "Enable Verbose Logging",
      description = "Enable only for testing, as a lot of additional log data is written to sdc.log",
      group = "APPLICATION",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean verbose;
   private ELEval elEval;
   private ELVars elVars;

   public List init(Stage.Context context, String prefix) {
      List issues = new ArrayList();
      this.elVars = context.createELVars();
      this.elEval = context.createELEval("appArgs");
      Iterator var4 = this.appArgs.iterator();

      while(var4.hasNext()) {
         String arg = (String)var4.next();

         try {
            context.parseEL(arg);
         } catch (ELEvalException var7) {
            issues.add(context.createConfigIssue("APPLICATION", prefix + "appArgs", var7.getErrorCode(), var7.getParams()));
         }
      }

      return issues;
   }

   List evaluateArgsELs(Record record) throws ELEvalException {
      RecordEL.setRecordInContext(this.elVars, record);
      List evaluatedArgs = new ArrayList(this.appArgs.size());
      Iterator var3 = this.appArgs.iterator();

      while(var3.hasNext()) {
         String arg = (String)var3.next();
         evaluatedArgs.add((String)this.elEval.eval(this.elVars, arg, String.class));
      }

      return evaluatedArgs;
   }
}
