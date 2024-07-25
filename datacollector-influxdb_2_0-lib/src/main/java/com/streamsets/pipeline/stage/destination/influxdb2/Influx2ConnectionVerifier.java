package com.streamsets.pipeline.stage.destination.influxdb2;

import com.influxdb.LogLevel;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.InfluxDBClientFactory;
import com.influxdb.client.domain.Ready;
import com.influxdb.exceptions.InfluxException;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.connection.influxdb2.Influx2Connection;
import com.streamsets.pipeline.lib.connection.influxdb2.Influx2ConnectionGroups;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "InfluxDB 2+ Connection Verifier",
   description = "Verifies connections for InfluxDB 2+",
   upgraderDef = "upgrader/Influx2ConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(Influx2ConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_INFLUX2",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class Influx2ConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(Influx2ConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_INFLUX2",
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
   public Influx2Connection connection;
   private InfluxDBClient client;

   protected List initConnection() {
      List issues = new ArrayList();

      try {
         this.client = InfluxDBClientFactory.create(this.connection.url, this.connection.token.get().toCharArray());
         this.client.setLogLevel(LogLevel.BASIC);
         Ready ready = this.client.ready();
         if (ready == null) {
            LOG.debug("client.ready() for {} returned null", this.connection.url);
            this.addIssue(issues, "connection.url", Errors.INFLUX_09, (String)"Readiness check was unsuccessful");
         }
      } catch (InfluxException var4) {
         LOG.debug("Exception on InfluxDBClientFactory.create({}). status: {}", new Object[]{this.connection.url, var4.status(), var4});
         this.addIssue(issues, "connection.url", var4.status() != 0 ? Errors.INFLUX_08 : Errors.INFLUX_09, (Exception)var4);
      }

      if (issues.isEmpty()) {
         try {
            this.client.getBucketsApi().findBuckets();
         } catch (InfluxException var3) {
            LOG.debug("InfluxException on getBucketsApi().findBuckets(). status: {})", var3.status(), var3);
            this.addIssue(issues, "connection.token", Errors.INFLUX_07, (Exception)var3);
         }
      }

      return issues;
   }

   private void addIssue(List issues, String configItem, ErrorCode errorCode, String detail) {
      issues.add(((Source.Context)this.getContext()).createConfigIssue("INFLUXDB", configItem, errorCode, new Object[]{detail}));
   }

   private void addIssue(List issues, String configItem, ErrorCode errorCode, Exception ex) {
      issues.add(((Source.Context)this.getContext()).createConfigIssue("INFLUXDB", configItem, errorCode, new Object[]{ex.getMessage()}));
   }
}
