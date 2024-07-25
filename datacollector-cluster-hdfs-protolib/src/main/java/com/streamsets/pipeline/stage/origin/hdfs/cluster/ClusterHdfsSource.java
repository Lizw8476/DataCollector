package com.streamsets.pipeline.stage.origin.hdfs.cluster;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.cluster.Consumer;
import com.streamsets.pipeline.cluster.ControlChannel;
import com.streamsets.pipeline.cluster.DataChannel;
import com.streamsets.pipeline.cluster.Producer;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.impl.OffsetAndResult;
import com.streamsets.pipeline.impl.Pair;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.file.DataFileWriter;
import org.apache.avro.file.FileReader;
import org.apache.avro.file.SeekableInput;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;
import org.apache.avro.mapred.FsInput;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.mapreduce.InputSplit;
import org.apache.hadoop.mapreduce.RecordReader;
import org.apache.hadoop.mapreduce.TaskAttemptContext;
import org.apache.hadoop.mapreduce.TaskAttemptID;
import org.apache.hadoop.mapreduce.lib.input.FileSplit;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.task.TaskAttemptContextImpl;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.security.UserGroupInformation.AuthenticationMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClusterHdfsSource extends BaseSource implements OffsetCommitter, ErrorListener, ClusterSource {
   static final String TEXTINPUTFORMAT_RECORD_DELIMITER = "textinputformat.record.delimiter";
   private static final Logger LOG = LoggerFactory.getLogger(ClusterHdfsSource.class);
   private static final String DATA_FORMAT_CONFIG_BEAN_PREFIX = "clusterHDFSConfigBean.dataFormatConfig.";
   private static final int PREVIEW_SIZE = 100;
   private static final String HDFS_DIR_LOCATIONS = "hdfsDirLocations";
   private static final String HADOOP_CONF_DIR = "hdfsConfDir";
   private static final String HDFS_URI = "hdfsUri";
   private static final String CORE_SITE_XML = "core-site.xml";
   private static final String YARN_SITE_XML = "yarn-site.xml";
   private static final String HDFS_SITE_XML = "hdfs-site.xml";
   private static final String MAPRED_SITE_XML = "mapred-site.xml";
   private static final String CLUSTER_HDFS_SOURCE_CONFIG = "cluster-hdfs-source.properties";
   private static final String REQUIRE_HADOOP_CONF_KEY = "require.hadoop.conf";
   private static final String REQUIRE_URI_AUTHORITY_KEY = "require.uri.authority";
   private static final boolean REQUIRE_HADOOP_CONF;
   private static final boolean REQUIRE_URI_AUTHORITY;
   private final Producer producer;
   private final Consumer consumer;
   private final Map previewBuffer;
   private final CountDownLatch countDownLatch;
   private final ClusterHdfsConfigBean conf;
   private Configuration hadoopConf;
   private ErrorRecordHandler errorRecordHandler;
   private DataParserFactory parserFactory;
   private UserGroupInformation userUgi;
   private long recordsProduced;
   private boolean hasHeader;
   private String proxyUser;
   private final Set visitedFiles;

   public ClusterHdfsSource(ClusterHdfsConfigBean conf) {
      ControlChannel controlChannel = new ControlChannel();
      DataChannel dataChannel = new DataChannel();
      this.producer = new Producer(controlChannel, dataChannel);
      this.consumer = new Consumer(controlChannel, dataChannel);
      this.recordsProduced = 0L;
      this.previewBuffer = new LinkedHashMap();
      this.countDownLatch = new CountDownLatch(1);
      this.conf = conf;
      this.visitedFiles = new HashSet();
   }

   public List init() {
      List issues = super.init();
      this.conf.dataFormatConfig.checkForInvalidAvroSchemaLookupMode(this.conf.dataFormat, "conf.dataFormatConfig", this.getContext(), issues);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.validateDelimitedConfigIfNeeded(issues);
      this.getHadoopConfiguration(issues);

      String awsSecretKey;
      try {
         awsSecretKey = this.conf.awsAccessKey.get();
         if (!awsSecretKey.isEmpty()) {
            this.hadoopConf.set("fs.s3a.access.key", awsSecretKey);
         }
      } catch (StageException var5) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("S3", "awsAccessKey", var5.getErrorCode(), var5.getParams()));
      }

      try {
         awsSecretKey = this.conf.awsSecretKey.get();
         if (!awsSecretKey.isEmpty()) {
            this.hadoopConf.set("fs.s3a.secret.key", awsSecretKey);
         }
      } catch (StageException var4) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("S3", "awsSecretKey", var4.getErrorCode(), var4.getParams()));
      }

      this.validateHadoopFS(issues);
      this.hadoopConf.set("mapreduce.input.fileinputformat.list-status.num-threads", "5");
      this.hadoopConf.set("mapreduce.input.fileinputformat.split.maxsize", String.valueOf(750000000));
      Iterator var6 = this.conf.hdfsConfigs.entrySet().iterator();

      while(var6.hasNext()) {
         Map.Entry config = (Map.Entry)var6.next();
         this.hadoopConf.set((String)config.getKey(), (String)config.getValue());
      }

      if (this.conf.dataFormat == DataFormat.TEXT && this.conf.dataFormatConfig.useCustomDelimiter) {
         this.hadoopConf.set("textinputformat.record.delimiter", this.conf.dataFormatConfig.customDelimiter);
      }

      List hdfsDirPaths = this.validateAndGetHdfsDirPaths(issues);
      this.hadoopConf.set("mapreduce.input.fileinputformat.inputdir", StringUtils.join(hdfsDirPaths, ","));
      this.hadoopConf.set("mapreduce.input.fileinputformat.input.dir.recursive", Boolean.toString(this.conf.recursive));
      CsvHeader originalCsvHeader = this.conf.dataFormatConfig.csvHeader;
      if (originalCsvHeader != null && originalCsvHeader == CsvHeader.IGNORE_HEADER) {
         this.conf.dataFormatConfig.csvHeader = CsvHeader.NO_HEADER;
      }

      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.dataFormatConfig.", issues);
      this.conf.dataFormatConfig.csvHeader = originalCsvHeader;
      this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      this.hasHeader = this.conf.dataFormat == DataFormat.DELIMITED && CsvHeader.NO_HEADER != this.conf.dataFormatConfig.csvHeader;
      LOG.error("Issues: {}", issues);
      return issues;
   }

   @VisibleForTesting
   List validateAndGetHdfsDirPaths(List issues) {
      List hdfsDirPaths = new ArrayList();
      if (!issues.isEmpty()) {
         return hdfsDirPaths;
      } else if (this.conf.hdfsDirLocations != null && !this.conf.hdfsDirLocations.isEmpty()) {
         Iterator var3 = this.conf.hdfsDirLocations.iterator();

         while(var3.hasNext()) {
            String hdfsDirLocation = (String)var3.next();
            Path ph = new Path(hdfsDirLocation);

            try {
               FileSystem fs = this.getFileSystemForInitDestroy(ph);

               label81: {
                  ArrayList var7;
                  label82: {
                     try {
                        hdfsDirPaths.add(ph);
                        if (fs.exists(ph)) {
                           if (!fs.getFileStatus(ph).isDirectory()) {
                              issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_15, new Object[]{hdfsDirLocation}));
                              var7 = hdfsDirPaths;
                              break label82;
                           }

                           this.checkForFiles(issues, hdfsDirLocation, fs, ph);
                           break label81;
                        }

                        issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_10, new Object[]{hdfsDirLocation}));
                        var7 = hdfsDirPaths;
                     } catch (Throwable var10) {
                        if (fs != null) {
                           try {
                              fs.close();
                           } catch (Throwable var9) {
                              var10.addSuppressed(var9);
                           }
                        }

                        throw var10;
                     }

                     if (fs != null) {
                        fs.close();
                     }

                     return var7;
                  }

                  if (fs != null) {
                     fs.close();
                  }

                  return var7;
               }

               if (fs != null) {
                  fs.close();
               }
            } catch (IOException var11) {
               LOG.warn("Error connecting to HDFS filesystem: " + var11, var11);
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_11, new Object[]{hdfsDirLocation, var11.toString(), var11}));
            }
         }

         return hdfsDirPaths;
      } else {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_18, new Object[0]));
         return hdfsDirPaths;
      }
   }

   private void checkForFiles(List issues, String hdfsDirLocation, FileSystem fs, Path ph) {
      try {
         FileStatus[] files = fs.listStatus(ph);
         if (files != null && files.length != 0) {
            if (((Source.Context)this.getContext()).isPreview()) {
               this.readInPreview(fs, files, issues);
            }
         } else {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_17, new Object[]{hdfsDirLocation}));
         }
      } catch (InterruptedException | IOException var6) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_09, new Object[]{hdfsDirLocation, var6.toString(), var6}));
      }

   }

   @VisibleForTesting
   void readInPreview(FileSystem fs, FileStatus[] files, List issues) throws IOException, InterruptedException {
      List queue = new LinkedList();
      Collections.addAll(queue, files);
      this.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
         while(this.previewBuffer.size() < 100 && !queue.isEmpty()) {
            FileStatus fileStatus = (FileStatus)queue.remove(0);
            if (fileStatus.isFile()) {
               this.readInPreview(fileStatus, issues);
            } else if (fileStatus.isDirectory()) {
               Path ph = fs.makeQualified(new Path(fileStatus.getPath().toString()));
               FileStatus[] subs = fs.listStatus(ph);
               Collections.addAll(queue, subs);
            }
         }

         return null;
      });
   }

   @VisibleForTesting
   void readInPreview(FileStatus fileStatus, List issues) {
      String path = fileStatus.getPath().toString();

      try {
         List buffer;
         if (this.conf.dataFormat == DataFormat.AVRO) {
            buffer = this.previewAvroBatch(fileStatus, 100);
         } else {
            buffer = this.previewTextBatch(fileStatus, 100);
         }

         for(int i = 0; i < buffer.size() && this.previewBuffer.size() < 100; ++i) {
            Map.Entry entry = (Map.Entry)buffer.get(i);
            this.previewBuffer.put(String.valueOf(entry.getKey()), entry.getValue());
         }
      } catch (InterruptedException | IOException var7) {
         LOG.warn(Utils.format(Errors.HADOOPFS_16.getMessage(), new Object[]{path, var7}), var7);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsDirLocations", Errors.HADOOPFS_16, new Object[]{path, var7.toString()}));
      }

   }

   @VisibleForTesting
   List previewTextBatch(FileStatus fileStatus, int batchSize) throws IOException, InterruptedException {
      int previewCount = this.previewBuffer.size();
      TextInputFormat textInputFormat = new TextInputFormat();
      long fileLength = fileStatus.getLen();
      List batch = new ArrayList();
      Path filePath = fileStatus.getPath();
      if (fileLength == 0L) {
         LOG.info("File length is 0 for {}", filePath);
         return batch;
      } else {
         long splitLength = fileLength < 2147483647L ? fileLength : 2147483647L;
         InputSplit fileSplit = new FileSplit(filePath, 0L, splitLength, (String[])null);
         TaskAttemptContext taskAttemptContext = new TaskAttemptContextImpl(this.hadoopConf, TaskAttemptID.forName("attempt_1439420318532_0011_m_000000_0"));
         RecordReader recordReader = textInputFormat.createRecordReader(fileSplit, taskAttemptContext);

         try {
            recordReader.initialize(fileSplit, taskAttemptContext);

            for(boolean hasNext = recordReader.nextKeyValue(); hasNext && batch.size() < batchSize && previewCount < batchSize; ++previewCount) {
               batch.add(new Pair(filePath.toUri().getPath() + "::" + recordReader.getCurrentKey(), String.valueOf(recordReader.getCurrentValue())));
               hasNext = recordReader.nextKeyValue();
            }
         } catch (Throwable var17) {
            if (recordReader != null) {
               try {
                  recordReader.close();
               } catch (Throwable var16) {
                  var17.addSuppressed(var16);
               }
            }

            throw var17;
         }

         if (recordReader != null) {
            recordReader.close();
         }

         return batch;
      }
   }

   private List previewAvroBatch(FileStatus fileStatus, int batchSize) throws IOException {
      int previewCount = this.previewBuffer.size();
      Path filePath = fileStatus.getPath();
      SeekableInput input = new FsInput(filePath, this.hadoopConf);
      DatumReader reader = new GenericDatumReader();
      List batch = new ArrayList();
      FileReader fileReader = DataFileReader.openReader(input, reader);

      try {
         for(int count = 0; fileReader.hasNext() && batch.size() < batchSize && previewCount < batchSize; ++previewCount) {
            GenericRecord datum = (GenericRecord)fileReader.next();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            DataFileWriter dataFileWriter = new DataFileWriter(new GenericDatumWriter(datum.getSchema()));

            try {
               dataFileWriter.create(datum.getSchema(), out);
               dataFileWriter.append(datum);
            } finally {
               dataFileWriter.close();
               out.close();
            }

            batch.add(new Pair(filePath.toUri().getPath() + "::" + count, out.toByteArray()));
            ++count;
         }
      } catch (Throwable var19) {
         if (fileReader != null) {
            try {
               fileReader.close();
            } catch (Throwable var17) {
               var19.addSuppressed(var17);
            }
         }

         throw var19;
      }

      if (fileReader != null) {
         fileReader.close();
      }

      return batch;
   }

   @VisibleForTesting
   Configuration getConfiguration() {
      return this.hadoopConf;
   }

   @VisibleForTesting
   protected void validateHadoopConfigFiles(File hadoopConfigDir, List issues) {
      List hadoopConfigFiles = ImmutableList.builder().add(new File(hadoopConfigDir, "core-site.xml")).add(new File(hadoopConfigDir, "hdfs-site.xml")).add(new File(hadoopConfigDir, "yarn-site.xml")).add(new File(hadoopConfigDir, "mapred-site.xml")).build();
      hadoopConfigFiles.forEach((file) -> {
         Optional var10000 = this.addHadoopConfigFile(file);
         Objects.requireNonNull(issues);
         var10000.ifPresent(issues::add);
      });
   }

   private void validateDelimitedConfigIfNeeded(List issues) {
      if (this.conf.dataFormat == DataFormat.DELIMITED && this.conf.dataFormatConfig.csvSkipStartLines != 0) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.dataFormatConfig.csvSkipStartLines", Errors.HADOOPFS_32, new Object[0]));
      }

   }

   private Optional addHadoopConfigFile(File file) {
      if (file.isFile()) {
         this.hadoopConf.addResource(new Path(file.getAbsolutePath()));
      } else {
         if (file.exists()) {
            return Optional.of(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_27, new Object[]{file.getAbsolutePath()}));
         }

         if (this.shouldHadoopConfigsExist()) {
            return Optional.of(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_30, new Object[]{file.getName()}));
         }
      }

      return Optional.empty();
   }

   protected boolean shouldHadoopConfigsExist() {
      return REQUIRE_HADOOP_CONF;
   }

   protected void getHadoopConfiguration(List issues) {
      this.hadoopConf = new Configuration();
      this.hadoopConf.setBoolean("fs.automatic.close", false);
      if (this.conf.hdfsKerberos) {
         this.hadoopConf.set("hadoop.security.authentication", AuthenticationMethod.KERBEROS.name());

         try {
            this.hadoopConf.set("dfs.namenode.kerberos.principal", "hdfs/_HOST@" + HadoopSecurityUtil.getDefaultRealm());
         } catch (Exception var5) {
            LOG.error(var5.toString(), var5);
            if (!this.conf.hdfsConfigs.containsKey("dfs.namenode.kerberos.principal")) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), null, Errors.HADOOPFS_28, new Object[]{var5.getMessage()}));
            }
         }
      }

      if (!Strings.isNullOrEmpty(this.conf.hdfsConfDir)) {
         File hadoopConfigDir = new File(this.conf.hdfsConfDir);
         if (hadoopConfigDir.isAbsolute()) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_29, new Object[]{this.conf.hdfsConfDir, this.conf.hdfsConfDir, ((Source.Context)this.getContext()).getResourcesDirectory()}));
         } else {
            try {
               hadoopConfigDir = (new File(((Source.Context)this.getContext()).getResourcesDirectory(), this.conf.hdfsConfDir)).getCanonicalFile();
               if (!hadoopConfigDir.getPath().startsWith((new File(((Source.Context)this.getContext()).getResourcesDirectory())).getCanonicalPath())) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_29, new Object[]{this.conf.hdfsConfDir, hadoopConfigDir.getAbsolutePath(), ((Source.Context)this.getContext()).getResourcesDirectory()}));
               }
            } catch (IOException var4) {
               LOG.error("Can't resolve configuration directory", var4);
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_26, new Object[]{this.conf.hdfsConfDir}));
            }
         }

         if (!hadoopConfigDir.exists()) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_25, new Object[]{hadoopConfigDir.getPath()}));
         } else if (!hadoopConfigDir.isDirectory()) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_26, new Object[]{hadoopConfigDir.getPath()}));
         } else {
            this.validateHadoopConfigFiles(hadoopConfigDir, issues);
         }
      } else if (this.shouldHadoopConfigsExist()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsConfDir", Errors.HADOOPFS_31, new Object[0]));
      }

      Iterator var6 = this.conf.hdfsConfigs.entrySet().iterator();

      while(var6.hasNext()) {
         Map.Entry config = (Map.Entry)var6.next();
         this.hadoopConf.set((String)config.getKey(), (String)config.getValue());
      }

   }

   @VisibleForTesting
   void validateHadoopFS(List issues) {
      if (!Strings.isNullOrEmpty(this.conf.hdfsUri)) {
         this.hadoopConf.set("fs.defaultFS", this.conf.hdfsUri);
      } else {
         String hdfsUriInConf = this.hadoopConf.get("fs.defaultFS");
         if (hdfsUriInConf == null) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsUri", Errors.HADOOPFS_19, new Object[0]));
            return;
         }

         this.conf.hdfsUri = hdfsUriInConf;
      }

      boolean validHadoopFsUri = this.validateHadoopFsURI(issues);
      StringBuilder logMessage = new StringBuilder();

      try {
         UserGroupInformation loginUgi = HadoopSecurityUtil.getLoginUser(this.hadoopConf);
         this.userUgi = HadoopSecurityUtil.getProxyUser(this.conf.hdfsUser, this.getContext(), loginUgi, issues, Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsUser");
         if (this.userUgi != loginUgi) {
            this.proxyUser = this.userUgi.getUserName();
            LOG.debug("Proxy user submitting cluster batch job is {}", this.proxyUser);
         }

         if (this.conf.hdfsKerberos) {
            logMessage.append("Using Kerberos");
            if (loginUgi.getAuthenticationMethod() != AuthenticationMethod.KERBEROS) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsKerberos", Errors.HADOOPFS_00, new Object[]{loginUgi.getAuthenticationMethod(), AuthenticationMethod.KERBEROS}));
            }
         } else {
            logMessage.append("Using Simple");
            this.hadoopConf.set("hadoop.security.authentication", AuthenticationMethod.SIMPLE.name());
         }

         if (validHadoopFsUri) {
            this.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               FileSystem fs = this.getFileSystemForInitDestroy(null);
               if (fs != null) {
                  fs.close();
               }

               return null;
            });
         }
      } catch (Exception var6) {
         LOG.info("Error connecting to FileSystem: " + var6, var6);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), null, Errors.HADOOPFS_11, new Object[]{this.conf.hdfsUri, String.valueOf(var6), var6}));
      }

      LOG.info("Authentication Config: {}", logMessage);
   }

   @VisibleForTesting
   protected boolean validateHadoopFsURI(List issues) {
      boolean validHadoopFsUri = true;
      if (this.conf.hdfsUri.contains("://")) {
         try {
            URI uri = new URI(this.conf.hdfsUri);
            if (this.isURIAuthorityRequired() && uri.getAuthority() == null) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsUri", Errors.HADOOPFS_13, new Object[]{this.conf.hdfsUri}));
               validHadoopFsUri = false;
            }
         } catch (Exception var4) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsUri", Errors.HADOOPFS_22, new Object[]{this.conf.hdfsUri, var4.getMessage(), var4}));
            validHadoopFsUri = false;
         }
      } else {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.HADOOP_FS.name(), "clusterHDFSConfigBean.hdfsUri", Errors.HADOOPFS_02, new Object[]{this.conf.hdfsUri}));
         validHadoopFsUri = false;
      }

      return validHadoopFsUri;
   }

   protected boolean isURIAuthorityRequired() {
      return REQUIRE_URI_AUTHORITY;
   }

   @VisibleForTesting
   FileSystem getFileSystemForInitDestroy(Path path) throws IOException {
      try {
         return (FileSystem)this.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
            return path != null ? FileSystem.newInstance(path.toUri(), this.hadoopConf) : FileSystem.newInstance(new URI(this.conf.hdfsUri), this.hadoopConf);
         });
      } catch (IOException var3) {
         throw var3;
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }
   }

   @VisibleForTesting
   UserGroupInformation getUGI() {
      return this.userUgi;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      OffsetAndResult offsetAndResult;
      int count;
      if (((Source.Context)this.getContext()).isPreview()) {
         List records = new ArrayList();
         count = 0;
         Iterator keys = this.previewBuffer.entrySet().iterator();

         while(true) {
            while(count < maxBatchSize && count < this.previewBuffer.size() && keys.hasNext()) {
               Map.Entry entry = (Map.Entry)keys.next();
               String[] keyParts = ((String)entry.getKey()).split("::");
               boolean isFirst = keyParts.length > 1 && "0".equals(keyParts[1]);
               if (this.hasHeader && count == 0 && isFirst) {
                  if (CsvHeader.WITH_HEADER == this.conf.dataFormatConfig.csvHeader) {
                     records.add(new Pair(entry.getValue(), null));
                  }
               } else {
                  records.add(new Pair(entry.getKey(), entry.getValue()));
                  ++count;
               }
            }

            offsetAndResult = new OffsetAndResult(this.recordsProduced, records);
            break;
         }
      } else {
         offsetAndResult = this.consumer.take();
      }

      if (offsetAndResult == null) {
         LOG.info("Received null batch, returning null");
         return null;
      } else {
         String messageId = null;
         count = 0;
         String header = null;
         Iterator var15 = offsetAndResult.getResult().iterator();

         while(var15.hasNext()) {
            Map.Entry message = (Map.Entry)var15.next();
            ++count;
            messageId = String.valueOf(message.getKey());
            List listRecords = Collections.emptyList();
            if (this.conf.dataFormat != DataFormat.TEXT && this.conf.dataFormat != DataFormat.AVRO) {
               if (this.conf.dataFormat != DataFormat.DELIMITED) {
                  throw new IllegalStateException(Utils.format("Unrecognized data format: '{}'", new Object[]{this.conf.dataFormat}));
               }

               switch (this.conf.dataFormatConfig.csvHeader) {
                  case IGNORE_HEADER:
                     String[] offsetContextSplit = messageId.split("::");
                     if (offsetContextSplit.length <= 1 || !"0".equals(offsetContextSplit[1])) {
                        listRecords = this.processMessage(messageId, message.getValue());
                     }
                     break;
                  case NO_HEADER:
                     listRecords = this.processMessage(messageId, message.getValue());
                     break;
                  case WITH_HEADER:
                     if (header == null) {
                        header = messageId;
                        LOG.debug("Header is: {}", messageId);
                        Utils.checkState(message.getValue() == null, Utils.formatL("Message value for header record should be null, was: '{}'", new Object[]{message.getValue()}));
                     } else {
                        listRecords = this.processMessage(messageId, header + "\n" + message.getValue());
                     }
                     break;
                  default:
                     String msg = Utils.format("Unrecognized header: '{}'", new Object[]{this.conf.dataFormatConfig.csvHeader});
                     LOG.warn(msg);
                     throw new IllegalStateException(msg);
               }
            } else {
               listRecords = this.processMessage(messageId, message.getValue());
            }

            Objects.requireNonNull(batchMaker);
            listRecords.forEach((x$0) -> {
               batchMaker.addRecord(x$0, new String[0]);
            });
            if (!listRecords.isEmpty()) {
               String fileName = ((Record)listRecords.get(0)).getHeader().getAttribute("file");
               if (!this.visitedFiles.contains(fileName)) {
                  this.visitedFiles.add(fileName);
                  this.sendLineageEvent(fileName);
               }
            }
         }

         if (count == 0) {
            LOG.info("Received no records, returning null");
            return null;
         } else {
            return (String)Utils.checkNotNull(messageId, "Log error, message ID cannot be null at this point.");
         }
      }
   }

   private List processMessage(String messageId, Object message) throws StageException {
      List records = new ArrayList();
      DataParser parser;
      Record record;
      if (this.conf.dataFormat == DataFormat.AVRO) {
         try {
            parser = this.parserFactory.getParser(messageId, (byte[])message);

            try {
               record = parser.parse();
               if (record != null) {
                  this.setHeaders(record);
                  records.add(record);
               }
            } catch (Throwable var12) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var8) {
                     var12.addSuppressed(var8);
                  }
               }

               throw var12;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (DataParserException | IOException var13) {
            LOG.debug("Got exception: '{}'", var13, var13);
            this.errorRecordHandler.onError(Errors.HADOOPFS_08, new Object[]{messageId, var13.toString(), var13});
         }
      } else {
         try {
            parser = this.parserFactory.getParser(messageId, String.valueOf(message));

            try {
               record = null;

               do {
                  try {
                     record = parser.parse();
                  } catch (RecoverableDataParserException var9) {
                     LOG.warn(var9.toString(), var9);
                     this.errorRecordHandler.onError(new OnRecordErrorException(var9.getUnparsedRecord(), var9.getErrorCode(), var9.getParams()));
                     continue;
                  }

                  if (record != null) {
                     this.setHeaders(record);
                     records.add(record);
                  }
               } while(record != null);
            } catch (Throwable var10) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var7) {
                     var10.addSuppressed(var7);
                  }
               }

               throw var10;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (DataParserException | IOException var11) {
            LOG.debug("Got exception: '{}'", var11, var11);
            this.errorRecordHandler.onError(Errors.HADOOPFS_08, new Object[]{messageId, var11.toString(), var11});
         }
      }

      if (this.conf.produceSingleRecordPerMessage) {
         List list = new ArrayList();
         records.forEach((recordx) -> {
            list.add(recordx.get());
         });
         if (!list.isEmpty()) {
            record = (Record)records.get(0);
            record.set(Field.create(Type.LIST, list));
            records.clear();
            records.add(record);
         }
      }

      return records;
   }

   private void setHeaders(Record record) {
      String[] source = record.getHeader().getSourceId().split("::");
      record.getHeader().setAttribute("file", source[0]);
      record.getHeader().setAttribute("offset", source[1]);
   }

   private void sendLineageEvent(String fileName) {
      LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, fileName);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.HDFS.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, fileName);
      ((Source.Context)this.getContext()).publishLineageEvent(event);
   }

   public Object put(List batch) throws InterruptedException {
      Object expectedOffset = this.producer.put(new OffsetAndResult(this.recordsProduced, batch));
      this.recordsProduced += (long)batch.size();
      return expectedOffset;
   }

   public void completeBatch() throws InterruptedException {
      this.producer.waitForCommit();
   }

   public long getRecordsProduced() {
      return this.recordsProduced;
   }

   public boolean inErrorState() {
      return this.producer.inErrorState() || this.consumer.inErrorState();
   }

   public void errorNotification(Throwable throwable) {
      this.consumer.error(throwable);
   }

   public void commit(String offset) throws StageException {
      this.consumer.commit(offset);
   }

   public void destroy() {
      this.producer.complete();
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      super.destroy();
   }

   public void shutdown() {
      this.producer.complete();

      try {
         boolean isDone = this.countDownLatch.await(5L, TimeUnit.MINUTES);
         if (!isDone) {
            LOG.warn("Pipeline is still in active state after 5 minutes");
         } else {
            LOG.info("Destroy() on stages is complete");
         }
      } catch (InterruptedException var2) {
         LOG.warn("Thread interrupted while waiting on receiving the done flag" + var2, var2);
         Thread.currentThread().interrupt();
      }

   }

   public int getParallelism() {
      return 1;
   }

   public String getName() {
      return "hdfs";
   }

   public boolean isInBatchMode() {
      return true;
   }

   public Map getConfigsToShip() {
      Map configsToShip = new HashMap();
      Iterator var2 = this.hadoopConf.iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         configsToShip.put((String)entry.getKey(), this.hadoopConf.get((String)entry.getKey()));
      }

      if (this.proxyUser != null) {
         configsToShip.put("HADOOP_PROXY_USER", this.proxyUser);
      }

      return configsToShip;
   }

   public void postDestroy() {
      this.countDownLatch.countDown();
   }

   static {
      boolean hadoopConf = true;
      boolean uriAuthority = true;

      try {
         InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream("cluster-hdfs-source.properties");

         try {
            if (is != null) {
               Properties properties = new Properties();
               properties.load(is);
               hadoopConf = Boolean.parseBoolean(properties.getProperty("require.hadoop.conf", "true"));
               uriAuthority = Boolean.parseBoolean(properties.getProperty("require.uri.authority", "true"));
            }
         } catch (Throwable var6) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (is != null) {
            is.close();
         }
      } catch (IOException var7) {
      }

      REQUIRE_HADOOP_CONF = hadoopConf;
      REQUIRE_URI_AUTHORITY = uriAuthority;
   }
}
