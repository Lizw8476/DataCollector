package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.lib.client.Errors;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class BlobStorageTarget implements Target {
   private final BlobStorageTargetConfigBean config;
   private Target.Context context;
   private ErrorRecordHandler errorRecordHandler;
   private DataFormatGeneratorService generatorService;
   private BlobStorageAccessorTarget blobStorageAccessorTarget;

   public BlobStorageTarget(BlobStorageTargetConfigBean config) {
      this.config = config;
   }

   public void write(Batch batch) throws StageException {
      Blob blob = this.blobStorageAccessorTarget.nextBlob(this.context);

      try {
         DataGenerator dataGenerator = this.generatorService.getGenerator(blob.getOutputStream());

         try {
            long recordCount = 0L;
            Iterator iterator = batch.getRecords();

            while(true) {
               if (!iterator.hasNext()) {
                  this.generateEvents(blob, recordCount);
                  break;
               }

               recordCount += this.write((Record)iterator.next(), dataGenerator) ? 1L : 0L;
            }
         } catch (Throwable var8) {
            if (dataGenerator != null) {
               try {
                  dataGenerator.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (dataGenerator != null) {
            dataGenerator.close();
         }

      } catch (StageException var9) {
         throw var9;
      } catch (Exception var10) {
         throw new StageException(Errors.ADLS_14, new Object[]{var10.getMessage(), var10});
      }
   }

   private boolean write(Record record, DataGenerator dataGenerator) {
      boolean result = false;

      try {
         dataGenerator.write(record);
         result = true;
      } catch (OnRecordErrorException var5) {
         this.errorRecordHandler.onError(var5);
      } catch (StageException var6) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var6.getErrorCode(), var6.getParams()));
      } catch (Exception var7) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.ADLS_14, new Object[]{var7.getMessage(), var7}));
      }

      return result;
   }

   private void generateEvents(Blob blob, long recordCount) {
      EventRecord eventRecord = BlobStorageTargetEvents.createBlobWrittenEvent(this.context, blob.getContainerName(), blob.getName(), recordCount);
      this.context.toEvent(eventRecord);
   }

   public List init(Stage.Info info, Target.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      this.generatorService = (DataFormatGeneratorService)context.getService(DataFormatGeneratorService.class);
      BlobStorageAccessor blobStorageAccessor = this.config.createClientAccessor();
      blobStorageAccessor.init(context, issues);
      this.blobStorageAccessorTarget = this.config.createBlobStorageAccessorTarget(blobStorageAccessor);
      this.blobStorageAccessorTarget.init(context, issues);
      return issues;
   }

   public void destroy() {
   }
}
