package com.streamsets.pipeline.stage.destination.hdfs;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Meter;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.el.SdcEL;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.DataUtilEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import com.streamsets.pipeline.lib.hdfs.common.HdfsBaseConfigBean;
import com.streamsets.pipeline.stage.destination.hdfs.writer.ActiveRecordWriters;
import com.streamsets.pipeline.stage.destination.hdfs.writer.RecordWriterManager;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.io.IOException;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.avro.Schema;
import org.apache.hadoop.conf.Configurable;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.compress.CompressionCodec;
import org.apache.hadoop.security.UserGroupInformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsTargetConfigBean extends HdfsBaseConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsTargetConfigBean.class);
   private static final int MEGA_BYTE = 1048576;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "sdc-${sdc:id()}",
      label = "Files Prefix",
      description = "File name prefix",
      displayPosition = 105,
      group = "OUTPUT_FILES",
      displayMode = DisplayMode.ADVANCED,
      elDefs = {SdcEL.class}
   )
   public String uniquePrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Files Suffix",
      description = "File name suffix e.g.'txt'",
      displayPosition = 106,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES",
      dependsOn = "fileType",
      triggeredByValue = {"TEXT", "SEQUENCE_FILE"}
   )
   public String fileNameSuffix;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Directory in Header",
      description = "The directory is defined by the 'targetDirectory' record header attribute instead of the Directory Template configuration property.",
      displayPosition = 107,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES"
   )
   public boolean dirPathTemplateInHeader;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/tmp/out/${YYYY()}-${MM()}-${DD()}-${hh()}",
      label = "Directory Template",
      description = "Template for the creation of output directories. Valid variables are ${YYYY()}, ${MM()}, ${DD()}, ${hh()}, ${mm()}, ${ss()} and {record:value(“/field”)} for values in a field. Directories are created based on the smallest time unit variable used.",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "OUTPUT_FILES",
      elDefs = {RecordEL.class, TimeEL.class, ExtraTimeEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "dirPathTemplateInHeader",
      triggeredByValue = {"false"}
   )
   public String dirPathTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve directory paths",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${time:now()}",
      label = "Time Basis",
      description = "Time basis to use for a record. Enter an expression that evaluates to a datetime. To use the processing time, enter ${time:now()}. To use field values, use '${record:value(\"<filepath>\")}'.",
      displayPosition = 130,
      group = "OUTPUT_FILES",
      displayMode = DisplayMode.ADVANCED,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String timeDriver;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Max Records in File",
      description = "Number of records that triggers the creation of a new file. Use 0 to opt out.",
      displayPosition = 140,
      group = "OUTPUT_FILES",
      min = 0L,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "fileType",
      triggeredByValue = {"TEXT", "SEQUENCE_FILE"}
   )
   public long maxRecordsPerFile;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Max File Size (MB)",
      description = "Exceeding this size triggers the creation of a new file. Use 0 to opt out.",
      displayPosition = 150,
      group = "OUTPUT_FILES",
      min = 0L,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "fileType",
      triggeredByValue = {"TEXT", "SEQUENCE_FILE"}
   )
   public long maxFileSize;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${1 * HOURS}",
      label = "Idle Timeout",
      description = "Maximum time for a file to remain idle. After no records are written to a file for the specified time, the destination closes the file. Enter a number to specify a value in seconds. You can also use the MINUTES or HOURS constants in an expression. Use -1 to opt out of a timeout.",
      group = "OUTPUT_FILES",
      displayPosition = 155,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "fileType",
      triggeredByValue = {"TEXT", "SEQUENCE_FILE"}
   )
   public String idleTimeout;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Compression Codec",
      description = "",
      displayPosition = 160,
      group = "OUTPUT_FILES",
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "fileType",
   triggeredByValues = {"TEXT", "SEQUENCE_FILE"}
), @Dependency(
   configName = "dataFormat",
   triggeredByValues = {"BINARY", "DELIMITED", "JSON", "SDC_JSON", "PROTOBUF", "TEXT", "WHOLE_FILE"}
)}
   )
   @ValueChooserModel(CompressionChooserValues.class)
   public CompressionMode compression;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Compression Codec Class",
      description = "Use the full class name",
      displayPosition = 170,
      group = "OUTPUT_FILES",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "compression",
      triggeredByValue = {"OTHER"}
   )
   public String otherCompression;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TEXT",
      label = "File Type",
      description = "",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES"
   )
   @ValueChooserModel(FileTypeChooserValues.class)
   public HdfsFileType fileType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${uuid()}",
      label = "Sequence File Key",
      description = "Record key for creating Hadoop sequence files. Valid options are '${record:value(\"<field-path>\")}' or '${uuid()}'",
      displayPosition = 180,
      group = "OUTPUT_FILES",
      dependsOn = "fileType",
      triggeredByValue = {"SEQUENCE_FILE"},
      displayMode = DisplayMode.ADVANCED,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, DataUtilEL.class}
   )
   public String keyEl;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "BLOCK",
      label = "Compression Type",
      description = "Compression type if using a CompressionCodec",
      displayPosition = 190,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES",
      dependsOn = "fileType",
      triggeredByValue = {"SEQUENCE_FILE"}
   )
   @ValueChooserModel(HdfsSequenceFileCompressionTypeChooserValues.class)
   public HdfsSequenceFileCompressionType seqFileCompressionType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${1 * HOURS}",
      label = "Late Record Time Limit (secs)",
      description = "Time limit (in seconds) for a record to be written to the corresponding directory, if the limit is exceeded the record will be written to the current late records file. If a number is used it is considered seconds, it can be multiplied by 'MINUTES' or 'HOURS', ie: '${30 * MINUTES}'",
      displayPosition = 200,
      group = "LATE_RECORDS",
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String lateRecordsLimit;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Roll Attribute",
      description = "Closes the current file and creates a new file when processing a record with the specified roll attribute",
      displayPosition = 204,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES"
   )
   public boolean rollIfHeader;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "roll",
      label = "Roll Attribute Name",
      description = "Name of the roll attribute",
      displayPosition = 205,
      group = "OUTPUT_FILES",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "rollIfHeader",
      triggeredByValue = {"true"}
   )
   public String rollHeaderName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SEND_TO_ERROR",
      label = "Late Record Handling",
      description = "Action for records considered late.",
      displayPosition = 210,
      displayMode = DisplayMode.ADVANCED,
      group = "LATE_RECORDS"
   )
   @ValueChooserModel(LateRecordsActionChooserValues.class)
   public LateRecordsAction lateRecordsAction;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "/tmp/late/${YYYY()}-${MM()}-${DD()}",
      label = "Late Record Directory Template",
      description = "Template for the creation of late record directories. Valid variables are ${YYYY()}, ${MM()}, ${DD()}, ${hh()}, ${mm()}, ${ss()}.",
      displayPosition = 220,
      group = "LATE_RECORDS",
      dependsOn = "lateRecordsAction",
      triggeredByValue = {"SEND_TO_LATE_RECORDS_FILE"},
      displayMode = DisplayMode.ADVANCED,
      elDefs = {RecordEL.class, TimeEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String lateRecordsDirPathTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Validate Permissions",
      description = "When checked, the destination creates a test file in configured target directory to verify access privileges.",
      displayPosition = 230,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES"
   )
   public boolean hdfsPermissionCheck;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      label = "Permissions Expression",
      description = "Expression that determines the target file permissions.Should be a octal/symbolic representation of the permissions.",
      displayPosition = 460,
      group = "DATA_FORMAT",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "dataFormat",
      triggeredByValue = {"WHOLE_FILE"}
   )
   public String permissionEL = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Skip file recovery",
      defaultValue = "false",
      description = "Set to true to skip finding old temporary files that were written to and automatically recover them.",
      displayPosition = 1000,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT_FILES"
   )
   public boolean skipOldTempFileRecovery = false;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   private long lateRecordsLimitSecs;
   private long idleTimeSecs = -1L;
   private ActiveRecordWriters currentWriters;
   private ActiveRecordWriters lateWriters;
   private ELEval timeDriverElEval;
   private CompressionCodec compressionCodec;
   private Counter toHdfsRecordsCounter;
   private Meter toHdfsRecordsMeter;
   private Counter lateRecordsCounter;
   private Meter lateRecordsMeter;

   protected String getConfigBeanPrefix() {
      return "hdfsTargetConfigBean.";
   }

   public void init(Stage.Context context, List issues) {
      boolean hadoopFSValidated = this.validateHadoopFS(context, issues);
      String fileNameEL = "";
      this.lateRecordsLimitSecs = this.initTimeConfigs(context, "lateRecordsLimit", this.lateRecordsLimit, Groups.LATE_RECORDS, false, Errors.HADOOPFS_10, issues);
      if (this.idleTimeout != null && !this.idleTimeout.isEmpty()) {
         this.idleTimeSecs = this.initTimeConfigs(context, "idleTimeout", this.idleTimeout, Groups.OUTPUT_FILES, true, Errors.HADOOPFS_52, issues);
      }

      if (this.maxFileSize < 0L) {
         issues.add(context.createConfigIssue(Groups.LATE_RECORDS.name(), this.getConfigBeanPrefix() + "maxFileSize", Errors.HADOOPFS_08, new Object[0]));
      }

      if (this.maxRecordsPerFile < 0L) {
         issues.add(context.createConfigIssue(Groups.LATE_RECORDS.name(), this.getConfigBeanPrefix() + "maxRecordsPerFile", Errors.HADOOPFS_09, new Object[0]));
      }

      if (this.uniquePrefix == null) {
         this.uniquePrefix = "";
      }

      if (this.fileNameSuffix == null) {
         this.fileNameSuffix = "";
      } else if (this.fileType != HdfsFileType.WHOLE_FILE && (this.fileNameSuffix.startsWith(".") || this.fileNameSuffix.contains("/"))) {
         issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "fileNameSuffix", Errors.HADOOPFS_57, new Object[0]));
      }

      this.dataGeneratorFormatConfig.initFromCluster(context, this.dataFormat, Groups.OUTPUT_FILES.name(), this.getConfigBeanPrefix() + "dataGeneratorFormatConfig", issues, Schema.class.getPackage().getImplementationVersion());
      if (this.dataFormat == DataFormat.WHOLE_FILE || this.fileType == HdfsFileType.WHOLE_FILE) {
         this.validateStageForWholeFileFormat(context, issues);
         fileNameEL = this.dataGeneratorFormatConfig.fileNameEL;
      }

      SequenceFile.CompressionType compressionType = this.seqFileCompressionType != null ? this.seqFileCompressionType.getType() : null;

      try {
         switch (this.compression) {
            case OTHER:
               try {
                  Class klass = Thread.currentThread().getContextClassLoader().loadClass(this.otherCompression);
                  if (!CompressionCodec.class.isAssignableFrom(klass)) {
                     throw new StageException(Errors.HADOOPFS_04, new Object[]{this.otherCompression});
                  }

                  this.compressionCodec = (CompressionCodec)klass.newInstance();
               } catch (Exception var14) {
                  throw new StageException(Errors.HADOOPFS_05, new Object[]{this.otherCompression, var14.toString(), var14});
               }
            case NONE:
               break;
            default:
               try {
                  this.compressionCodec = (CompressionCodec)this.compression.getCodec().newInstance();
               } catch (InstantiationException | IllegalAccessException var13) {
                  LOG.info("Error: " + var13.getMessage(), var13.toString(), var13);
                  issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), null, Errors.HADOOPFS_48, new Object[]{var13.toString(), var13}));
               }
         }

         if (this.compressionCodec != null && this.compressionCodec instanceof Configurable) {
            ((Configurable)this.compressionCodec).setConf(this.hdfsConfiguration);
         }
      } catch (StageException var15) {
         LOG.info("Validation Error: " + var15.getMessage(), var15.toString(), var15);
         issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), null, var15.getErrorCode(), new Object[]{var15.toString(), var15}));
      }

      if (hadoopFSValidated) {
         String newLateRecordPath;
         RecordWriterManager mgr;
         try {
            mgr = new RecordWriterManager(this.fs, this.hdfsConfiguration, this.uniquePrefix, this.fileNameSuffix, this.dirPathTemplateInHeader, this.dirPathTemplate, TimeZone.getTimeZone(ZoneId.of(this.timeZoneID)), this.lateRecordsLimitSecs, this.maxFileSize * 1048576L, this.maxRecordsPerFile, this.fileType, this.compressionCodec, compressionType, this.keyEl, this.rollIfHeader, this.rollHeaderName, fileNameEL, this.dataGeneratorFormatConfig.wholeFileExistsAction, this.permissionEL, this.dataGeneratorFormatConfig.getDataGeneratorFactory(), (Target.Context)context, "dirPathTemplate");
            if (this.idleTimeSecs > 0L) {
               mgr.setIdleTimeoutSeconds(this.idleTimeSecs);
            }

            if (this.dirPathTemplateInHeader) {
               this.currentWriters = new ActiveRecordWriters(mgr);
            } else if (mgr.validateDirTemplate(Groups.OUTPUT_FILES.name(), "dirPathTemplate", this.getConfigBeanPrefix() + "dirPathTemplate", issues)) {
               newLateRecordPath = mgr.getDirPath(new Date()).toString();
               if (this.validateHadoopDir(context, this.getConfigBeanPrefix() + "dirPathTemplate", Groups.OUTPUT_FILES.name(), newLateRecordPath, issues)) {
                  this.currentWriters = new ActiveRecordWriters(mgr);
               }
            }
         } catch (Exception var12) {
            LOG.info("Validation Error: " + Errors.HADOOPFS_11.getMessage(), var12.toString(), var12);
            issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), null, Errors.HADOOPFS_11, new Object[]{var12.toString(), var12}));
         }

         if (this.lateRecordsDirPathTemplate != null && !this.lateRecordsDirPathTemplate.isEmpty()) {
            try {
               mgr = new RecordWriterManager(this.fs, this.hdfsConfiguration, this.uniquePrefix, this.fileNameSuffix, false, this.lateRecordsDirPathTemplate, TimeZone.getTimeZone(ZoneId.of(this.timeZoneID)), this.lateRecordsLimitSecs, this.maxFileSize * 1048576L, this.maxRecordsPerFile, this.fileType, this.compressionCodec, compressionType, this.keyEl, false, null, fileNameEL, this.dataGeneratorFormatConfig.wholeFileExistsAction, this.permissionEL, this.dataGeneratorFormatConfig.getDataGeneratorFactory(), (Target.Context)context, "lateRecordsDirPathTemplate");
               if (this.idleTimeSecs > 0L) {
                  mgr.setIdleTimeoutSeconds(this.idleTimeSecs);
               }

               if (mgr.validateDirTemplate(Groups.OUTPUT_FILES.name(), "lateRecordsDirPathTemplate", this.getConfigBeanPrefix() + "lateRecordsDirPathTemplate", issues)) {
                  newLateRecordPath = mgr.getDirPath(new Date()).toString();
                  if (this.lateRecordsAction == LateRecordsAction.SEND_TO_LATE_RECORDS_FILE && this.lateRecordsDirPathTemplate != null && !this.lateRecordsDirPathTemplate.isEmpty() && this.validateHadoopDir(context, this.getConfigBeanPrefix() + "lateRecordsDirPathTemplate", Groups.LATE_RECORDS.name(), newLateRecordPath, issues)) {
                     this.lateWriters = new ActiveRecordWriters(mgr);
                  }
               }
            } catch (Exception var11) {
               issues.add(context.createConfigIssue(Groups.LATE_RECORDS.name(), null, Errors.HADOOPFS_17, new Object[]{var11.toString(), var11}));
            }
         }
      }

      this.timeDriverElEval = context.createELEval("timeDriver");

      try {
         ELVars variables = context.createELVars();
         RecordEL.setRecordInContext(variables, context.createRecord("validationConfigs"));
         TimeNowEL.setTimeNowInContext(variables, new Date());
         context.parseEL(this.timeDriver);
         this.timeDriverElEval.eval(variables, this.timeDriver, Date.class);
      } catch (ELEvalException var10) {
         issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), this.getConfigBeanPrefix() + "timeDriver", Errors.HADOOPFS_19, new Object[]{var10.toString(), var10}));
      }

      if (this.rollIfHeader && (this.rollHeaderName == null || this.rollHeaderName.isEmpty())) {
         issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), this.getConfigBeanPrefix() + "rollHeaderName", Errors.HADOOPFS_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            this.userUgi.doAs(new PrivilegedExceptionAction() {
               public Void run() throws Exception {
                  HdfsTargetConfigBean.this.getCurrentWriters().commitOldFiles(HdfsTargetConfigBean.this.fs);
                  if (HdfsTargetConfigBean.this.getLateWriters() != null) {
                     HdfsTargetConfigBean.this.getLateWriters().commitOldFiles(HdfsTargetConfigBean.this.fs);
                  }

                  return null;
               }
            });
         } catch (Exception var9) {
            LOG.error("Exception while initializing bean configuration", var9);
            issues.add(context.createConfigIssue(null, null, Errors.HADOOPFS_23, new Object[]{var9.toString(), var9}));
         }

         this.toHdfsRecordsCounter = context.createCounter("toHdfsRecords");
         this.toHdfsRecordsMeter = context.createMeter("toHdfsRecords");
         this.lateRecordsCounter = context.createCounter("lateRecords");
         this.lateRecordsMeter = context.createMeter("lateRecords");
      }

      if (issues.isEmpty()) {
         try {
            this.recoveryOldTempFile(context);
         } catch (Exception var8) {
            LOG.error(Errors.HADOOPFS_59.getMessage(), var8.toString(), var8);
            issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), this.getConfigBeanPrefix() + "dirPathTemplate", Errors.HADOOPFS_59, new Object[]{var8.toString(), var8}));
         }
      }

   }

   public void destroy() {
      LOG.info("Destroy");

      try {
         if (this.userUgi != null) {
            this.userUgi.doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               try {
                  if (this.currentWriters != null) {
                     if (this.dataFormat != DataFormat.WHOLE_FILE) {
                        this.currentWriters.closeAll();
                     }

                     this.currentWriters.getWriterManager().issueCachedEvents();
                  }

                  if (this.lateWriters != null) {
                     if (this.dataFormat != DataFormat.WHOLE_FILE) {
                        this.lateWriters.closeAll();
                     }

                     this.lateWriters.getWriterManager().issueCachedEvents();
                  }
               } finally {
                  if (this.fs != null) {
                     this.fs.close();
                     this.fs = null;
                  }

               }

               return null;
            });
         }
      } catch (Exception var2) {
         LOG.warn("Error while closing FileSystem URI='{}': {}", new Object[]{this.hdfsUri, var2.toString(), var2});
      }

   }

   private long initTimeConfigs(Stage.Context context, String configName, String configuredValue, Groups configGroup, boolean allowNegOne, Errors errorCode, List issues) {
      long timeInSecs = 0L;

      try {
         ELEval timeEvaluator = context.createELEval(configName);
         context.parseEL(configuredValue);
         timeInSecs = (Long)timeEvaluator.eval(context.createELVars(), configuredValue, Long.class);
         if (timeInSecs <= 0L && (!allowNegOne || timeInSecs != -1L)) {
            issues.add(context.createConfigIssue(configGroup.name(), this.getConfigBeanPrefix() + configName, errorCode, new Object[0]));
         }
      } catch (Exception var11) {
         issues.add(context.createConfigIssue(configGroup.name(), this.getConfigBeanPrefix() + configName, Errors.HADOOPFS_06, new Object[]{configName, configuredValue, var11.toString(), var11}));
      }

      return timeInSecs;
   }

   Counter getToHdfsRecordsCounter() {
      return this.toHdfsRecordsCounter;
   }

   Meter getToHdfsRecordsMeter() {
      return this.toHdfsRecordsMeter;
   }

   Counter getLateRecordsCounter() {
      return this.lateRecordsCounter;
   }

   Meter getLateRecordsMeter() {
      return this.lateRecordsMeter;
   }

   String getTimeDriver() {
      return this.timeDriver;
   }

   ELEval getTimeDriverElEval() {
      return this.timeDriverElEval;
   }

   UserGroupInformation getUGI() {
      return this.userUgi;
   }

   protected ActiveRecordWriters getCurrentWriters() {
      return this.currentWriters;
   }

   protected ActiveRecordWriters getLateWriters() {
      return this.lateWriters;
   }

   @VisibleForTesting
   Configuration getHdfsConfiguration() {
      return this.hdfsConfiguration;
   }

   @VisibleForTesting
   CompressionCodec getCompressionCodec() throws StageException {
      return this.compressionCodec;
   }

   @VisibleForTesting
   long getLateRecordLimitSecs() {
      return this.lateRecordsLimitSecs;
   }

   protected void validateStageForWholeFileFormat(Stage.Context context, List issues) {
      this.maxFileSize = 0L;
      this.maxRecordsPerFile = 1L;
      this.idleTimeout = "-1";
      if (this.fileType != HdfsFileType.WHOLE_FILE) {
         issues.add(context.createConfigIssue(Groups.OUTPUT_FILES.name(), this.getConfigBeanPrefix() + "fileType", Errors.HADOOPFS_53, new Object[]{this.fileType, HdfsFileType.WHOLE_FILE.getLabel(), DataFormat.WHOLE_FILE.getLabel()}));
      }

      if (this.dataFormat != DataFormat.WHOLE_FILE) {
         issues.add(context.createConfigIssue(Groups.DATA_FORMAT.name(), this.getConfigBeanPrefix() + "dataFormat", Errors.HADOOPFS_60, new Object[]{this.dataFormat.name(), DataFormat.WHOLE_FILE.getLabel(), HdfsFileType.WHOLE_FILE.getLabel()}));
      }

   }

   protected boolean validateHadoopDir(final Stage.Context context, final String configName, final String configGroup, String dirPathTemplate, final List issues) {
      if (!dirPathTemplate.startsWith("/")) {
         issues.add(context.createConfigIssue(configGroup, configName, Errors.HADOOPFS_40, new Object[0]));
         return false;
      } else if (!this.hdfsPermissionCheck) {
         return true;
      } else {
         final AtomicBoolean ok = new AtomicBoolean(true);
         dirPathTemplate = dirPathTemplate.isEmpty() ? "/" : dirPathTemplate;

         try {
            final Path dir = new Path(dirPathTemplate);
            this.userUgi.doAs(new PrivilegedExceptionAction() {
               public Void run() throws Exception {
                  Path workDir;
                  if (!HdfsTargetConfigBean.this.fs.exists(dir)) {
                     for(workDir = dir; !HdfsTargetConfigBean.this.fs.exists(workDir); workDir = workDir.getParent()) {
                     }

                     workDir = new Path(workDir, "_sdc-dummy-" + UUID.randomUUID().toString());

                     try {
                        if (HdfsTargetConfigBean.this.fs.mkdirs(workDir)) {
                           HdfsTargetConfigBean.LOG.info("Creating dummy directory to validate permissions {}", workDir.toString());
                           HdfsTargetConfigBean.this.fs.delete(workDir, true);
                           ok.set(true);
                        } else {
                           issues.add(context.createConfigIssue(configGroup, configName, Errors.HADOOPFS_41, new Object[0]));
                           ok.set(false);
                        }
                     } catch (IOException var4) {
                        issues.add(context.createConfigIssue(configGroup, configName, Errors.HADOOPFS_42, new Object[]{var4.toString()}));
                        ok.set(false);
                     }
                  } else {
                     try {
                        workDir = new Path(dir, "_sdc-dummy-" + UUID.randomUUID().toString());
                        HdfsTargetConfigBean.this.fs.create(workDir).close();
                        HdfsTargetConfigBean.this.fs.delete(workDir, false);
                        ok.set(true);
                     } catch (IOException var3) {
                        issues.add(context.createConfigIssue(configGroup, configName, Errors.HADOOPFS_43, new Object[]{var3.toString()}));
                        ok.set(false);
                     }
                  }

                  return null;
               }
            });
         } catch (Exception var8) {
            issues.add(context.createConfigIssue(configGroup, configName, Errors.HADOOPFS_44, new Object[]{var8.toString()}));
            ok.set(false);
         }

         return ok.get();
      }
   }

   protected FileSystem createFileSystem() throws Exception {
      try {
         return (FileSystem)this.userUgi.doAs(new PrivilegedExceptionAction() {
            public FileSystem run() throws Exception {
               return FileSystem.newInstance(new URI(HdfsTargetConfigBean.this.hdfsUri), HdfsTargetConfigBean.this.hdfsConfiguration);
            }
         });
      } catch (IOException var3) {
         throw var3;
      } catch (RuntimeException var4) {
         Throwable cause = var4.getCause();
         if (cause instanceof Exception) {
            throw (Exception)cause;
         } else {
            throw var4;
         }
      }
   }

   private void recoveryOldTempFile(Stage.Context context) throws IOException, InterruptedException {
      if (!context.isPreview() && this.dataFormat != DataFormat.WHOLE_FILE && !this.skipOldTempFileRecovery && !this.dirPathTemplateInHeader && context.getRunnerId() == 0) {
         this.userUgi.doAs((PrivilegedExceptionAction<FileSystem>)() -> {
            this.getCurrentWriters().getWriterManager().handleAlreadyExistingFiles();
            return null;
         });
      }

   }
}
