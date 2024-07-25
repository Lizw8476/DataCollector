package com.streamsets.pipeline.stage.destination.hdfs;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.hdfs.writer.ActiveRecordWriters;
import com.streamsets.pipeline.stage.destination.hdfs.writer.RecordWriter;
import java.io.IOException;
import java.lang.reflect.UndeclaredThrowableException;
import java.security.PrivilegedExceptionAction;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.compress.CompressionCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsTarget.class);
   public static final String TARGET_DIRECTORY_HEADER = "targetDirectory";
   private final HdfsTargetConfigBean hdfsTargetConfigBean;
   private ErrorRecordHandler errorRecordHandler;
   private Date batchTime;

   public HdfsTarget(HdfsTargetConfigBean hdfsTargetConfigBean) {
      this.hdfsTargetConfigBean = hdfsTargetConfigBean;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.hdfsTargetConfigBean.init(this.getContext(), issues);
      return issues;
   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof UndeclaredThrowableException) {
         e = (Exception)e.getCause();
      }

      LOG.error("Exception while talking to HDFS: {}", e.toString(), e);
      if (e instanceof RuntimeException) {
         Throwable cause = e.getCause();
         if (cause != null) {
            return new StageException(Errors.HADOOPFS_13, new Object[]{String.valueOf(cause), cause});
         }
      }

      return new StageException(Errors.HADOOPFS_13, new Object[]{String.valueOf(e), e});
   }

   public void destroy() {
      this.hdfsTargetConfigBean.destroy();
      super.destroy();
   }

   public void write(final Batch batch) throws StageException {
      this.setBatchTime();

      try {
         this.hdfsTargetConfigBean.getUGI().doAs(new PrivilegedExceptionAction() {
            public Void run() throws Exception {
               HdfsTarget.this.hdfsTargetConfigBean.getCurrentWriters().purge();
               if (HdfsTarget.this.hdfsTargetConfigBean.getLateWriters() != null) {
                  HdfsTarget.this.hdfsTargetConfigBean.getLateWriters().purge();
               }

               Iterator it = batch.getRecords();
               if (!it.hasNext()) {
                  HdfsTarget.this.emptyBatch();
               } else {
                  while(it.hasNext()) {
                     Record record = (Record)it.next();

                     try {
                        HdfsTarget.this.write(record);
                     } catch (OnRecordErrorException var4) {
                        HdfsTarget.this.errorRecordHandler.onError(new OnRecordErrorException(record, var4.getErrorCode(), var4.getParams()));
                     }
                  }

                  HdfsTarget.this.hdfsTargetConfigBean.getCurrentWriters().flushAll();
               }

               HdfsTarget.this.hdfsTargetConfigBean.getCurrentWriters().getWriterManager().issueCachedEvents();
               if (HdfsTarget.this.hdfsTargetConfigBean.getLateWriters() != null) {
                  HdfsTarget.this.hdfsTargetConfigBean.getLateWriters().getWriterManager().issueCachedEvents();
               }

               return null;
            }
         });
      } catch (Exception var3) {
         throw throwStageException(var3);
      }
   }

   protected void emptyBatch() throws StageException {
      this.setBatchTime();

      try {
         this.hdfsTargetConfigBean.getUGI().doAs(new PrivilegedExceptionAction() {
            public Void run() throws Exception {
               HdfsTarget.this.hdfsTargetConfigBean.getCurrentWriters().purge();
               if (HdfsTarget.this.hdfsTargetConfigBean.getLateWriters() != null) {
                  HdfsTarget.this.hdfsTargetConfigBean.getLateWriters().purge();
               }

               return null;
            }
         });
      } catch (Exception var2) {
         throw throwStageException(var2);
      }
   }

   Date setBatchTime() {
      this.batchTime = new Date();
      return this.batchTime;
   }

   protected Date getBatchTime() {
      return this.batchTime;
   }

   protected Date getRecordTime(Record record) throws ELEvalException {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      TimeNowEL.setTimeNowInContext(variables, this.getBatchTime());
      RecordEL.setRecordInContext(variables, record);
      return (Date)this.hdfsTargetConfigBean.getTimeDriverElEval().eval(variables, this.hdfsTargetConfigBean.getTimeDriver(), Date.class);
   }

   private void write(Record record) throws StageException {
      try {
         Date recordTime = this.getRecordTime(record);
         if (recordTime == null) {
            throw new StageException(Errors.HADOOPFS_47, new Object[]{this.hdfsTargetConfigBean.getTimeDriver()});
         } else if (this.hdfsTargetConfigBean.dirPathTemplateInHeader && !record.getHeader().getAttributeNames().contains("targetDirectory")) {
            ((Target.Context)this.getContext()).toError(record, Errors.HADOOPFS_50, new Object[0]);
         } else {
            boolean write = true;

            while(write) {
               write = false;
               RecordWriter writer = this.hdfsTargetConfigBean.getCurrentWriters().get(this.getBatchTime(), recordTime, record);
               if (writer != null) {
                  try {
                     writer.write(record);
                     if (this.hdfsTargetConfigBean.dataFormat == DataFormat.WHOLE_FILE) {
                        this.hdfsTargetConfigBean.getCurrentWriters().release(writer, false);
                     }

                     this.hdfsTargetConfigBean.getToHdfsRecordsCounter().inc();
                     this.hdfsTargetConfigBean.getToHdfsRecordsMeter().mark();
                     this.hdfsTargetConfigBean.getCurrentWriters().release(writer, false);
                  } catch (IdleClosedException var8) {
                     this.hdfsTargetConfigBean.getCurrentWriters().release(writer, false);
                     write = true;
                     LOG.debug("Writer was idle closed. Retrying.. ");
                  }
               } else {
                  switch (this.hdfsTargetConfigBean.lateRecordsAction) {
                     case SEND_TO_ERROR:
                        this.incrementAndMarkLateRecords();
                        ((Target.Context)this.getContext()).toError(record, Errors.HADOOPFS_12, new Object[]{record.getHeader().getSourceId()});
                        break;
                     case SEND_TO_LATE_RECORDS_FILE:
                        RecordWriter lateWriter = this.hdfsTargetConfigBean.getLateWriters().get(this.getBatchTime(), this.getBatchTime(), record);

                        try {
                           lateWriter.write(record);
                           if (this.hdfsTargetConfigBean.dataFormat == DataFormat.WHOLE_FILE) {
                              this.hdfsTargetConfigBean.getLateWriters().release(lateWriter, false);
                           }

                           this.incrementAndMarkLateRecords();
                           this.hdfsTargetConfigBean.getLateWriters().release(lateWriter, false);
                        } catch (IdleClosedException var7) {
                           this.hdfsTargetConfigBean.getLateWriters().release(lateWriter, false);
                           write = true;
                           LOG.debug("Writer was idle closed. Retrying.. ");
                        }
                        break;
                     default:
                        this.incrementAndMarkLateRecords();
                        throw new RuntimeException(Utils.format("Unknown late records action: {}", new Object[]{this.hdfsTargetConfigBean.lateRecordsAction}));
                  }
               }
            }

         }
      } catch (IOException var9) {
         throw new StageException(Errors.HADOOPFS_14, new Object[]{var9.toString(), var9});
      } catch (StageException var10) {
         throw new OnRecordErrorException(var10.getErrorCode(), var10.getParams());
      }
   }

   private void incrementAndMarkLateRecords() {
      this.hdfsTargetConfigBean.getLateRecordsCounter().inc();
      this.hdfsTargetConfigBean.getLateRecordsMeter().mark();
   }

   @VisibleForTesting
   Configuration getHdfsConfiguration() {
      return this.hdfsTargetConfigBean.getHdfsConfiguration();
   }

   @VisibleForTesting
   CompressionCodec getCompressionCodec() throws StageException {
      return this.hdfsTargetConfigBean.getCompressionCodec();
   }

   @VisibleForTesting
   long getLateRecordLimitSecs() {
      return this.hdfsTargetConfigBean.getLateRecordLimitSecs();
   }

   @VisibleForTesting
   protected ActiveRecordWriters getCurrentWriters() {
      return this.hdfsTargetConfigBean.getCurrentWriters();
   }

   @VisibleForTesting
   protected ActiveRecordWriters getLateWriters() {
      return this.hdfsTargetConfigBean.getLateWriters();
   }
}
