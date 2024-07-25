package com.streamsets.pipeline.stage.origin.mongodb.atlas.cdc;

import com.google.common.base.Joiner;
import com.mongodb.CursorType;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.ChangeStreamIterable;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.ConversionType;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.PathMap;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import com.streamsets.pipeline.lib.mongodb.atlas.resilience.MongoDBAtlasRetryPolicy;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasClientUtils;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBUtil;
import com.streamsets.pipeline.stage.origin.mongodb.atlas.MongoDBAtlasAbstractSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.bson.BsonDocument;
import org.bson.BsonString;
import org.bson.BsonTimestamp;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasCDCSource extends MongoDBAtlasAbstractSource {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasCDCSource.class);
   private static final String OPLOG_COLLECTION_PREFIX = "oplog.";
   private static final Joiner COMMA_JOINER = Joiner.on(",");
   static final String TIMESTAMP_FIELD = "ts";
   static final String OP_TYPE_FIELD = "op";
   static final String OP_FIELD = "o";
   static final String OP_ID_FIELD = "o2";
   static final String DIFF_FIELD = "diff";
   static final String NS_FIELD = "ns";
   static final String OP_LONG_HASH_FIELD = "h";
   static final String VERSION_FIELD = "v";
   static final String UPDATE_LANG_VERSION_FIELD = "$v";
   static final String REPLACE_NAMESPACE_PATTERN = "[,+?^${}()\\[\\]]";
   static final String DATA_KEY = "_data";
   static final Version MINIMUM_VERSION_FOR_STREAM = new Version("3");
   private static final List FIELD_CHANGE_TYPES = Collections.unmodifiableList(new ArrayList() {
      private static final long serialVersionUID = -8359720241505548152L;

      {
         this.add("i");
         this.add("u");
      }
   });
   private ChangeStreamIterable stream;
   private MongoCursor streamCursor;
   static final List MANDATORY_FIELDS_IN_RECORD = Arrays.asList("ts", "ns", "op", "o");
   protected final MongoDBAtlasCDCSourceConfigBean configBean;
   private boolean useStreams = false;
   private MongoDBAtlasClientUtils atlasLookup;
   private boolean firstProduce = true;
   private MongoDBAtlasRetryPolicy retryPolicy;
   private final String eventName = "MongoDBAtlasCDC-Read";

   public MongoDBAtlasCDCSource(MongoDBAtlasCDCSourceConfigBean configBean) {
      super(configBean);
      this.configBean = configBean;
      this.retryPolicy = new MongoDBAtlasRetryPolicy("MongoDBAtlasCDC-Read", configBean.numberOfRetries, configBean.retryInterval);
   }

   protected List init() {
      this.configBean.offsetField = "ts";
      this.useStreams = this.configBean.cdcOriginType.equals(MongoDBAtlasOriginType.CHANGE_STREAM);
      List issues = super.init();
      if (issues.isEmpty()) {
         Version databaseVersion = new Version(this.atlas.getServerVersion());
         if (this.useStreams && MINIMUM_VERSION_FOR_STREAM.isGreaterOrEqualTo(String.valueOf(databaseVersion.getMajor()))) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.READ_CHANGES_FROM.group(), MongoDBAtlasParameters.READ_CHANGES_FROM.path(), MongoDBErrors.MONGODB_39, new Object[]{this.atlas.getServerVersion()}));
         }

         if (this.configBean.getFullRecordForUpdates) {
            this.atlasLookup = MongoDBAtlasClientUtils.create(this.getContext(), this.configBean).initialize(issues);
         }

         List listOfCDCOpTypes = Arrays.asList(CDCOpType.values());
         if (this.configBean.filterCDCOpTypes.isEmpty()) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.FILTER_CDC_OPERATION_TYPES.group(), MongoDBAtlasParameters.FILTER_CDC_OPERATION_TYPES.path(), MongoDBErrors.MONGODB_45, new Object[0]));
         } else {
            Iterator var4 = this.configBean.filterCDCOpTypes.iterator();

            while(var4.hasNext()) {
               CDCOpType cdcOpType = (CDCOpType)var4.next();
               if (!listOfCDCOpTypes.contains(cdcOpType)) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.FILTER_CDC_OPERATION_TYPES.group(), MongoDBAtlasParameters.FILTER_CDC_OPERATION_TYPES.path(), MongoDBErrors.MONGODB_46, new Object[]{cdcOpType.getLabel()}));
               }
            }
         }
      }

      if (issues.isEmpty() && !this.configBean.collection.startsWith("oplog.")) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.COLLECTION.group(), MongoDBAtlasParameters.COLLECTION.path(), MongoDBErrors.MONGODB_33, new Object[]{this.configBean.collection}));
      }

      if (issues.isEmpty()) {
         this.setInitialOffsetValue(issues, BsonTimestamp.class);
         this.bsonConverter.to(ConversionType.SDC_ATTRIBUTE_MAP);
      }

      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int recordsProduced = 0;
      int sdcBatchSize = this.calculateSdcBatchSize(maxBatchSize);
      int mongoBatchSize = this.calculateMongoCursorBatchSize(sdcBatchSize);
      this.reportBatchSizeTruncationError(maxBatchSize);
      this.currentOffsetToken = Objects.isNull(this.currentOffsetToken) ? "" : this.currentOffsetToken;
      this.initStateIfNeeded(lastSourceOffset, mongoBatchSize);
      this.resetBatchWaitExpiration();

      while(!this.timeExpired() && recordsProduced < sdcBatchSize && !((Source.Context)this.getContext()).isStopped()) {
         try {
            Record rec = this.getMongoRecord();
            if (rec != null) {
               batchMaker.addRecord(rec, new String[0]);
               ++recordsProduced;
            }
         } catch (IllegalArgumentException var8) {
            LOG.error("Error while getting change record", var8);
            this.errorRecordHandler.onError(MongoDBErrors.MONGODB_10, new Object[]{var8.toString(), var8});
         }
      }

      if (recordsProduced == 0 && ((Source.Context)this.getContext()).isPreview()) {
         throw new StageException(MongoDBErrors.MONGODB_54, new Object[0]);
      } else {
         LOG.debug("Exiting Produce() method with {} records", recordsProduced);
         this.firstProduce = false;
         return this.currentOffsetToken;
      }
   }

   protected void setCursorFilters(List issues) {
   }

   private boolean shouldInitOffset(String lastOffset) {
      return !StringUtils.isEmpty(lastOffset);
   }

   private void initStateIfNeeded(String lastOffset, int batchSize) {
      if (this.shouldInitOffset(lastOffset)) {
         this.currentOffsetToken = lastOffset;
         if (this.firstProduce) {
            this.initialOffset = this.getOffsetObject(lastOffset);
         }
      } else if (!this.firstProduce) {
         this.initialOffset = null;
      }

      try {
         if (this.useStreams) {
            if (this.streamCursor == null) {
               this.retryPolicy.retry(() -> {
                  this.prepareStreamCursor(this.configBean.filterCDCOpTypes, this.configBean.includeCollections);
               });
            }
         } else if (this.cursor == null) {
            this.retryPolicy.retry(() -> {
               this.prepareCursor(this.configBean.filterCDCOpTypes, this.configBean.includeCollections, batchSize);
            });
         }

      } catch (MongoSocketException | MongoTimeoutException var4) {
         throw new StageException(MongoDBErrors.MONGODB_55, new Object[]{"MongoDBAtlasCDC-Read", var4.toString(), var4});
      } catch (Exception var5) {
         throw new StageException(MongoDBErrors.MONGODB_56, new Object[]{"MongoDBAtlasCDC-Read", var5.toString(), var5});
      }
   }

   private void prepareStreamCursor(List filterOpTypes, List includeCollections) {
      long start = System.currentTimeMillis();
      List filters = new ArrayList();
      this.getOperationFilters(filters, filterOpTypes, true);
      this.getNamespaceFilters(filters, includeCollections, true);
      List pipeline = Collections.singletonList(Aggregates.match(Filters.and(filters)));
      this.stream = this.atlas.getMongoClient().watch(pipeline);
      if (Objects.nonNull(this.initialOffset)) {
         if (this.initialOffset instanceof BsonTimestamp) {
            List oplogFilters = new ArrayList();
            this.getOperationFilters(oplogFilters, filterOpTypes, false);
            this.getNamespaceFilters(oplogFilters, includeCollections, false);
            Document oldest = (Document)this.mongoCollection.find(Filters.and(oplogFilters)).projection(new Document("ts", 1)).limit(1).cursor().tryNext();
            BsonTimestamp startAt = (BsonTimestamp)this.initialOffset;
            if (oldest != null) {
               BsonTimestamp oldestTs = (BsonTimestamp)oldest.get("ts");
               if (startAt.getTime() < oldestTs.getTime()) {
                  startAt = oldestTs;
               }
            }

            this.stream.startAtOperationTime(startAt);
         } else {
            this.stream.resumeAfter(new BsonDocument("_data", (BsonString)this.initialOffset));
         }

         if (this.configBean.getFullRecordForUpdates) {
            this.stream.fullDocument(FullDocument.UPDATE_LOOKUP);
         }
      }

      this.streamCursor = this.stream.iterator();
      LOG.debug("Instantiated change stream in {} msec", System.currentTimeMillis() - start);
   }

   private void prepareCursor(List filterOpTypes, List includeCollections, int batchSize) {
      Bson externalChangesOnly = Filters.exists("fromMigrate", false);
      FindIterable mongoCursorIterable = this.mongoCollection.find(externalChangesOnly).cursorType(CursorType.Tailable).batchSize(batchSize);
      List andFilters = new ArrayList();
      if (Objects.nonNull(this.initialOffset)) {
         andFilters.add(Filters.gt("ts", this.initialOffset));
      }

      this.getOperationFilters(andFilters, filterOpTypes, false);
      this.getNamespaceFilters(andFilters, includeCollections, false);
      andFilters.add(Filters.not(Filters.regex("ns", "^config.system")));
      if (!andFilters.isEmpty()) {
         mongoCursorIterable = mongoCursorIterable.filter(Filters.and(andFilters));
      }

      this.cursor = mongoCursorIterable.iterator();
   }

   private List getNamespaceFilters(List filters, List includeCollections, boolean forStream) {
      if (!includeCollections.isEmpty()) {
         List collectionFilters = new ArrayList();
         Set collSet = new HashSet();
         Iterator it = includeCollections.iterator();
         List newItems = new ArrayList();

         while(it.hasNext()) {
            String namespace = (String)it.next();
            newItems.add(namespace.replaceAll("[,+?^${}()\\[\\]]", "\\\\$0"));
            it.remove();
         }

         includeCollections.addAll(newItems);
         List includeCollections = new ArrayList(new HashSet(includeCollections));
         String coll;
         Iterator var12;
         if (forStream) {
            var12 = includeCollections.iterator();

            while(var12.hasNext()) {
               coll = (String)var12.next();
               if (collSet.add(coll)) {
                  String[] ns = MongoDBUtil.splitNamespace(coll);
                  if (ns.length == 1) {
                     collectionFilters.add(Filters.regex("ns.db", '^' + ns[0]));
                  } else {
                     collectionFilters.add(Filters.and(new Bson[]{Filters.regex("ns.db", '^' + ns[0]), Filters.regex("ns.coll", '^' + ns[1])}));
                  }
               }
            }
         } else {
            var12 = includeCollections.iterator();

            while(var12.hasNext()) {
               coll = (String)var12.next();
               if (collSet.add(coll)) {
                  collectionFilters.add(Filters.regex("ns", '^' + coll));
               }
            }
         }

         filters.add(collectionFilters.size() == 1 ? (Bson)collectionFilters.get(0) : Filters.or(collectionFilters));
      }

      return filters;
   }

   private List getOperationFilters(List filters, List filterOpTypes, boolean forStream) {
      if (!filterOpTypes.isEmpty()) {
         List ops = (List)filterOpTypes.stream().map((type) -> {
            return forStream ? type.getStreamOp() : type.getOplogOp();
         }).collect(Collectors.toList());
         filters.add(Filters.in(forStream ? "operationType" : "op", ops));
      }

      return filters;
   }

   private void validateOpLogDocument(Document document) {
      List missingFields = new ArrayList();
      Iterator var3 = MANDATORY_FIELDS_IN_RECORD.iterator();

      while(var3.hasNext()) {
         String mandatoryField = (String)var3.next();
         if (!document.containsKey(mandatoryField)) {
            missingFields.add(mandatoryField);
         }
      }

      if (!missingFields.isEmpty()) {
         throw new IllegalArgumentException(new StageException(MongoDBErrors.MONGODB_30, new Object[]{COMMA_JOINER.join(missingFields)}));
      }
   }

   static int getSDCOperationTypeFromMongoType(String opType) {
      CDCOpType mongoOpType = CDCOpType.getTypeFromOplogOp(opType);
      if (mongoOpType == null) {
         mongoOpType = CDCOpType.getTypeFromStreamOp(opType);
      }

      if (mongoOpType == null) {
         throw new IllegalArgumentException(Utils.format("Unsupported Op Log Op type : {}", (Object[])null));
      } else {
         byte operationType;
         switch (mongoOpType) {
            case INSERT:
               operationType = 1;
               break;
            case UPDATE:
               operationType = 3;
               break;
            case DELETE:
               operationType = 2;
               break;
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported Op Log Op type : {}", new Object[]{mongoOpType}));
         }

         return operationType;
      }
   }

   private Record getMongoRecord() {
      return this.useStreams ? this.getStreamRecord() : this.getOplogRecord();
   }

   private Record getOplogRecord() {
      Document doc = (Document)this.cursor.tryNext();
      Record record = null;
      if (doc != null) {
         this.validateOpLogDocument(doc);
         this.currentOffsetToken = this.encodeNextOffset(doc);
         BsonTimestamp timestamp = (BsonTimestamp)doc.get(this.configBean.offsetField);
         record = ((Source.Context)this.getContext()).createRecord(this.generateRecordId(this.configBean.database, this.configBean.collection, String.format("%d::%d", timestamp.getTime(), timestamp.getInc())));
         String opType = doc.getString("op");
         int sdcOpType = getSDCOperationTypeFromMongoType(opType);
         Record.Header hdr = record.getHeader();
         hdr.setAttribute("sdc.operation.type", String.valueOf(sdcOpType));
         Document outRecord = null;
         Document id;
         switch (sdcOpType) {
            case 1:
               outRecord = (Document)doc.get("o");
               break;
            case 2:
            default:
               id = (Document)doc.get("o2");
               Document op = (Document)doc.get("o");
               outRecord = new Document();
               if (Objects.nonNull(id)) {
                  outRecord.putAll(id);
               }

               if (Objects.nonNull(op)) {
                  outRecord.putAll(op);
               }
               break;
            case 3:
               outRecord = this.processUpdate(doc);
         }

         doc.remove("o");
         doc.remove("o2");
         id = new Document();
         id.put("op", doc.get("op"));
         id.put(BsonAttributes.NAMESPACE.label, doc.get("ns"));
         String[] ns = MongoDBUtil.splitNamespace((String)doc.get("ns"));
         id.put(BsonAttributes.DATABASE.label, ns[0]);
         id.put(BsonAttributes.COLLECTION.label, ns.length > 1 ? ns[1] : "");
         id.put("clusterTime", doc.get("ts"));
         id = new Document("mongo", id);
         Map mdAttributes = this.bsonConverter.from(id).to(ConversionType.SDC_ATTRIBUTE_MAP).convert().asStringMap();
         Objects.requireNonNull(hdr);
         mdAttributes.forEach(hdr::setAttribute);
         record.set(this.bsonConverter.from(outRecord).to(this.destinationType).convert().asField());
      } else {
         LOG.trace("Document from Cursor is null, No More Records");
      }

      return record;
   }

   private Record getStreamRecord() {
      Document outDoc = null;
      Record record = null;
      ChangeStreamDocument changeDoc = (ChangeStreamDocument)this.streamCursor.tryNext();
      if (Objects.nonNull(changeDoc)) {
         outDoc = new Document();
         this.currentOffsetToken = this.offsetEncoder.from(changeDoc.getResumeToken()).element(new PathMap("_data")).convert().asObject().toString();
         String mongoOpType = changeDoc.getOperationType().getValue();
         int sdcOpType = getSDCOperationTypeFromMongoType(mongoOpType);
         record = ((Source.Context)this.getContext()).createRecord(this.generateRecordId(this.configBean.database, this.configBean.collection, ((BsonString)changeDoc.getResumeToken().get("_data")).getValue()));
         Record.Header hdr = record.getHeader();
         hdr.setAttribute("sdc.operation.type", String.valueOf(sdcOpType));
         Document headers = new Document();
         headers.put("op", mongoOpType);
         if (changeDoc.getNamespace() != null) {
            headers.put(BsonAttributes.NAMESPACE.label, changeDoc.getNamespace().getFullName());
            headers.put(BsonAttributes.DATABASE.label, changeDoc.getNamespace().getDatabaseName());
            headers.put(BsonAttributes.COLLECTION.label, changeDoc.getNamespace().getCollectionName());
         }

         if (changeDoc.getTxnNumber() != null) {
            headers.put("txnNumber", changeDoc.getTxnNumber().toString());
         }

         headers.put("clusterTime", changeDoc.getClusterTime());
         headers = new Document("mongo", headers);
         Map mdAttributes = this.bsonConverter.from(headers).to(ConversionType.SDC_ATTRIBUTE_MAP).convert().asStringMap();
         Objects.requireNonNull(hdr);
         mdAttributes.forEach(hdr::setAttribute);
         switch (sdcOpType) {
            case 1:
               outDoc.putAll((Document)changeDoc.getFullDocument());
               break;
            case 2:
               outDoc.putAll(changeDoc.getDocumentKey());
               break;
            case 3:
               if (changeDoc.getFullDocument() == null) {
                  if (changeDoc.getUpdateDescription() != null && changeDoc.getUpdateDescription().getUpdatedFields() != null) {
                     if (this.configBean.getFullRecordForUpdates) {
                        this.atlasLookup.switchMongoDatabase(changeDoc.getNamespace().getDatabaseName());
                        this.atlasLookup.switchMongoCollection(changeDoc.getNamespace().getCollectionName());
                        BsonDocument changeId = changeDoc.getDocumentKey();
                        Bson filter = Filters.eq((String)changeId.keySet().toArray()[0], changeId.values().toArray()[0]);
                        FindIterable result = this.atlasLookup.getMongoCollection().find(filter);
                        outDoc.putAll((Map)result.first());
                     } else {
                        outDoc.putAll(changeDoc.getDocumentKey());
                        outDoc.putAll(changeDoc.getUpdateDescription().getUpdatedFields());
                     }
                  }
               } else {
                  outDoc.putAll((Document)changeDoc.getFullDocument());
               }
               break;
            default:
               outDoc = (Document)changeDoc.getFullDocument();
         }

         record.set(this.bsonConverter.from(outDoc).to(this.destinationType).convert().asField());
      }

      return record;
   }

   private Document processUpdate(Document doc) {
      Document outRecord = null;
      Document recordId = (Document)doc.get("o2");
      if (this.configBean.getFullRecordForUpdates) {
         String[] splitNamespace = MongoDBUtil.splitNamespace((String)doc.get("ns"));
         if (splitNamespace.length == 1) {
            LOG.warn("Unable to retrieve full record as namespace {} not contain the collection", doc.get("ns"));
            outRecord = doc;
         } else {
            outRecord = this.getFullRecordForUpdate(splitNamespace[0], splitNamespace[1], recordId);
         }
      } else {
         int version = (Integer)((Document)doc.get("o")).get("$v");
         switch (version) {
            case 1:
               outRecord = this.processUpdateV1(doc, recordId);
               break;
            case 2:
               outRecord = this.processUpdateV2(doc, recordId);
               break;
            default:
               outRecord = (Document)doc.get("o");
         }
      }

      return outRecord;
   }

   private Document processUpdateV1(Document doc, Document recordId) {
      Document updateDoc = new Document();
      if (Objects.nonNull(recordId)) {
         updateDoc.putAll(recordId);
      }

      Document diff = (Document)((Document)doc.get("o")).get("$set");
      if (diff instanceof Map) {
         updateDoc.putAll(diff);
      }

      return updateDoc;
   }

   private Document processUpdateV2(Document doc, Document recordId) {
      Document updateDoc = new Document();
      Document diff = (Document)((Document)doc.get("o")).get("diff");
      if (Objects.nonNull(diff)) {
         if (Objects.nonNull(recordId)) {
            updateDoc.putAll(recordId);
         }

         FIELD_CHANGE_TYPES.forEach((op) -> {
            Document changes = (Document)diff.get(op);
            if (Objects.nonNull(changes)) {
               updateDoc.putAll(changes);
            }

         });
      }

      return updateDoc;
   }

   private Document getFullRecordForUpdate(String database, String collection, Document changeId) {
      this.atlasLookup.switchMongoDatabase(database);
      this.atlasLookup.switchMongoCollection(collection);
      Bson filter = Filters.eq((String)changeId.keySet().toArray()[0], changeId.values().toArray()[0]);
      FindIterable result = this.atlasLookup.getMongoCollection().find(filter);
      return (Document)result.first();
   }
}
