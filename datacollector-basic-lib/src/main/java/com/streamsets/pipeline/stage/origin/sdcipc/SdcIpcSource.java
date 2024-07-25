package com.streamsets.pipeline.stage.origin.sdcipc;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SdcIpcSource extends BaseSource implements OffsetCommitter {
   private static final Logger LOG = LoggerFactory.getLogger(SdcIpcSource.class);
   private final Configs configs;
   private IpcServer ipcServer;
   private long counter;

   public SdcIpcSource(Configs configs) {
      this.configs = configs;
   }

   protected List init() {
      List issues = super.init();
      issues.addAll(this.configs.init(this.getContext()));
      if (issues.isEmpty()) {
         this.ipcServer = new IpcServer(this.getContext(), this.configs);

         try {
            this.ipcServer.start();
         } catch (Exception var4) {
            Stage.ConfigIssue issue = ((Source.Context)this.getContext()).createConfigIssue(null, null, Errors.IPC_ORIG_20, new Object[]{var4.toString()});
            LOG.warn(issue.toString(), var4);
            issues.add(issue);
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.ipcServer != null) {
         this.ipcServer.stop();
      }

      super.destroy();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      try {
         List records = this.ipcServer.poll((long)this.configs.maxWaitTimeSecs);
         if (records != null) {
            LOG.debug("Got '{}' records", records.size());
            Iterator var5 = records.iterator();

            while(var5.hasNext()) {
               Record record = (Record)var5.next();
               batchMaker.addRecord(record, new String[0]);
            }
         } else {
            LOG.debug("No records after '{}'secs, dispatching empty batch", this.configs.maxWaitTimeSecs);
         }
      } catch (InterruptedException var7) {
         LOG.debug("Interrupted while waiting for records");
         this.ipcServer.cancelBatch();
      }

      return "::ipc::" + this.counter++ + System.currentTimeMillis();
   }

   public void commit(String offset) throws StageException {
      LOG.debug("Notifying IpcServer that batch is done");
      this.ipcServer.doneWithBatch();
   }
}
