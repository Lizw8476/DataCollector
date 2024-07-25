package com.streamsets.pipeline.stage.origin.bulkapiv2;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Bulk2Collector;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion.SOQLHelper;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2SourceEnvironment;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2SourceCollector implements Bulk2Collector {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2SourceCollector.class);
   private final Bulk2SourceConfigBean configuration;
   private final PushSource.Context context;
   private final Bulk2SourceEnvironment environment;

   public Bulk2SourceCollector(Bulk2SourceConfigBean configuration, PushSource.Context context, Bulk2SourceEnvironment environment) {
      this.configuration = configuration;
      this.context = context;
      this.environment = environment;
   }

   public void init() {
   }

   public boolean isPreview() {
      return this.context.isPreview();
   }

   public BatchContext startBatch() {
      return this.context.startBatch();
   }

   public String addRecord(BatchMaker batchMaker, Map fields) {
      Object rawOffset = SOQLHelper.getFieldIgnoreCase(fields, this.configuration.offsetColumn);
      if (rawOffset == null) {
         throw new StageException(Errors.FORCE_22, new Object[]{this.configuration.offsetColumn});
      } else {
         String bakedOffset = rawOffset instanceof Date ? (new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).format((Date)rawOffset) : rawOffset.toString();
         String sourceId = String.format("o: %s - pk: %s - ts: %d", this.environment.getSobjectType(), bakedOffset, System.nanoTime());
         batchMaker.addRecord(this.environment.getRecordCreator().createRecord(sourceId, fields), new String[0]);
         return this.environment.getRecordCreator().fixOffset(this.configuration.offsetColumn, bakedOffset);
      }
   }

   public void endBatch(BatchContext batchContext) {
      this.context.processBatch(batchContext);
   }

   public boolean isDestroyed() {
      return this.environment.getDestroyed().get();
   }

   public boolean incrementalMode() {
      return this.configuration.incrementalMode;
   }

   public String initialOffset() {
      return this.configuration.initialOffset;
   }

   public String prepareQuery(@NotNull String offset) {
      return SOQLHelper.prepareQuery(this.configuration.soqlQuery, offset, this.environment.getRecordCreator(), this.environment.getPartnerConnection());
   }

   public String prepareQuery(@NotNull Record record) {
      return null;
   }

   public String prepareOffsetQuery(@NotNull String offset) {
      return SOQLHelper.prepareOffsetQuery(this.configuration.soqlQuery, this.configuration.offsetColumn, offset, this.environment.getRecordCreator(), this.environment.getPartnerConnection());
   }

   public String preparePartitionQuery(@NotNull String initialOffset, String finalOffset, boolean ignoreInitialOffset) {
      return SOQLHelper.preparePartitionQuery(this.configuration.soqlQuery, this.configuration.offsetColumn, initialOffset, finalOffset, ignoreInitialOffset, this.environment.getRecordCreator(), this.environment.getPartnerConnection());
   }
}
