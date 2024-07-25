package com.streamsets.pipeline.stage.origin.mongodb.oplog;

import com.google.common.base.Joiner;
import com.mongodb.CursorType;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.model.Filters;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import com.streamsets.pipeline.stage.common.mongodb.Groups;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBUtil;
import com.streamsets.pipeline.stage.origin.mongodb.AbstractMongoDBSource;
import com.streamsets.pipeline.stage.origin.mongodb.MongoSourceConfigBean;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.bson.BsonTimestamp;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBOplogSource extends AbstractMongoDBSource {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBOplogSource.class);
   private static final String OPLOG_COLLECTION_PREFIX = "oplog.";
   private static final Joiner COMMA_JOINER = Joiner.on(",");
   private static final String OFFSET_SEPARATOR = "::";
   static final String TIMESTAMP_FIELD = "ts";
   static final String OP_TYPE_FIELD = "op";
   static final String OP_FIELD = "o";
   static final String NS_FIELD = "ns";
   static final String OP_LONG_HASH_FIELD = "h";
   static final String VERSION_FIELD = "v";
   static final List MANDATORY_FIELDS_IN_RECORD = Arrays.asList("ts", "ns", "op", "o", "h", "v");
   private final MongoDBOplogSourceConfigBean mongoDBOplogSourceConfigBean;
   private int lastOffsetTsSeconds;
   private int lastOffsetTsOrdinal;
   private boolean checkBatchSize = true;

   public MongoDBOplogSource(MongoSourceConfigBean configBean, MongoDBOplogSourceConfigBean mongoDBOplogSourceConfigBean) {
      super(configBean);
      this.mongoDBOplogSourceConfigBean = mongoDBOplogSourceConfigBean;
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.extraInit(this.getContext(), issues);
      }

      if (issues.isEmpty()) {
         this.lastOffsetTsSeconds = this.mongoDBOplogSourceConfigBean.initialTs;
         this.lastOffsetTsOrdinal = this.mongoDBOplogSourceConfigBean.initialOrdinal;
      }

      return issues;
   }

   void extraInit(Stage.Context context, List issues) {
      if (!this.configBean.mongoConfig.collection.startsWith("oplog.")) {
         issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.collection", Errors.MONGODB_33, new Object[]{this.configBean.mongoConfig.collection}));
      }

      this.mongoDBOplogSourceConfigBean.init(context, issues);
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int batchSize = Math.min(maxBatchSize, this.configBean.batchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.configBean.batchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.MONGODB_43, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      long batchWaitTime = System.currentTimeMillis() + this.configBean.maxBatchWaitTime * 1000L;
      int numOfRecordsProduced = 0;
      this.initStateIfNeeded(lastSourceOffset, batchSize);

      while(numOfRecordsProduced < batchSize) {
         try {
            Record record = this.getOplogRecord();
            if (record != null) {
               batchMaker.addRecord(record, new String[0]);
               ++numOfRecordsProduced;
            } else if (this.breakOrWaitIfNeeded(batchWaitTime - System.currentTimeMillis())) {
               break;
            }
         } catch (MongoException | IllegalArgumentException | IOException var9) {
            LOG.error("Error while getting Oplog Record", var9);
            this.errorRecordHandler.onError(Errors.MONGODB_10, new Object[]{var9.toString(), var9});
         }
      }

      return this.createOffset();
   }

   private boolean breakOrWaitIfNeeded(long remainingWaitTime) {
      if (remainingWaitTime > 0L) {
         ThreadUtil.sleep(remainingWaitTime);
         return false;
      } else {
         return true;
      }
   }

   private boolean shouldInitOffset(String lastOffset) {
      return !StringUtils.isEmpty(lastOffset);
   }

   private void initStateIfNeeded(String lastOffset, int batchSize) {
      if (this.shouldInitOffset(lastOffset)) {
         String[] offsetSplit = lastOffset.split("::");
         if (offsetSplit.length != 2) {
            throw new IllegalArgumentException(new StageException(Errors.MONGODB_31, new Object[]{lastOffset, "Does not confirm to offset notation"}));
         }

         try {
            this.lastOffsetTsSeconds = Integer.parseInt(offsetSplit[0]);
            this.lastOffsetTsOrdinal = Integer.parseInt(offsetSplit[1]);
         } catch (NumberFormatException var5) {
            throw new IllegalArgumentException(new StageException(Errors.MONGODB_31, new Object[]{lastOffset, var5}));
         }
      }

      if (this.cursor == null) {
         this.prepareCursor(this.lastOffsetTsSeconds, this.lastOffsetTsOrdinal, this.mongoDBOplogSourceConfigBean.filterOplogOpTypes, batchSize);
      }

   }

   private void prepareCursor(int timestampSeconds, int ordinal, List filterOplogTypes, int batchSize) {
      LOG.debug("Getting new cursor with offset - TimeStampInSeconds:'{}', Ordinal : '{}' and Batch Size : '{}'", new Object[]{timestampSeconds, ordinal, batchSize});
      FindIterable mongoCursorIterable = this.mongoCollection.find().cursorType(CursorType.Tailable).batchSize(batchSize);
      List andFilters = new ArrayList();
      if (timestampSeconds > 0 && ordinal >= 0) {
         andFilters.add(Filters.gt("ts", new BsonTimestamp(timestampSeconds, ordinal)));
      }

      if (!filterOplogTypes.isEmpty()) {
         List oplogOptypeFilters = new ArrayList();
         Set oplogOpTypesSet = new HashSet();
         Iterator var9 = filterOplogTypes.iterator();

         while(var9.hasNext()) {
            OplogOpType filterOplogopType = (OplogOpType)var9.next();
            if (oplogOpTypesSet.add(filterOplogopType)) {
               oplogOptypeFilters.add(Filters.eq("op", filterOplogopType.getOp()));
            }
         }

         andFilters.add(Filters.or(oplogOptypeFilters));
      }

      if (!andFilters.isEmpty()) {
         mongoCursorIterable = mongoCursorIterable.filter(Filters.and(andFilters));
      }

      this.cursor = mongoCursorIterable.iterator();
   }

   private void validateOpLogDocument(Document document) throws IOException {
      List missingFields = new ArrayList();
      Iterator var3 = MANDATORY_FIELDS_IN_RECORD.iterator();

      while(var3.hasNext()) {
         String mandatoryField = (String)var3.next();
         if (!document.containsKey(mandatoryField)) {
            missingFields.add(mandatoryField);
         }
      }

      if (!missingFields.isEmpty()) {
         throw new IllegalArgumentException(new StageException(Errors.MONGODB_30, new Object[]{COMMA_JOINER.join(missingFields)}));
      }
   }

   private String createOffset() {
      return this.lastOffsetTsSeconds != -1 && this.lastOffsetTsOrdinal != -1 ? this.lastOffsetTsSeconds + "::" + this.lastOffsetTsOrdinal : "";
   }

   static void populateGenericOperationTypeInHeader(Record record, String opType) {
      OplogOpType oplogOpType = OplogOpType.getOplogTypeFromOpString(opType);
      if (oplogOpType == null) {
         throw new IllegalArgumentException(Utils.format("Unsupported Op Log Op type : {}", new Object[]{opType}));
      } else {
         byte operationType;
         switch (oplogOpType) {
            case INSERT:
               operationType = 1;
               break;
            case UPDATE:
               operationType = 3;
               break;
            case DELETE:
               operationType = 2;
               break;
            case CMD:
            case DB:
            case NOOP:
               operationType = 5;
               break;
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported Op Log Op type : {}", new Object[]{opType}));
         }

         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(operationType));
      }
   }

   private Record getOplogRecord() throws IOException {
      Document doc = (Document)this.cursor.tryNext();
      if (doc != null) {
         this.validateOpLogDocument(doc);
         BsonTimestamp timestamp = (BsonTimestamp)doc.get("ts");
         this.lastOffsetTsSeconds = timestamp.getTime();
         this.lastOffsetTsOrdinal = timestamp.getInc();
         Long opId = doc.getLong("h");
         Record record = ((Source.Context)this.getContext()).createRecord(MongoDBUtil.getSourceRecordId(this.configBean.mongoConfig.connection.connectionString, this.configBean.mongoConfig.database, this.configBean.mongoConfig.collection, opId + "::" + this.createOffset()));
         String ns = doc.getString("ns");
         String opType = doc.getString("op");
         record.getHeader().setAttribute("ns", ns);
         record.getHeader().setAttribute("op", opType);
         populateGenericOperationTypeInHeader(record, opType);
         record.set(Field.create(MongoDBUtil.createFieldFromDocument(doc)));
         return record;
      } else {
         LOG.trace("Document from Cursor is null, No More Records");
         return null;
      }
   }
}
