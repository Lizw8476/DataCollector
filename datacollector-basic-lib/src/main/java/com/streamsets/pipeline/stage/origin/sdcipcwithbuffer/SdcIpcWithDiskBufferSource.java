package com.streamsets.pipeline.stage.origin.sdcipcwithbuffer;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.RecordReader;
import com.streamsets.pipeline.lib.fragmentqueue.FileFragmentQueue;
import com.streamsets.pipeline.lib.fragmentqueue.FragmentQueue;
import com.streamsets.pipeline.lib.fragmentqueue.MemoryBufferFragmentQueue;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiverWithFragmenterWriter;
import com.streamsets.pipeline.lib.httpsource.AbstractHttpServerSource;
import com.streamsets.pipeline.lib.sdcipc.SdcIpcRequestFragmenter;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;

public class SdcIpcWithDiskBufferSource extends AbstractHttpServerSource<HttpReceiverWithFragmenterWriter> {
   public static final String IPC_PATH = "/ipc/v1";
   private final FragmentQueue queue = (FragmentQueue)(this.getReceiver()).getWriter();
   private final long waitTimeForEmptyBatches;
   private ContextExtensions contextExtensions;

   public SdcIpcWithDiskBufferSource(HttpConfigs httpConfigs, int maxFragmentsInMemory, int maxDiskSpaceMB, long waitTimeForEmptyBatches) {
      super(httpConfigs, new HttpReceiverWithFragmenterWriter("/ipc/v1", httpConfigs, new SdcIpcRequestFragmenter(), new MemoryBufferFragmentQueue(maxFragmentsInMemory, new FileFragmentQueue((long)maxDiskSpaceMB))));
      this.waitTimeForEmptyBatches = waitTimeForEmptyBatches;
   }

   protected List init() {
      this.contextExtensions = (ContextExtensions)this.getContext();
      List issues = this.getHttpConfigs().init(this.getContext());
      issues.addAll((this.getReceiver()).init(this.getContext()));
      issues.addAll((this.getReceiver()).getWriter().init(this.getContext()));
      if (issues.isEmpty()) {
         issues.addAll(super.init());
      }

      if (issues.isEmpty()) {
         try {
            this.server.startServer();
         } catch (StageException var3) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue("HTTP", "", var3.getErrorCode(), new Object[]{var3.getMessage()}));
         }
      }

      return issues;
   }

   public void destroy() {
      super.destroy();
      (this.getReceiver()).getWriter().destroy();
      (this.getReceiver()).destroy();
   }

   protected long getProduceSleepMillis() {
      return 0L;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      List fragments = null;

      try {
         fragments = this.queue.poll(maxBatchSize, this.waitTimeForEmptyBatches);
      } catch (InterruptedException var9) {
      } catch (IOException var10) {
         throw new StageException(Errors.IPC_ORIG_W_BUFFER_00, new Object[]{var10.toString(), var10});
      }

      try {
         if (fragments != null) {
            Iterator var5 = fragments.iterator();

            while(var5.hasNext()) {
               byte[] fragment = (byte[])var5.next();
               RecordReader recordReader = this.contextExtensions.createRecordReader(new ByteArrayInputStream(fragment), 0L, (this.getReceiver()).getWriter().getMaxFragmentSizeKB() * 1000);

               for(Record record = recordReader.readRecord(); record != null; record = recordReader.readRecord()) {
                  batchMaker.addRecord(record, new String[0]);
               }
            }
         }
      } catch (IOException var11) {
         throw new OnRecordErrorException(Errors.IPC_ORIG_W_BUFFER_01, new Object[]{var11.toString(), var11});
      }

      return super.produce(lastSourceOffset, maxBatchSize, batchMaker);
   }
}
