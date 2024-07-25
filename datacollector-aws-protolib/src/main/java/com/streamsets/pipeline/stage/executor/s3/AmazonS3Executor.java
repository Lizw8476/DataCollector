package com.streamsets.pipeline.stage.executor.s3;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.s3.FileHelper;
import com.streamsets.pipeline.stage.executor.s3.config.AmazonS3ExecutorConfig;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AmazonS3Executor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(AmazonS3Executor.class);
   private final AmazonS3ExecutorConfig config;
   private FileHelper fileHelper;
   private Map elVals;

   public AmazonS3Executor(AmazonS3ExecutorConfig config) {
      this.config = config;
   }

   protected List init() {
      List issues = super.init();
      this.config.init(this.getContext(), issues);
      this.elVals = new HashMap();
      this.validateEL(Groups.S3.name(), "bucketTemplate", "config.s3Config.", this.config.s3Config.bucketTemplate, issues);
      this.validateEL(Groups.TASKS.name(), "objectPath", "config.taskConfig.", this.config.taskConfig.objectPath, issues);
      switch (this.config.taskConfig.taskType) {
         case CREATE_NEW_OBJECT:
            this.validateEL(Groups.TASKS.name(), "content", "config.taskConfig.", this.config.taskConfig.content, issues);
            break;
         case CHANGE_EXISTING_OBJECT:
            this.validateEL(Groups.TASKS.name(), "tags", "config.taskConfig.", null, issues);
            break;
         case COPY_OBJECT:
            this.validateEL(Groups.TASKS.name(), "copyTargetLocation", "config.taskConfig.", this.config.taskConfig.copyTargetLocation, issues);
      }

      if (!this.config.s3Config.bucketTemplate.contains("${") && this.config.s3Config.bucketTemplate.contains("/")) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.destination.s3.Groups.S3.name(), "config.s3Config.bucketTemplate", com.streamsets.pipeline.stage.destination.s3.Errors.S3_07, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.fileHelper = new ExecutorFileHelper((Target.Context)this.getContext(), this.config, this::evaluate);
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();

      try {
         this.fileHelper.handle(it);
      } catch (IOException var4) {
         LOG.error(ErrorLogFormatter.formatException(Errors.S3_EXECUTOR_0000, var4, new Object[]{var4.getMessage()}));
         throw new StageException(Errors.S3_EXECUTOR_0000, new Object[]{var4});
      }
   }

   private void validateEL(String groupName, String configName, String prefixConfigName, String el, List issues) {
      try {
         this.elVals.put(configName, ((Target.Context)this.getContext()).createELEval(configName));
         if (el != null) {
            ((Target.Context)this.getContext()).parseEL(el);
         }
      } catch (ELEvalException var7) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(groupName, prefixConfigName + configName, Errors.S3_EXECUTOR_0001, new Object[]{var7.getMessage()}));
      }

   }

   private String evaluate(Record record, String name, ELVars vars, String expression) throws OnRecordErrorException {
      try {
         return (String)((ELEval)this.elVals.get(name)).eval(vars, expression, String.class);
      } catch (ELEvalException var6) {
         throw new OnRecordErrorException(record, Errors.S3_EXECUTOR_0002, new Object[]{var6.toString(), var6});
      }
   }

   public void destroy() {
      this.config.destroy();
   }
}
