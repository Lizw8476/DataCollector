package com.streamsets.pipeline.stage.kinetica;

import com.gpudb.BulkInserter;
import com.gpudb.Type;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.kinetica.util.KineticaRecordUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KineticaTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(KineticaTarget.class);
   private final KineticaConfigBean conf;
   private ErrorRecordHandler errorRecordHandler;
   private Type type = null;
   private BulkInserter bulkInserter = null;

   KineticaTarget(KineticaConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      Target.Context context = (Target.Context)this.getContext();
      this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      if (issues.size() == 0) {
         KineticaHelper kineticaHelper = new KineticaHelper(this.conf, context, issues);
         this.type = kineticaHelper.getType();
         this.bulkInserter = kineticaHelper.getBulkInserter();
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      List records = new ArrayList();
      Iterator var10000 = batch.getRecords();
      Objects.requireNonNull(records);
      var10000.forEachRemaining(records::add);
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();

         try {
            this.write(record);
         } catch (Exception var7) {
            switch (((Target.Context)this.getContext()).getOnErrorRecord()) {
               case DISCARD:
                  break;
               case TO_ERROR:
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KINETICA_03, new Object[]{var7}));
                  break;
               case STOP_PIPELINE:
                  this.errorRecordHandler.onError(records, new StageException(Errors.KINETICA_03, new Object[]{var7}));
                  break;
               default:
                  throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{((Target.Context)this.getContext()).getOnErrorRecord(), var7}));
            }
         }
      }

      try {
         this.bulkInserter.flush();
      } catch (BulkInserter.InsertException var6) {
         LOG.error(var6.getMessage(), var6);
         this.errorRecordHandler.onError(records, new StageException(Errors.KINETICA_04, new Object[]{var6}));
      }

   }

   private void write(Record record) throws StageException {
      com.gpudb.Record kineticaRecord = KineticaRecordUtils.createKineticaRecordFromStreamsetsRecord(record, this.type);
      if (kineticaRecord != null) {
         try {
            this.bulkInserter.insert(kineticaRecord);
         } catch (BulkInserter.InsertException var4) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KINETICA_03, new Object[]{var4}));
         }
      }

   }
}
