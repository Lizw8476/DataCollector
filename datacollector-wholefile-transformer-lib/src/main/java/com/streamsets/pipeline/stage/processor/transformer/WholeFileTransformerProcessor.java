package com.streamsets.pipeline.stage.processor.transformer;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.ChecksumAlgorithm;
import com.streamsets.pipeline.lib.converter.AvroParquetConstants;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.util.AvroToParquetConverterUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileStream;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;
import org.apache.hadoop.conf.Configuration;
import org.apache.parquet.Strings;
import org.apache.parquet.hadoop.ParquetWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WholeFileTransformerProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(WholeFileTransformerProcessor.class);
   private static final String FILENAME = "filename";
   private final JobConfig jobConfig;
   private ErrorRecordHandler errorRecordHandler;
   private Processor.Context context;
   private ParquetWriter parquetWriter;
   private ELEval compressionElEval;
   private ELEval rateLimitElEval;
   private ELEval tempDirElEval;
   private ELVars variables;

   public WholeFileTransformerProcessor(JobConfig jobConfig) {
      this.jobConfig = jobConfig;
   }

   protected List init() {
      List issues = super.init();
      if (Strings.isNullOrEmpty(this.jobConfig.tempDir)) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JOB.name(), "jobConfig.tempDir", Errors.CONVERT_02, new Object[0]));
      }

      this.context = (Processor.Context)this.getContext();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.tempDirElEval = this.context.createELEval("tempDir");
      this.compressionElEval = this.context.createELEval("compressionCodec");
      this.rateLimitElEval = FileRefUtil.createElEvalForRateLimit(this.getContext());
      this.variables = this.context.createELVars();
      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Path tempParquetFile = null;

      try {
         this.validateRecord(record);
         Map sourceFileMetaData = record.get("/fileInfo").getValueAsMap();
         if (sourceFileMetaData.get("filename") == null) {
            throw new TransformerStageCheckedException(Errors.CONVERT_03, new Object[]{"/fileInfo/filename"});
         }

         String sourceFileName = ((Field)sourceFileMetaData.get("filename")).getValueAsString();
         tempParquetFile = this.getAndValidateTempFilePath(record, sourceFileName);
         InputStream is = this.getAvroInputStream(record);
         DataFileStream fileReader = this.getFileReader(is, sourceFileName);
         this.writeParquet(sourceFileName, fileReader, tempParquetFile);
         Map metadata = this.generateHeaderAttrs(tempParquetFile);
         FileRef newFileRef = (new WholeFileTransformerFileRef.Builder()).filePath(tempParquetFile.toString()).bufferSize(this.jobConfig.wholeFileMaxObjectLen).rateLimit(FileRefUtil.evaluateAndGetRateLimit(this.rateLimitElEval, this.variables, this.jobConfig.rateLimit)).createMetrics(true).build();
         Field fileInfo = record.get("/fileInfo");
         record.set(FileRefUtil.getWholeFileRecordRootField(newFileRef, metadata));
         record.set("/sourceFileInfo", fileInfo);
         batchMaker.addRecord(record);
      } catch (TransformerStageCheckedException var12) {
         if (tempParquetFile != null) {
            try {
               this.handleOldTempFiles(tempParquetFile);
            } catch (IOException var11) {
               LOG.error("failed to delete temporary parquet file : {}", tempParquetFile.toString(), var11);
            }
         }

         LOG.error(var12.getMessage(), var12.getParams(), var12);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var12.getErrorCode(), var12.getParams()));
      }

   }

   private Map generateHeaderAttrs(Path file) throws StageException {
      try {
         Map recordHeaderAttr = new HashMap();
         recordHeaderAttr.put("file", file.toAbsolutePath());
         recordHeaderAttr.put("filename", file.getFileName());
         recordHeaderAttr.put("size", Files.size(file));
         recordHeaderAttr.put("mtime", Files.getLastModifiedTime(file));
         return recordHeaderAttr;
      } catch (IOException var3) {
         throw new TransformerStageCheckedException(Errors.CONVERT_09, new Object[]{var3.toString(), var3});
      }
   }

   private void validateRecord(Record record) throws StageException {
      try {
         FileRefUtil.validateWholeFileRecord(record);
      } catch (IllegalArgumentException var3) {
         throw new TransformerStageCheckedException(Errors.CONVERT_01, new Object[]{var3.toString(), var3});
      }
   }

   @VisibleForTesting
   Path getAndValidateTempFilePath(Record record, String sourceFileName) throws StageException {
      RecordEL.setRecordInContext(this.variables, record);

      String dirPath;
      try {
         dirPath = (String)resolveEL(this.tempDirElEval, this.variables, this.jobConfig.tempDir, String.class);
      } catch (ELEvalException var8) {
         throw new TransformerStageCheckedException(Errors.CONVERT_04, new Object[]{this.jobConfig.tempDir});
      }

      if (Strings.isNullOrEmpty(dirPath)) {
         throw new TransformerStageCheckedException(Errors.CONVERT_02, new Object[]{this.jobConfig.tempDir});
      } else if (Strings.isNullOrEmpty(sourceFileName)) {
         throw new TransformerStageCheckedException(Errors.CONVERT_03, new Object[]{"filename"});
      } else {
         String fileName = this.jobConfig.uniquePrefix + sourceFileName + this.jobConfig.fileNameSuffix;
         Path tempParquetFile = Paths.get(dirPath, fileName);
         if (!tempParquetFile.isAbsolute()) {
            throw new TransformerStageCheckedException(Errors.CONVERT_05, new Object[]{tempParquetFile});
         } else {
            try {
               if (!Files.exists(tempParquetFile.getParent(), new LinkOption[0])) {
                  Files.createDirectories(Paths.get(dirPath));
               }
            } catch (IOException var9) {
               throw new TransformerStageCheckedException(Errors.CONVERT_10, new Object[]{tempParquetFile.toString(), var9});
            }

            try {
               this.handleOldTempFiles(tempParquetFile);
               return tempParquetFile;
            } catch (IOException var7) {
               throw new TransformerStageCheckedException(Errors.CONVERT_06, new Object[]{tempParquetFile.toString(), var7});
            }
         }
      }
   }

   private void handleOldTempFiles(Path tempParquetFile) throws IOException {
      if (tempParquetFile == null) {
         LOG.warn("temporary parquet file is empty");
      } else {
         Files.deleteIfExists(tempParquetFile);
      }
   }

   private InputStream getAvroInputStream(Record record) throws StageException {
      try {
         FileRef fileRef = record.get("/fileRef").getValueAsFileRef();
         boolean includeChecksumInTheEvents = false;
         InputStream is = (InputStream)FileRefUtil.getReadableStream(this.getContext(), fileRef, InputStream.class, false, null, null);
         return is;
      } catch (IOException var5) {
         throw new TransformerStageCheckedException(Errors.CONVERT_07, new Object[]{var5.toString(), var5});
      }
   }

   private DataFileStream getFileReader(InputStream is, String sourceFileName) throws StageException {
      try {
         DatumReader reader = new GenericDatumReader();
         DataFileStream fileReader = new DataFileStream(is, reader);
         return fileReader;
      } catch (IOException var5) {
         throw new TransformerStageCheckedException(Errors.CONVERT_11, new Object[]{sourceFileName, var5});
      }
   }

   private void writeParquet(String sourceFileName, DataFileStream fileReader, Path tempParquetFile) throws StageException {
      long recordCount = 0L;
      Schema schema = fileReader.getSchema();
      LOG.debug("Start reading input file : {}", sourceFileName);

      try {
         Configuration jobConfiguration = new Configuration();
         String compressionCodecName = (String)this.compressionElEval.eval(this.variables, this.jobConfig.avroParquetConfig.compressionCodec, String.class);
         jobConfiguration.set(AvroParquetConstants.COMPRESSION_CODEC_NAME, compressionCodecName);
         jobConfiguration.setInt(AvroParquetConstants.ROW_GROUP_SIZE, this.jobConfig.avroParquetConfig.rowGroupSize);
         jobConfiguration.setInt(AvroParquetConstants.PAGE_SIZE, this.jobConfig.avroParquetConfig.pageSize);
         jobConfiguration.setInt(AvroParquetConstants.DICTIONARY_PAGE_SIZE, this.jobConfig.avroParquetConfig.dictionaryPageSize);
         jobConfiguration.setInt(AvroParquetConstants.MAX_PADDING_SIZE, this.jobConfig.avroParquetConfig.maxPaddingSize);
         ParquetWriter.Builder builder = AvroToParquetConverterUtil.initializeWriter(new org.apache.hadoop.fs.Path(tempParquetFile.toString()), schema, jobConfiguration);
         this.parquetWriter = builder.build();

         while(true) {
            if (!fileReader.hasNext()) {
               this.parquetWriter.close();
               break;
            }

            GenericRecord avroRecord = (GenericRecord)fileReader.next();
            this.parquetWriter.write(avroRecord);
            ++recordCount;
         }
      } catch (IOException var11) {
         throw new TransformerStageCheckedException(Errors.CONVERT_08, new Object[]{sourceFileName, recordCount, var11});
      }

      LOG.debug("Finished writing {} records to {}", recordCount, tempParquetFile.getFileName());
   }

   private static Object resolveEL(ELEval elEval, ELVars elVars, String configValue, Class returnType) throws ELEvalException {
      return elEval.eval(elVars, configValue, returnType);
   }
}
