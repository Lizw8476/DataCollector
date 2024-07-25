package com.streamsets.pipeline.stage.origin.logtail;

import com.codahale.metrics.Counter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.FileRollMode;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.io.FileEvent;
import com.streamsets.pipeline.lib.io.FileLine;
import com.streamsets.pipeline.lib.io.LiveFile;
import com.streamsets.pipeline.lib.io.LiveFileChunk;
import com.streamsets.pipeline.lib.io.MultiFileInfo;
import com.streamsets.pipeline.lib.io.MultiFileReader;
import com.streamsets.pipeline.lib.io.RollMode;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileTailSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(FileTailSource.class);
   public static final String FILE_TAIL_CONF_PREFIX = "conf.";
   public static final String FILE_TAIL_DATA_FORMAT_CONFIG_PREFIX = "conf.dataFormatConfig.";
   private static final String OFFSETS_LAG = "offsets.lag";
   private static final String PENDING_FILES = "pending.files";
   private final FileTailConfigBean conf;
   private final int scanIntervalSecs;
   private boolean checkBatchSize;
   private MultiFileReader multiDirReader;
   private long maxWaitTimeMillis;
   private ErrorRecordHandler errorRecordHandler;
   private DataParserFactory parserFactory;
   private String outputLane;
   private String metadataLane;
   private Map offsetLagMetric;
   private Map pendingFilesMetric;
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

   public FileTailSource(FileTailConfigBean conf) {
      this(conf, 20);
   }

   FileTailSource(FileTailConfigBean conf, int scanIntervalSecs) {
      this.checkBatchSize = true;
      this.conf = conf;
      this.scanIntervalSecs = scanIntervalSecs;
   }

   private boolean validateFileInfo(FileInfo fileInfo, List issues) {
      boolean ok = true;
      String fileName = Paths.get(fileInfo.fileFullPath).getFileName().toString();
      String token = fileInfo.fileRollMode.getTokenForPattern();
      if (!this.validateFilePathNoNull(fileInfo, fileName, issues)) {
         return false;
      } else {
         ok &= this.validateTokenConfiguration(fileInfo, issues, fileName, token);
         return ok;
      }
   }

   private boolean validateFilePathNoNull(FileInfo fileInfo, String fileName, List issues) {
      if (fileName != null && !fileName.isEmpty()) {
         return true;
      } else {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_20, new Object[]{fileInfo.fileFullPath}));
         return false;
      }
   }

   private boolean validateTokenConfiguration(FileInfo fileInfo, List issues, String fileName, String token) {
      boolean ok = true;
      String fileParentDir = Paths.get(fileInfo.fileFullPath).getParent().toString();
      if (!token.isEmpty()) {
         if (fileParentDir.contains(token)) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_16, new Object[]{fileInfo.fileFullPath, fileInfo.fileRollMode.getTokenForPattern()}));
            ok = false;
         }

         if (!fileName.contains(token)) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_08, new Object[]{fileInfo.fileFullPath, fileInfo.fileRollMode.getTokenForPattern(), fileName}));
            ok = false;
         }
      }

      if (ok && fileInfo.fileRollMode == FileRollMode.PATTERN) {
         if (fileInfo.patternForToken != null && !fileInfo.patternForToken.isEmpty()) {
            ok &= this.validatePatternIsValidRegex(fileInfo, issues);
         } else {
            ok &= false;
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_08, new Object[]{fileInfo.fileFullPath}));
         }

         if (ok && fileInfo.firstFile != null && !fileInfo.firstFile.isEmpty()) {
            RollMode rollMode = fileInfo.fileRollMode.createRollMode(fileInfo.fileFullPath, fileInfo.patternForToken);
            if (!rollMode.isFirstAcceptable(fileInfo.firstFile)) {
               ok = false;
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_19, new Object[]{fileInfo.fileFullPath}));
            }
         }
      }

      return ok;
   }

   private boolean validatePatternIsValidRegex(FileInfo fileInfo, List issues) {
      try {
         Pattern.compile(fileInfo.patternForToken);
         return true;
      } catch (PatternSyntaxException var4) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_09, new Object[]{fileInfo.fileFullPath, fileInfo.patternForToken, var4.toString()}));
         return false;
      }
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      if (this.conf.postProcessing == PostProcessingOptions.ARCHIVE) {
         if (this.conf.archiveDir != null && !this.conf.archiveDir.isEmpty()) {
            File dir = new File(this.conf.archiveDir);
            if (!dir.exists()) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.POST_PROCESSING.name(), "conf.archiveDir", Errors.TAIL_06, new Object[0]));
            }

            if (!dir.isDirectory()) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.POST_PROCESSING.name(), "conf.archiveDir", Errors.TAIL_07, new Object[0]));
            }
         } else {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.POST_PROCESSING.name(), "conf.archiveDir", Errors.TAIL_05, new Object[0]));
         }
      }

      if (this.conf.fileInfos.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_01, new Object[0]));
      } else {
         Set fileKeys = new LinkedHashSet();
         List dirInfos = new ArrayList();
         Iterator var4 = this.conf.fileInfos.iterator();

         while(var4.hasNext()) {
            FileInfo fileInfo = (FileInfo)var4.next();
            if (this.validateFileInfo(fileInfo, issues)) {
               MultiFileInfo directoryInfo = new MultiFileInfo(fileInfo.tag, fileInfo.fileFullPath, fileInfo.fileRollMode, fileInfo.patternForToken, fileInfo.firstFile, this.conf.multiLineMainPattern);
               dirInfos.add(directoryInfo);
               if (fileKeys.contains(directoryInfo.getFileKey())) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_04, new Object[]{fileInfo.fileFullPath}));
               }

               fileKeys.add(directoryInfo.getFileKey());
            }
         }

         if (!dirInfos.isEmpty()) {
            try {
               int maxLineLength = Integer.MAX_VALUE;
               if (this.conf.dataFormat == DataFormat.TEXT) {
                  maxLineLength = this.conf.dataFormatConfig.textMaxLineLen;
               } else if (this.conf.dataFormat == DataFormat.JSON) {
                  maxLineLength = this.conf.dataFormatConfig.jsonMaxObjectLen;
               } else if (this.conf.dataFormat == DataFormat.LOG) {
                  maxLineLength = this.conf.dataFormatConfig.logMaxObjectLen;
               }

               int scanIntervalSecs = ((Source.Context)this.getContext()).isPreview() ? 0 : this.scanIntervalSecs;
               this.multiDirReader = new MultiFileReader(dirInfos, Charset.forName(this.conf.dataFormatConfig.charset), maxLineLength, this.conf.postProcessing, this.conf.archiveDir, true, scanIntervalSecs, this.conf.allowLateDirectories, ((Source.Context)this.getContext()).isPreview());
            } catch (IOException var7) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "conf.fileInfos", Errors.TAIL_02, new Object[]{var7.toString(), var7}));
            }
         }
      }

      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.FILES.name(), "conf.dataFormatConfig.", !this.conf.multiLineMainPattern.isEmpty(), issues);
      this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      this.maxWaitTimeMillis = (long)(this.conf.maxWaitTimeSecs * 1000);
      this.outputLane = (String)((Source.Context)this.getContext()).getOutputLanes().get(0);
      this.metadataLane = (String)((Source.Context)this.getContext()).getOutputLanes().get(1);
      this.offsetLagMetric = new HashMap();
      this.pendingFilesMetric = new HashMap();
      return issues;
   }

   public void destroy() {
      IOUtils.closeQuietly(this.multiDirReader);
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      super.destroy();
   }

   private Map deserializeOffsetMap(String lastSourceOffset) throws StageException {
      Object map;
      if (lastSourceOffset == null) {
         map = new HashMap();
      } else {
         try {
            map = (Map)OBJECT_MAPPER.readValue(lastSourceOffset, Map.class);
         } catch (IOException var4) {
            throw new StageException(Errors.TAIL_10, new Object[]{var4.toString(), var4});
         }
      }

      return (Map)map;
   }

   private String serializeOffsetMap(Map map) throws StageException {
      try {
         return OBJECT_MAPPER.writeValueAsString(map);
      } catch (IOException var3) {
         throw new StageException(Errors.TAIL_13, new Object[]{var3.toString(), var3});
      }
   }

   private boolean isTimeout(long startTime) {
      return System.currentTimeMillis() - startTime > this.maxWaitTimeMillis;
   }

   private long getRemainingWaitTime(long startTime) {
      long remaining = this.maxWaitTimeMillis - (System.currentTimeMillis() - startTime);
      return remaining > 0L ? remaining : 0L;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int recordCounter = 0;
      long startTime = System.currentTimeMillis();
      maxBatchSize = Math.min(this.conf.batchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.batchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.TAIL_30, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      Map offsetMap = this.deserializeOffsetMap(lastSourceOffset);
      boolean offsetSet = false;

      while(!offsetSet) {
         try {
            this.multiDirReader.setOffsets(offsetMap);
            offsetSet = true;
         } catch (IOException var23) {
            LOG.warn("Error while creating reading previous offset: {}", var23.toString(), var23);
            this.multiDirReader.purge();
         }
      }

      String sourceId;
      while(recordCounter < maxBatchSize && !this.isTimeout(startTime)) {
         LiveFileChunk chunk = this.multiDirReader.next(this.getRemainingWaitTime(startTime));
         if (chunk != null) {
            String tag = chunk.getTag();
            tag = tag != null && tag.isEmpty() ? null : tag;
            String liveFileStr = chunk.getFile().serialize();
            List lines = chunk.getLines();
            int truncatedLine = chunk.isTruncated() ? lines.size() - 1 : -1;

            for(int i = 0; i < lines.size(); ++i) {
               FileLine line = (FileLine)lines.get(i);
               sourceId = liveFileStr + "::" + line.getFileOffset();

               try {
                  DataParser parser = this.parserFactory.getParser(sourceId, line.getText());

                  try {
                     if (i == truncatedLine) {
                        parser.setTruncated();
                     }

                     Record record = parser.parse();
                     if (record != null) {
                        if (tag != null) {
                           record.getHeader().setAttribute("tag", tag);
                        }

                        record.getHeader().setAttribute("file", chunk.getFile().getPath().toString());
                        record.getHeader().setAttribute("filename", chunk.getFile().getPath().getFileName().toString());
                        record.getHeader().setAttribute("offset", String.valueOf(line.getFileOffset()));
                        record.getHeader().setAttribute("mtime", String.valueOf(Files.getLastModifiedTime(chunk.getFile().getPath()).toMillis()));
                        batchMaker.addRecord(record, new String[]{this.outputLane});
                        ++recordCounter;
                     }
                  } catch (Throwable var24) {
                     if (parser != null) {
                        try {
                           parser.close();
                        } catch (Throwable var22) {
                           var24.addSuppressed(var22);
                        }
                     }

                     throw var24;
                  }

                  if (parser != null) {
                     parser.close();
                  }
               } catch (DataParserException | IOException var25) {
                  this.errorRecordHandler.onError(Errors.TAIL_12, new Object[]{sourceId, var25.toString(), var25});
               }
            }
         }
      }

      boolean metadataGenerationFailure = false;
      Date now = new Date(startTime);
      Iterator var28 = this.multiDirReader.getEvents().iterator();

      while(var28.hasNext()) {
         FileEvent event = (FileEvent)var28.next();

         try {
            LiveFile file = event.getFile().refresh();
            Record metadataRecord = ((Source.Context)this.getContext()).createRecord("");
            Map map = new HashMap();
            map.put("fileName", Field.create(file.getPath().toString()));
            map.put("inode", Field.create(file.getINode()));
            map.put("time", Field.createDate(now));
            map.put("event", Field.create(event.getAction().name()));
            metadataRecord.set(Field.create(map));
            batchMaker.addRecord(metadataRecord, new String[]{this.metadataLane});
            sourceId = Utils.format("event:{}:{}:{}", new Object[]{event.getAction().name(), 1, file.getPath().toString()});
            EventRecord eventRecord = ((Source.Context)this.getContext()).createEventRecord(event.getAction().name(), 1, sourceId);
            eventRecord.set(Field.create(map));
            ((Source.Context)this.getContext()).toEvent(eventRecord);
         } catch (IOException var21) {
            LOG.warn("Error while creating metadata records: {}", var21.toString(), var21);
            metadataGenerationFailure = true;
         }
      }

      if (metadataGenerationFailure) {
         this.multiDirReader.purge();
      }

      boolean offsetExtracted = false;

      while(!offsetExtracted) {
         try {
            offsetMap = this.multiDirReader.getOffsets();
            offsetExtracted = true;
         } catch (IOException var20) {
            LOG.warn("Error while creating creating new offset: {}", var20.toString(), var20);
            this.multiDirReader.purge();
         }
      }

      this.calculateOffsetLagMetric(offsetMap);
      this.calculatePendingFilesMetric();
      return this.serializeOffsetMap(offsetMap);
   }

   private void calibrateMetric(Map resultMap, Map metricMap, String metricPrefix) {
      Iterator var4 = resultMap.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry mapEntry = (Map.Entry)var4.next();
         String fileKey = (String)mapEntry.getKey();
         Long currValue = (Long)mapEntry.getValue();
         Counter counter = (Counter)metricMap.get(fileKey);
         if (counter == null) {
            counter = ((Source.Context)this.getContext()).createCounter(metricPrefix + "." + fileKey);
         }

         counter.inc(currValue - counter.getCount());
         metricMap.put(fileKey, counter);
      }

   }

   private void calculateOffsetLagMetric(Map offsetMap) {
      try {
         this.calibrateMetric(this.multiDirReader.getOffsetsLag(offsetMap), this.offsetLagMetric, "offsets.lag");
      } catch (IOException var3) {
         LOG.warn("Error while Calculating Offset Lag {}", var3.toString(), var3);
      }

   }

   private void calculatePendingFilesMetric() {
      try {
         this.calibrateMetric(this.multiDirReader.getPendingFiles(), this.pendingFilesMetric, "pending.files");
      } catch (IOException var2) {
         LOG.warn("Error while Calculating Pending Files Metric {}", var2.toString(), var2);
      }

   }
}
