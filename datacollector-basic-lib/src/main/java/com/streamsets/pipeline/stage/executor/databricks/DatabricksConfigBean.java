package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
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
import com.streamsets.pipeline.lib.el.VaultEL;
import com.streamsets.pipeline.lib.http.HttpProxyConfigBean;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class DatabricksConfigBean {
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public CredentialsConfigBean credentialsConfigBean = new CredentialsConfigBean();
   @ConfigDefBean(
      groups = {"PROXY"}
   )
   public HttpProxyConfigBean proxyConfigBean = new HttpProxyConfigBean();
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfigBean = new TlsConfigBean();
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Cluster Base URL",
      group = "APPLICATION",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String baseUrl = "";
   @ConfigDef(
      type = Type.BOOLEAN,
      required = true,
      label = "Use Proxy",
      defaultValue = "false",
      group = "APPLICATION",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean useProxy = false;
   @ConfigDef(
      type = Type.MODEL,
      required = true,
      label = "Job Type",
      group = "APPLICATION",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(JobTypeChooserValues.class)
   public JobType jobType;
   @ConfigDef(
      type = Type.NUMBER,
      required = true,
      label = "Job ID",
      group = "APPLICATION",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public long jobId;
   @ConfigDef(
      type = Type.LIST,
      required = false,
      label = "Parameters",
      group = "APPLICATION",
      dependsOn = "jobType",
      triggeredByValue = {"JAR"},
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, VaultEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public List jarParams;
   @ConfigDef(
      type = Type.MAP,
      required = false,
      label = "Parameters",
      group = "APPLICATION",
      dependsOn = "jobType",
      triggeredByValue = {"NOTEBOOK"},
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, VaultEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public Map<String, String> notebookParams;
   private ELEval elEval;
   private ELVars elVars;

   public List init(Stage.Context context, String prefix) {
      List issues = new ArrayList();
      this.elVars = context.createELVars();
      Iterator var4;
      if (this.jobType == JobType.JAR) {
         this.elEval = context.createELEval("jarParams");
         var4 = this.jarParams.iterator();

         while(var4.hasNext()) {
            String arg = (String)var4.next();

            try {
               context.parseEL(arg);
            } catch (ELEvalException var8) {
               issues.add(context.createConfigIssue("APPLICATION", prefix + "jarParams", var8.getErrorCode(), var8.getParams()));
            }
         }
      } else {
         this.elEval = context.createELEval("notebookParams");
         var4 = this.notebookParams.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry arg = (Map.Entry)var4.next();

            try {
               context.parseEL((String)arg.getKey());
               context.parseEL((String)arg.getValue());
            } catch (ELEvalException var7) {
               issues.add(context.createConfigIssue("APPLICATION", prefix + "notebookParams", var7.getErrorCode(), var7.getParams()));
            }
         }
      }

      this.tlsConfigBean.init(context, "HTTP", prefix + "tlsConfigBean.", issues);
      return issues;
   }

   List evaluateJarELs(Record record) throws ELEvalException {
      RecordEL.setRecordInContext(this.elVars, record);
      List evaluatedArgs = new ArrayList(this.jarParams.size());
      Iterator var3 = this.jarParams.iterator();

      while(var3.hasNext()) {
         String arg = (String)var3.next();
         evaluatedArgs.add((String)this.elEval.eval(this.elVars, arg, String.class));
      }

      return evaluatedArgs;
   }

   Map evaluateNotebookELs(Record record) throws ELEvalException {
      RecordEL.setRecordInContext(this.elVars, record);
      Map evaluatedArgs = new HashMap(this.notebookParams.size());
      Iterator var3 = this.notebookParams.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry arg = (Map.Entry)var3.next();
         evaluatedArgs.put((String)this.elEval.eval(this.elVars, (String)arg.getKey(), String.class), (String)this.elEval.eval(this.elVars, (String)arg.getValue(), String.class));
      }

      return evaluatedArgs;
   }
}
