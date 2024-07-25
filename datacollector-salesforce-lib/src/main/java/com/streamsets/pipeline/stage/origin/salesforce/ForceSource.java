package com.streamsets.pipeline.stage.origin.salesforce;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sforce.async.AsyncApiException;
import com.sforce.async.BulkConnection;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.soap.partner.QueryResult;
import com.sforce.soap.partner.sobject.SObject;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.sforce.ws.bind.XmlObject;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.salesforce.BulkRecordCreator;
import com.streamsets.pipeline.lib.salesforce.ChangeDataCaptureRecordCreator;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceBulkReader;
import com.streamsets.pipeline.lib.salesforce.ForceCollector;
import com.streamsets.pipeline.lib.salesforce.ForceConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceRecordCreator;
import com.streamsets.pipeline.lib.salesforce.ForceRepeatQuery;
import com.streamsets.pipeline.lib.salesforce.ForceSessionConsumer;
import com.streamsets.pipeline.lib.salesforce.ForceSessionRenewer;
import com.streamsets.pipeline.lib.salesforce.ForceSourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceStage;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.LegacyForceInputConfigBean;
import com.streamsets.pipeline.lib.salesforce.PlatformEventRecordCreator;
import com.streamsets.pipeline.lib.salesforce.PushTopicRecordCreator;
import com.streamsets.pipeline.lib.salesforce.ReplayOption;
import com.streamsets.pipeline.lib.salesforce.SoapRecordCreator;
import com.streamsets.pipeline.lib.salesforce.SobjectRecordCreator;
import com.streamsets.pipeline.lib.salesforce.SubscriptionType;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.cometd.bayeux.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soql.SOQLParser;

