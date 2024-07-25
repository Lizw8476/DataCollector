package com.streamsets.pipeline.stage.conf.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.conf.DataLakeGen2BaseConfig;
import com.streamsets.pipeline.stage.destination.datalake.Errors;
import com.streamsets.pipeline.stage.destination.hdfs.HadoopConfigBean;
import com.streamsets.pipeline.stage.origin.datalake.gen2.DataLakeGen2SourceConfigBean;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Azure Data Lake Storage Gen2 Connection Verifier",
   description = "Verifies connection to Azure Data Lake Storage Gen2",
   upgraderDef = "upgrader/DataLakeGen2ConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AzureConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_ADLS_GEN2",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class DataLakeGen2ConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2ConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_ADLS_GEN2",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ADLSGen2Connection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      Path testPath = new Path("ss-" + UUID.randomUUID().toString());
      DataLakeGen2BaseConfig conf = new DataLakeGen2BaseConfig();
      conf.connection = this.connection;
      conf.advancedConfiguration = Arrays.asList(new HadoopConfigBean("sample.config", "ok"));
      DataLakeGen2SourceConfigBean sourceConf = new DataLakeGen2SourceConfigBean();
      sourceConf.dataLakeConfig = conf;
      sourceConf.init(this.getContext(), issues);
      if (issues.isEmpty()) {
         try {
            URL endpoint = new URL("https://" + conf.connection.accountFQDN.get());
            HttpURLConnection urlConnection = (HttpURLConnection)endpoint.openConnection();
            urlConnection.connect();
         } catch (Exception var8) {
            LOG.debug(Errors.ADLS_02.getMessage(), var8.getMessage(), var8);
            issues.add(((Source.Context)this.getContext()).createConfigIssue("ADLS", "connection", Errors.ADLS_02, new Object[]{var8.toString()}));
         }
      }

      if (issues.isEmpty()) {
         try {
            FileSystem fs = sourceConf.getFileSystem();
            fs.create(testPath);
            fs.delete(testPath, true);
         } catch (Exception var7) {
            LOG.debug(Errors.ADLS_02.getMessage(), var7.getMessage(), var7);
            issues.add(((Source.Context)this.getContext()).createConfigIssue("ALDS", "connection", Errors.ADLS_02, new Object[]{var7.toString()}));
         }
      }

      return issues;
   }
}
