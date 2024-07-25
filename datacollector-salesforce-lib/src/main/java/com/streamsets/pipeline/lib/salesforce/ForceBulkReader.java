package com.streamsets.pipeline.lib.salesforce;

import com.sforce.async.AsyncApiException;
import com.sforce.async.BatchInfo;
import com.sforce.async.BatchInfoList;
import com.sforce.async.BatchStateEnum;
import com.sforce.async.BulkConnection;
import com.sforce.async.ContentType;
import com.sforce.async.JobInfo;
import com.sforce.async.OperationEnum;
import com.sforce.async.QueryResultList;
import com.streamsets.pipeline.api.StageException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.events.XMLEvent;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceBulkReader {
   private static final Logger LOG = LoggerFactory.getLogger(ForceBulkReader.class);
   private static final String SFORCE_ENABLE_PKCHUNKING = "Sforce-Enable-PKChunking";
   private static final String CHUNK_SIZE = "chunkSize";
   private static final String START_ROW = "startRow";
   private static final String RECORDS = "records";
   private BatchInfo batch;
   private JobInfo job;
   private QueryResultList queryResultList;
   private int resultIndex;
   private XMLEventReader xmlEventReader;
   private Set processedBatches;
   private BatchInfoList batchList;
   private XMLInputFactory xmlInputFactory = XMLInputFactory.newFactory();
   private final ForceStage stage;

   public ForceBulkReader(ForceStage stage) {
      this.stage = stage;
      this.xmlInputFactory.setProperty("javax.xml.stream.isCoalescing", true);
      this.xmlInputFactory.setProperty("javax.xml.stream.isSupportingExternalEntities", false);
      this.xmlInputFactory.setProperty("javax.xml.stream.supportDTD", false);
   }

   public String produce(String nextSourceOffset, int maxBatchSize, ForceCollector collector) throws StageException {
      BulkConnection bulkConnection = this.stage.getBulkConnection();
      String resultId;
      if (this.job == null) {
         try {
            collector.init();
            resultId = collector.prepareQuery(nextSourceOffset);
            LOG.info("SOQL Query is: {}", resultId);
            if (collector.isDestroyed()) {
               throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
            }

            this.createJob(((SobjectRecordCreator)this.stage.getRecordCreator()).sobjectType, bulkConnection);
            LOG.info("Created Bulk API job {}", this.job.getId());
            if (collector.isDestroyed()) {
               throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
            }

            BatchInfo batch;
            try {
               batch = bulkConnection.createBatchFromStream(this.job, new ByteArrayInputStream(resultId.getBytes(StandardCharsets.UTF_8)));
            } catch (AsyncApiException var19) {
               ForceUtils.renewSession(bulkConnection, var19);
               batch = bulkConnection.createBatchFromStream(this.job, new ByteArrayInputStream(resultId.getBytes(StandardCharsets.UTF_8)));
            }

            LOG.info("Created Bulk API batch {}", batch.getId());
            this.processedBatches = new HashSet();
         } catch (AsyncApiException var20) {
            throw new StageException(Errors.FORCE_01, new Object[]{var20});
         }
      }

      while(this.queryResultList == null) {
         if (collector.isDestroyed()) {
            throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         try {
            try {
               this.batchList = bulkConnection.getBatchInfoList(this.job.getId());
            } catch (AsyncApiException var18) {
               ForceUtils.renewSession(bulkConnection, var18);
               this.batchList = bulkConnection.getBatchInfoList(this.job.getId());
            }

            BatchInfo[] var22 = this.batchList.getBatchInfo();
            int var24 = var22.length;

            for(int var7 = 0; var7 < var24; ++var7) {
               BatchInfo batchInfo = var22[var7];
               if (batchInfo.getState() == BatchStateEnum.Failed) {
                  LOG.error("Batch {} failed: {}", batchInfo.getId(), batchInfo.getStateMessage());
                  throw new StageException(Errors.FORCE_03, new Object[]{batchInfo.getStateMessage()});
               }

               if (!this.processedBatches.contains(batchInfo.getId())) {
                  if (batchInfo.getState() == BatchStateEnum.NotProcessed) {
                     LOG.info("Batch {} not processed", batchInfo.getId());
                     this.processedBatches.add(batchInfo.getId());
                  } else if (batchInfo.getState() == BatchStateEnum.Completed) {
                     LOG.info("Batch {} completed", batchInfo.getId());
                     this.batch = batchInfo;

                     try {
                        this.queryResultList = bulkConnection.getQueryResultList(this.job.getId(), this.batch.getId());
                     } catch (AsyncApiException var17) {
                        ForceUtils.renewSession(bulkConnection, var17);
                        this.queryResultList = bulkConnection.getQueryResultList(this.job.getId(), this.batch.getId());
                     }

                     LOG.info("Query results: {}", this.queryResultList.getResult());
                     this.resultIndex = 0;
                     break;
                  }
               }
            }

            if (this.queryResultList == null) {
               try {
                  LOG.info("Waiting {} milliseconds for job {}", 2000, this.job.getId());
                  Thread.sleep(2000L);
               } catch (InterruptedException var16) {
                  LOG.debug("Interrupted while sleeping");
                  Thread.currentThread().interrupt();
               }

               if (!collector.isPreview()) {
                  LOG.info("Job {} in progress", this.job.getId());
                  return nextSourceOffset;
               }
            }
         } catch (AsyncApiException var21) {
            throw new StageException(Errors.FORCE_02, new Object[]{var21});
         }
      }

      if (this.xmlEventReader == null && this.queryResultList != null) {
         resultId = this.queryResultList.getResult()[this.resultIndex];
         ++this.resultIndex;

         try {
            try {
               this.xmlEventReader = this.xmlInputFactory.createXMLEventReader(bulkConnection.getQueryResultStream(this.job.getId(), this.batch.getId(), resultId));
            } catch (AsyncApiException var13) {
               ForceUtils.renewSession(bulkConnection, var13);
               this.xmlEventReader = this.xmlInputFactory.createXMLEventReader(bulkConnection.getQueryResultStream(this.job.getId(), this.batch.getId(), resultId));
            }
         } catch (AsyncApiException var14) {
            throw new StageException(Errors.FORCE_05, new Object[]{var14});
         } catch (XMLStreamException var15) {
            throw new StageException(Errors.FORCE_36, new Object[]{var15});
         }
      }

      if (this.xmlEventReader != null) {
         int numRecords = 0;

         while(this.xmlEventReader.hasNext() && numRecords < maxBatchSize) {
            try {
               XMLEvent event = this.xmlEventReader.nextEvent();
               if (event.isStartElement() && event.asStartElement().getName().getLocalPart().equals("records")) {
                  String offset = collector.addRecord(((BulkRecordCreator)this.stage.getRecordCreator()).getFields(this.xmlEventReader), numRecords);
                  nextSourceOffset = "recordId:" + offset;
                  ++numRecords;
               }
            } catch (XMLStreamException var12) {
               throw new StageException(Errors.FORCE_37, new Object[]{var12});
            }
         }

         if (!this.xmlEventReader.hasNext()) {
            this.xmlEventReader = null;
            if (this.resultIndex == this.queryResultList.getResult().length) {
               this.processedBatches.add(this.batch.getId());
               this.queryResultList = null;
               this.batch = null;
               if (this.processedBatches.size() == this.batchList.getBatchInfo().length) {
                  try {
                     try {
                        bulkConnection.closeJob(this.job.getId());
                     } catch (AsyncApiException var10) {
                        ForceUtils.renewSession(bulkConnection, var10);
                        bulkConnection.closeJob(this.job.getId());
                     }

                     collector.queryCompleted();
                  } catch (AsyncApiException var11) {
                     LOG.error("Error closing job: ", var11);
                  }

                  LOG.info("Partial batch of {} records", numRecords);
                  this.job = null;
                  if (collector.subscribeToStreaming()) {
                     nextSourceOffset = "eventId:-1";
                  } else if (collector.repeatQuery() == ForceRepeatQuery.FULL) {
                     nextSourceOffset = "recordId:" + collector.initialOffset();
                  } else if (collector.repeatQuery() == ForceRepeatQuery.NO_REPEAT) {
                     nextSourceOffset = null;
                  }
               }
            }
         }

         LOG.info("Full batch of {} records", numRecords);
      }

      return nextSourceOffset;
   }

   public boolean queryInProgress() {
      return this.job != null;
   }

   private JobInfo createJob(String sobjectType, BulkConnection connection) throws AsyncApiException {
      BulkConnection bulkConnection = this.stage.getBulkConnection();
      LegacyForceInputConfigBean conf = this.stage.getConfig();
      this.job = new JobInfo();
      this.job.setObject(sobjectType);
      this.job.setOperation(conf.queryAll && !conf.bulkConfig.usePKChunking ? OperationEnum.queryAll : OperationEnum.query);
      this.job.setContentType(ContentType.XML);
      if (conf.bulkConfig.usePKChunking) {
         String headerValue = "chunkSize=" + conf.bulkConfig.chunkSize;
         if (!StringUtils.isEmpty(conf.bulkConfig.startId)) {
            headerValue = headerValue + "; startRow=" + conf.bulkConfig.startId;
         }

         connection.addHeader("Sforce-Enable-PKChunking", headerValue);
      }

      try {
         this.job = connection.createJob(this.job);
      } catch (AsyncApiException var6) {
         ForceUtils.renewSession(bulkConnection, var6);
         this.job = connection.createJob(this.job);
      }

      return this.job;
   }

   public void destroy() {
      BulkConnection bulkConnection = this.stage.getBulkConnection();
      if (this.job != null) {
         try {
            try {
               bulkConnection.abortJob(this.job.getId());
            } catch (AsyncApiException var3) {
               ForceUtils.renewSession(bulkConnection, var3);
               bulkConnection.abortJob(this.job.getId());
            }

            this.job = null;
         } catch (AsyncApiException var4) {
            LOG.error("Exception while aborting job", var4);
         }
      }

      this.job = null;
   }
}
