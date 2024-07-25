package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.sql.PreparedStatement;
import java.util.Iterator;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SingleStoreRecordWriter extends JdbcLoadRecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(SingleStoreRecordWriter.class);
   private String loadLocalMethod;

   public SingleStoreRecordWriter(String connectionString, DataSource dataSource, String schema, String tableName, List customMappings, DuplicateKeyAction duplicateKeyAction, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes) throws StageException {
      super(connectionString, dataSource, schema, tableName, customMappings, duplicateKeyAction, recordReader, caseSensitive, customDataSqlStateCodes, GenericSQLErrorCodeRetriever.getInstance());
   }

   public void deinit() {
      this.loadOutputExecutor.shutdown();
   }

   public List writePerRecord(Iterator recordIterator) throws StageException {
      throw new UnsupportedOperationException("SingleStoreRecordWriter supports only batch write.");
   }

   public Method getInvokeMethod(PreparedStatement statement) throws NoSuchMethodException {
      Method invokeMethod;
      if (this.loadLocalMethod == null) {
         try {
            invokeMethod = statement.getClass().getMethod("setLocalInfileInputStream", InputStream.class);
            this.loadLocalMethod = invokeMethod.getName();
         } catch (NoSuchMethodException var4) {
            invokeMethod = statement.getClass().getMethod("setNextLocalInfileInputStream", InputStream.class);
            this.loadLocalMethod = invokeMethod.getName();
         }
      } else {
         invokeMethod = statement.getClass().getMethod(this.loadLocalMethod, InputStream.class);
      }

      return invokeMethod;
   }
}
