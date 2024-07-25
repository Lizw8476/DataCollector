package com.streamsets.pipeline.stage.processor.bulk2lookup;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.salesforce.Bulk2Collector;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion.SOQLHelper;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2LookupProcessorEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.LookupAnswer;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2LookupProcessorCollector implements Bulk2Collector {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2LookupProcessorCollector.class);
   private final Bulk2LookupConfigBean configuration;
   private final Processor.Context context;
   private final Bulk2LookupProcessorEnvironment environment;
   private final LookupAnswer answer = new LookupAnswer();
   private final List rows = new ArrayList();

   public Bulk2LookupProcessorCollector(Bulk2LookupConfigBean configuration, Processor.Context context, Bulk2LookupProcessorEnvironment environment) {
      this.configuration = configuration;
      this.context = context;
      this.environment = environment;
   }

   public void init() {
   }

   public boolean isPreview() {
      return false;
   }

   public BatchContext startBatch() {
      this.rows.clear();
      return null;
   }

   public String addRecord(BatchMaker batchMaker, Map fields) {
      this.rows.add(fields);
      return "*";
   }

   public void endBatch(BatchContext batchContext) {
      this.answer.getRows().addAll(this.rows);
      this.rows.clear();
   }

   public boolean isDestroyed() {
      return this.environment.getDestroyed().get();
   }

   public boolean incrementalMode() {
      return false;
   }

   public String initialOffset() {
      return null;
   }

   public String prepareQuery(@NotNull String offset) {
      return null;
   }

   public String prepareQuery(@NotNull Record record) {
      ELVars elVars = this.context.createELVars();
      RecordEL.setRecordInContext(elVars, record);
      TimeNowEL.setTimeNowInContext(elVars, new Date());
      String statement = (String)this.environment.getQueryEval().eval(elVars, this.configuration.soqlQuery, String.class);
      String query = SOQLHelper.prepareQuery(statement, this.configuration, this.context, this.environment);
      LOG.debug("Prepared query from original query << {} >> and evaluated query << {} >> is << {} >>", new Object[]{this.configuration.soqlQuery, statement, query});
      return SOQLHelper.normalizeQuery(query);
   }

   public String prepareOffsetQuery(@NotNull String offset) {
      return null;
   }

   public String preparePartitionQuery(@NotNull String initialOffset, String finalOffset, boolean ignoreInitialOffset) {
      return null;
   }

   public LookupAnswer getAnswer() {
      return this.answer;
   }
}
