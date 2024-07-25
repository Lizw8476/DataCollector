package com.streamsets.pipeline.stage.destination.influxdb;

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
import com.streamsets.pipeline.lib.connection.influxdb.InfluxConnection;
import com.streamsets.pipeline.lib.connection.influxdb.InfluxConnectionGroups;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import org.influxdb.InfluxDB;
import org.influxdb.InfluxDBException;
import org.influxdb.InfluxDBFactory;
import org.influxdb.InfluxDBIOException;
import org.influxdb.dto.Pong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "InfluxDB Connection Verifier",
   description = "Verifies connections for InfluxDB",
   upgraderDef = "upgrader/InfluxConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(InfluxConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_INFLUX",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class InfluxConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(InfluxConnectionVerifier.class);
   private static final String CONFIG_ITEM_UNKNOWN = "connection";
   private static final String CONFIG_ITEM_URL = "connection.url";
   private static final String CONFIG_ITEM_USER = "connection.username";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_INFLUX",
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
   public InfluxConnection connection;
   private InfluxDB client = null;

   protected List initConnection() {
      List issues = new ArrayList();
      this.initClient(issues);
      if (issues.isEmpty()) {
         this.verifyPing(issues);
      }

      if (issues.isEmpty()) {
         this.verifyAuth(issues);
      }

      return issues;
   }

   protected void destroyConnection() {
      if (this.client != null) {
         this.client.close();
         this.client = null;
      }

   }

   private void initClient(List issues) {
      try {
         this.client = InfluxDBFactory.connect(this.connection.url, this.connection.username.get(), this.connection.password.get());
      } catch (IllegalArgumentException var3) {
         this.addIssueFromIllegalArgument(issues, String.format("InfluxDBFactory.connect(\"%s\", \"%s\", \"***\")", this.connection.url, this.connection.username), var3);
      } catch (InfluxDBIOException var4) {
         this.addIssueFromIOException(issues, String.format("InfluxDBFactory.connect(\"%s\")", this.connection.url), var4);
      } catch (Exception var5) {
         this.addIssueFromException(issues, String.format("InfluxDBFactory.connect(\"%s\", \"%s\", \"***\")", this.connection.url, this.connection.username), var5);
      }

   }

   private void verifyPing(List issues) {
      try {
         Pong pong = this.client.ping();
         if (!pong.isGood()) {
            LOG.debug("pong from {} is not good", this.connection.url);
            this.addIssue(issues, "connection.url", Errors.INFLUX_10, "ping() failed");
         }
      } catch (InfluxDBIOException var3) {
         this.addIssueFromIOException(issues, String.format("client.ping() [url=%s]", this.connection.url), var3);
      } catch (Exception var4) {
         this.addIssueFromException(issues, String.format("client.ping() [url=%s]", this.connection.url), var4);
      }

   }

   private void verifyAuth(List issues) {
      try {
         this.client.describeDatabases();
      } catch (InfluxDBException.AuthorizationFailedException var3) {
         LOG.debug("Auth failed");
         this.addIssue(issues, "connection", Errors.INFLUX_11, "");
      } catch (Exception var4) {
         LOG.debug("Auth failed with unexpected exception", var4);
         this.addIssue(issues, "connection", Errors.INFLUX_11, var4.getMessage());
      }

   }

   private void addIssueFromException(List issues, String actionToLog, Exception ex) {
      LOG.debug("Exception in {}: {}", new Object[]{actionToLog, ex.getMessage(), ex});
      this.addIssue(issues, "connection", Errors.INFLUX_10, ex.getMessage());
   }

   private void addIssueFromIllegalArgument(List issues, String actionToLog, IllegalArgumentException ex) {
      ErrorCode errorCode = Errors.INFLUX_10;
      String configItem = "connection";
      String detail = ex.getMessage();
      if (detail.contains("username")) {
         errorCode = Errors.INFLUX_11;
         configItem = "connection.username";
         detail = "Invalid username";
      } else if (detail.toUpperCase().contains("URL")) {
         errorCode = Errors.INFLUX_10;
         detail = "Invalid url";
         configItem = "connection.url";
      }

      LOG.debug("Exception in {}: {}", new Object[]{actionToLog, ex.getMessage(), ex});
      this.addIssue(issues, configItem, errorCode, detail);
   }

   private void addIssueFromIOException(List issues, String actionToLog, InfluxDBIOException ex) {
      ErrorCode errorCode = Errors.INFLUX_10;
      String configItem = "connection";
      String detail = ex.getMessage();
      Throwable cause = ex.getCause();
      if (cause instanceof UnknownHostException) {
         configItem = "connection.url";
         detail = "Cannot find server";
      } else if (cause instanceof SocketTimeoutException) {
         configItem = "connection.url";
         detail = "Server timed out";
      }

      LOG.debug("Exception in {}: {}", new Object[]{actionToLog, ex.getMessage(), ex});
      this.addIssue(issues, configItem, errorCode, detail);
   }

   private void addIssue(List issues, String configItem, ErrorCode errorCode, String detail) {
      issues.add(((Source.Context)this.getContext()).createConfigIssue("INFLUXDB", configItem, errorCode, new Object[]{detail}));
   }
}
