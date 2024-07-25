package com.streamsets.pipeline.lib.connection.snowflake.internal;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.internal.SnowflakeInternalStageConfigContext;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.io.File;
import java.io.FileFilter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.io.filefilter.WildcardFileFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InternalStageAccessor extends StageFileAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(InternalStageAccessor.class);
   private static final String PUT_QUERY = "PUT file://%s/%s @%s parallel=%d auto_compress=%b SOURCE_COMPRESSION=%s";
   private static final String REMOVE_QUERY = "REMOVE @%s/%s";
   private final SnowflakeInternalStageConfigContext snowflakeInternalStageConfigContext;
   private final DataSourceOperator dataSourceOperator;

   public InternalStageAccessor(DataConfigs dataConfigs, StageConfigs stageConfigs, SnowflakeInternalStageConfigContext configContext) {
      super(dataConfigs, stageConfigs);
      this.snowflakeInternalStageConfigContext = configContext;
      this.dataSourceOperator = configContext.getSnowflakeConfigContext().getDataSourceOperator();
   }

   protected String upload(String stagePath, byte[] data, int offset, int len) throws StageException {
      File newFile = new File(this.snowflakeInternalStageConfigContext.getTempDir().toAbsolutePath().toString(), stagePath);

      String errorInformation;
      try {
         OutputStream fileOutputStream = new FileOutputStream(newFile);

         try {
            fileOutputStream.write(data, offset, len);
         } catch (Throwable var12) {
            try {
               fileOutputStream.close();
            } catch (Throwable var9) {
               var12.addSuppressed(var9);
            }

            throw var12;
         }

         fileOutputStream.close();
      } catch (IOException var13) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var13);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_64, var13, new Object[]{newFile.getPath(), errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_64, new Object[]{newFile.getPath(), errorInformation, var13});
      }

      try {
         this.dataSourceOperator.query(String.format("PUT file://%s/%s @%s parallel=%d auto_compress=%b SOURCE_COMPRESSION=%s", this.snowflakeInternalStageConfigContext.getTempDir().toAbsolutePath(), stagePath, this.getStageName(), this.snowflakeInternalStageConfigContext.getParallelUploads(), false, this.snowflakeInternalStageConfigContext.isCompressed() ? SourceCompressionFormat.GZIP : SourceCompressionFormat.NONE)).execute();
      } catch (SQLTransientConnectionException var10) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_110, var10, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_110, new Object[]{errorInformation, var10});
      } catch (SQLException var11) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_65, var11, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_65, new Object[]{errorInformation, var11});
      }

      return newFile.getName();
   }

   public List list(String baseName) {
      String localDirName = this.snowflakeInternalStageConfigContext.getTempDir().toAbsolutePath().toString();
      String getSql = String.format("GET @%s/%s file://%s PARALLEL=%d\n", this.getStageName(), baseName, localDirName, this.snowflakeInternalStageConfigContext.getParallelUploads());
      LOG.trace("GET statement:\n{}", getSql);

      String fileName;
      try {
         ResultSet resultSet = this.dataSourceOperator.query(getSql).executeQuery();

         try {
            if (resultSet.next()) {
               fileName = resultSet.getString(1);
               LOG.debug("Downloaded file '{}' with size {} bytes", fileName, resultSet.getString(2));
            } else {
               LOG.warn("GET should have returned the get report");
            }
         } catch (Throwable var8) {
            if (resultSet != null) {
               try {
                  resultSet.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (resultSet != null) {
            resultSet.close();
         }
      } catch (SQLTransientConnectionException var9) {
         fileName = ErrorInformationRetriever.retrieveErrorCause(var9);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_111, var9, new Object[]{fileName}));
         throw new StageException(Errors.SNOWFLAKE_111, new Object[]{fileName, var9});
      } catch (Exception var10) {
         fileName = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_77, var10, new Object[]{baseName, fileName}));
         throw new StageException(Errors.SNOWFLAKE_77, new Object[]{baseName, fileName, var10});
      }

      File localDir = new File(localDirName);
      FileFilter fileFilter = new WildcardFileFilter(baseName + "*");
      File[] files = localDir.listFiles(fileFilter);
      Arrays.sort(files);
      return (List)Arrays.stream(files).map(File::toString).collect(Collectors.toList());
   }

   protected File download(String stagePath) throws StageException {
      return new File(stagePath);
   }

   private String getStageName() {
      boolean upperCaseSchema = this.getDataConfigs().isUpperCaseSchema();
      return this.snowflakeInternalStageConfigContext.getStageName().equals("~") ? SqlSchemaUtils.getEntityName(this.snowflakeInternalStageConfigContext.getStageName(), upperCaseSchema) : String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.snowflakeInternalStageConfigContext.getStageDatabase(), upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(this.snowflakeInternalStageConfigContext.getStageSchema(), upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(this.snowflakeInternalStageConfigContext.getStageName(), upperCaseSchema));
   }

   public void remoteCleanUp(String stagedFile) throws StageException {
      String errorInformation;
      try {
         this.dataSourceOperator.query(String.format("REMOVE @%s/%s", this.getStageName(), stagedFile)).execute();
      } catch (SQLTransientConnectionException var4) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var4);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_112, var4, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_112, new Object[]{errorInformation, var4});
      } catch (SQLException var5) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.warn(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_38, var5, new Object[]{stagedFile, errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_38, new Object[]{stagedFile, errorInformation, var5});
      }
   }

   public void localCleanUp(String stagedFile) throws StageException {
      String absolutePath = this.snowflakeInternalStageConfigContext.getTempDir().toAbsolutePath() + "/" + stagedFile;

      try {
         Files.deleteIfExists(Paths.get(absolutePath));
      } catch (IOException var5) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_67, var5, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_67, new Object[]{errorInformation, var5});
      }
   }
}