public class ForceSource extends BaseSource implements ForceStage, ForceSessionConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(ForceSource.class);
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   private static final String REPLAY_ID = "replayId";
   private static final String AUTHENTICATION_INVALID = "401::Authentication invalid";
   private static final String META = "/meta";
   private static final String META_HANDSHAKE = "/meta/handshake";
   private static final String META_CONNECT = "/meta/connect";
   private static final String CONF_PREFIX = "conf";
   private static final String COUNT = "count";
   private static final BigDecimal MAX_OFFSET_INT = new BigDecimal(Integer.MAX_VALUE);
   private static final String NONE = "none";
   private static final String RECONNECT = "reconnect";
   private static final int RETRY_MAX_ATTEMPTS = 3;
   private static final Duration RETRY_WAIT_DURATION;
   private final ForceSourceConfigBean conf;
   private PartnerConnection partnerConnection;
   private BulkConnection bulkConnection;
   private String sobjectType;
   private QueryResult queryResult;
   private int recordIndex;
   private long lastQueryCompletedTime = 0L;
   private BlockingQueue messageQueue;
   private ForceStreamConsumer forceConsumer;
   private ForceRecordCreator recordCreator;
   private boolean queryComplete = false;
   private boolean noRecordsCreated = true;
   private boolean eventFired = false;
   private AtomicBoolean destroyed = new AtomicBoolean(false);
   private ForceBulkReader bulkReader;
   private static final String datePattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ";
   private long noMoreDataRecordCount = 0L;

   public ForceSource(ForceSourceConfigBean conf) {
      this.conf = conf;
   }

   public BulkConnection getBulkConnection() {
      return this.bulkConnection;
   }

   public ForceRecordCreator getRecordCreator() {
      return this.recordCreator;
   }

   public LegacyForceInputConfigBean getConfig() {
      return this.conf;
   }

   protected List init() {
      List issues = super.init();
      Optional var10000 = Optional.ofNullable(this.conf.init(this.getContext(), "conf"));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      if (!this.conf.subscribeToStreaming && !this.conf.queryExistingData) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.queryExistingData", Errors.FORCE_00, new Object[]{"You must query existing data, subscribe for notifications, or both!"}));
      }

      if (this.conf.queryExistingData && this.conf.subscriptionType == SubscriptionType.PLATFORM_EVENT) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.queryExistingData", Errors.FORCE_00, new Object[]{"You cannot both query existing data and subscribe to a Platform Event!"}));
      }

      if (this.conf.queryExistingData) {
         if (this.conf.bulkConfig.usePKChunking) {
            this.conf.offsetColumn = "Id";
         }

         if (!this.conf.disableValidation) {
            try {
               SOQLParser.StatementContext statementContext = ForceUtils.getStatementContext(this.conf.soqlQuery);
               SOQLParser.ConditionExpressionsContext conditionExpressions = statementContext.conditionExpressions();
               SOQLParser.FieldOrderByListContext fieldOrderByList = statementContext.fieldOrderByList();
               String sobject = statementContext.objectList().getText().toLowerCase();
               if (this.conf.bulkConfig.usePKChunking) {
                  if (fieldOrderByList != null) {
                     issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "forceConfig.soqlQuery", Errors.FORCE_31, new Object[0]));
                  }

                  if (conditionExpressions != null && this.checkConditionExpressions(conditionExpressions, sobject, "Id")) {
                     issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "forceConfig.soqlQuery", Errors.FORCE_32, new Object[0]));
                  }

                  if (this.conf.repeatQuery == ForceRepeatQuery.INCREMENTAL) {
                     issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "forceConfig.repeatQuery", Errors.FORCE_33, new Object[0]));
                  }
               } else if (conditionExpressions == null || !this.checkConditionExpressions(conditionExpressions, sobject, this.conf.offsetColumn) || fieldOrderByList == null || !this.checkFieldOrderByList(fieldOrderByList, sobject, this.conf.offsetColumn)) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "forceConfig.soqlQuery", Errors.FORCE_07, new Object[]{this.conf.offsetColumn}));
               }
            } catch (ParseCancellationException var8) {
               LOG.error(Errors.FORCE_27.getMessage(), this.conf.soqlQuery, var8);
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "forceConfig.soqlQuery", Errors.FORCE_27, new Object[]{this.conf.soqlQuery, var8}));
            }
         }
      }

      if (!this.conf.disableValidation && StringUtils.isEmpty(this.conf.initialOffset)) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.initialOffset", Errors.FORCE_00, new Object[]{"You must configure an Initial Offset"}));
      }

      if (!this.conf.disableValidation && StringUtils.isEmpty(this.conf.offsetColumn)) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.queryExistingData", Errors.FORCE_00, new Object[]{"You must configure an Offset Column"}));
      }

      String var10 = this.conf.connection.apiVersion;
      Objects.requireNonNull(this.conf.connection);
      if (!var10.matches("\\d+\\.?\\d+\\.?\\d+")) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.conf, new ForceSessionRenewer(this));
            this.partnerConnection = new PartnerConnection(partnerConfig);
            if (this.conf.connection.mutualAuth.useMutualAuth) {
               ForceUtils.setupMutualAuth(partnerConfig, this.conf.connection.mutualAuth);
            }

            this.bulkConnection = ForceUtils.getBulkConnection(partnerConfig, this.conf);
            LOG.info("Successfully authenticated as {}", this.conf.connection.username);
            if (this.conf.queryExistingData) {
               this.sobjectType = ForceUtils.getSobjectTypeFromQuery(this.conf.soqlQuery);
               LOG.info("Found sobject type {}", this.sobjectType);
               if (this.sobjectType == null) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "forceConfig.soqlQuery", Errors.FORCE_00, new Object[]{"Badly formed SOQL Query: " + this.conf.soqlQuery}));
               }
            }
         } catch (AsyncApiException | StageException | URISyntaxException | ConnectionException var7) {
            LOG.error("Error connecting", var7);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.authEndpoint", Errors.FORCE_00, new Object[]{ForceUtils.getExceptionCode(var7) + ", " + ForceUtils.getExceptionMessage(var7)}));
         }
      }

      if (issues.isEmpty() && this.conf.subscribeToStreaming) {
         if (this.conf.subscriptionType == SubscriptionType.PUSH_TOPIC) {
            this.setObjectTypeFromQuery(issues);
         } else if (this.conf.subscriptionType == SubscriptionType.PLATFORM_EVENT) {
            this.sobjectType = this.conf.platformEvent;
         }

         this.messageQueue = new ArrayBlockingQueue(2 * this.conf.basicConfig.maxBatchSize);
      }

      if (issues.isEmpty()) {
         this.recordCreator = this.buildRecordCreator();

         try {
            this.recordCreator.init();
         } catch (StageException var6) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(null, null, Errors.FORCE_34, new Object[]{var6}));
         }

         if (this.conf.queryExistingData && this.conf.useBulkAPI) {
            this.bulkReader = new ForceBulkReader(this);
         }
      }

      this.queryComplete = false;
      this.noRecordsCreated = true;
      this.eventFired = false;
      return issues;
   }

   private void setObjectTypeFromQuery(List issues) {
      String query = "SELECT Id, Query FROM PushTopic WHERE Name = '" + this.conf.pushTopic + "'";

      try {
         QueryResult qr = this.partnerConnection.query(query);
         if (qr.getSize() != 1) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SUBSCRIBE.name(), "forceConfig.pushTopic", Errors.FORCE_00, new Object[]{"Can't find Push Topic '" + this.conf.pushTopic + "'"}));
         } else if (null == this.sobjectType) {
            String soqlQuery = (String)qr.getRecords()[0].getField("Query");

            try {
               this.sobjectType = ForceUtils.getSobjectTypeFromQuery(soqlQuery);
               LOG.info("Found sobject type {}", this.sobjectType);
            } catch (StageException var6) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SUBSCRIBE.name(), "forceConfig.pushTopic", Errors.FORCE_00, new Object[]{"Badly formed SOQL Query: " + soqlQuery}));
            }
         }
      } catch (ConnectionException var7) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.authEndpoint", Errors.FORCE_00, new Object[]{var7}));
      }

   }

   private boolean checkFieldOrderByList(SOQLParser.FieldOrderByListContext fieldOrderByList, String objectName, String fieldName) {
      String objectFieldName = objectName + "." + fieldName;
      String orderByField = fieldOrderByList.fieldOrderByElement(0).fieldElement().getText();
      return orderByField.equalsIgnoreCase(fieldName) || orderByField.equalsIgnoreCase(objectFieldName);
   }

   private boolean checkConditionExpressions(SOQLParser.ConditionExpressionsContext conditionExpressions, String objectName, String fieldName) {
      String objectFieldName = objectName + "." + fieldName;
      Iterator var5 = conditionExpressions.conditionExpression().iterator();

      SOQLParser.ConditionExpressionContext ce;
      do {
         if (!var5.hasNext()) {
            return false;
         }

         ce = (SOQLParser.ConditionExpressionContext)var5.next();
         if (ce.conditionExpressions() != null && this.checkConditionExpressions(ce.conditionExpressions(), objectName, fieldName)) {
            return true;
         }
      } while(ce.fieldExpression() == null);

      String conditionField = ce.fieldExpression().fieldElement().getText();
      return conditionField.equalsIgnoreCase(fieldName) || conditionField.equalsIgnoreCase(objectFieldName);
   }

   private ForceRecordCreator buildRecordCreator() {
      if (this.conf.queryExistingData) {
         return (ForceRecordCreator)(this.conf.useBulkAPI ? new BulkRecordCreator(this.getContext(), this.conf, this.sobjectType) : new SoapRecordCreator(this.getContext(), this.conf, this.sobjectType));
      } else {
         if (this.conf.subscribeToStreaming) {
            switch (this.conf.subscriptionType) {
               case PUSH_TOPIC:
                  return new PushTopicRecordCreator((Source.Context)this.getContext(), this.conf, this.sobjectType);
               case PLATFORM_EVENT:
                  return new PlatformEventRecordCreator(this.getContext(), this.conf, this.conf.platformEvent);
               case CDC:
                  return new ChangeDataCaptureRecordCreator(this.getContext(), this.conf);
            }
         }

         return null;
      }
   }

   public void destroy() {
      this.destroyed.set(true);
      if (this.bulkReader != null) {
         this.bulkReader.destroy();
      }

      if (this.forceConsumer != null) {
         try {
            this.forceConsumer.stop();
            this.forceConsumer = null;
         } catch (Exception var2) {
            LOG.error("Exception while stopping ForceStreamConsumer.", var2);
         }

         if (!this.messageQueue.isEmpty()) {
            LOG.error("Queue still had {} entities at shutdown.", this.messageQueue.size());
         } else {
            LOG.info("Queue was empty at shutdown. No data lost.");
         }
      }

      if (this.recordCreator != null) {
         this.recordCreator.destroy();
      }

      super.destroy();
   }

   public String prepareQuery(String query, String offset) throws StageException {
      SobjectRecordCreator sobjectRecordCreator = (SobjectRecordCreator)this.recordCreator;
      String expandedQuery = sobjectRecordCreator.prepareQuery(query, this.partnerConnection);
      String id = offset.substring(offset.indexOf(58) + 1);
      return offset == null ? expandedQuery : expandedQuery.replaceAll("\\$\\{offset\\}", id);
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      String nextSourceOffset = null;
      LOG.debug("lastSourceOffset: {}", lastSourceOffset);
      int batchSize = Math.min(this.conf.basicConfig.maxBatchSize, maxBatchSize);
      if (this.conf.queryExistingData && (null == lastSourceOffset || !lastSourceOffset.startsWith("eventId:"))) {
         if (this.conf.queryExistingData) {
            if (!this.queryInProgress()) {
               long now = System.currentTimeMillis();
               long delay = Math.max(0L, this.lastQueryCompletedTime + 1000L * this.conf.queryInterval - now);
               if (delay > 0L) {
                  LOG.debug("{}ms remaining until next fetch.", delay);
                  ThreadUtil.sleep(Math.min(delay, 1000L));
                  return lastSourceOffset;
               }
            }

            if (this.conf.useBulkAPI) {
               nextSourceOffset = this.bulkProduce(lastSourceOffset, batchSize, batchMaker);
            } else {
               nextSourceOffset = this.soapProduce(lastSourceOffset, batchSize, batchMaker);
            }
         } else if (this.conf.subscribeToStreaming) {
            nextSourceOffset = "eventId:-1";
         }
      } else {
         if (!this.conf.subscribeToStreaming) {
            return null;
         }

         nextSourceOffset = this.streamingProduce(lastSourceOffset, batchSize, batchMaker);
      }

      if (this.queryComplete && !this.eventFired && (this.conf.repeatQuery == ForceRepeatQuery.NO_REPEAT || this.noRecordsCreated)) {
         NoMoreDataEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("record-count", this.noMoreDataRecordCount).createAndSend();
         this.noMoreDataRecordCount = 0L;
         this.eventFired = true;
      }

      LOG.debug("nextSourceOffset: {}", nextSourceOffset);
      return nextSourceOffset;
   }

   private boolean queryInProgress() {
      return this.conf.useBulkAPI && this.bulkReader.queryInProgress() || !this.conf.useBulkAPI && this.queryResult != null;
   }

   private static Object getIgnoreCase(Map map, String offsetColumn) {
      Iterator var2 = map.entrySet().iterator();

      Map.Entry entry;
      do {
         if (!var2.hasNext()) {
            return null;
         }

         entry = (Map.Entry)var2.next();
      } while(!((String)entry.getKey()).equalsIgnoreCase(offsetColumn));

      return ((Field)entry.getValue()).getValue();
   }

   private String bulkProduce(String lastSourceOffset, int maxBatchSize, final BatchMaker batchMaker) throws StageException {
      String nextSourceOffset = null == lastSourceOffset ? "recordId:" + this.conf.initialOffset : lastSourceOffset;
      return this.bulkReader.produce(nextSourceOffset, maxBatchSize, new ForceCollector() {
         public void init() {
            ForceSource.this.noRecordsCreated = true;
            ForceSource.this.queryComplete = false;
         }

         public String addRecord(LinkedHashMap fields, int numRecords) {
            ForceSource.this.noRecordsCreated = false;
            ForceSource.this.eventFired = false;
            Object newRawOffset = ForceSource.getIgnoreCase(fields, ForceSource.this.conf.offsetColumn);
            if (newRawOffset == null) {
               throw new StageException(Errors.FORCE_22, new Object[]{ForceSource.this.conf.offsetColumn});
            } else {
               String newOffset;
               if (newRawOffset instanceof Date) {
                  newOffset = (new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).format((Date)newRawOffset);
               } else {
                  newOffset = newRawOffset.toString();
               }

               String sourceId = StringUtils.substring(ForceSource.this.conf.soqlQuery.replaceAll("[\n\r]", " "), 0, 100) + "::rowCount:" + ForceSource.this.recordIndex + (StringUtils.isEmpty(ForceSource.this.conf.offsetColumn) ? "" : ":" + newOffset);
               batchMaker.addRecord(ForceSource.this.recordCreator.createRecord(sourceId, fields), new String[0]);
               ForceSource.this.noMoreDataRecordCount++;
               ForceSource.this.recordIndex++;
               return ((SobjectRecordCreator)ForceSource.this.recordCreator).fixOffset(ForceSource.this.conf.offsetColumn, newOffset);
            }
         }

         public String prepareQuery(String offset) {
            return ForceSource.this.prepareQuery(ForceSource.this.conf.soqlQuery, offset);
         }

         public boolean isDestroyed() {
            return ForceSource.this.destroyed.get();
         }

         public boolean isPreview() {
            return ((Source.Context)ForceSource.this.getContext()).isPreview();
         }

         public void queryCompleted() {
            ForceSource.this.lastQueryCompletedTime = System.currentTimeMillis();
            ForceSource.LOG.info("Query completed at: {}", ForceSource.this.lastQueryCompletedTime);
            ForceSource.this.queryComplete = true;
            ForceSource.this.recordIndex = 0;
         }

         public boolean subscribeToStreaming() {
            return ForceSource.this.conf.subscribeToStreaming;
         }

         public ForceRepeatQuery repeatQuery() {
            return ForceSource.this.conf.repeatQuery;
         }

         public String initialOffset() {
            return ForceSource.this.conf.initialOffset;
         }
      });
   }

   private static XmlObject getChildIgnoreCase(SObject record, String name) {
      XmlObject item = null;
      Iterator iter = record.getChildren();

      while(iter.hasNext()) {
         XmlObject child = (XmlObject)iter.next();
         if (child.getName().getLocalPart().equalsIgnoreCase(name)) {
            item = child;
            break;
         }
      }

      return item;
   }

   private String soapProduce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      String nextSourceOffset = null == lastSourceOffset ? "recordId:" + this.conf.initialOffset : lastSourceOffset;
      if (this.queryResult == null) {
         try {
            String preparedQuery = this.prepareQuery(this.conf.soqlQuery, nextSourceOffset);
            LOG.info("preparedQuery: {}", preparedQuery);
            this.queryResult = this.conf.queryAll ? this.partnerConnection.queryAll(preparedQuery) : this.partnerConnection.query(preparedQuery);
            this.recordIndex = 0;
            this.noRecordsCreated = true;
            this.queryComplete = false;
         } catch (ConnectionException var14) {
            throw new StageException(Errors.FORCE_08, new Object[]{ForceUtils.getExceptionCode(var14), var14});
         }
      }

      SObject[] records = this.queryResult.getRecords();
      LOG.info("Retrieved {} records", records.length);
      if (this.recordCreator.isCountQuery()) {
         Record rec = ((Source.Context)this.getContext()).createRecord(this.conf.soqlQuery);
         LinkedHashMap map = new LinkedHashMap();
         map.put("count", Field.create(Type.INTEGER, this.queryResult.getSize()));
         rec.set(Field.createListMap(map));
         rec.getHeader().setAttribute("salesforce.sobjectType", this.sobjectType);
         this.noRecordsCreated = false;
         this.eventFired = false;
         batchMaker.addRecord(rec, new String[0]);
      } else {
         for(int endIndex = Math.min(this.recordIndex + maxBatchSize, records.length); this.recordIndex < endIndex; ++this.recordIndex) {
            SObject record = records[this.recordIndex];
            String offsetColumn = (String)StringUtils.defaultIfEmpty(this.conf.offsetColumn, "Id");
            XmlObject offsetField = getChildIgnoreCase(record, offsetColumn);
            String offset;
            if (offsetField != null && offsetField.getValue() != null) {
               offset = ((SobjectRecordCreator)this.recordCreator).fixOffset(offsetColumn, offsetField.getValue().toString());
               nextSourceOffset = "recordId:" + offset;
            } else {
               if (!this.conf.disableValidation) {
                  throw new StageException(Errors.FORCE_22, new Object[]{offsetColumn});
               }

               offset = String.valueOf(this.recordIndex);
            }

            String sourceId = StringUtils.substring(this.conf.soqlQuery.replaceAll("[\n\r]", " "), 0, 100) + "::rowCount:" + this.recordIndex + (StringUtils.isEmpty(this.conf.offsetColumn) ? "" : ":" + offset);
            Record rec = this.recordCreator.createRecord(sourceId, record);
            this.noRecordsCreated = false;
            this.eventFired = false;
            ++this.noMoreDataRecordCount;
            batchMaker.addRecord(rec, new String[0]);
         }
      }

      if (this.recordIndex == records.length) {
         try {
            if (this.queryResult.isDone()) {
               this.queryResult = null;
               this.lastQueryCompletedTime = System.currentTimeMillis();
               LOG.info("Query completed at: {}", this.lastQueryCompletedTime);
               this.queryComplete = true;
               if (this.conf.subscribeToStreaming) {
                  nextSourceOffset = "eventId:-1";
               } else if (this.conf.repeatQuery == ForceRepeatQuery.FULL) {
                  nextSourceOffset = "recordId:" + this.conf.initialOffset;
               } else if (this.conf.repeatQuery == ForceRepeatQuery.NO_REPEAT) {
                  nextSourceOffset = null;
               }
            } else {
               this.queryResult = this.partnerConnection.queryMore(this.queryResult.getQueryLocator());
               this.recordIndex = 0;
            }
         } catch (ConnectionException var13) {
            throw new StageException(Errors.FORCE_08, new Object[]{ForceUtils.getExceptionCode(var13), var13});
         }
      }

      return nextSourceOffset;
   }

   private void processMetaMessage(Message message, String nextSourceOffset) throws StageException {
      if (message.getChannel().startsWith("/meta/connect") && "none".equals(MapUtils.getString(message.getAdvice(), "reconnect"))) {
         this.forceConsumer.restart();
      } else if (message.getChannel().startsWith("/meta/handshake") && message.isSuccessful()) {
         try {
            this.forceConsumer.subscribeForNotifications(nextSourceOffset);
         } catch (InterruptedException var6) {
            LOG.error(Errors.FORCE_10.getMessage(), var6);
            throw new StageException(Errors.FORCE_10, new Object[]{var6.getMessage(), var6});
         }
      } else if (!message.isSuccessful()) {
         String error = (String)message.get("error");
         if (error == null) {
            error = message.get("failure").toString();
         }

         LOG.info("Bayeux error message: {}", error);
         if (!"401::Authentication invalid".equals(error)) {
            Exception exception = (Exception)message.get("exception");
            LOG.info("Bayeux exception:", exception);
            throw new StageException(Errors.FORCE_09, new Object[]{error, exception});
         }

         LOG.info("Reconnecting after {}", "401::Authentication invalid");

         try {
            this.forceConsumer.stop();
         } catch (Exception var5) {
            LOG.info("Exception stopping consumer", var5);
         }

         this.forceConsumer = null;
      }

   }

   private String processDataMessage(Message message, BatchMaker batchMaker) throws IOException, StageException {
      String msgJson = message.getJSON();
      LOG.info("Processing message: {}", msgJson);
      Object json = OBJECT_MAPPER.readValue(msgJson, Object.class);
      Map jsonMap = (Map)json;
      Map data = (Map)jsonMap.get("data");
      Map event = (Map)data.get("event");
      Map sobject = (Map)data.get("sobject");
      String sourceId = this.conf.subscriptionType == SubscriptionType.PUSH_TOPIC ? event.get("createdDate") + "::" + sobject.get("Id") : event.get("replayId").toString();
      Record rec = this.recordCreator.createRecord(sourceId, Pair.of(this.partnerConnection, data));
      batchMaker.addRecord(rec, new String[0]);
      return "eventId:" + event.get("replayId").toString();
   }

   private String streamingProduce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      String nextSourceOffset;
      if (((Source.Context)this.getContext()).isPreview()) {
         nextSourceOffset = "eventId:-2";
      } else if (null == lastSourceOffset) {
         if ((this.conf.subscriptionType == SubscriptionType.PLATFORM_EVENT || this.conf.subscriptionType == SubscriptionType.CDC) && this.conf.replayOption == ReplayOption.ALL_EVENTS) {
            nextSourceOffset = "eventId:-2";
         } else {
            nextSourceOffset = "eventId:-1";
         }
      } else {
         nextSourceOffset = lastSourceOffset;
      }

      switch (this.conf.subscriptionType) {
         case PUSH_TOPIC:
            if (!(this.recordCreator instanceof PushTopicRecordCreator)) {
               this.recordCreator = new PushTopicRecordCreator((SobjectRecordCreator)this.recordCreator);
               this.recordCreator.init();
            }
            break;
         case CDC:
            if (!(this.recordCreator instanceof ChangeDataCaptureRecordCreator)) {
               this.recordCreator = new ChangeDataCaptureRecordCreator(this.getContext(), this.conf);
               this.recordCreator.init();
            }
      }

      if (this.recordCreator instanceof SobjectRecordCreator) {
         SobjectRecordCreator sobjectRecordCreator = (SobjectRecordCreator)this.recordCreator;
         if (!StringUtils.isEmpty(this.sobjectType) && !sobjectRecordCreator.metadataCacheExists()) {
            sobjectRecordCreator.buildMetadataCache(this.partnerConnection);
         }
      }

      if (this.forceConsumer == null) {
         RetryConfig config = RetryConfig.custom().maxAttempts(3).waitDuration(RETRY_WAIT_DURATION).build();
         Retry retry = Retry.of("retry", config);
         Runnable retryWrapper = Retry.decorateRunnable(retry, () -> {
            try {
               this.partnerConnection.getUserInfo();
            } catch (ConnectionException var2) {
               LOG.error("Exception getting user info", var2);
               throw new StageException(Errors.FORCE_19, new Object[]{ForceUtils.getExceptionMessage(var2), var2});
            }
         });
         retryWrapper.run();
         this.forceConsumer = new ForceStreamConsumer(this.messageQueue, this.partnerConnection, this.conf);
         this.forceConsumer.start();
      }

      if (((Source.Context)this.getContext()).isPreview()) {
         ThreadUtil.sleep(1000L);
      }

      if (this.messageQueue.isEmpty()) {
         if (!((Source.Context)this.getContext()).isPreview()) {
            ThreadUtil.sleep(1000L);
         }

         return nextSourceOffset;
      } else {
         boolean done = false;

         while(true) {
            while(!done) {
               List messages = new ArrayList(maxBatchSize);
               this.messageQueue.drainTo(messages, maxBatchSize);
               Iterator var14 = messages.iterator();

               while(var14.hasNext()) {
                  Message message = (Message)var14.next();

                  try {
                     if (message.getChannel().startsWith("/meta")) {
                        this.processMetaMessage(message, nextSourceOffset);
                     } else {
                        nextSourceOffset = this.processDataMessage(message, batchMaker);
                        done = true;
                     }
                  } catch (IOException var10) {
                     throw new StageException(Errors.FORCE_02, new Object[]{var10});
                  }
               }

               if (!done && ((Source.Context)this.getContext()).isPreview()) {
                  if (!ThreadUtil.sleep(1000L)) {
                     done = true;
                  }
               } else {
                  done = true;
               }
            }

            return nextSourceOffset;
         }
      }
   }

   public void setPartnerConnection(PartnerConnection partnerConnection) {
      this.partnerConnection = partnerConnection;
   }

   public ForceConfigBean getForceConfig() {
      return this.conf;
   }

   static {
      RETRY_WAIT_DURATION = Duration.of(1L, ChronoUnit.SECONDS);
   }
}
