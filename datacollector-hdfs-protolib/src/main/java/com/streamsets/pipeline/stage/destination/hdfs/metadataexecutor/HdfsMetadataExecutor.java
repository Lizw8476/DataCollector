package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.hdfs.util.HdfsUtils;
import java.io.IOException;
import java.lang.reflect.UndeclaredThrowableException;
import java.security.PrivilegedExceptionAction;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.permission.AclEntry;
import org.apache.hadoop.fs.permission.FsPermission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsMetadataExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsMetadataExecutor.class);
   private final HdfsConnectionConfig hdfsConnection;
   private final HdfsActionsConfig actions;
   private ErrorRecordHandler errorRecordHandler;
   private Map evals;

   public HdfsMetadataExecutor(HdfsConnectionConfig hdfsConnection, HdfsActionsConfig actions) {
      this.hdfsConnection = hdfsConnection;
      this.actions = actions;
   }

   public List init() {
      List issues = super.init();
      this.hdfsConnection.init(this.getContext(), "connection", issues);
      this.actions.init(this.getContext(), "actions", issues);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.evals = new HashMap();
      this.validateEL("filePath", this.actions.filePath, issues);
      if (this.actions.shouldMoveFile) {
         this.validateEL("newLocation", this.actions.newLocation, issues);
      }

      if (this.actions.shouldRename) {
         this.validateEL("newName", this.actions.newName, issues);
      }

      if (this.actions.shouldChangeOwnership) {
         this.validateEL("newOwner", this.actions.newOwner, issues);
         this.validateEL("newGroup", this.actions.newGroup, issues);
      }

      if (this.actions.shouldSetPermissions) {
         this.validateEL("newPermissions", this.actions.newPermissions, issues);
      }

      if (this.actions.shouldSetAcls) {
         this.validateEL("newAcls", this.actions.newAcls, issues);
      }

      return issues;
   }

   private void validateEL(String configName, String el, List issues) {
      try {
         this.evals.put(configName, ((Target.Context)this.getContext()).createELEval(configName));
         ((Target.Context)this.getContext()).parseEL(el);
      } catch (ELEvalException var5) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.TASKS.name(), configName, HdfsMetadataErrors.HDFS_METADATA_007, new Object[]{var5.getMessage()}));
      }

   }

   private String evaluate(ELVars variables, String name, String expression) throws ELEvalException {
      return (String)((ELEval)this.evals.get(name)).eval(variables, expression, String.class);
   }

   public void write(Batch batch) throws StageException {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      FileSystem fs = this.hdfsConnection.getFs();
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         RecordEL.setRecordInContext(variables, record);

         try {
            this.hdfsConnection.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               Path workingFile = new Path(this.evaluate(variables, "filePath", this.actions.filePath));
               LOG.info("Working on file: " + workingFile);
               if (this.actions.taskType == TaskType.CREATE_EMPTY_FILE) {
                  this.ensureDirectoryExists(fs, workingFile.getParent());
                  if (!fs.createNewFile(workingFile)) {
                     throw new IOException("Can't create file (probably already exists): " + workingFile);
                  }
               }

               String newGroup;
               if (this.actions.taskType == TaskType.CHANGE_EXISTING_FILE && (this.actions.shouldMoveFile || this.actions.shouldRename)) {
                  Path newPath = workingFile.getParent();
                  newGroup = workingFile.getName();
                  if (this.actions.shouldMoveFile) {
                     newPath = new Path(this.evaluate(variables, "newLocation", this.actions.newLocation));
                  }

                  if (this.actions.shouldRename) {
                     newGroup = this.evaluate(variables, "newName", this.actions.newName);
                  }

                  Path destinationFile = new Path(newPath, newGroup);
                  this.ensureDirectoryExists(fs, newPath);
                  LOG.debug("Renaming to: {}", destinationFile);
                  if (!fs.rename(workingFile, destinationFile)) {
                     throw new IOException(Utils.format("Can't rename '{}' to '{}''", new Object[]{workingFile, destinationFile}));
                  }

                  workingFile = destinationFile;
               }

               if (this.actions.taskType.isOneOf(TaskType.CHANGE_EXISTING_FILE, TaskType.CREATE_EMPTY_FILE)) {
                  String stringAcls;
                  if (this.actions.shouldChangeOwnership) {
                     stringAcls = this.evaluate(variables, "newOwner", this.actions.newOwner);
                     newGroup = this.evaluate(variables, "newGroup", this.actions.newGroup);
                     LOG.debug("Applying ownership: user={} and group={}", stringAcls, newGroup);
                     fs.setOwner(workingFile, stringAcls, newGroup);
                  }

                  if (this.actions.shouldSetPermissions) {
                     stringAcls = this.evaluate(variables, "newPermissions", this.actions.newPermissions);
                     FsPermission fsPerms = HdfsUtils.parseFsPermission(stringAcls);
                     LOG.debug("Applying permissions: {} loaded from value '{}'", fsPerms, stringAcls);
                     fs.setPermission(workingFile, fsPerms);
                  }

                  if (this.actions.shouldSetAcls) {
                     stringAcls = this.evaluate(variables, "newAcls", this.actions.newAcls);
                     List acls = AclEntry.parseAclSpec(stringAcls, true);
                     LOG.debug("Applying ACLs: {}", stringAcls);
                     fs.setAcl(workingFile, acls);
                  }
               }

               if (this.actions.taskType == TaskType.REMOVE_FILE) {
                  fs.delete(workingFile, true);
               }

               this.actions.taskType.getEventCreator().create((Target.Context)this.getContext()).with("filepath", workingFile.toString()).with("filename", workingFile.getName()).createAndSend();
               LOG.debug("Done changing metadata on file: {}", workingFile);
               return null;
            });
         } catch (Throwable var7) {
            Throwable e = var7;
            if (var7 instanceof UndeclaredThrowableException) {
               e = var7.getCause();
            }

            LOG.error("Failure when applying metadata changes to HDFS", e);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, HdfsMetadataErrors.HDFS_METADATA_000, new Object[]{e.getMessage()}));
         }
      }

   }

   private void ensureDirectoryExists(FileSystem fs, Path path) throws IOException {
      if (!fs.exists(path)) {
         LOG.debug("Creating directory: {}", path);
         if (!fs.mkdirs(path)) {
            throw new IOException("Can't create directory: " + path);
         }
      }

   }

   public void destroy() {
      this.hdfsConnection.destroy();
      this.actions.destroy();
   }
}
