package com.streamsets.pipeline.lib.jdbc.schemawriter;

import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcSchemaWriterFactory {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcSchemaWriterFactory.class);

   public static JdbcSchemaWriter create(String connectionString, HikariDataSource dataSource) throws JdbcStageCheckedException {
      if (connectionString.startsWith(H2SchemaWriter.getConnectionPrefix())) {
         return new H2SchemaWriter(dataSource);
      } else if (connectionString.startsWith(PostgresSchemaWriter.getConnectionPrefix())) {
         return new PostgresSchemaWriter(dataSource);
      } else {
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_309, new Object[]{connectionString}));
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_309, new Object[]{connectionString});
      }
   }
}
