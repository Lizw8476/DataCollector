package com.streamsets.pipeline.stage.destination.datalake.writer;

import com.microsoft.azure.datalake.store.ADLException;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.destination.datalake.DataLakeTarget;
import com.streamsets.pipeline.stage.destination.datalake.Errors;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeWriterThread implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeTarget.class);
   private static final int MAX_RETRY = 3;
   private String tmpFilePath;
   private List records;
   private DataLakeGeneratorManager generatorManager;
   private final long threadId;

   public DataLakeWriterThread(DataLakeGeneratorManager generatorManager, String tmpFilePath, List records) {
      this.generatorManager = generatorManager;
      this.tmpFilePath = tmpFilePath;
      this.records = records;
      this.threadId = Thread.currentThread().getId();
   }

   private int flush(List records, List errorRecords, int numErrorRecords) {
      try {
         this.handleError(() -> {
            this.generatorManager.flush(this.tmpFilePath);
         });
      } catch (StageException | IOException var7) {
         Exception ex = var7;
         if (!(var7 instanceof ADLException)) {
            LOG.debug(Errors.ADLS_03.getMessage(), new Object[]{this.tmpFilePath, var7.toString(), var7});
         }

         for(Iterator var5 = records.iterator(); var5.hasNext(); ++numErrorRecords) {
            Record record = (Record)var5.next();
            errorRecords.add(new OnRecordErrorException(record, Errors.ADLS_03, new Object[]{ex.toString()}));
         }
      }

      return numErrorRecords;
   }

   public List call() {
      int numErrorRecords = 0;
      LOG.debug("Thread {} starts to write {} records to {}", new Object[]{this.threadId, this.records.size(), this.tmpFilePath});
      List errorRecords = new ArrayList();
      List currentRecordList = new ArrayList();
      Iterator var4 = this.records.iterator();

      while(var4.hasNext()) {
         Record record = (Record)var4.next();
         if (this.generatorManager.shouldRoll(record, this.tmpFilePath)) {
            try {
               this.flush(currentRecordList, errorRecords, numErrorRecords);
               this.handleError(() -> {
                  this.generatorManager.close(this.tmpFilePath);
               });
            } catch (StageException | IOException var11) {
               if (!(var11 instanceof ADLException)) {
                  LOG.debug(Errors.ADLS_13.getMessage(), new Object[]{this.tmpFilePath, var11.toString(), var11});
               }

               errorRecords.add(new OnRecordErrorException(record, Errors.ADLS_13, new Object[]{var11.toString()}));
               ++numErrorRecords;
            } finally {
               currentRecordList.clear();
            }
         }

         try {
            this.handleError(() -> {
               this.generatorManager.write(this.tmpFilePath, record);
            });
            currentRecordList.add(record);
         } catch (StageException | IOException var13) {
            if (!(var13 instanceof ADLException)) {
               LOG.debug(Errors.ADLS_03.getMessage(), new Object[]{this.tmpFilePath, var13.toString(), var13});
            }

            errorRecords.add(new OnRecordErrorException(record, Errors.ADLS_03, new Object[]{var13.toString()}));
            ++numErrorRecords;
         }
      }

      this.flush(currentRecordList, errorRecords, numErrorRecords);
      LOG.debug("Thread {} ends to write {} out of {} records to {}", new Object[]{this.threadId, this.records.size() - numErrorRecords, this.records.size(), this.tmpFilePath});
      return errorRecords;
   }

   private void handleError(RetryFunctionHandler retryFunctionHandler) throws IOException, StageException {
      int retry = 0;

      while(retry < 3) {
         try {
            ++retry;
            retryFunctionHandler.run();
            return;
         } catch (ADLException var7) {
            int httpResponseCode = var7.httpResponseCode;
            LOG.debug(Errors.ADLS_14.getMessage(), new Object[]{var7.requestId, var7.httpResponseCode, var7.httpResponseMessage, var7.remoteExceptionMessage, var7.remoteExceptionName, var7.remoteExceptionJavaClassName, var7});
            if (httpResponseCode != 401 && httpResponseCode != 400) {
               throw var7;
            }

            try {
               this.generatorManager.updateToken();
               LOG.debug("Thread {} obtained a renewed access token", this.threadId);
            } catch (IOException var6) {
               LOG.error("Thread {} obtained a renewed access token failed retrying..", this.threadId);
            }
         }
      }

   }

   private interface RetryFunctionHandler {
      void run() throws IOException, StageException;
   }
}
