package com.streamsets.pipeline.lib.datawarehouse.sql.copy;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.LoadTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CopyIntoTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(CopyIntoTrigger.class);
   private final DataSource dataSource;
   private final CopyIntoGenerator copyIntoGenerator;

   public CopyIntoTrigger(DataSource dataSource, CopyIntoGenerator copyIntoGenerator) {
      this.dataSource = dataSource;
      this.copyIntoGenerator = copyIntoGenerator;
   }

   public void process(TableDef tableDef, String stagedFile) throws StageException {
      this.copyInto(tableDef, stagedFile);
   }

   private void copyInto(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Copying file '{}' into table '{}'", stagedFile, this.getFullTableName(tableDef));

      try {
         String copyIntoSql = this.copyIntoGenerator.generate(tableDef, stagedFile);
         Connection connection = this.dataSource.getConnection();

         try {
            Statement statement = connection.createStatement();

            try {
               try {
                  statement.executeUpdate(copyIntoSql);
               } catch (SQLException var10) {
                  LOG.error("Could not copy into: {}", var10.getMessage(), var10);
                  throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_00, new Object[]{this.getFullTableName(tableDef), var10});
               }
            } catch (Throwable var11) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var9) {
                     var11.addSuppressed(var9);
                  }
               }

               throw var11;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var12) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var8) {
                  var12.addSuppressed(var8);
               }
            }

            throw var12;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (Exception var13) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_09, new Object[]{stagedFile, var13});
      }
   }

   private String getFullTableName(TableDef tableDef) {
      return tableDef.getFullTableName();
   }
}
