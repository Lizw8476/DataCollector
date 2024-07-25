package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.google.common.base.Joiner;
import com.mongodb.CursorType;
import com.mongodb.MongoException;
import com.mongodb.MongoQueryException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.ConversionType;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.PathMap;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import com.streamsets.pipeline.lib.mongodb.atlas.resilience.MongoDBAtlasRetryPolicy;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasClientUtils;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasErrorInterpreter;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.bson.BsonInvalidOperationException;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class MongoDBAtlasAbstractSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasAbstractSource.class);
   private static final int SLEEP_DURATION = 1000;
   private static final Joiner JOINER_ID = Joiner.on("::");
   private boolean usingTailableCursor;
   private CursorType cursorType;
   protected static final int MAX_MONGO_BATCH_SIZE = 10000;
   protected static final int MIN_MONGO_BATCH_SIZE = 1000;
   protected final MongoDBAtlasAbstractSourceConfigBean configBean;
   protected MongoDBAtlasClientUtils atlas;
   protected MongoClient mongoClient;
   protected Converter bsonConverter;
   protected Converter offsetEncoder;
   protected Converter offsetDecoder;
   protected ConversionType destinationType;
   protected ErrorRecordHandler errorRecordHandler;
   protected MongoCollection mongoCollection;
   protected MongoCursor cursor;
   protected boolean checkBatchSize = true;
   protected long batchWaitExpiration;
   protected Bson cursorFilters;
   protected PathMap offsetField;
   protected Object initialOffset;
   protected String currentOffsetToken;
   protected String database;
   protected String collection;
   protected String namespace;
   protected int mongoBatchSize;
   protected boolean iShouldWait;
   protected boolean reachedEndOfNonTailableCursor = false;
   protected Counter databaseCounter = new Counter();
   protected Counter collectionCounter = new Counter();
   protected Counter noMoreDataCounter = new Counter();
   protected MongoDBAtlasRetryPolicy retryPolicy;
   String eventName;

   protected MongoDBAtlasAbstractSource(MongoDBAtlasAbstractSourceConfigBean configBean) {
      this.configBean = configBean;
      this.cursor = null;
   }

   protected MongoDBAtlasAbstractSource(MongoDBAtlasAbstractSourceConfigBean configBean, String eventName, int numberOfRetries, int retryInterval) {
      this.configBean = configBean;
      this.cursor = null;
      this.eventName = eventName;
      this.retryPolicy = new MongoDBAtlasRetryPolicy(eventName, numberOfRetries, retryInterval);
   }

   protected List init() {
      List issues = super.init();
      Utils.checkNotNull(this.configBean.offsetField, "offsetField");
      this.configBean.resolvePipelineParameters(this.getContext(), issues);
      if (issues.isEmpty()) {
         this.atlas = MongoDBAtlasClientUtils.create(this.getContext(), this.configBean).initialize(issues);
      }

      if (issues.isEmpty()) {
         Utils.checkNotNull(this.atlas.getMongoDatabase(), "mongoDatabase");
         this.mongoClient = (MongoClient)Utils.checkNotNull(this.atlas.getMongoClient(), "mongoClient");
         this.mongoCollection = (MongoCollection)Utils.checkNotNull(this.atlas.getMongoCollection(), "mongoCollection");

         try {
            if (!this.atlas.databaseExists()) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.DATABASE.group(), MongoDBAtlasParameters.DATABASE.path(), MongoDBErrors.MONGODB_37, new Object[]{this.configBean.database}));
            } else if (!this.atlas.collectionExists()) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.COLLECTION.group(), MongoDBAtlasParameters.COLLECTION.path(), MongoDBErrors.MONGODB_38, new Object[]{this.configBean.collection, this.configBean.database}));
            }
         } catch (MongoException var3) {
            issues.add(MongoDBAtlasErrorInterpreter.getInterpreter().interpret(this.getContext(), this.configBean, var3).asConfigIssue());
         }
      }

      if (issues.isEmpty()) {
         this.configBean.isCapped = this.atlas.collectionIsCapped(this.configBean.collection);
      }

      if (issues.isEmpty()) {
         this.bsonConverter = Converter.getConverter().to(ConversionType.SDC_RECORD);
         this.offsetEncoder = Converter.getConverter().to(ConversionType.ENCODED_OFFSET);
         this.offsetDecoder = Converter.getConverter().to(ConversionType.DECODED_OFFSET);
         this.destinationType = this.configBean.flatten ? ConversionType.SDC_RECORD_FLAT : ConversionType.SDC_RECORD;
         this.cursorType = this.configBean.isCapped ? this.configBean.cappedCursorType.getMongoCursorType() : CursorType.NonTailable;
         this.usingTailableCursor = this.cursorType != CursorType.NonTailable;
         this.iShouldWait = this.cursorType == CursorType.Tailable;
         this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
         if (!Objects.isNull(this.configBean.offsetField)) {
            this.offsetField = new PathMap(this.configBean.offsetField);
         }

         this.database = this.mongoCollection.getNamespace().getDatabaseName();
         this.collection = this.mongoCollection.getNamespace().getCollectionName();
         this.namespace = String.join(".", this.database, this.collection);
      }

      return issues;
   }

   public void destroy() {
      if (Objects.nonNull(this.cursor)) {
         this.cursor.close();
         this.cursor = null;
      }

      if (Objects.nonNull(this.atlas)) {
         this.atlas.destroy();
         this.mongoClient = null;
      }

      super.destroy();
   }

   protected abstract void setCursorFilters(List var1);

   protected void sleep() {
      long waitTime = Math.max(0L, Math.min(this.batchWaitExpiration - System.currentTimeMillis(), 1000L));
      LOG.trace("Sleeping for: {}", waitTime);
      ThreadUtil.sleep(waitTime);
   }

   protected boolean timeExpired() {
      return System.currentTimeMillis() > this.batchWaitExpiration;
   }

   protected long resetBatchWaitExpiration() {
      this.batchWaitExpiration = System.currentTimeMillis() + this.configBean.maxBatchWaitTime * 1000L;
      return this.batchWaitExpiration;
   }

   protected int calculateSdcBatchSize(int maxBatchSize) {
      return Math.min(this.configBean.batchSize, maxBatchSize);
   }

   protected int calculateMongoCursorBatchSize(int sdcBatchSize) {
      return Math.max(Math.min(sdcBatchSize, 10000), 1000);
   }

   protected void reportBatchSizeTruncationError(int maxBatchSize) {
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.configBean.batchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(MongoDBErrors.MONGODB_43, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

   }

   protected String generateRecordId(String database, String collection, String recordOffsetValue) {
      return JOINER_ID.join(Arrays.asList(this.configBean.connection.connectionString, database, collection, recordOffsetValue));
   }

   protected Object getOffsetObject(String offsetString) {
      return this.offsetDecoder.from(offsetString).convert().asObject();
   }

   protected void setInitialOffsetValue(List issues) {
      this.initialOffset = null;
      this.openCursor(1);
      Document sampleRecord = (Document)this.cursor.tryNext();
      this.closeCursor();
      if (Objects.nonNull(sampleRecord)) {
         Object sampleOffset = this.bsonConverter.from(sampleRecord).getElement(this.offsetField);
         this.setInitialOffsetValue(issues, sampleOffset.getClass());
      }

   }

   protected void setInitialOffsetValue(List issues, Class offsetClass) {
      String offsetType = offsetClass.getName();
      String simpleOffsetType = offsetClass.getSimpleName();
      if (Objects.nonNull(this.configBean.initialOffset) && this.configBean.initialOffset.length() > 0) {
         String initialOffsetEncoded = String.join("~!%", offsetType, this.configBean.initialOffset);

         try {
            this.initialOffset = this.getOffsetObject(initialOffsetEncoded);
         } catch (Exception var7) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.INITIAL_OFFSET.group(), MongoDBAtlasParameters.INITIAL_OFFSET.path(), MongoDBErrors.MONGODB_20, new Object[]{simpleOffsetType, this.configBean.initialOffset, var7}));
         }
      }

   }

   private String getOffsetTypeFromEncodedOffset(String offset) {
      String[] offsetSplit = offset.split("~!%");
      String[] klass = offsetSplit[0].split("\\.");
      return klass[klass.length - 1];
   }

   private String getOffsetValueFromEncodedOffset(String offset) {
      String[] offsetSplit = offset.split("~!%");
      return offsetSplit.length == 2 ? offsetSplit[1] : null;
   }

   protected String encodeNextOffset(Document doc) throws StageException {
      return this.offsetEncoder.from(doc).element(this.offsetField).convert().asObject().toString();
   }

   private Record createSdcRecord(Field recAsField, String recordContext) {
      Record thisRecord = ((Source.Context)this.getContext()).createRecord(recordContext);
      thisRecord.set(recAsField);
      thisRecord.getHeader().setAttribute("mongo.database", this.database);
      thisRecord.getHeader().setAttribute("mongo.collection", this.collection);
      thisRecord.getHeader().setAttribute("mongo.namespace", this.namespace);
      return thisRecord;
   }

   protected Record getNextMongoRecord() throws MongoTimeoutException, MongoSocketException {
      Document doc = this.getNextDocumentFromCursor();
      Record thisRecord = null;
      if (Objects.nonNull(doc)) {
         try {
            Field converted = this.bsonConverter.from(doc).to(this.destinationType).convert().asField();
            if (Objects.nonNull(converted)) {
               this.currentOffsetToken = this.encodeNextOffset(doc);
               String recordContext = this.generateRecordId(this.configBean.database, this.configBean.collection, this.currentOffsetToken);
               thisRecord = this.createSdcRecord(converted, recordContext);
            }
         } catch (BsonInvalidOperationException var5) {
            this.handleRecordError(MongoDBErrors.MONGODB_11, this.configBean.offsetField, doc.toString());
         }
      }

      return thisRecord;
   }

   private void handleRecordError(ErrorCode errorMsg, Object... parms) {
      this.errorRecordHandler.onError(errorMsg, parms);
      this.noMoreDataCounter.incrementErrors();
      this.databaseCounter.incrementErrors();
      this.collectionCounter.incrementErrors();
   }

   private Document getNextDocumentFromCursor() {
      if (Objects.isNull(this.cursor)) {
         this.openCursor();
         this.resetBatchWaitExpiration();
      }

      Document doc = (Document)this.cursor.tryNext();
      if (Objects.isNull(doc)) {
         this.reachedEndOfNonTailableCursor = !this.usingTailableCursor;
      } else {
         this.reachedEndOfNonTailableCursor = false;
         this.resetBatchWaitExpiration();
      }

      return doc;
   }

   protected void openCursor() throws StageException {
      try {
         this.retryPolicy.retry(() -> {
            this.openCursor(0);
         });
      } catch (MongoSocketException | MongoTimeoutException var2) {
         throw new StageException(MongoDBErrors.MONGODB_55, new Object[]{this.eventName, var2.toString(), var2});
      } catch (Exception var3) {
         throw new StageException(MongoDBErrors.MONGODB_56, new Object[]{this.eventName, var3.toString(), var3});
      }
   }

   protected void openCursor(int limit) throws StageException {
      this.closeCursor();
      Bson filter = this.getCursorFilter();
      long start = 0L;
      if (LOG.isTraceEnabled()) {
         LOG.trace("Getting new cursor with params: {} {} {}", new Object[]{this.mongoBatchSize, this.offsetField.asDotNotation(), Objects.nonNull(filter) ? filter.toString() : "< no filters >"});
         start = System.currentTimeMillis();
      }

      FindIterable cursorBuilder;
      if (Objects.isNull(filter)) {
         cursorBuilder = this.mongoCollection.find();
      } else {
         cursorBuilder = this.mongoCollection.find(filter);
      }

      cursorBuilder = cursorBuilder.cursorType(this.cursorType).batchSize(this.mongoBatchSize);
      if (this.cursorType == CursorType.NonTailable) {
         cursorBuilder = cursorBuilder.sort(Sorts.ascending(new String[]{this.offsetField.asDotNotation()}));
      }

      if (limit > 0) {
         cursorBuilder = cursorBuilder.limit(limit);
      }

      try {
         this.cursor = cursorBuilder.noCursorTimeout(true).iterator();
      } catch (MongoQueryException var8) {
         if (!var8.getMessage().matches(".*noTimeout cursors are disallowed.*")) {
            throw var8;
         }

         this.cursor = cursorBuilder.noCursorTimeout(false).iterator();
      }

      if (LOG.isTraceEnabled()) {
         long elapsed = System.currentTimeMillis() - start;
         LOG.trace("Cursor execution and retrieval was {} ms", elapsed);
      }

   }

   private void closeCursor() {
      if (Objects.nonNull(this.cursor)) {
         this.cursor.close();
         this.cursor = null;
      }

   }

   private Bson getCursorFilter() throws StageException {
      Object offsetObject;
      if (StringUtils.isEmpty(this.currentOffsetToken)) {
         offsetObject = this.initialOffset;
      } else {
         try {
            offsetObject = this.getOffsetObject(this.currentOffsetToken);
         } catch (Exception var4) {
            throw new StageException(MongoDBErrors.MONGODB_20, new Object[]{this.getOffsetTypeFromEncodedOffset(this.currentOffsetToken), this.getOffsetValueFromEncodedOffset(this.currentOffsetToken), var4});
         }
      }

      Bson offsetFilter = Objects.nonNull(offsetObject) ? Filters.gt(this.offsetField.asDotNotation(), offsetObject) : null;
      Bson finalFilter = this.cursorFilters;
      if (Objects.isNull(finalFilter)) {
         finalFilter = offsetFilter;
      } else if (Objects.nonNull(offsetFilter)) {
         finalFilter = Filters.and(new Bson[]{finalFilter, offsetFilter});
      }

      return finalFilter;
   }

   protected class Counter {
      private long records;
      private long errors;

      public Counter() {
         this.reset();
      }

      public void reset() {
         this.resetErrors();
         this.resetRecords();
      }

      public void resetErrors() {
         this.errors = 0L;
      }

      public void resetRecords() {
         this.records = 0L;
      }

      public long errors() {
         return this.errors;
      }

      public long records() {
         return this.records;
      }

      public void increment() {
         ++this.records;
      }

      public void incrementErrors() {
         ++this.errors;
      }
   }
}
