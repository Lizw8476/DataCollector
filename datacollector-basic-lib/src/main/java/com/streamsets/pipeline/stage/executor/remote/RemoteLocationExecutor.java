package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.remote.RemoteConfigBean;
import com.streamsets.pipeline.lib.remote.RemoteConnector;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.mortbay.log.Log;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoteLocationExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteLocationExecutor.class);
   private final RemoteConfigBean remoteConfig;
   private final PostProcessingFileActionsConfig action;
   private static final Pattern URL_PATTERN_FTP = Pattern.compile("(ftp://).*:?.*");
   private static final Pattern URL_PATTERN_FTPS = Pattern.compile("(ftps://).*:?.*");
   private static final Pattern URL_PATTERN_SFTP = Pattern.compile("(sftp://).*:?.*");
   private ErrorRecordHandler errorRecordHandler;
   private Map evals;
   private RemoteLocationExecutorDelegate delegate;

   public RemoteLocationExecutor(RemoteExecutorConfigBean conf) {
      this.remoteConfig = conf.remoteConfig;
      this.action = conf.action;
   }

   private void validateEL(String configName, String el, List issues) {
      try {
         this.evals.put(configName, ((Target.Context)this.getContext()).createELEval(configName));
         ((Target.Context)this.getContext()).parseEL(el);
      } catch (ELEvalException var5) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.ACTION.name(), configName, Errors.REMOTE_LOCATION_EXECUTOR_01, new Object[]{var5.getMessage()}));
      }

   }

   private String evaluate(ELVars variables, String configOptionName, String expression) throws ELEvalException {
      return (String)((ELEval)this.evals.get(configOptionName)).eval(variables, expression, String.class);
   }

   protected List init() {
      List issues = super.init();
      URI remoteURI = RemoteConnector.getURI(this.remoteConfig, issues, this.getContext(), Groups.REMOTE);
      if (issues.isEmpty()) {
         if (this.remoteConfig.connection.protocol != Protocol.FTP && this.remoteConfig.connection.protocol != Protocol.FTPS) {
            if (this.remoteConfig.connection.protocol == Protocol.SFTP) {
               this.delegate = new SFTPRemoteLocationExecutorDelegate(this.remoteConfig);
               this.delegate.initAndConnect(issues, (Target.Context)this.getContext(), remoteURI);
            }
         } else {
            this.delegate = new FTPRemoteLocationExecutorDelegate(this.remoteConfig);
            this.delegate.initAndConnect(issues, (Target.Context)this.getContext(), remoteURI);
         }
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.evals = new HashMap();
      this.validateEL("filePath", this.action.filePath, issues);
      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator recordIterator = batch.getRecords();
      if (recordIterator.hasNext()) {
         this.delegate.verifyAndReconnect();
      }

      while(recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();
         ELVars variables = ((Target.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(variables, record);
         String remoteFileName = this.evaluate(variables, "filePath", this.action.filePath);

         try {
            RemoteFile file = this.delegate.getFile(remoteFileName);
            String fileName = file.getFilePath();
            if (!file.exists()) {
               Log.debug("File: {} does not exist in remote destination", fileName);
               throw new OnRecordErrorException(record, Errors.REMOTE_LOCATION_EXECUTOR_02, new Object[]{fileName});
            }

            switch (this.action.actionType) {
               case DELETE_FILE:
                  this.delegate.delete(fileName);
                  break;
               case MOVE_FILE:
                  boolean isMoveSuccessful = this.delegate.move(fileName, this.action.targetDir, this.action.fileExistsAction == WholeFileExistsAction.OVERWRITE);
                  if (!isMoveSuccessful) {
                     throw new OnRecordErrorException(record, Errors.REMOTE_LOCATION_EXECUTOR_04, new Object[]{fileName});
                  }
            }
         } catch (OnRecordErrorException var9) {
            this.errorRecordHandler.onError(var9);
         } catch (IOException var10) {
            LOG.error("Failure to perform action: {} on file: {}", new Object[]{this.action.actionType, StringUtils.substringAfterLast(remoteFileName, "/"), var10});
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.REMOTE_LOCATION_EXECUTOR_03, new Object[]{this.action.actionType, var10.getMessage(), var10}));
         }
      }

   }

   public void destroy() {
      LOG.info("Destroying {}", this.getInfo().getInstanceName());

      try {
         if (this.delegate != null) {
            this.delegate.close();
         }
      } catch (IOException var5) {
         LOG.warn("Error during destroy", var5);
      } finally {
         this.delegate = null;
      }

   }
}
