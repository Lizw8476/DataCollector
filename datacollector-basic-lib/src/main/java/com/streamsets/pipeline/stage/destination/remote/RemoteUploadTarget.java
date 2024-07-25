package com.streamsets.pipeline.stage.destination.remote;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.remote.RemoteConnector;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoteUploadTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteUploadTarget.class);
   private static final String CONF_PREFIX = "conf.";
   public static final String EVENT_PATH_FIELD_NAME = "path";
   private URI remoteURI;
   private final RemoteUploadConfigBean conf;
   private RemoteUploadTargetDelegate delegate;
   private DataGeneratorFactory dataGeneratorFactory;
   private ELEval fileNameEval;

   public RemoteUploadTarget(RemoteUploadConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      if (this.conf.dataFormat == null || !this.conf.dataFormat.equals(DataFormat.WHOLE_FILE)) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATA_FORMAT.getLabel(), "conf.dataFormat", Errors.REMOTE_UPLOAD_04, new Object[]{this.conf.dataFormat}));
      }

      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.DATA_FORMAT.getLabel(), "conf.dataFormatConfig.", issues);
      if (this.conf.remoteConfig.configuredPrefix.isEmpty() && !this.conf.remoteConfig.agreementToUseEmptyPrefix) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.REMOTE.getLabel(), "conf.remoteConfig.configuredPrefix", Errors.REMOTE_UPLOAD_06, new Object[0]));
      }

      this.remoteURI = RemoteConnector.getURI(this.conf.remoteConfig, issues, this.getContext(), Groups.REMOTE);
      if (issues.isEmpty()) {
         if (this.conf.remoteConfig.connection.protocol != Protocol.FTP && this.conf.remoteConfig.connection.protocol != Protocol.FTPS) {
            if (this.conf.remoteConfig.connection.protocol == Protocol.SFTP) {
               this.delegate = new SFTPRemoteUploadTargetDelegate(this.conf.remoteConfig);
               this.delegate.initAndConnect(issues, (Target.Context)this.getContext(), this.remoteURI);
            }
         } else {
            this.delegate = new FTPRemoteUploadTargetDelegate(this.conf.remoteConfig);
            this.delegate.initAndConnect(issues, (Target.Context)this.getContext(), this.remoteURI);
         }
      }

      if (issues.isEmpty()) {
         this.dataGeneratorFactory = this.conf.dataFormatConfig.getDataGeneratorFactory();
         this.fileNameEval = ((Target.Context)this.getContext()).createELEval("fileNameEL");
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator recordIterator = batch.getRecords();
      if (recordIterator.hasNext()) {
         this.delegate.verifyAndReconnect();
      }

      while(recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();
         ELVars vars = ((Target.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(vars, record);
         TimeNowEL.setTimeNowInContext(vars, new Date());
         String filename = (String)this.fileNameEval.eval(vars, this.conf.dataFormatConfig.fileNameEL, String.class);

         try {
            RemoteFile file = this.delegate.getFile(filename);
            LOG.debug("About to write '{}'", file.getFilePath());
            if (this.conf.dataFormatConfig.wholeFileExistsAction == WholeFileExistsAction.TO_ERROR && file.exists()) {
               LOG.debug("Sending '{}' to Error", file.getFilePath());
               ((Target.Context)this.getContext()).toError(record, Errors.REMOTE_UPLOAD_02, new Object[]{filename});
            } else {
               OutputStream os = file.createOutputStream();

               try {
                  DataGenerator generator = this.dataGeneratorFactory.getGenerator(os);
                  generator.write(record);
               } catch (Throwable var11) {
                  if (os != null) {
                     try {
                        os.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (os != null) {
                  os.close();
               }

               file.commitOutputStream();
               LOG.debug("Finished writing '{}'", file.getFilePath());
               this.sendCompleteEvent(record, file);
            }
         } catch (IOException var12) {
            LOG.error(Errors.REMOTE_UPLOAD_03.getMessage(), new Object[]{filename, var12.getMessage(), var12});
            ((Target.Context)this.getContext()).toError(record, Errors.REMOTE_UPLOAD_03, new Object[]{var12});
         }
      }

   }

   private void sendCompleteEvent(Record record, RemoteFile file) {
      LOG.debug("Sending File Transfer Complete Event for '{}'", file.getFilePath());
      WholeFileProcessedEvent.FILE_TRANSFER_COMPLETE_EVENT.create((Target.Context)this.getContext()).with("sourceFileInfo", record.get("/fileInfo").getValueAsMap()).withStringMap("targetFileInfo", ImmutableMap.of("path", file.getFilePath())).createAndSend();
   }

   public void destroy() {
      LOG.info(Utils.format("Destroying {}", new Object[]{this.getInfo().getInstanceName()}));

      try {
         if (this.delegate != null) {
            this.delegate.close();
         }
      } catch (IOException var5) {
         LOG.warn("Error during destroy", var5);
      } finally {
         this.delegate = null;
         this.dataGeneratorFactory = null;
      }

   }
}
