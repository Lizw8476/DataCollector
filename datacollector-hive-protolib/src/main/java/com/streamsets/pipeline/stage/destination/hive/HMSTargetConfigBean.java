package com.streamsets.pipeline.stage.destination.hive;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveConfigBean;
import com.streamsets.pipeline.stage.lib.hive.HiveMetastoreUtil;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.security.UserGroupInformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HMSTargetConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(HMSTargetConfigBean.class.getCanonicalName());
   private static final Joiner JOINER = Joiner.on(".");
   private static final String HIVE_CONFIG_BEAN = "hiveConfigBean";
   private static final String CONF_DIR = "confDir";
   @ConfigDefBean
   public HiveConfigBean hiveConfigBean;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Stored as Avro",
      description = "If the table is Avro, then use to include the Stored as Avro clause in the table creation SQL. When selected, the Avro schema URL will not be included in the query.",
      defaultValue = "true",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean storedAsAvro = true;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Schema Folder Location",
      description = "If specified, the data collector will use the hdfs location for serializing avro schemas. If the path does not start with '/' (relative) it will be relative to table data location in hdfs",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      defaultValue = ".schemas",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class},
      dependsOn = "storedAsAvro",
      triggeredByValue = {"false"}
   )
   public String schemaFolderLocation;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "HDFS User",
      description = "If specified, the data collector will serialize avro schemas in HDFS with specified hdfs user. The data collector user must be configured as a proxy user in HDFS.",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      dependsOn = "storedAsAvro",
      triggeredByValue = {"false"}
   )
   public String hdfsUser;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Header Attribute Expressions",
      description = "Header attributes to insert into the event output",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      defaultValue = "{}",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class}
   )
   @ListBeanModel
   public Map headerAttributeConfigs = new LinkedHashMap();
   private UserGroupInformation userUgi;
   private FileSystem fs;
   private ELEval schemaFolderELEval;
   private ELEval headerAttributeConfigsEL;
   private boolean headersEmpty;

   public FileSystem getFileSystem() {
      return this.fs;
   }

   public String getSchemaFolderLocation(Stage.Context context, Record metadataRecord) throws ELEvalException {
      ELVars vars = context.createELVars();
      RecordEL.setRecordInContext(vars, metadataRecord);
      return HiveMetastoreUtil.resolveEL(this.schemaFolderELEval, vars, this.schemaFolderLocation);
   }

   public boolean isHeadersEmpty() {
      return this.headersEmpty;
   }

   public Map getResolvedHeaders(Stage.Context context, Record metadataRecord) throws ELEvalException {
      Map resultMap = new LinkedHashMap();
      ELVars vars = context.createELVars();
      RecordEL.setRecordInContext(vars, metadataRecord);
      Iterator var5 = this.headerAttributeConfigs.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         String attributeNameExpression = (String)entry.getKey();
         String nameResult = HiveMetastoreUtil.resolveEL(this.headerAttributeConfigsEL, vars, attributeNameExpression);
         if (!nameResult.isEmpty()) {
            String attributeValueExpression = (String)entry.getValue();
            String valueResult = HiveMetastoreUtil.resolveEL(this.headerAttributeConfigsEL, vars, attributeValueExpression);
            resultMap.put(nameResult, valueResult);
         }
      }

      return resultMap;
   }

   public UserGroupInformation getHDFSUgi() {
      return this.userUgi;
   }

   public void destroy() {
      this.hiveConfigBean.destroy();
      if (!this.storedAsAvro) {
         try {
            this.getHDFSUgi().doAs(() -> {
               if (this.fs != null) {
                  this.fs.close();
               }

               return null;
            });
         } catch (Exception var2) {
            LOG.warn("Error when closing hdfs file system:", var2);
         }

      }
   }

   public void init(Stage.Context context, String prefix, List issues) {
      this.hiveConfigBean.init(context, JOINER.join(prefix, "hiveConfigBean", new Object[0]), issues);
      this.userUgi = HadoopSecurityUtil.getProxyUser(this.hdfsUser, context, this.hiveConfigBean.getUgi(), issues, Groups.HIVE.name(), JOINER.join(prefix, "hiveConfigBean", new Object[]{"hdfsUser"}));
      this.headerAttributeConfigsEL = context.createELEval("headerAttributeConfigs");
      if (!this.headerAttributeConfigs.isEmpty()) {
         this.headersEmpty = false;
         Iterator var4 = this.headerAttributeConfigs.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            String attributeNameExpression = (String)entry.getKey();
            String attributeValueExpression = (String)entry.getValue();
            ELUtils.validateExpression(attributeNameExpression, context, Groups.ADVANCED.getLabel(), "headerAttributeConfigs", Errors.HIVE_39, issues);
            ELUtils.validateExpression(attributeValueExpression, context, Groups.ADVANCED.getLabel(), "headerAttributeConfigs", Errors.HIVE_39, issues);
         }
      } else {
         this.headersEmpty = true;
      }

      this.schemaFolderELEval = context.createELEval("schemaFolderLocation");
      if (!this.storedAsAvro) {
         try {
            this.fs = (FileSystem)this.getHDFSUgi().doAs(() -> {
               return FileSystem.get(this.hiveConfigBean.getConfiguration());
            });
         } catch (Exception var8) {
            LOG.error("Error accessing HDFS", var8);
            issues.add(context.createConfigIssue(Groups.HIVE.name(), JOINER.join(prefix, "hiveConfigBean", new Object[]{"confDir"}), Errors.HIVE_01, new Object[]{var8.getMessage()}));
         }

      }
   }
}
