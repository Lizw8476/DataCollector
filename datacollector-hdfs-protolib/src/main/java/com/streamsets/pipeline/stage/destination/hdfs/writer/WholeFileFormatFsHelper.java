package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import com.streamsets.pipeline.lib.io.fileref.FileRefStreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.stage.destination.hdfs.util.HdfsUtils;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.permission.FsPermission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class WholeFileFormatFsHelper implements FsHelper {
   private static final Logger LOG = LoggerFactory.getLogger(WholeFileFormatFsHelper.class);
   private final Target.Context context;
   private final String fileNameEL;
   private final WholeFileExistsAction wholeFileAlreadyExistsAction;
   private final String permissionEL;
   private final String uniquePrefix;
   private final RecordWriterManager mgr;
   private FsPermission fsPermissions;
   private EventRecord wholeFileEventRecord;

   WholeFileFormatFsHelper(Target.Context context, String fileNameEL, WholeFileExistsAction wholeFileAlreadyExistsAction, String permissionEL, String uniquePrefix, RecordWriterManager mgr) {
      this.context = context;
      this.fileNameEL = fileNameEL;
      this.wholeFileAlreadyExistsAction = wholeFileAlreadyExistsAction;
      this.permissionEL = permissionEL;
      this.uniquePrefix = uniquePrefix;
      this.mgr = mgr;
      this.fsPermissions = null;
   }

   private String getTempFile(Date recordDate, Record record) throws StageException {
      ELEval elEval = this.context.createELEval("fileNameEL");
      ELVars vars = this.context.createELVars();
      RecordEL.setRecordInContext(vars, record);
      TimeNowEL.setTimeNowInContext(vars, recordDate);
      String fileName = (String)elEval.eval(vars, this.fileNameEL, String.class);
      return "_tmp_" + this.uniquePrefix + fileName;
   }

   private void checkAndHandleWholeFileExistence(FileSystem fs, Path renamableFinalPath) throws IOException, OnRecordErrorException {
      if (fs.exists(renamableFinalPath)) {
         if (this.wholeFileAlreadyExistsAction != WholeFileExistsAction.OVERWRITE) {
            throw new OnRecordErrorException(Errors.HADOOPFS_54, new Object[]{renamableFinalPath});
         }

         fs.delete(renamableFinalPath, false);
         LOG.debug(Utils.format(Errors.HADOOPFS_54.getMessage(), new Object[]{renamableFinalPath}) + "so deleting it");
      }

   }

   private void updateFsPermissionsIfNeeded(Record record) throws StageException {
      if (this.permissionEL != null && !this.permissionEL.isEmpty()) {
         ELEval elEval = this.context.createELEval("permissionEL");
         ELVars vars = this.context.createELVars();
         RecordEL.setRecordInContext(vars, record);
         String permissions = null;

         try {
            permissions = (String)elEval.eval(vars, this.permissionEL, String.class);
         } catch (ELEvalException var7) {
            LOG.error("El evaluation error:", var7);
            throw new OnRecordErrorException(Errors.HADOOPFS_55, new Object[]{this.permissionEL});
         }

         try {
            this.fsPermissions = HdfsUtils.parseFsPermission(permissions);
         } catch (IllegalArgumentException var6) {
            LOG.error("Can't parse the permission value string:", var6);
            throw new OnRecordErrorException(Errors.HADOOPFS_56, new Object[]{permissions});
         }
      }

   }

   public Path getPath(FileSystem fs, Date recordDate, Record record) throws StageException, IOException {
      Path path = new Path(this.mgr.getDirPath(recordDate, record), this.getTempFile(recordDate, record));
      Path renamableFinalPath = this.getRenamablePath(fs, path);
      this.updateFsPermissionsIfNeeded(record);
      this.wholeFileEventRecord = this.createWholeFileEventRecord(record, renamableFinalPath);
      return path;
   }

   private EventRecord createWholeFileEventRecord(Record record, Path renamableFinalPath) throws StageException {
      try {
         FileRefUtil.validateWholeFileRecord(record);
      } catch (IllegalArgumentException var4) {
         throw new OnRecordErrorException(record, Errors.HADOOPFS_14, new Object[]{var4});
      }

      return WholeFileProcessedEvent.FILE_TRANSFER_COMPLETE_EVENT.create(this.context).with("sourceFileInfo", record.get("/fileInfo").getValueAsMap()).withStringMap("targetFileInfo", ImmutableMap.of("path", renamableFinalPath)).create();
   }

   public void commitOldFiles(FileSystem fs) throws ELEvalException, IOException {
   }

   public void handleAlreadyExistingFile(FileSystem fs, Path tempPath) {
   }

   public Path renameAndGetPath(FileSystem fs, Path tempPath) throws IOException, StageException {
      Path finalPath = this.getRenamablePath(fs, tempPath);
      if (!fs.rename(tempPath, finalPath)) {
         throw new IOException(Utils.format("Could not rename '{}' to '{}'", new Object[]{tempPath, finalPath}));
      } else {
         if (this.fsPermissions != null) {
            fs.setPermission(finalPath, this.fsPermissions);
         }

         this.fsPermissions = null;
         this.context.toEvent(this.wholeFileEventRecord);
         return finalPath;
      }
   }

   private Path getRenamablePath(FileSystem fs, Path tempPath) throws IOException, OnRecordErrorException {
      String finalFileName = tempPath.getName().replaceFirst("_tmp_", "");
      Path finalPath = new Path(tempPath.getParent(), finalFileName);
      this.checkAndHandleWholeFileExistence(fs, finalPath);
      return finalPath;
   }

   public OutputStream create(FileSystem fs, Path path) throws IOException {
      return fs.create(path, true);
   }

   public StreamCloseEventHandler getStreamCloseEventHandler() {
      return new FileRefStreamCloseEventHandler(this.wholeFileEventRecord);
   }
}
