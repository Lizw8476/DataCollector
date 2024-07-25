package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.FakeRecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Matcher;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import com.streamsets.pipeline.lib.util.FileNameUtil;
import com.streamsets.pipeline.stage.destination.hdfs.HdfsFileType;
import com.streamsets.pipeline.stage.destination.hdfs.IdleClosedException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.io.SequenceFile.CompressionType;
import org.apache.hadoop.io.compress.CompressionCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordWriterManager {
   public static final String TMP_FILE_PREFIX = "_tmp_";
   private static final Logger LOG = LoggerFactory.getLogger(RecordWriterManager.class);
   private static final String STATIC_EXP_REG = "\\$\\{(sdc:|pipeline:|runtime:)[a-zA-Z0-9\\(\\)]*\\}";
   private static final String EXP_REG = "\\$\\{[^}]*\\(*\\)\\}";
   private static final String PARAM_REG = "\\$\\{[^}]*\\}";
   private static final String DOT = ".";
   private final boolean rollIfHeader;
   private final String rollHeaderName;
   private final FsHelper fsHelper;
   private final ConcurrentLinkedQueue closedPaths;
   private FileSystem fs;
   private Configuration hdfsConf;
   private String uniquePrefix;
   private String fileNameSuffix;
   private boolean dirPathTemplateInHeader;
   private String dirPathTemplate;
   private PathResolver pathResolver;
   private TimeZone timeZone;
   private long cutOffMillis;
   private long cutOffSize;
   private long cutOffRecords;
   private HdfsFileType fileType;
   private CompressionCodec compressionCodec;
   private SequenceFile.CompressionType compressionType;
   private String keyEL;
   private DataGeneratorFactory generatorFactory;
   private Target.Context context;
   private long idleTimeoutSeconds = -1L;

   public RecordWriterManager(FileSystem fs, Configuration hdfsConf, String uniquePrefix, String fileNameSuffix, boolean dirPathTemplateInHeader, String dirPathTemplate, TimeZone timeZone, long cutOffSecs, long cutOffSizeBytes, long cutOffRecords, HdfsFileType fileType, CompressionCodec compressionCodec, SequenceFile.CompressionType compressionType, String keyEL, boolean rollIfHeader, String rollHeaderName, String fileNameEL, WholeFileExistsAction wholeFileAlreadyExistsAction, String permissionEL, DataGeneratorFactory generatorFactory, Target.Context context, String config) {
      this.fs = fs;
      this.hdfsConf = hdfsConf;
      this.uniquePrefix = uniquePrefix;
      this.fileNameSuffix = fileNameSuffix;
      this.dirPathTemplateInHeader = dirPathTemplateInHeader;
      this.dirPathTemplate = dirPathTemplate;
      this.timeZone = timeZone;
      this.cutOffMillis = this.preventOverflow(cutOffSecs * 1000L);
      this.cutOffSize = cutOffSizeBytes;
      this.cutOffRecords = cutOffRecords;
      this.fileType = fileType;
      this.compressionCodec = compressionCodec;
      this.compressionType = compressionType;
      this.keyEL = keyEL;
      this.generatorFactory = generatorFactory;
      this.context = context;
      this.rollIfHeader = rollIfHeader;
      this.rollHeaderName = rollHeaderName;
      this.closedPaths = new ConcurrentLinkedQueue();
      this.pathResolver = new PathResolver(context, config, dirPathTemplate, timeZone);
      this.fsHelper = this.getFsHelper(context, fileNameEL, wholeFileAlreadyExistsAction, permissionEL);
   }

   public boolean validateDirTemplate(String group, String config, String qualifiedConfigName, List issues) {
      return this.pathResolver.validate(group, config, qualifiedConfigName, issues);
   }

   public void setIdleTimeoutSeconds(long idleTimeoutSeconds) {
      this.idleTimeoutSeconds = idleTimeoutSeconds;
   }

   public long getCutOffMillis() {
      return this.cutOffMillis;
   }

   public long getCutOffSizeBytes() {
      return this.cutOffSize;
   }

   public long getCutOffRecords() {
      return this.cutOffRecords;
   }

   String getDirPath(Date date, Record record) throws StageException {
      return this.dirPathTemplateInHeader ? record.getHeader().getAttribute("targetDirectory") : this.pathResolver.resolvePath(date, record);
   }

   String getExtension() {
      StringBuilder extension = new StringBuilder();
      if (this.fileNameSuffix != null && !this.fileNameSuffix.isEmpty()) {
         extension.append(".");
         extension = extension.append(this.fileNameSuffix);
      }

      if (this.compressionCodec != null) {
         extension.append(this.compressionCodec.getDefaultExtension());
      }

      return extension.toString();
   }

   String getTempFileName() {
      return "_tmp_" + this.uniquePrefix + "_" + this.context.getRunnerId() + this.getExtension();
   }

   public String getDirPath(Date date) throws StageException {
      return this.pathResolver.resolvePath(date, null);
   }

   public Path getPath(Date recordDate, Record record) throws StageException, IOException {
      return this.fsHelper.getPath(this.fs, recordDate, record);
   }

   Path renameToFinalName(FileSystem fs, Path tempPath) throws IOException, StageException {
      return this.fsHelper.renameAndGetPath(fs, tempPath);
   }

   private void produceCloseFileEvent(FileSystem fs, Path finalPath) throws IOException {
      long statusLength = 0L;

      try {
         statusLength = fs.getFileStatus(finalPath).getLen();
      } catch (FileNotFoundException var7) {
         LOG.warn("Failed to retrieve metadata for missing file '{}': {}", finalPath, var7.getMessage());
      }

      HdfsEvents.CLOSED_FILE.create(this.context).with("filepath", finalPath.toString()).with("filename", finalPath.getName()).with("length", statusLength).createAndSend();
      LineageEvent event = this.context.createLineageEvent(LineageEventType.ENTITY_WRITTEN);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.HDFS.name());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, finalPath.toString());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, finalPath.toString());
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), FileNameUtil.getExtension(finalPath.getName()));
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), FileNameUtil.getBaseName(finalPath.getName()));
      event.setProperties(props);
      this.context.publishLineageEvent(event);
   }

   public void issueCachedEvents() throws IOException {
      Path closedPath;
      while((closedPath = (Path)this.closedPaths.poll()) != null) {
         this.produceCloseFileEvent(this.fs, closedPath);
      }

   }

   long getTimeToLiveMillis(Date now, Date recordDate) {
      if (this.dirPathTemplateInHeader) {
         return Long.MAX_VALUE;
      } else {
         Date newRecordDate = this.pathResolver.getCeilingDate(recordDate);
         long timeToLiveMillis;
         if (newRecordDate != null) {
            timeToLiveMillis = this.preventOverflow(newRecordDate.getTime() + this.cutOffMillis) - now.getTime();
         } else {
            timeToLiveMillis = recordDate.getTime() + this.cutOffMillis - now.getTime();
         }

         return timeToLiveMillis;
      }
   }

   RecordWriter createWriter(FileSystem fs, Path path, long timeToLiveMillis) throws StageException, IOException {
      switch (this.fileType) {
         case WHOLE_FILE:
            OutputStream wholeFileOs = this.fsHelper.create(fs, path);
            return new RecordWriter(path, timeToLiveMillis, wholeFileOs, this.generatorFactory, this.fsHelper.getStreamCloseEventHandler());
         case TEXT:
            OutputStream os = this.fsHelper.create(fs, path);
            if (this.compressionCodec != null) {
               try {
                  os = this.compressionCodec.createOutputStream((OutputStream)os);
               } catch (UnsatisfiedLinkError var11) {
                  throw new StageException(Errors.HADOOPFS_46, new Object[]{this.compressionType.name(), var11, var11});
               }
            }

            RecordWriter recordWriter = new RecordWriter(path, timeToLiveMillis, (OutputStream)os, this.generatorFactory, null);
            if (this.idleTimeoutSeconds != -1L) {
               recordWriter.setIdleTimeout(this.idleTimeoutSeconds);
            }

            return recordWriter;
         case SEQUENCE_FILE:
            Utils.checkNotNull(this.compressionType, "compressionType");
            Utils.checkNotNull(this.keyEL, "keyEL");
            Utils.checkArgument(this.compressionCodec == null || this.compressionType != CompressionType.NONE, "if using a compressionCodec, compressionType cannot be NULL");

            try {
               SequenceFile.Writer writer = SequenceFile.createWriter(fs, this.hdfsConf, path, Text.class, Text.class, this.compressionType, this.compressionCodec);
               RecordWriter seqRecordWriter = new RecordWriter(path, timeToLiveMillis, writer, this.keyEL, this.generatorFactory, this.context);
               if (this.idleTimeoutSeconds != -1L) {
                  seqRecordWriter.setIdleTimeout(this.idleTimeoutSeconds);
               }

               return seqRecordWriter;
            } catch (UnsatisfiedLinkError var10) {
               throw new StageException(Errors.HADOOPFS_46, new Object[]{this.compressionType.name(), var10, var10});
            }
         default:
            throw new UnsupportedOperationException(Utils.format("Unsupported file Type '{}'", new Object[]{this.fileType}));
      }
   }

   public RecordWriter getWriter(Date now, Date recordDate, Record record) throws StageException, IOException {
      RecordWriter writer = null;
      long writerTimeToLive = this.getTimeToLiveMillis(now, recordDate);
      Path tempPath = this.getPath(recordDate, record);
      if (writerTimeToLive >= 0L) {
         if (this.fs.exists(tempPath)) {
            this.fsHelper.handleAlreadyExistingFile(this.fs, tempPath);
         }

         LOG.debug("Path[{}] - Create writer,  time to live '{}ms'", tempPath, writerTimeToLive);
         writer = this.createWriter(this.fs, tempPath, writerTimeToLive);
      } else {
         LOG.warn("Path[{}] - Cannot create writer, requested date already cut off", tempPath);
      }

      return writer;
   }

   public int handleAlreadyExistingFiles() throws StageException, IOException {
      int result = 0;
      String globPath = this.dirPathTemplate;
      Pattern pattern = Pattern.compile("\\$\\{(sdc:|pipeline:|runtime:)[a-zA-Z0-9\\(\\)]*\\}");
      Matcher matcher = pattern.matcher(globPath);
      ELEval eval = this.context.createELEval("dirPathTemplate");

      ELVars vars;
      for(vars = this.context.createELVars(); matcher.find(); globPath = globPath.replace(matcher.group(), (CharSequence)eval.eval(vars, matcher.group(), String.class))) {
      }

      pattern = Pattern.compile("\\$\\{[^}]*\\(*\\)\\}");

      for(matcher = pattern.matcher(globPath); matcher.find(); globPath = globPath.replace(matcher.group(), "*")) {
      }

      pattern = Pattern.compile("\\$\\{[^}]*\\}");

      for(matcher = pattern.matcher(globPath); matcher.find(); globPath = globPath.replace(matcher.group(), (CharSequence)eval.eval(vars, matcher.group(), String.class))) {
      }

      globPath = globPath.replaceAll("\\*+", "*");
      globPath = globPath + "/" + "_tmp_" + this.uniquePrefix + "*";
      LOG.info("Created the following glob path for file recovery: {}", globPath);
      FileStatus[] fileStatuses = this.fs.globStatus(new Path(globPath));
      FileStatus[] var8 = fileStatuses;
      int var9 = fileStatuses.length;

      for(int var10 = 0; var10 < var9; ++var10) {
         FileStatus fileStatus = var8[var10];
         this.fsHelper.handleAlreadyExistingFile(this.fs, fileStatus.getPath());
         ++result;
      }

      return result;
   }

   public Path commitWriter(RecordWriter writer) throws IOException, StageException {
      Path path = null;
      if ((!writer.isClosed() || writer.isIdleClosed()) && !writer.isRenamed()) {
         boolean interrupted = Thread.interrupted();

         try {
            writer.close();
         } catch (IdleClosedException var5) {
            LOG.info("Writer for {} was idle closed, renaming..", writer.getPath());
         }

         LOG.debug("Path[{}] - Committing Writer", writer.getPath());
         path = this.renameToFinalName(this.fs, writer.getPath());
         writer.setRenamed(true);
         LOG.debug("Path[{}] - Committed Writer to '{}'", writer.getPath(), path);
         if (interrupted) {
            Thread.currentThread().interrupt();
         }
      }

      return path;
   }

   public boolean shouldRoll(RecordWriter writer, Record record) {
      if (this.rollIfHeader && record.getHeader().getAttribute(this.rollHeaderName) != null) {
         LOG.debug("Path[{}] - will be rolled because of roll attribute '{}' set to '{}' in the record : '{}'", new Object[]{writer.getPath(), this.rollHeaderName, record.getHeader().getAttribute(this.rollHeaderName), record.getHeader().getSourceId()});
         return true;
      } else {
         return false;
      }
   }

   public boolean isOverThresholds(RecordWriter writer) throws IOException {
      boolean overLength = this.cutOffSize > 0L && writer.getLength() >= this.cutOffSize;
      boolean overRecords = this.cutOffRecords > 0L && writer.getRecords() >= this.cutOffRecords;
      boolean over = overLength || overRecords;
      if (over) {
         LOG.debug("Path[{}] - Over threshold, length={} records={}", new Object[]{writer.getPath(), overLength, overRecords});
      }

      return over;
   }

   Date incrementDate(Date date, int timeIncrement) {
      Calendar calendar = Calendar.getInstance(this.timeZone);
      calendar.setTime(date);
      calendar.add(timeIncrement, 1);
      return calendar.getTime();
   }

   String createGlob(Calendar calendar) throws ELEvalException {
      ELVars vars = this.context.createELVars();
      ELEval elEval = this.context.createELEval("dirPathTemplate", new Class[]{FakeRecordEL.class});
      TimeEL.setCalendarInContext(vars, calendar);
      String dirGlob = (String)elEval.eval(vars, this.dirPathTemplate, String.class);
      return dirGlob + "/" + this.getTempFileName();
   }

   List getGlobs() throws ELEvalException {
      List globs = new ArrayList();
      Calendar endCalendar = Calendar.getInstance(this.timeZone);
      if (this.pathResolver.getTimeIncrementUnit() > -1) {
         Calendar calendar = Calendar.getInstance(this.timeZone);
         calendar.setTime(new Date(this.context.getLastBatchTime()));
         calendar.add(14, (int)(-this.cutOffMillis));
         calendar.add(10, -1);
         calendar.setTime(this.pathResolver.getFloorDate(calendar.getTime()));
         LOG.info("Looking for uncommitted files from '{}' onwards", calendar.getTime());

         while(calendar.compareTo(endCalendar) < 0) {
            globs.add(this.createGlob(calendar));
            calendar.add(this.pathResolver.getTimeIncrementUnit(), this.pathResolver.getTimeIncrementValue());
         }
      } else {
         globs.add(this.createGlob(endCalendar));
      }

      return globs;
   }

   public void commitOldFiles(FileSystem fs) throws IOException, StageException {
      this.fsHelper.commitOldFiles(fs);
   }

   private long preventOverflow(long valueToVerify) {
      return valueToVerify > 0L ? valueToVerify : Long.MAX_VALUE;
   }

   private FsHelper getFsHelper(Target.Context context, String fileNameEL, WholeFileExistsAction wholeFileAlreadyExistsAction, String permissionEL) {
      return (FsHelper)(!fileNameEL.isEmpty() ? new WholeFileFormatFsHelper(context, fileNameEL, wholeFileAlreadyExistsAction, permissionEL, this.uniquePrefix, this) : new DefaultFsHelper(context, this.uniquePrefix, this.closedPaths, this));
   }
}
