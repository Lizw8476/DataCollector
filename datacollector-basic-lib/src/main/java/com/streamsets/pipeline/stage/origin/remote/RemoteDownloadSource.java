package com.streamsets.pipeline.stage.origin.remote;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import com.streamsets.pipeline.lib.remote.RemoteConnector;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.net.URI;
import java.nio.channels.ClosedByInterruptException;
import java.nio.file.FileSystemException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import net.schmizz.sshj.sftp.SFTPException;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoteDownloadSource extends BaseSource implements FileQueueChecker {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteDownloadSource.class);
   private static final String CONF_PREFIX = "conf.";
   private static final String MINUS_ONE = "-1";
   static final String NOTHING_READ = "null";
   static final String REMOTE_URI = "remoteUri";
   static final String CONTENT_TYPE = "contentType";
   static final String CONTENT_ENCODING = "contentEncoding";
   private final RemoteDownloadConfigBean conf;
   private final File errorArchive;
   private final byte[] moveBuffer;
   private RemoteFile next = null;
   private ELEval rateLimitElEval;
   private ELVars rateLimitElVars;
   private String archiveDir;
   private boolean canTriggerNoMoreDataEvent = true;
   private long noMoreDataRecordCount = 0L;
   private long noMoreDataErrorCount = 0L;
   private long noMoreDataFileCount = 0L;
   private long perFileRecordCount = 0L;
   private long perFileErrorCount = 0L;
   private boolean checkBatchSize = true;
   private final NavigableSet fileQueue = new TreeSet(new Comparator<RemoteFile>() {
      public int compare(RemoteFile f1, RemoteFile f2) {
         if (f1.getLastModified() < f2.getLastModified()) {
            return -1;
         } else {
            return f1.getLastModified() > f2.getLastModified() ? 1 : f1.getFilePath().compareTo(f2.getFilePath());
         }
      }
   });
   private URI remoteURI;
   private volatile Offset currentOffset = null;
   private InputStream currentStream = null;
   private DataParser parser;
   private ErrorRecordHandler errorRecordHandler;
   private FileFilter fileFilter;
   private RemoteDownloadSourceDelegate delegate;

   public RemoteDownloadSource(RemoteDownloadConfigBean conf) {
      this.conf = conf;
      if (conf.errorArchiveDir != null && !conf.errorArchiveDir.isEmpty()) {
         this.errorArchive = new File(conf.errorArchiveDir);
         this.moveBuffer = new byte[65536];
      } else {
         this.errorArchive = null;
         this.moveBuffer = null;
      }

   }

   public List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.conf.dataFormatConfig.checkForInvalidAvroSchemaLookupMode(this.conf.dataFormat, "conf.dataFormatConfig", this.getContext(), issues);
      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.REMOTE.getLabel(), "conf.dataFormatConfig.", issues);
      this.remoteURI = RemoteConnector.getURI(this.conf.remoteConfig, issues, this.getContext(), Groups.REMOTE);
      if (this.conf.postProcessing == PostProcessingOptions.ARCHIVE && this.conf.dataFormat != DataFormat.WHOLE_FILE) {
         if (this.conf.archiveDir != null && !this.conf.archiveDir.isEmpty()) {
            this.archiveDir = this.conf.archiveDir.endsWith("/") ? this.conf.archiveDir : this.conf.archiveDir + "/";
         } else {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.POST_PROCESSING.name(), "conf.archiveDir", Errors.REMOTE_DOWNLOAD_07, new Object[0]));
         }
      }

      this.validateFilePattern(issues);
      this.rateLimitElEval = FileRefUtil.createElEvalForRateLimit(this.getContext());
      this.rateLimitElVars = ((Source.Context)this.getContext()).createELVars();
      if (issues.isEmpty()) {
         if (this.conf.remoteConfig.connection.protocol != Protocol.FTP && this.conf.remoteConfig.connection.protocol != Protocol.FTPS) {
            if (this.conf.remoteConfig.connection.protocol == Protocol.SFTP) {
               this.delegate = new SFTPRemoteDownloadSourceDelegate(this.conf);
               this.delegate.initAndConnect(issues, (Source.Context)this.getContext(), this.remoteURI, this.archiveDir);
            }
         } else {
            this.delegate = new FTPRemoteDownloadSourceDelegate(this.conf);
            this.delegate.initAndConnect(issues, (Source.Context)this.getContext(), this.remoteURI, this.archiveDir);
         }
      }

      if (issues.isEmpty()) {
         this.publishLineageEvent();
      }

      return issues;
   }

   private void validateFilePattern(List issues) {
      if (this.conf.filePattern != null && !this.conf.filePattern.trim().isEmpty()) {
         try {
            this.fileFilter = new FileFilter(this.conf.filePatternMode, this.conf.filePattern);
         } catch (IllegalArgumentException var3) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REMOTE.getLabel(), "conf.filePattern", Errors.REMOTE_DOWNLOAD_05, new Object[]{this.conf.filePatternMode, this.conf.filePattern, var3.toString(), var3}));
         }
      } else {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REMOTE.getLabel(), "conf.filePattern", Errors.REMOTE_DOWNLOAD_04, new Object[]{this.conf.filePattern}));
      }

   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int batchSize = Math.min(maxBatchSize, this.conf.basic.maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.basic.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.REMOTE_DOWNLOAD_09, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      if (this.currentOffset == null && !"-1".equals(lastSourceOffset)) {
         if (!StringUtils.isEmpty(lastSourceOffset) && !"null".equals(lastSourceOffset)) {
            this.currentOffset = new Offset(lastSourceOffset);
         } else {
            LOG.debug("Detected invalid source offset '{}'", lastSourceOffset);
            if (!StringUtils.isEmpty(this.conf.initialFileToProcess)) {
               try {
                  this.currentOffset = this.delegate.createOffset(this.conf.initialFileToProcess);
               } catch (IOException var16) {
                  throw new StageException(Errors.REMOTE_DOWNLOAD_06, new Object[]{this.conf.initialFileToProcess, var16.toString(), var16});
               }
            }
         }
      }

      String offset = "null";

      try {
         if (this.currentStream == null) {
            Optional nextOpt = this.getNextFile();
            if (!nextOpt.isPresent()) {
               if (this.canTriggerNoMoreDataEvent) {
                  LOG.debug("Sending No More Data event. Files:{}.Records:{}, Errors:{}", new Object[]{this.noMoreDataFileCount, this.noMoreDataRecordCount, this.noMoreDataErrorCount});
                  NoMoreDataEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("record-count", this.noMoreDataRecordCount).with("error-count", this.noMoreDataErrorCount).with("file-count", this.noMoreDataFileCount).createAndSend();
                  this.noMoreDataErrorCount = 0L;
                  this.noMoreDataRecordCount = 0L;
                  this.noMoreDataFileCount = 0L;
                  this.canTriggerNoMoreDataEvent = false;
               }

               String var20;
               if (this.currentOffset == null) {
                  var20 = offset;
                  return var20;
               }

               var20 = this.currentOffset.offsetStr;
               return var20;
            }

            this.next = (RemoteFile)nextOpt.get();
            if (this.getCurrentOffset() != null && this.next.getFilePath().equals(this.getCurrentOffset().fileName) && this.getCurrentOffset().getOffset().equals("-1")) {
               throw new CustomException("File " + this.next.getFilePath() + " already read and has offset -1");
            }

            ++this.noMoreDataFileCount;
            if (this.currentOffset == null || !this.currentOffset.fileName.equals(this.next.getFilePath())) {
               this.perFileRecordCount = 0L;
               this.perFileErrorCount = 0L;
               LOG.debug("Sending New File Event. File: {}", this.next.getFilePath());
               NewFileEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("filepath", RemoteFile.getAbsolutePathFileName(this.conf.remoteConfig.connection.remoteAddress, this.next.getFilePath())).createAndSend();
               this.sendLineageEvent(this.next);
               this.currentOffset = this.delegate.createOffset(this.next.getFilePath());
            }

            if (this.conf.dataFormat == DataFormat.WHOLE_FILE) {
               Map metadata = new HashMap(7);
               long size = this.delegate.populateMetadata(this.next.getFilePath(), metadata);
               metadata.put("file", RemoteFile.getAbsolutePathFileName(this.conf.remoteConfig.connection.remoteAddress, this.next.getFilePath()));
               metadata.put("filename", FilenameUtils.getName(this.next.getFilePath()));
               metadata.put("remoteUri", this.remoteURI.toString());
               if (!this.next.isReadable()) {
                  ((Source.Context)this.getContext()).reportError(Errors.REMOTE_DOWNLOAD_10, new Object[]{this.next.getFilePath()});
                  this.currentOffset.setOffset("-1");
                  String var21 = this.currentOffset.offsetStr;
                  return var21;
               }

               FileRef fileRef = ((RemoteSourceFileRef.Builder)((RemoteSourceFileRef.Builder)((RemoteSourceFileRef.Builder)((RemoteSourceFileRef.Builder)(new RemoteSourceFileRef.Builder()).bufferSize(this.conf.dataFormatConfig.wholeFileMaxObjectLen)).totalSizeInBytes(size)).rateLimit(FileRefUtil.evaluateAndGetRateLimit(this.rateLimitElEval, this.rateLimitElVars, this.conf.dataFormatConfig.rateLimit))).remoteFile(this.next).remoteUri(this.remoteURI).createMetrics(true)).build();
               this.parser = this.conf.dataFormatConfig.getParserFactory().getParser(this.currentOffset.offsetStr, metadata, fileRef);
            } else {
               this.currentStream = this.next.createInputStream();
               LOG.info("Started reading file: {}", this.next.getFilePath());
               this.parser = this.conf.dataFormatConfig.getParserFactory().getParser(this.currentOffset.offsetStr, this.currentStream, this.currentOffset.getOffset());
            }
         }

         offset = this.addRecordsToBatch(batchSize, batchMaker);
      } catch (DataParserException | IOException var17) {
         offset = "-1";
         this.handleFatalException(var17, this.next);
      } catch (CustomException var18) {
         LOG.info(var18.getMessage());
      } finally {
         if (!"null".equals(offset) && this.currentOffset != null) {
            this.currentOffset.setOffset(offset);
         }

      }

      if (this.currentOffset != null) {
         return this.currentOffset.offsetStr;
      } else {
         return offset;
      }
   }

   private String addRecordsToBatch(int maxBatchSize, BatchMaker batchMaker) throws IOException, StageException {
      String offset = "null";

      for(int i = 0; i < maxBatchSize; ++i) {
         try {
            Record record = this.parser.parse();
            if (record == null) {
               try {
                  this.parser.close();
                  if (this.currentStream != null) {
                     this.currentStream.close();
                  }

                  LOG.debug("Sending Finished File Event for {}.Records:{}, Errors:{}", new Object[]{this.next.getFilePath(), this.perFileRecordCount, this.perFileErrorCount});
                  FinishedFileEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("filepath", RemoteFile.getAbsolutePathFileName(this.conf.remoteConfig.connection.remoteAddress, this.next.getFilePath())).with("record-count", this.perFileRecordCount).with("error-count", this.perFileErrorCount).createAndSend();
                  this.handlePostProcessing(this.next.getFilePath());
               } finally {
                  this.parser = null;
                  this.currentStream = null;
                  this.next = null;
               }

               offset = "-1";
               break;
            }

            record.getHeader().setAttribute("remoteUri", this.remoteURI.toString());
            record.getHeader().setAttribute("file", RemoteFile.getAbsolutePathFileName(this.conf.remoteConfig.connection.remoteAddress, this.next.getFilePath()));
            record.getHeader().setAttribute("filename", FilenameUtils.getName(this.next.getFilePath()));
            record.getHeader().setAttribute("mtime", String.valueOf(this.next.getLastModified()));
            record.getHeader().setAttribute("offset", offset == null ? "0" : offset);
            batchMaker.addRecord(record, new String[0]);
            ++this.perFileRecordCount;
            ++this.noMoreDataRecordCount;
            this.canTriggerNoMoreDataEvent = true;
            offset = this.parser.getOffset();
         } catch (RecoverableDataParserException var11) {
            Record record = var11.getUnparsedRecord();
            this.errorRecordHandler.onError(new OnRecordErrorException(record, var11.getErrorCode(), var11.getParams()));
            ++this.perFileErrorCount;
            ++this.noMoreDataErrorCount;
            this.canTriggerNoMoreDataEvent = true;
         } catch (ObjectLengthException var12) {
            this.errorRecordHandler.onError(Errors.REMOTE_DOWNLOAD_01, new Object[]{this.currentOffset.fileName, offset, var12});
            this.canTriggerNoMoreDataEvent = true;
         }
      }

      return offset;
   }

   private void handlePostProcessing(String filePath) throws IOException {
      if (!((Source.Context)this.getContext()).isPreview() && this.conf.dataFormat != DataFormat.WHOLE_FILE) {
         try {
            switch (this.conf.postProcessing) {
               case ARCHIVE:
                  LOG.debug("Post Processing: Archiving file {}", filePath);
                  String toPath = this.delegate.archive(filePath);
                  LOG.info("Post Processing: Archived file {} to {}", filePath, toPath);
                  break;
               case DELETE:
                  LOG.debug("Post Processing: Deleting file {}", filePath);
                  this.delegate.delete(filePath);
                  LOG.info("Post Processing: Deleted file {}", filePath);
                  break;
               case NONE:
                  LOG.debug("Post Processing: None for file {}", filePath);
            }
         } catch (IOException var3) {
            LOG.error("IOException during Post Processing: {}", var3.getMessage(), var3);
            throw var3;
         }
      }

   }

   private void moveFileToError(RemoteFile fileToMove) {
      if (fileToMove == null) {
         LOG.warn("No file to move to error, since no file is currently in-process");
      } else {
         if (this.errorArchive != null) {
            File errorFile = new File(this.errorArchive, fileToMove.getFilePath());
            if (errorFile.exists()) {
               errorFile = new File(this.errorArchive, fileToMove.getFilePath() + "-" + UUID.randomUUID().toString());
               LOG.info(fileToMove.getFilePath() + " is being written out as " + errorFile.getPath() + " as another file of the same name exists");
            }

            try {
               InputStream is = fileToMove.createInputStream();

               try {
                  OutputStream os = new BufferedOutputStream(new FileOutputStream(errorFile));

                  int read;
                  try {
                     while((read = is.read(this.moveBuffer)) != -1) {
                        os.write(this.moveBuffer, 0, read);
                     }
                  } catch (Throwable var10) {
                     try {
                        os.close();
                     } catch (Throwable var9) {
                        var10.addSuppressed(var9);
                     }

                     throw var10;
                  }

                  os.close();
               } catch (Throwable var11) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var8) {
                        var11.addSuppressed(var8);
                     }
                  }

                  throw var11;
               }

               if (is != null) {
                  is.close();
               }
            } catch (Exception var12) {
               LOG.warn("Error while trying to write out error file to " + errorFile.getName());
            }
         }

      }
   }

   private void handleFatalException(Exception ex, RemoteFile next) throws StageException {
      if (ex instanceof FileSystemException) {
         LOG.info("FileSystemException '{}'", ex.getMessage());
      }

      if (ex instanceof SFTPException) {
         LOG.info("SFTPException '{}'", ex.getMessage());
      }

      if (next != null) {
         LOG.error("Error while attempting to parse file: " + next.getFilePath(), ex);
         ((Source.Context)this.getContext()).reportError(ex);
      }

      if (ex instanceof FileNotFoundException) {
         LOG.warn("File: {} was found in listing, but is not downloadable", next != null ? next.getFilePath() : "(null)", ex);
      }

      if (!(ex instanceof ClosedByInterruptException) && !(ex.getCause() instanceof ClosedByInterruptException)) {
         try {
            if (this.parser != null) {
               this.parser.close();
            }
         } catch (IOException var19) {
            LOG.error("Error while closing parser", var19);
         } finally {
            this.parser = null;
         }

         try {
            if (this.currentStream != null) {
               this.currentStream.close();
            }
         } catch (IOException var17) {
            LOG.error("Error while closing stream", var17);
         } finally {
            this.currentStream = null;
         }

         String exOffset;
         if (ex instanceof OverrunException) {
            exOffset = String.valueOf(((OverrunException)ex).getStreamOffset());
         } else {
            try {
               exOffset = this.parser != null ? this.parser.getOffset() : "null";
            } catch (IOException var16) {
               exOffset = "null";
            }
         }

         switch (((Source.Context)this.getContext()).getOnErrorRecord()) {
            case DISCARD:
               break;
            case TO_ERROR:
               this.moveFileToError(next);
               break;
            case STOP_PIPELINE:
               if (this.currentOffset != null) {
                  throw new StageException(Errors.REMOTE_DOWNLOAD_02, new Object[]{this.currentOffset.fileName, exOffset, ex});
               }

               throw new StageException(Errors.REMOTE_DOWNLOAD_03, new Object[]{ex});
            default:
               throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{((Source.Context)this.getContext()).getOnErrorRecord(), ex}));
         }
      }

   }

   private Optional getNextFile() throws IOException {
      if (this.fileQueue.isEmpty()) {
         this.queueFiles();
      }

      Optional nextFile = Optional.empty();
      if (!this.fileQueue.isEmpty()) {
         nextFile = Optional.ofNullable((RemoteFile)this.fileQueue.pollFirst());
      } else {
         try {
            LOG.debug("No new files available, waiting {} ms.", this.conf.basic.maxWaitTime);
            Thread.sleep((long)this.conf.basic.maxWaitTime);
         } catch (InterruptedException var3) {
            LOG.debug("Interrupted while waiting for new files: {}", var3.getMessage());
         }
      }

      return nextFile;
   }

   private void queueFiles() throws IOException {
      LOG.info("Start queuing files...");
      this.delegate.queueFiles(this, this.fileQueue, this.fileFilter);
   }

   public boolean shouldQueue(RemoteFile remoteFile) {
      boolean shouldQueue = false;
      if (this.currentOffset == null) {
         LOG.trace("Initial file: {}", remoteFile.getFilePath());
         shouldQueue = true;
      } else if (remoteFile.getFilePath().equals(this.currentOffset.fileName) && !this.currentOffset.getOffset().equals("-1")) {
         LOG.trace("Offset not complete: {}. Re-queueing.", remoteFile.getFilePath());
         shouldQueue = true;
      } else if (remoteFile.getLastModified() > this.currentOffset.timestamp && !remoteFile.getFilePath().equals(this.currentOffset.fileName)) {
         LOG.trace("Updated file: {}", remoteFile.getFilePath());
         shouldQueue = true;
      } else if (remoteFile.getLastModified() == this.currentOffset.timestamp && remoteFile.getFilePath().compareTo(this.currentOffset.fileName) > 0) {
         LOG.trace("Same timestamp as currentOffset, lexicographically higher file: {}", remoteFile.getFilePath());
         shouldQueue = true;
      }

      return shouldQueue;
   }

   public void destroy() {
      LOG.info(Utils.format("Destroying {}", new Object[]{this.getInfo().getInstanceName()}));

      try {
         IOUtils.closeQuietly(this.currentStream);
         IOUtils.closeQuietly(this.parser);
         if (this.delegate != null) {
            this.delegate.close();
         }
      } catch (IOException var5) {
         LOG.warn("Error during destroy", var5);
      } finally {
         this.delegate = null;
         this.currentStream = null;
         this.parser = null;
         this.currentOffset = null;
         this.next = null;
         this.fileFilter = null;
      }

   }

   private void sendLineageEvent(RemoteFile next) {
      LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, next.getFilePath());
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.FTP.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.conf.filePattern);
      Map props = new HashMap();
      props.put("Resource URL", this.conf.remoteConfig.connection.remoteAddress);
      event.setProperties(props);
      ((Source.Context)this.getContext()).publishLineageEvent(event);
   }

   void publishLineageEvent() {
      LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.FTP.name());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, ((Source.Context)this.getContext()).getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.conf.remoteConfig.connection.remoteAddress);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.FILE.getLabel());
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), StringUtils.join(new Serializable[]{this.conf.remoteConfig.connection.remoteAddress, '/', this.conf.filePattern}));
      event.setProperties(props);
      ((Source.Context)this.getContext()).publishLineageEvent(event);
   }

   @VisibleForTesting
   RemoteDownloadSourceDelegate getDelegate() {
      return this.delegate;
   }

   @VisibleForTesting
   void setDelegate(RemoteDownloadSourceDelegate delegate) {
      this.delegate = delegate;
   }

   @VisibleForTesting
   Offset getCurrentOffset() {
      return this.currentOffset;
   }

   @VisibleForTesting
   void setCurrentOffset(Offset currentOffset) {
      this.currentOffset = currentOffset;
   }
}
