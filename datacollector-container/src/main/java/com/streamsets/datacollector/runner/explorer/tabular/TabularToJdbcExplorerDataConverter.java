package com.streamsets.datacollector.runner.explorer.tabular;

import com.google.common.base.Preconditions;
import com.streamsets.systemexplorer.api.ExplorerData;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Function;

public class TabularToJdbcExplorerDataConverter {
   private final ExplorerSchemaSql explorerSchemaSql;

   public TabularToJdbcExplorerDataConverter(ExplorerSchemaSql explorerSchemaSql) {
      this.explorerSchemaSql = explorerSchemaSql;
   }

   private Connection createConnection() {
      try {
         Class.forName("org.h2.jdbc.JdbcConnection");
         return DriverManager.getConnection("jdbc:h2:mem:");
      } catch (Exception var2) {
         throw new RuntimeException(String.format("Could not create H2 connection: %s", var2), var2);
      }
   }

   public ExplorerData empty() {
      final Connection conn = this.createConnection();

      try {
         Statement statement = conn.createStatement();

         try {
            statement.execute(this.explorerSchemaSql.getCreateTableSql());
            statement.execute(this.explorerSchemaSql.getCreateMetadataTableSql());
         } catch (Throwable var6) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var7) {
         throw new RuntimeException(String.format("Could not create CACHE_ table: %s", var7), var7);
      }

      return new ExplorerData(conn) {
         public void discard() {
            try {
               conn.close();
            } catch (SQLException var2) {
            }

         }
      };
   }

   public ExplorerData convert(ExplorerData explorerData) {
      Preconditions.checkNotNull(explorerData, "explorerData");
      if (explorerData.getData() != null && ((String[][])explorerData.getData()).length != 0) {
         ExplorerData connExplorerData = this.empty();
         Connection conn = (Connection)connExplorerData.getData();

         try {
            boolean initialAutocommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            String[] resElements = ((String[][])explorerData.getData())[0];
            Function insertConverter = this.explorerSchemaSql.getResultToInsertConverter(resElements);

            try {
               PreparedStatement statement = conn.prepareStatement(this.explorerSchemaSql.getInsertSql(), 1);

               try {
                  PreparedStatement insertStMetadata = conn.prepareStatement(this.explorerSchemaSql.getInsertMetadataSql());

                  try {
                     int i = 1;

                     while(true) {
                        if (i >= ((String[][])explorerData.getData()).length) {
                           statement.executeLargeBatch();
                           ResultSet rs = statement.getGeneratedKeys();

                           while(rs.next()) {
                              insertStMetadata.setInt(1, rs.getInt(1));
                              insertStMetadata.addBatch();
                           }

                           insertStMetadata.executeLargeBatch();
                           conn.commit();
                           break;
                        }

                        String[] resRow = ((String[][])explorerData.getData())[i];
                        String[] insRow = (String[])insertConverter.apply(resRow);

                        for(int j = 0; j < insRow.length; ++j) {
                           statement.setString(j + 1, insRow[j]);
                        }

                        statement.addBatch();
                        ++i;
                     }
                  } catch (Throwable var23) {
                     if (insertStMetadata != null) {
                        try {
                           insertStMetadata.close();
                        } catch (Throwable var22) {
                           var23.addSuppressed(var22);
                        }
                     }

                     throw var23;
                  }

                  if (insertStMetadata != null) {
                     insertStMetadata.close();
                  }
               } catch (Throwable var24) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var21) {
                        var24.addSuppressed(var21);
                     }
                  }

                  throw var24;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (SQLException var25) {
               conn.rollback();
               throw new RuntimeException(String.format("Could not insert data into CACHE_ table: %s", var25), var25);
            } finally {
               conn.setAutoCommit(initialAutocommit);
            }

            return connExplorerData;
         } catch (SQLException var27) {
            throw new RuntimeException("Error creating the connection", var27);
         }
      } else {
         throw new IllegalArgumentException("Missing explorer data");
      }
   }
}
