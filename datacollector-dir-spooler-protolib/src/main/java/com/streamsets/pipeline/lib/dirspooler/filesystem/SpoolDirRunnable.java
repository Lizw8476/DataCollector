package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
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
import com.streamsets.pipeline.lib.dirspooler.BadSpoolFileException;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import com.streamsets.pipeline.lib.util.FileNameUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.nio.channels.ClosedByInterruptException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.TimeUnit;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpoolDirRunnable implements Runnable {
   public static final String SPOOL_DIR_METRICS = "Spool Directory Metrics for Thread - ";
   public static final String CURRENT_FILE = "Current File";
   public static final String SPOOL_DIR_THREAD_PREFIX = "Spool Directory Runner - ";
   public static final String PERMISSIONS = "permissions";
   private static final Logger LOG = LoggerFactory.getLogger(SpoolDirRunnable.class);
   private static final String THREAD_NAME = "Thread Name";
   private static final String STATUS = "Status";
   private static final String OFFSET = "Current Offset";
   private static final String MINUS_ONE = "-1";
   private static final String ZERO = "0";
   private static final String BASE_DIR = "baseDir";
   public static final String FILE_SEPARATOR = System.getProperty("file.separator");
   private final PushSource.Context context;
   private final int threadNumber;
   private final int batchSize;
   private final Map offsets;
   private final String lastSourceFileName;
   private final DirectorySpooler spooler;
   private final Map gaugeMap;
   private final boolean useLastModified;
   private final WrappedFileSystem fs;
   private final SpoolDirBaseContext spoolDirBaseContext;
   private DataParser parser;
   private SpoolDirConfigBean conf;
   private DataParserFactory parserFactory;
   private ELEval rateLimitElEval;
   private ELVars rateLimitElVars;
   private boolean shouldSendNoMoreDataEvent;
   private long noMoreDataRecordCount;
   private long noMoreDataErrorCount;
   private long noMoreDataFileCount;
   private long perFileRecordCount;
   private long perFileErrorCount;
   private long totalFiles;
   private WrappedFile currentFile;

   public SpoolDirRunnable(PushSource.Context context, int threadNumber, int batchSize, Map offsets, String lastSourcFileName, DirectorySpooler spooler, SpoolDirConfigBean conf, WrappedFileSystem fs, SpoolDirBaseContext spoolDirBaseContext) {
      this.context = context;
      this.threadNumber = threadNumber;
      this.batchSize = batchSize;
      this.offsets = offsets;
      this.lastSourceFileName = lastSourcFileName;
      this.spooler = spooler;
      this.conf = conf;
      this.parserFactory = conf.dataFormatConfig.getParserFactory();
      this.shouldSendNoMoreDataEvent = false;
      this.rateLimitElEval = FileRefUtil.createElEvalForRateLimit(context);
      this.rateLimitElVars = context.createELVars();
      this.useLastModified = conf.useLastModified == FileOrdering.TIMESTAMP;
      this.fs = fs;
      this.spoolDirBaseContext = spoolDirBaseContext;
      this.gaugeMap = (Map)context.createGauge("Spool Directory Metrics for Thread - " + threadNumber).getValue();
   }

   public void run() {
      Thread.currentThread().setName("Spool Directory Runner - " + this.threadNumber);
      this.initGaugeIfNeeded();
      Offset offset = (Offset)this.offsets.get(this.lastSourceFileName);

      while(!this.context.isStopped()) {
         try {
            offset = this.produce(offset);
         } catch (StageException var3) {
            this.handleStageError(var3.getErrorCode(), var3);
         }
      }

      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      IOUtils.closeQuietly(this.parser);
   }

   private Offset produce(Offset lastSourceOffset) throws StageException {
      BatchContext batchContext = null;
      String file = lastSourceOffset.getRawFile();
      String lastSourceFile = file;
      String fullPath = this.processFullPath(file);
      String offset = lastSourceOffset.getOffset();

      boolean pickFileFromSpooler;
      try {
         if (this.hasToFetchNextFileFromSpooler(file, offset)) {
            this.updateGauge(SpoolDirRunnable.Status.SPOOLING, null);
            if (this.currentFile != null) {
               this.spooler.removeFileBeingProcessed(this.currentFile);
            }

            this.currentFile = null;

            try {
               WrappedFile nextAvailFile = null;

               do {
                  if (nextAvailFile != null) {
                     LOG.warn("Ignoring file '{}' in spool directory as is lesser than offset file '{}'", nextAvailFile.getAbsolutePath(), fullPath);
                     this.spooler.removeFileBeingProcessed(nextAvailFile);
                  }

                  nextAvailFile = this.spooler.poolForFile(this.conf.poolingTimeoutSecs, TimeUnit.SECONDS);
               } while(!this.isFileFromSpoolerEligible(nextAvailFile, fullPath, offset));

               if (nextAvailFile == null) {
                  LOG.debug("No new file available in spool directory after '{}' secs, producing empty batch", this.conf.poolingTimeoutSecs);
                  this.shouldSendNoMoreDataEvent = true;
               } else {
                  this.shouldSendNoMoreDataEvent = false;
                  this.currentFile = nextAvailFile;
                  pickFileFromSpooler = false;
                  if (file == null) {
                     pickFileFromSpooler = true;
                  } else if (this.useLastModified) {
                     try {
                        WrappedFile fileObject = SpoolDirUtil.getFileFromOffsetFile(this.fs, this.spooler.getSpoolDir(), file);
                        if (SpoolDirUtil.compareFiles(this.fs, nextAvailFile, fileObject)) {
                           pickFileFromSpooler = true;
                        }
                     } catch (NoSuchFileException var12) {
                        pickFileFromSpooler = true;
                     }
                  } else if (this.processFullPath(nextAvailFile.getAbsolutePath()).compareTo(this.processFullPath(file)) > 0) {
                     pickFileFromSpooler = true;
                  }

                  if (pickFileFromSpooler) {
                     file = this.currentFile.getAbsolutePath();
                     if (this.conf.processSubdirectories) {
                        file = SpoolDirUtil.getFilenameForOffsetFile(this.currentFile.toString(), this.spooler.getSpoolDir());
                     }

                     String fileName = SpoolDirUtil.getFilenameForOffsetFile(this.currentFile.toString(), this.spooler.getSpoolDir());
                     if (this.offsets.containsKey(fileName)) {
                        offset = ((Offset)this.offsets.get(fileName)).getOffset();
                     } else {
                        offset = "0";
                     }
                  }
               }

               if (this.currentFile != null && !offset.equals("-1")) {
                  this.perFileRecordCount = 0L;
                  this.perFileErrorCount = 0L;
                  batchContext = this.context.startBatch();
                  NewFileEvent.EVENT_CREATOR.create(this.context, batchContext).with("filepath", this.currentFile.getAbsolutePath()).createAndSend();
                  ++this.noMoreDataFileCount;
                  ++this.totalFiles;
               }
            } catch (InterruptedException var13) {
               LOG.warn("Pooling interrupted");
               Thread.currentThread().interrupt();
            }
         }
      } catch (IOException var14) {
         LOG.error(var14.toString(), var14);
      }

      if (this.currentFile != null && !offset.equals("-1")) {
         try {
            this.updateGauge(SpoolDirRunnable.Status.READING, offset);
            if (batchContext == null) {
               batchContext = this.context.startBatch();
            }

            offset = this.generateBatch(this.currentFile, offset, this.batchSize, batchContext);
            if ("-1".equals(offset)) {
               FinishedFileEvent.EVENT_CREATOR.create(this.context, batchContext).with("filepath", this.currentFile.getAbsolutePath()).with("error-count", this.perFileErrorCount).with("record-count", this.perFileRecordCount).createAndSend();
               LineageEvent event = this.context.createLineageEvent(LineageEventType.ENTITY_READ);
               event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.currentFile.getAbsolutePath());
               event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.LOCAL_FS.name());
               event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.conf.filePattern);
               Map props = new HashMap();
               props.put(LineageEventKeyType.ASSET.getLabel(), FileNameUtil.getExtension(this.currentFile.getAbsolutePath()));
               props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
               props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
               props.put(LineageEventKeyType.LEVEL_3.getLabel(), FileNameUtil.getBaseName(this.currentFile.getAbsolutePath()));
               props.put("Record Count", Long.toString(this.perFileRecordCount));
               event.setProperties(props);
               this.context.publishLineageEvent(event);
            }
         } catch (BadSpoolFileException var11) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
            LOG.error(ErrorLogFormatter.formatException(Errors.SPOOLDIR_01, var11, new Object[]{var11.getFile(), var11.getPos(), errorInformation}));
            this.context.reportError(Errors.SPOOLDIR_01, new Object[]{var11.getFile(), var11.getPos(), errorInformation, var11});

            try {
               this.spooler.handleFileAsError(this.currentFile);
               this.spooler.removeFileBeingProcessed(this.currentFile);
            } catch (IOException var10) {
               throw new StageException(Errors.SPOOLDIR_00, new Object[]{this.currentFile, var10.toString(), var10});
            }

            offset = "-1";
         }
      }

      if (this.shouldSendNoMoreDataEvent) {
         LOG.info("Setting no-more-data for thread {}.", this.threadNumber);
         batchContext = this.spoolDirBaseContext.setNoMoreData(this.threadNumber, true, batchContext, this.noMoreDataRecordCount, this.noMoreDataErrorCount, this.noMoreDataFileCount);
         this.noMoreDataRecordCount = 0L;
         this.noMoreDataErrorCount = 0L;
         this.noMoreDataFileCount = 0L;
      } else {
         this.spoolDirBaseContext.setNoMoreData(this.threadNumber, false, null, 0L, 0L, 0L);
      }

      Offset newOffset = new Offset("1", file, offset);
      pickFileFromSpooler = batchContext != null && this.context.processBatch(batchContext, newOffset.getFile(), newOffset.getOffsetString());
      if (pickFileFromSpooler && !this.context.isPreview()) {
         if (lastSourceFile != null && !lastSourceFile.equals(newOffset.getFile())) {
            this.context.commitOffset(lastSourceFile, null);
         }

         if (this.currentFile != null && newOffset.getOffset().equals("-1") && this.fs.exists(this.currentFile)) {
            this.spooler.doPostProcessing(this.currentFile);
         }
      }

      this.updateGauge(SpoolDirRunnable.Status.BATCH_GENERATED, offset);
      return newOffset;
   }

   private String processFullPath(String file) {
      if (file != null) {
         Path filePath = Paths.get(file);
         if (!filePath.isAbsolute()) {
            Utils.checkState(!SpoolDirUtil.isGlobPattern(this.spooler.getSpoolDir()), "[" + this.spooler.getSpoolDir() + "] is not supported with filename [" + file + "]");
            return (new StringJoiner(FILE_SEPARATOR)).add(this.spooler.getSpoolDir()).add(file).toString();
         } else {
            return file;
         }
      } else {
         return null;
      }
   }

   public String generateBatch(WrappedFile file, String offset, int maxBatchSize, BatchContext batchContext) throws StageException, BadSpoolFileException {
      BatchMaker batchMaker = batchContext.getBatchMaker();
      if (offset == null) {
         offset = "0";
      }

      String sourceFile = file.getFileName();
      ErrorRecordHandler errorRecordHandler = new DefaultErrorRecordHandler(this.context, batchContext);

      try {
         if (this.parser == null) {
            this.parser = SpoolDirUtil.getParser(this.fs, file, this.conf.dataFormat, this.parserFactory, offset, this.conf.dataFormatConfig.wholeFileMaxObjectLen, this.rateLimitElEval, this.rateLimitElVars, this.conf.dataFormatConfig.rateLimit);
         }

         Map recordHeaderAttr = this.generateHeaderAttrs(file);

         for(int i = 0; i < maxBatchSize; ++i) {
            try {
               Record record;
               try {
                  record = this.parser.parse();
               } catch (RecoverableDataParserException var24) {
                  record = var24.getUnparsedRecord();
                  recordHeaderAttr.put("offset", offset);
                  this.setHeaders(record, recordHeaderAttr);
                  errorRecordHandler.onError(new OnRecordErrorException(record, var24.getErrorCode(), var24.getParams()));
                  ++this.perFileErrorCount;
                  ++this.noMoreDataErrorCount;
                  continue;
               }

               if (record == null) {
                  this.parser.close();
                  this.parser = null;
                  offset = "-1";
                  break;
               }

               recordHeaderAttr.put("offset", offset);
               this.setHeaders(record, recordHeaderAttr);
               batchMaker.addRecord(record, new String[0]);
               offset = this.parser.getOffset();
               if (offset == null) {
                  offset = "0";
               }

               ++this.noMoreDataRecordCount;
               ++this.perFileRecordCount;
            } catch (ObjectLengthException var25) {
               String exOffset = offset;
               offset = this.parser != null ? this.parser.getOffset() : "-1";
               if (offset == null) {
                  offset = "0";
               }

               errorRecordHandler.onError(Errors.SPOOLDIR_02, new Object[]{sourceFile, exOffset, var25});
               ++this.perFileErrorCount;
               ++this.noMoreDataErrorCount;
            }
         }
      } catch (DataParserException | IOException var26) {
         if (!(var26 instanceof ClosedByInterruptException) && !(var26.getCause() instanceof ClosedByInterruptException)) {
            offset = "-1";
            String exOffset;
            if (var26 instanceof OverrunException) {
               exOffset = String.valueOf(((OverrunException)var26).getStreamOffset());
            } else {
               try {
                  exOffset = this.parser != null ? this.parser.getOffset() : "-1";
               } catch (IOException var23) {
                  LOG.warn("Could not get the file offset to report with error, reason: {}", var23.toString(), var26);
                  exOffset = "-1";
               }
            }

            switch (this.context.getOnErrorRecord()) {
               case DISCARD:
                  break;
               case TO_ERROR:
                  throw new BadSpoolFileException(file.getAbsolutePath(), exOffset, var26);
               case STOP_PIPELINE:
                  this.context.reportError(Errors.SPOOLDIR_04, new Object[]{sourceFile, exOffset, var26.toString(), var26});
                  throw new StageException(Errors.SPOOLDIR_04, new Object[]{sourceFile, exOffset, var26.toString()});
               default:
                  throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{this.context.getOnErrorRecord(), var26}));
            }
         }
      } finally {
         if ("-1".equals(offset) && this.parser != null) {
            try {
               this.parser.close();
               this.parser = null;
            } catch (IOException var22) {
            }
         }

      }

      return offset;
   }

   private boolean hasToFetchNextFileFromSpooler(String file, String offset) {
      boolean hasToFetch = false;
      if (this.currentFile == null || file == null) {
         hasToFetch = true;
      }

      if (!hasToFetch) {
         if (this.useLastModified) {
            try {
               if (SpoolDirUtil.compareFiles(this.fs, SpoolDirUtil.getFileFromOffsetFile(this.fs, this.spooler.getSpoolDir(), file), this.currentFile)) {
                  hasToFetch = true;
               } else if (!this.fs.exists(this.fs.getFile(this.spooler.getSpoolDir(), file)) && !this.currentFile.getAbsolutePath().equals(file)) {
                  hasToFetch = true;
               }
            } catch (IOException var5) {
               if (!this.currentFile.getAbsolutePath().equals(file)) {
                  hasToFetch = true;
               }
            }
         } else if (this.currentFile.getFileName().compareTo(file) < 0) {
            hasToFetch = true;
         }

         hasToFetch = hasToFetch || "-1".equals(offset);
      }

      return hasToFetch;
   }

   private boolean isFileFromSpoolerEligible(WrappedFile spoolerFile, String offsetFile, String offsetInFile) {
      if (spoolerFile == null) {
         return true;
      } else if (offsetFile == null) {
         return true;
      } else {
         String fileName = SpoolDirUtil.getFilenameForOffsetFile(spoolerFile.toString(), this.spooler.getSpoolDir());
         if (this.offsets.containsKey(fileName)) {
            offsetInFile = ((Offset)this.offsets.get(fileName)).getOffset();
            if (offsetInFile.equals("-1")) {
               return false;
            }
         } else {
            Iterator var5 = this.offsets.keySet().iterator();

            while(var5.hasNext()) {
               String offsetFileName = (String)var5.next();
               if (this.useLastModified) {
                  try {
                     WrappedFile fileFromOffsetFile = SpoolDirUtil.getFileFromOffsetFile(this.fs, this.spooler.getSpoolDir(), offsetFileName);
                     if (this.fs.exists(fileFromOffsetFile) && SpoolDirUtil.compareFiles(this.fs, fileFromOffsetFile, spoolerFile)) {
                        LOG.debug("File '{}' is less then offset file {}, ignoring", fileName, offsetFileName);
                        return false;
                     }
                  } catch (NoSuchFileException var9) {
                     LOG.warn("File form saved offsets does not exist. File is: '{}'. It has ben processed by another thread. Discarding file.", offsetFileName, var9);
                  } catch (IOException var10) {
                     LOG.warn("Error when getting information for saved offset to check if file is newer than current offset saved. Discarding offset: '{}'.", offsetFileName, var10);
                     return false;
                  }
               } else if (!offsetFileName.equals("NULL_FILE_ID-48496481-5dc5-46ce-9c31-3ab3e034730c") && offsetFileName.compareTo(fileName) > 0) {
                  LOG.debug("File '{}' is less then offset file {}, ignoring", fileName, offsetFileName);
                  return false;
               }
            }
         }

         if (spoolerFile.getAbsolutePath().compareTo(offsetFile) == 0 && !"-1".equals(offsetInFile)) {
            return true;
         } else {
            if (this.useLastModified) {
               try {
                  if (SpoolDirUtil.compareFiles(this.fs, spoolerFile, this.fs.getFile(offsetFile))) {
                     return true;
                  }
               } catch (IOException var8) {
                  return true;
               }
            } else if (spoolerFile.getAbsolutePath().compareTo(offsetFile) > 0) {
               return true;
            }

            return false;
         }
      }
   }

   private Map generateHeaderAttrs(WrappedFile file) throws IOException {
      Map recordHeaderAttr = new HashMap();
      recordHeaderAttr.put("file", file.getAbsolutePath());
      recordHeaderAttr.put("filename", file.getFileName());
      recordHeaderAttr.put("mtime", String.valueOf(this.fs.getLastModifiedTime(file)));
      recordHeaderAttr.put("baseDir", this.conf.spoolDir);
      return recordHeaderAttr;
   }

   private void setHeaders(Record record, Map<String, String> recordHeaderAttr) throws IOException {
      recordHeaderAttr.forEach((k, v) -> {
         record.getHeader().setAttribute(k, v.toString());
      });
   }

   private void initGaugeIfNeeded() {
      this.gaugeMap.put("Thread Name", Thread.currentThread().getName());
      this.gaugeMap.put("Status", "");
      this.gaugeMap.put("Current File", "");
   }

   private void updateGauge(Status status, String offset) {
      this.gaugeMap.put("Status", status.name());
      this.gaugeMap.put("Current File", this.currentFile == null ? "" : this.currentFile.getFileName());
      this.gaugeMap.put("Current Offset", offset == null ? "" : offset);
   }

   private void handleStageError(ErrorCode errorCode, Exception e) {
      String errorMessage = "Failure Happened";
      LOG.error("Failure Happened", e);

      try {
         (new DefaultErrorRecordHandler(this.context, this.context.startBatch())).onError(errorCode, new Object[]{e});
      } catch (StageException var5) {
         LOG.error("Error when routing to stage error", var5);
         Throwables.propagate(var5);
      }

   }

   private static enum Status {
      SPOOLING,
      READING,
      GENERATING_BATCH,
      BATCH_GENERATED;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{SPOOLING, READING, GENERATING_BATCH, BATCH_GENERATED};
      }
   }
}
