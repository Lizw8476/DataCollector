package com.streamsets.pipeline.lib.mongodb.atlas.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasConnection;
import com.streamsets.pipeline.stage.destination.mongodb.atlas.WriteConcernChooserValues;
import com.streamsets.pipeline.stage.destination.mongodb.atlas.WriteConcernLabel;
import com.streamsets.pipeline.stage.origin.mongodb.atlas.ReadPreferenceChooserValues;
import com.streamsets.pipeline.stage.origin.mongodb.atlas.ReadPreferenceLabel;
import java.lang.reflect.Field;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ConfigGroups(MongoDBGroups.class)
public class MongoDBAtlasCoreConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasCoreConfigBean.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_MONGODB_ATLAS",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "CONNECTION",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MongoDBAtlasConnection connection;
   @ConfigDef(
      type = Type.STRING,
      label = "Database",
      defaultValue = "local",
      required = true,
      group = "MONGODB_ATLAS",
      displayPosition = 20,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayMode = DisplayMode.BASIC
   )
   public String database;
   @ConfigDef(
      type = Type.STRING,
      label = "Collection",
      required = true,
      group = "MONGODB_ATLAS",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String collection;
   @ConfigDef(
      type = Type.MODEL,
      label = "Write Concern",
      description = "MongoDB Write Concern to use",
      defaultValue = "JOURNALED",
      required = true,
      group = "MONGODB_ATLAS",
      displayPosition = 500,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(WriteConcernChooserValues.class)
   public WriteConcernLabel writeConcern;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SECONDARY_PREFERRED",
      label = "Read Preference",
      description = "Preferred server to use when reading data",
      group = "MONGODB_ATLAS",
      displayPosition = 501,
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(ReadPreferenceChooserValues.class)
   public ReadPreferenceLabel readPreference;
   @ConfigDef(
      type = Type.STRING,
      label = "Application Name",
      description = "Name sent to server and used in server logs, etc.",
      defaultValue = "StreamSets",
      required = false,
      group = "ADVANCED",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED
   )
   public String applicationName;
   @ConfigDef(
      type = Type.MODEL,
      label = "UUID Interpretation Mode",
      description = "For UUID fields, compatibility mode to use",
      defaultValue = "STANDARD",
      required = false,
      group = "ADVANCED",
      displayPosition = 35,
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(UuidRepresentationChooserValues.class)
   public UuidRepresentationLabel uuidMode;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Maximum Connections",
      description = "Maximum number of open connections allowed in the connection pool",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED
   )
   public int connectionPoolMaxConnections;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Minimum Connections",
      description = "Minimum number of open connections allowed in the connection pool",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 41,
      displayMode = DisplayMode.ADVANCED
   )
   public int connectionPoolMinConnections;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Connection Idle Time [ms]",
      description = "Maximum idle time until a connection is removed from the pool, in milliseconds",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 42,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int connectionPoolMaxConnectionIdleTime;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Connection Lifetime [ms]",
      description = "Maximum lifetime for a connection before being removed from the pool, in milliseconds",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 43,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int connectionPoolMaxConnectionLifeTime;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Connection Wait Time [ms]",
      description = "Maximum time a connection waits to connect, in milliseconds",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 44,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int connectionPoolConnectionMaxWaitTime;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Socket Connect Timeout [ms]",
      description = "Time to wait for a network socket connection, in milliseconds",
      max = 2147483647L,
      defaultValue = "",
      required = false,
      group = "ADVANCED",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int socketConnectionTimeout;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Socket Read Timeout [ms]",
      description = "Time to wait while reading an open network socket, in milliseconds",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 51,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int socketReadTimeout;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Socket Receive Buffer Size (bytes)",
      description = "Receive buffer size for the network socket, in bytes",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 52,
      displayMode = DisplayMode.ADVANCED
   )
   public int socketReceiveBuffer;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Socket Send Buffer Size (bytes)",
      description = "Send buffer size for the network socket, in bytes",
      max = 2147483647L,
      defaultValue = "",
      required = false,
      group = "ADVANCED",
      displayPosition = 53,
      displayMode = DisplayMode.ADVANCED
   )
   public int socketSendBuffer;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Heartbeat Frequency",
      description = "Frequency the driver tries to verify each server is alive, in milliseconds",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED
   )
   public int serverHeartbeatFrequency;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Min Heartbeat Frequency",
      description = "Minimum frequency the driver tries to verify each server is alive, in milliseconds",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 61,
      displayMode = DisplayMode.ADVANCED
   )
   public int serverMinHeartbeatFrequency;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Server Selection Timeout [ms]",
      description = "Time to wait for server selection, in milliseconds",
      max = 2147483647L,
      defaultValue = "",
      required = false,
      group = "ADVANCED",
      displayPosition = 62,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class}
   )
   public int clusterServerSelectionTimeout;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Local Threshold",
      description = "When choosing between multiple MongoDB Atlas servers to send a request, the client will only send to a server whose ping time is less than the fastest server ping time plus the local threshold.",
      defaultValue = "",
      max = 2147483647L,
      required = false,
      group = "ADVANCED",
      displayPosition = 63,
      displayMode = DisplayMode.ADVANCED
   )
   public int clusterLocalThreshold;
   @ConfigDef(
      type = Type.STRING,
      label = "Required Replica Set Name",
      description = "Required replica set name for the cluster",
      defaultValue = "",
      required = false,
      group = "ADVANCED",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED
   )
   public String clusterRequiredReplicaSetName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Single Mode",
      description = "Connects to the first MongoDB Atlas server in the connection string",
      group = "ADVANCED",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean isSingleMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Number Of Retries",
      defaultValue = "10",
      description = "Number of retries done for Mongo DB Atlas request failing due to connection errors",
      min = 1L,
      max = 2147483647L,
      group = "ADVANCED",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED
   )
   public int numberOfRetries;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Retry Interval (ms)",
      defaultValue = "${unit:toMilliseconds(10, second)}",
      description = "Time to wait before resubmitting a Mongo DB Atlas request",
      min = 1L,
      max = 2147483647L,
      group = "ADVANCED",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeUnitEL.class}
   )
   public int retryInterval;
   private ELVars evalVars;
   private final HashMap evaluator;
   private final HashMap containsELExpression;
   private final Pattern containsPipelineParameter;
   private final Pattern containsExpression;
   private boolean isDynamicEndpoint;

   public MongoDBAtlasCoreConfigBean() {
      this.writeConcern = WriteConcernLabel.JOURNALED;
      this.readPreference = ReadPreferenceLabel.SECONDARY_PREFERRED;
      this.uuidMode = UuidRepresentationLabel.STANDARD;
      this.connectionPoolMaxConnections = -1;
      this.connectionPoolMinConnections = -1;
      this.connectionPoolMaxConnectionIdleTime = -1;
      this.connectionPoolMaxConnectionLifeTime = -1;
      this.connectionPoolConnectionMaxWaitTime = -1;
      this.socketConnectionTimeout = -1;
      this.socketReadTimeout = -1;
      this.socketReceiveBuffer = -1;
      this.socketSendBuffer = -1;
      this.serverHeartbeatFrequency = -1;
      this.serverMinHeartbeatFrequency = -1;
      this.clusterServerSelectionTimeout = -1;
      this.clusterLocalThreshold = -1;
      this.clusterRequiredReplicaSetName = "";
      this.evaluator = new HashMap();
      this.containsELExpression = new HashMap();
      this.containsPipelineParameter = Pattern.compile("\\$\\{[a-zA-Z0-9-_]+}");
      this.containsExpression = Pattern.compile("\\$\\{[^${}:.()]+[:.${()][^}]*}");
      this.isDynamicEndpoint = false;
   }

   private void initEL(Stage.Context context) {
      if (this.evalVars == null) {
         this.evalVars = context.createELVars();
      }

   }

   public boolean hasELExpression(MongoDBAtlasParameters config) {
      return (Boolean)this.containsELExpression.get(config.toString());
   }

   public boolean hasELExpression(String config) {
      return (Boolean)this.containsELExpression.get(config);
   }

   public boolean endpointIsDynamic() {
      return this.isDynamicEndpoint;
   }

   public void resolvePipelineParameters(Stage.Context context, List issues) {
      this.initEL(context);
      this.initAndResolvePipelineParameters(context, MongoDBAtlasParameters.DATABASE, issues);
      this.initAndResolvePipelineParameters(context, MongoDBAtlasParameters.COLLECTION, issues);
      this.isDynamicEndpoint = this.hasELExpression(MongoDBAtlasParameters.DATABASE) || this.hasELExpression(MongoDBAtlasParameters.COLLECTION);
   }

   private void initAndResolvePipelineParameters(Stage.Context context, MongoDBAtlasParameters parameter, List issues) {
      String parameterName = parameter.toString();

      Field paramField;
      try {
         paramField = this.getClass().getField(parameterName);
      } catch (NoSuchFieldException var11) {
         LOG.error("Cannot evaluate non-existing configuration {}", parameter);
         return;
      }

      String parameterValue;
      try {
         parameterValue = (String)paramField.get(this);
      } catch (IllegalAccessException var10) {
         LOG.error("IllegalAccessException: Cannot get value for configuration {} using reflection", parameter);
         return;
      }

      ELUtils.validateExpression(parameterValue, context, parameter.group(), parameter.toString(), MongoDBErrors.MONGODB_50, issues);
      this.evaluator.put(parameterName, context.createELEval(parameterName));
      boolean hasExpr = this.containsExpression.matcher(parameterValue).find();
      this.containsELExpression.put(parameterName, hasExpr);
      if (!hasExpr && this.containsPipelineParameter.matcher(parameterValue).find()) {
         try {
            paramField.set(this, ((ELEval)this.evaluator.get(parameterName)).eval(this.evalVars, parameterValue, String.class));
         } catch (IllegalAccessException var9) {
            LOG.error("IllegalAccessException: Cannot set value for configuration {} using reflection", parameter);
         }
      }

   }

   public void setTimeELNow() {
      TimeNowEL.setTimeNowInContext(this.evalVars, new Date());
   }

   public String resolveELParameter(String param, String paramValue, Record rec) throws OnRecordErrorException {
      try {
         if (rec != null) {
            RecordEL.setRecordInContext(this.evalVars, rec);
         }

         String retVal;
         if (this.hasELExpression(param)) {
            retVal = (String)((ELEval)this.evaluator.get(param)).eval(this.evalVars, paramValue, String.class);
         } else {
            retVal = paramValue;
         }

         return retVal;
      } catch (ELEvalException var7) {
         String sourceId = Objects.isNull(rec) ? "<none>" : rec.getHeader().getSourceId();
         throw new OnRecordErrorException(MongoDBErrors.MONGODB_52, new Object[]{param, sourceId, var7.toString(), var7});
      }
   }
}
